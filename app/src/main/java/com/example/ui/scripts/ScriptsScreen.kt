package com.example.ui.scripts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.CodeTerminalCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.StackBadgePill
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPydantic
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoGenAi
import com.example.ui.theme.IndigoTextOnContainer
import com.example.ui.theme.ObsidianOutline

private data class QuickScriptPreset(
    val label: String,
    val platform: ScriptTargetPlatform,
    val prompt: String
)

private val QUICK_PRESETS = listOf(
    QuickScriptPreset(
        label = "ScreenGui + Tween",
        platform = ScriptTargetPlatform.ROBLOX_RUSTUDIO,
        prompt = "Crie uma interface ScreenGui responsiva de Loja/Inventário usando UDim2.fromScale, UICorner, UIStroke, UIAspectRatioConstraint e animação suave com TweenService ao abrir e fechar com tecla E."
    ),
    QuickScriptPreset(
        label = "HUD Vida + Moedas",
        platform = ScriptTargetPlatform.ROBLOX_RUSTUDIO,
        prompt = "Crie um HUD responsivo no PlayerGui com barra de vida animada via TweenService, contador de moedas com UDim2.fromScale e UICorner."
    ),
    QuickScriptPreset(
        label = "Espada 3D + Shader",
        platform = ScriptTargetPlatform.BLENDER_BPY,
        prompt = "Gere em Python bpy uma espada estilizada low-poly usando bmesh com lâmina chanfrada, guarda cruzada, empunhadura e materiais metálicos Principled BSDF."
    ),
    QuickScriptPreset(
        label = "Boneco + Ossos bpy",
        platform = ScriptTargetPlatform.BLENDER_BPY,
        prompt = "Crie em Python bpy um personagem robótico estilizado com Armature completa (coluna, braços, pernas e cabeça) e parenteamento com pesos automáticos."
    )
)

@Composable
fun ScriptsScreen(
    uiState: ScriptsUiState,
    onSelectPlatform: (ScriptTargetPlatform) -> Unit,
    onPromptChange: (String) -> Unit,
    onGenerateClick: () -> Unit,
    onQuickPresetClick: (ScriptTargetPlatform, String) -> Unit,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBusy = uiState.generationState is ScriptGenerationState.Loading ||
        uiState.generationState is ScriptGenerationState.Streaming

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Scripts & UI (Gemini)",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Gere Luau (ScreenGui + TweenService) ou Python bpy com 1 clique para copiar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StackBadgePill(
                    text = "Gemini",
                    containerColor = IndigoContainer,
                    contentColor = IndigoTextOnContainer
                )
            }
        }

        // Platform selector
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Ambiente Alvo",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScriptTargetPlatform.entries.forEach { target ->
                            val selected = target == uiState.platform
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPlatform(target) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (target == ScriptTargetPlatform.ROBLOX_RUSTUDIO) {
                                            Icons.Rounded.Code
                                        } else {
                                            Icons.Rounded.ViewInAr
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("${target.title} (${target.shortBadge})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("platform_chip_${target.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.prompt,
                        onValueChange = onPromptChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scripts_prompt_input"),
                        label = { Text("Descreva o sistema, UI ou objeto 3D") },
                        placeholder = { Text(uiState.platform.hint) },
                        minLines = 3,
                        maxLines = 6
                    )

                    Button(
                        onClick = onGenerateClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_script_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndigoGenAi,
                            contentColor = Color(0xFF0E0B33)
                        )
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF0E0B33)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gerando código com Gemini...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gerar ${uiState.platform.languageLabel}")
                        }
                    }

                    Text(
                        text = "Exemplos Rápidos",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QUICK_PRESETS.forEach { preset ->
                            OutlinedButton(
                                onClick = { onQuickPresetClick(preset.platform, preset.prompt) },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, ObsidianOutline)
                            ) {
                                Text(preset.label)
                            }
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(visible = uiState.generationState is ScriptGenerationState.Error) {
                val err = uiState.generationState as? ScriptGenerationState.Error
                if (err != null) {
                    ErrorBanner(message = err.message)
                }
            }
        }

        val renderedCode = when (val s = uiState.generationState) {
            is ScriptGenerationState.Streaming -> s.partialCode
            is ScriptGenerationState.Success -> s.code
            else -> null
        }

        if (!renderedCode.isNullOrBlank()) {
            val isFinal = uiState.generationState is ScriptGenerationState.Success
            item {
                val fileTitle = if (uiState.platform == ScriptTargetPlatform.ROBLOX_RUSTUDIO) {
                    "script_studio.luau"
                } else {
                    "blender_asset.py"
                }
                CodeTerminalCard(
                    title = if (isFinal) fileTitle else "$fileTitle (gerando...)",
                    code = renderedCode,
                    onCopy = { onCopyCode(renderedCode) },
                    accentColor = if (isFinal) EmeraldPydantic else CyanElectric,
                    copyTestTag = "copy_script_button",
                    secondaryActionLabel = "Copiar Código",
                    onSecondaryAction = { onCopyCode(renderedCode) }
                )
                if (isFinal) {
                    Spacer(modifier = Modifier.height(6.dp))
                    StackBadgePill(
                        text = "Código completo pronto para colar",
                        containerColor = EmeraldContainer,
                        contentColor = EmeraldPydantic
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
