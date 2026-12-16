package com.example.ui.foto3d

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.StudioPreferencesRepository
import com.example.data.Tripo3dClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Foto3dPipelineState {
    data object Idle : Foto3dPipelineState
    data class Running(
        val stepLabel: String,
        val detailLabel: String,
        val progressPercent: Int,
        val modelTaskId: String? = null,
        val rigTaskId: String? = null
    ) : Foto3dPipelineState

    data class Completed(
        val previewGlbUrl: String,
        val downloadUrl: String,
        val format: String,
        val modelTaskId: String,
        val rigTaskId: String
    ) : Foto3dPipelineState

    data class Error(val message: String) : Foto3dPipelineState
}

data class Foto3dUiState(
    val apiKey: String = "",
    val selectedImageUri: Uri? = null,
    val selectedImageName: String? = null,
    val exportFormat: String = "glb",
    val pipelineState: Foto3dPipelineState = Foto3dPipelineState.Idle,
    val isDownloadingFile: Boolean = false,
    val downloadFeedback: String? = null
)

class Foto3dViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = StudioPreferencesRepository(application.applicationContext)
    private val tripoClient = Tripo3dClient()

    private val _uiState = MutableStateFlow(Foto3dUiState())
    val uiState: StateFlow<Foto3dUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = prefsRepo.preferences.first()
            _uiState.update {
                it.copy(
                    apiKey = saved.tripoApiKey,
                    exportFormat = saved.exportFormat
                )
            }
        }
    }

    fun updateApiKey(key: String) {
        _uiState.update { it.copy(apiKey = key) }
        viewModelScope.launch {
            prefsRepo.saveTripoApiKey(key)
        }
    }

    fun selectExportFormat(format: String) {
        val clean = format.lowercase()
        _uiState.update { it.copy(exportFormat = clean) }
        viewModelScope.launch {
            prefsRepo.saveExportFormat(clean)
        }
    }

    fun selectGalleryImage(uri: Uri?) {
        if (uri == null) return
        val name = resolveFileName(uri) ?: "foto_referencia.jpg"
        _uiState.update {
            it.copy(
                selectedImageUri = uri,
                selectedImageName = name,
                downloadFeedback = null
            )
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(downloadFeedback = null) }
    }

    fun generateModelWithBones() {
        val current = _uiState.value
        val apiKey = current.apiKey.trim()
        val imageUri = current.selectedImageUri

        if (apiKey.isBlank()) {
            _uiState.update {
                it.copy(
                    pipelineState = Foto3dPipelineState.Error(
                        "Cole sua Tripo3D API Key acima (ela fica salva localmente)."
                    )
                )
            }
            return
        }
        if (imageUri == null) {
            _uiState.update {
                it.copy(
                    pipelineState = Foto3dPipelineState.Error(
                        "Escolha uma foto da galeria do celular primeiro."
                    )
                )
            }
            return
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            try {
                prefsRepo.saveTripoApiKey(apiKey)

                _uiState.update {
                    it.copy(
                        downloadFeedback = null,
                        pipelineState = Foto3dPipelineState.Running(
                            stepLabel = "1/4 · Enviando imagem",
                            detailLabel = "POST /v2/openapi/upload",
                            progressPercent = 8
                        )
                    )
                }

                val (bytes, mimeType, ext) = readImagePayload(imageUri)
                val fileName = current.selectedImageName ?: "model_source.$ext"

                val imageToken = tripoClient.uploadImage(apiKey, bytes, fileName, mimeType)
                    .getOrElse { err ->
                        _uiState.update {
                            it.copy(
                                pipelineState = Foto3dPipelineState.Error(
                                    err.localizedMessage ?: "Falha no upload para Tripo3D."
                                )
                            )
                        }
                        return@launch
                    }

                _uiState.update {
                    it.copy(
                        pipelineState = Foto3dPipelineState.Running(
                            stepLabel = "2/4 · Criando tarefa 3D",
                            detailLabel = "POST /v2/openapi/task (image_to_model)",
                            progressPercent = 16
                        )
                    )
                }

                val modelTaskId = tripoClient.createImageToModelTask(apiKey, imageToken, ext)
                    .getOrElse { err ->
                        _uiState.update {
                            it.copy(
                                pipelineState = Foto3dPipelineState.Error(
                                    err.localizedMessage ?: "Falha ao criar task image_to_model."
                                )
                            )
                        }
                        return@launch
                    }

                // Poll image_to_model every 3s until success
                var basePreviewGlbUrl: String? = null
                while (true) {
                    val snapshot = tripoClient.getTaskStatus(apiKey, modelTaskId).getOrElse { err ->
                        _uiState.update {
                            it.copy(
                                pipelineState = Foto3dPipelineState.Error(
                                    err.localizedMessage ?: "Erro ao acompanhar progresso do modelo 3D."
                                )
                            )
                        }
                        return@launch
                    }

                    when (snapshot.status) {
                        "success" -> {
                            basePreviewGlbUrl = snapshot.bestGlbPreviewUrl
                            break
                        }
                        "failed", "cancelled", "banned", "expired" -> {
                            _uiState.update {
                                it.copy(
                                    pipelineState = Foto3dPipelineState.Error(
                                        "Tarefa image_to_model finalizou com status '${snapshot.status}'."
                                    )
                                )
                            }
                            return@launch
                        }
                        else -> {
                            val combinedProgress = (20 + (snapshot.progress * 0.45f)).toInt().coerceIn(20, 65)
                            _uiState.update {
                                it.copy(
                                    pipelineState = Foto3dPipelineState.Running(
                                        stepLabel = "2/4 · Gerando malha 3D (${snapshot.progress}%)",
                                        detailLabel = "Status: ${snapshot.status} · Polling a cada 3s",
                                        progressPercent = combinedProgress,
                                        modelTaskId = modelTaskId
                                    )
                                )
                            }
                            delay(3_000L)
                        }
                    }
                }

                // Step 3: Automatically call animate_rig to generate skeleton bones
                _uiState.update {
                    it.copy(
                        pipelineState = Foto3dPipelineState.Running(
                            stepLabel = "3/4 · Iniciando Auto-Rigging (Ossos)",
                            detailLabel = "POST /v2/openapi/task (animate_rig · ${current.exportFormat.uppercase()})",
                            progressPercent = 68,
                            modelTaskId = modelTaskId
                        )
                    )
                }

                val rigTaskId = tripoClient.createAnimateRigTask(
                    apiKey = apiKey,
                    originalModelTaskId = modelTaskId,
                    outFormat = current.exportFormat
                ).getOrElse { err ->
                    _uiState.update {
                        it.copy(
                            pipelineState = Foto3dPipelineState.Error(
                                err.localizedMessage ?: "Falha ao iniciar animate_rig."
                            )
                        )
                    }
                    return@launch
                }

                // Poll animate_rig every 3s until success
                while (true) {
                    val rigSnapshot = tripoClient.getTaskStatus(apiKey, rigTaskId).getOrElse { err ->
                        _uiState.update {
                            it.copy(
                                pipelineState = Foto3dPipelineState.Error(
                                    err.localizedMessage ?: "Erro ao acompanhar rigging (ossatura)."
                                )
                            )
                        }
                        return@launch
                    }

                    when (rigSnapshot.status) {
                        "success" -> {
                            val downloadUrl = rigSnapshot.bestDownloadUrl ?: basePreviewGlbUrl
                            val previewUrl = if (current.exportFormat == "glb") {
                                rigSnapshot.bestGlbPreviewUrl ?: basePreviewGlbUrl
                            } else {
                                basePreviewGlbUrl ?: rigSnapshot.bestGlbPreviewUrl
                            }

                            if (downloadUrl.isNullOrBlank() || previewUrl.isNullOrBlank()) {
                                _uiState.update {
                                    it.copy(
                                        pipelineState = Foto3dPipelineState.Error(
                                            "Rigging concluído, mas nenhuma URL .GLB/.FBX foi retornada."
                                        )
                                    )
                                }
                                return@launch
                            }

                            _uiState.update {
                                it.copy(
                                    pipelineState = Foto3dPipelineState.Completed(
                                        previewGlbUrl = previewUrl,
                                        downloadUrl = downloadUrl,
                                        format = current.exportFormat,
                                        modelTaskId = modelTaskId,
                                        rigTaskId = rigTaskId
                                    )
                                )
                            }
                            return@launch
                        }
                        "failed", "cancelled", "banned", "expired" -> {
                            _uiState.update {
                                it.copy(
                                    pipelineState = Foto3dPipelineState.Error(
                                        "Rigging (animate_rig) falhou com status '${rigSnapshot.status}'."
                                    )
                                )
                            }
                            return@launch
                        }
                        else -> {
                            val combinedProgress = (70 + (rigSnapshot.progress * 0.28f)).toInt().coerceIn(70, 98)
                            _uiState.update {
                                it.copy(
                                    pipelineState = Foto3dPipelineState.Running(
                                        stepLabel = "4/4 · Gerando Ossos / Rigging (${rigSnapshot.progress}%)",
                                        detailLabel = "animate_rig: ${rigSnapshot.status} · Polling a cada 3s",
                                        progressPercent = combinedProgress,
                                        modelTaskId = modelTaskId,
                                        rigTaskId = rigTaskId
                                    )
                                )
                            }
                            delay(3_000L)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        pipelineState = Foto3dPipelineState.Error(
                            e.localizedMessage ?: "Erro inesperado no pipeline 3D."
                        )
                    )
                }
            }
        }
    }

    fun saveModelToUri(targetUri: Uri?) {
        if (targetUri == null) return
        val completed = _uiState.value.pipelineState as? Foto3dPipelineState.Completed ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingFile = true, downloadFeedback = null) }
            val result = tripoClient.downloadBytes(completed.downloadUrl)
            result.fold(
                onSuccess = { bytes ->
                    val writeResult = runCatching {
                        withContext(Dispatchers.IO) {
                            getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                                out.write(bytes)
                            } ?: error("Não foi possível abrir o arquivo de destino.")
                        }
                    }
                    writeResult.fold(
                        onSuccess = {
                            val sizeKb = (bytes.size / 1024).coerceAtLeast(1)
                            _uiState.update {
                                it.copy(
                                    isDownloadingFile = false,
                                    downloadFeedback = "Modelo .${completed.format.uppercase()} salvo (${sizeKb} KB)!"
                                )
                            }
                        },
                        onFailure = { err ->
                            _uiState.update {
                                it.copy(
                                    isDownloadingFile = false,
                                    downloadFeedback = "Erro ao salvar arquivo: ${err.localizedMessage}"
                                )
                            }
                        }
                    )
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isDownloadingFile = false,
                            downloadFeedback = err.localizedMessage ?: "Falha ao baixar modelo."
                        )
                    }
                }
            )
        }
    }

    private suspend fun readImagePayload(uri: Uri): Triple<ByteArray, String, String> =
        withContext(Dispatchers.IO) {
            val resolver = getApplication<Application>().contentResolver
            val mimeType = resolver.getType(uri) ?: "image/jpeg"
            val ext = when {
                mimeType.contains("png", ignoreCase = true) -> "png"
                mimeType.contains("webp", ignoreCase = true) -> "webp"
                else -> "jpg"
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Não foi possível ler a imagem selecionada.")
            Triple(bytes, mimeType, ext)
        }

    private fun resolveFileName(uri: Uri): String? {
        return runCatching {
            val resolver = getApplication<Application>().contentResolver
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }
}
