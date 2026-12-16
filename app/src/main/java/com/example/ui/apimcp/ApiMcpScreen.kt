package com.example.ui.apimcp

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import com.example.ui.components.StackBadgePill
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPydantic
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoTextOnContainer
import com.example.ui.theme.ObsidianOutline

@Composable
fun ApiMcpScreen(
    uiState: ApiMcpUiState,
    onToggleBlender: () -> Unit,
    onToggleRoblox: () -> Unit,
    onToggleRuStudio: () -> Unit,
    onToggleAuthToken: () -> Unit,
    onPortChange: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onSavePyUriPicked: (android.net.Uri?) -> Unit,
    modifier: Modifier = Modifier
) {
    val createPythonFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-python")
    ) { targetUri ->
        onSavePyUriPicked(targetUri)
    }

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
                        text = "API & MCP Bridge",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Servidor Python FastAPI + MCP para conectar Blender, Roblox Studio e RuStudio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StackBadgePill(
                    text = "FastMCP",
                    containerColor = IndigoContainer,
                    contentColor = IndigoTextOnContainer
                )
            }
        }

        // Configuration card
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Hub,
                            contentDescription = null,
                            tint = CyanElectric,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Conectores MCP Incluídos",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.config.includeBlender,
                            onClick = onToggleBlender,
                            label = { Text("Blender (bpy)") }
                        )
                        FilterChip(
                            selected = uiState.config.includeRoblox,
                            onClick = onToggleRoblox,
                            label = { Text("Roblox Studio") }
                        )
                        FilterChip(
                            selected = uiState.config.includeRuStudio,
                            onClick = onToggleRuStudio,
                            label = { Text("RuStudio") }
                        )
                        FilterChip(
                            selected = uiState.config.requireAuthToken,
                            onClick = onToggleAuthToken,
                            label = { Text("Bearer Auth") }
                        )
                    }

                    OutlinedTextField(
                        value = uiState.portInput,
                        onValueChange = onPortChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mcp_port_input"),
                        label = { Text("Porta Uvicorn") },
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onCopyText(uiState.generatedPythonCode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_mcp_server_button"),
                            border = BorderStroke(1.dp, CyanElectric.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = CyanElectric
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar Código")
                        }

                        Button(
                            onClick = { createPythonFileLauncher.launch("studio3d_mcp_server.py") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_py_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPydantic,
                                contentColor = Color(0xFF002116)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Baixar arquivo .py")
                        }
                    }

                    if (!uiState.saveStatusMessage.isNullOrBlank()) {
                        StackBadgePill(
                            text = uiState.saveStatusMessage,
                            containerColor = EmeraldContainer,
                            contentColor = EmeraldPydantic
                        )
                    }
                }
            }
        }

        // Install & run instructions
        item {
            CodeTerminalCard(
                title = "Instalação & Execução",
                code = "${uiState.installCommand}\nuvicorn studio3d_mcp_server:app --host 0.0.0.0 --port ${uiState.config.port}",
                onCopy = {
                    onCopyText("${uiState.installCommand}\nuvicorn studio3d_mcp_server:app --host 0.0.0.0 --port ${uiState.config.port}")
                },
                accentColor = EmeraldPydantic
            )
        }

        // Full Python server code
        item {
            CodeTerminalCard(
                title = "studio3d_mcp_server.py",
                code = uiState.generatedPythonCode,
                onCopy = { onCopyText(uiState.generatedPythonCode) },
                accentColor = CyanElectric,
                copyTestTag = "copy_python_code_icon"
            )
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = CyanElectric,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Conecte clientes MCP em http://localhost:${uiState.config.port}/mcp e plugins do Blender, Roblox Studio ou RuStudio na rota /bridge/poll/{target}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
