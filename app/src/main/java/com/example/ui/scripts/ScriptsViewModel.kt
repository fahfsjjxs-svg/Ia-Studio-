package com.example.ui.scripts

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "ScriptsViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class ScriptTargetPlatform(
    val title: String,
    val shortBadge: String,
    val languageLabel: String,
    val hint: String
) {
    ROBLOX_RUSTUDIO(
        title = "Roblox Studio / RuStudio",
        shortBadge = "Luau + ScreenGui",
        languageLabel = "Luau",
        hint = "Ex: Inventário responsivo com UDim2.fromScale, UICorner e animação no TweenService ao abrir/fechar..."
    ),
    BLENDER_BPY(
        title = "Blender (Python bpy)",
        shortBadge = "Python bpy",
        languageLabel = "Python (bpy)",
        hint = "Ex: Gerar espada medieval low-poly com lâmina chanfrada, empunhadura metálica e material Principled BSDF..."
    )
}

sealed interface ScriptGenerationState {
    data object Idle : ScriptGenerationState
    data object Loading : ScriptGenerationState
    data class Streaming(val partialCode: String) : ScriptGenerationState
    data class Success(val code: String) : ScriptGenerationState
    data class Error(val message: String) : ScriptGenerationState
}

data class ScriptsUiState(
    val platform: ScriptTargetPlatform = ScriptTargetPlatform.ROBLOX_RUSTUDIO,
    val prompt: String = "",
    val generationState: ScriptGenerationState = ScriptGenerationState.Idle
)

class ScriptsViewModel : ViewModel() {

    private val sharedSystemInstruction = content {
        text(
            "Você é um engenheiro sênior especialista em GameDev para Roblox Studio / RuStudio (Luau moderno com tipagem estrita, ScreenGui, UDim2.fromScale, UICorner, UIStroke, UIAspectRatioConstraint, TweenService, CollectionService) e Blender 4.x (Python bpy + bmesh + shader nodes Principled BSDF + Armature/Rigging). " +
                "Responda APENAS com o código completo, limpo, comentado em português e pronto para colar e executar, sem explicações longas fora dos comentários de código e sem cercas markdown ```."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow(ScriptsUiState())
    val uiState: StateFlow<ScriptsUiState> = _uiState.asStateFlow()

    fun selectPlatform(platform: ScriptTargetPlatform) {
        _uiState.update { it.copy(platform = platform) }
    }

    fun updatePrompt(prompt: String) {
        _uiState.update { it.copy(prompt = prompt) }
    }

    fun applyQuickPrompt(platform: ScriptTargetPlatform, prompt: String) {
        _uiState.update { it.copy(platform = platform, prompt = prompt) }
        generateScript()
    }

    fun generateScript() {
        val current = _uiState.value
        val userSpec = current.prompt.trim()
        if (userSpec.isBlank()) {
            _uiState.update {
                it.copy(
                    generationState = ScriptGenerationState.Error(
                        "Descreva o sistema, interface ScreenGui ou objeto 3D que deseja gerar."
                    )
                )
            }
            return
        }

        val fullPrompt = when (current.platform) {
            ScriptTargetPlatform.ROBLOX_RUSTUDIO -> buildString {
                appendLine("Plataforma alvo: Roblox Studio / RuStudio (Luau).")
                appendLine("Requisitos técnicos obrigatórios quando gerar UI: usar ScreenGui no PlayerGui, UDim2.fromScale para responsividade em qualquer tela, UICorner, UIAspectRatioConstraint quando aplicável e TweenService para animações suaves.")
                appendLine("Pedido do usuário: $userSpec")
                appendLine("Retorne somente código Luau puro, completo e executável (sem ```lua).")
            }
            ScriptTargetPlatform.BLENDER_BPY -> buildString {
                appendLine("Plataforma alvo: Blender 4.x (Python bpy).")
                appendLine("Requisitos técnicos: usar `import bpy`, `bmesh` ou `bpy.ops.mesh` com limpeza/criação de coleção organizada, materiais Principled BSDF e, se envolver personagem/movimento, Armature com ossos.")
                appendLine("Pedido do usuário: $userSpec")
                appendLine("Retorne somente código Python bpy puro, completo e executável (sem ```python).")
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(generationState = ScriptGenerationState.Loading) }
            try {
                val fullCode = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(fullPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.update {
                                it.copy(
                                    generationState = ScriptGenerationState.Streaming(
                                        cleanCodeFences(buffer.toString())
                                    )
                                )
                            }
                        }
                    }
                    cleanCodeFences(buffer.toString())
                }

                if (fullCode.isBlank()) {
                    _uiState.update {
                        it.copy(
                            generationState = ScriptGenerationState.Error(
                                "O Gemini retornou uma resposta vazia."
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(generationState = ScriptGenerationState.Success(fullCode))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Script generation timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        generationState = ScriptGenerationState.Error(
                            "Tempo limite excedido ao gerar o script. Tente novamente."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate script with Gemini", e)
                _uiState.update {
                    it.copy(
                        generationState = ScriptGenerationState.Error(
                            e.localizedMessage ?: "Falha ao gerar código com o Gemini."
                        )
                    )
                }
            }
        }
    }

    private fun cleanCodeFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val lines = trimmed.lines()
        val droppedFirst = if (lines.firstOrNull()?.startsWith("```") == true) lines.drop(1) else lines
        val droppedLast = if (droppedFirst.lastOrNull()?.trim() == "```") droppedFirst.dropLast(1) else droppedFirst
        return droppedLast.joinToString("\n").trim()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
