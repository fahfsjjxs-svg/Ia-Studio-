package com.example.ui.apimcp

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.McpBridgeConfig
import com.example.data.McpBridgeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ApiMcpUiState(
    val config: McpBridgeConfig = McpBridgeConfig(),
    val portInput: String = "8000",
    val installCommand: String = McpBridgeGenerator.buildInstallCommand(),
    val generatedPythonCode: String = McpBridgeGenerator.buildPythonServer(McpBridgeConfig()),
    val saveStatusMessage: String? = null
)

class ApiMcpViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(ApiMcpUiState())
    val uiState: StateFlow<ApiMcpUiState> = _uiState.asStateFlow()

    fun toggleBlender() {
        updateConfig { it.copy(includeBlender = !it.includeBlender) }
    }

    fun toggleRoblox() {
        updateConfig { it.copy(includeRoblox = !it.includeRoblox) }
    }

    fun toggleRuStudio() {
        updateConfig { it.copy(includeRuStudio = !it.includeRuStudio) }
    }

    fun toggleAuthToken() {
        updateConfig { it.copy(requireAuthToken = !it.requireAuthToken) }
    }

    fun updatePort(rawPort: String) {
        val digitsOnly = rawPort.filter { it.isDigit() }.take(5)
        val parsed = digitsOnly.toIntOrNull()?.coerceIn(1024, 65535) ?: 8000
        _uiState.update { state ->
            val nextConfig = state.config.copy(port = parsed)
            state.copy(
                portInput = digitsOnly,
                config = nextConfig,
                generatedPythonCode = McpBridgeGenerator.buildPythonServer(nextConfig),
                saveStatusMessage = null
            )
        }
    }

    fun savePythonFileToUri(targetUri: Uri?) {
        if (targetUri == null) return
        val code = _uiState.value.generatedPythonCode
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(code.toByteArray(Charsets.UTF_8))
                    } ?: error("Não foi possível gravar o arquivo .py.")
                }
            }
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(saveStatusMessage = "Arquivo studio3d_mcp_server.py salvo com sucesso!")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(saveStatusMessage = "Erro ao salvar: ${err.localizedMessage}")
                    }
                }
            )
        }
    }

    private fun updateConfig(transform: (McpBridgeConfig) -> McpBridgeConfig) {
        _uiState.update { state ->
            val next = transform(state.config)
            state.copy(
                config = next,
                generatedPythonCode = McpBridgeGenerator.buildPythonServer(next),
                saveStatusMessage = null
            )
        }
    }
}
