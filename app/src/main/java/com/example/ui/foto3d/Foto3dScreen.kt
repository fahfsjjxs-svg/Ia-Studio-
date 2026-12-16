package com.example.ui.foto3d

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.ErrorBanner
import com.example.ui.components.StackBadgePill
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPydantic
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoGenAi
import com.example.ui.theme.IndigoTextOnContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline

@Composable
fun Foto3dScreen(
    state: Foto3dUiState,
    onApiKeyChange: (String) -> Unit,
    onSelectFormat: (String) -> Unit,
    onImageSelected: (android.net.Uri?) -> Unit,
    onGenerateClick: () -> Unit,
    onSaveFileUriPicked: (android.net.Uri?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showApiKey by rememberSaveable { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        onImageSelected(uri)
    }

    val createModelFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { targetUri ->
        onSaveFileUriPicked(targetUri)
    }

    val isRunning = state.pipelineState is Foto3dPipelineState.Running

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Foto3dHeroBanner()
        }

        // 1. Tripo3D API Key Card (Saved locally via DataStore)
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = CyanElectric,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Tripo3D API Key",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (state.apiKey.isNotBlank()) {
                            StackBadgePill(
                                text = "Salva no aparelho",
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldPydantic
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.apiKey,
                        onValueChange = onApiKeyChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tripo_api_key_input"),
                        label = { Text("Cole sua chave (tsk_...)") },
                        placeholder = { Text("tsk_xxxxxxxxxxxxxxxxxxxx") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showApiKey) "Ocultar API Key" else "Mostrar API Key"
                                )
                            }
                        }
                    )
                }
            }
        }

        // 2. Gallery Picker + Image Preview + Format + Generate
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
                        text = "Foto de Referência",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isRunning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_gallery_image_button"),
                        border = BorderStroke(1.dp, CyanElectric.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = CyanElectric
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (state.selectedImageUri == null) "Escolher Foto da Galeria"
                            else "Trocar Foto (${state.selectedImageName ?: "selecionada"})"
                        )
                    }

                    if (state.selectedImageUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(ObsidianBg)
                        ) {
                            AsyncImage(
                                model = state.selectedImageUri,
                                contentDescription = "Pré-visualização da foto escolhida",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color(0xCC070B14),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = state.selectedImageName ?: "Imagem pronta",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Exportar Rig:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilterChip(
                            selected = state.exportFormat == "glb",
                            onClick = { onSelectFormat("glb") },
                            label = { Text(".GLB (PBR + Ossos)") }
                        )
                        FilterChip(
                            selected = state.exportFormat == "fbx",
                            onClick = { onSelectFormat("fbx") },
                            label = { Text(".FBX (Unity/Blender)") }
                        )
                    }

                    Button(
                        onClick = onGenerateClick,
                        enabled = !isRunning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_3d_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanElectric,
                            contentColor = Color(0xFF002026)
                        )
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF002026)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Processando na Tripo3D...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gerar Modelo 3D Realista + Ossos")
                        }
                    }
                }
            }
        }

        // 3. Pipeline Status / Progress / Error / Interactive 3D Viewer
        when (val pipe = state.pipelineState) {
            is Foto3dPipelineState.Running -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, IndigoGenAi.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pipe.stepLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CyanElectric
                                )
                                StackBadgePill(
                                    text = "${pipe.progressPercent}%",
                                    containerColor = IndigoContainer,
                                    contentColor = IndigoTextOnContainer
                                )
                            }
                            LinearProgressIndicator(
                                progress = { pipe.progressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(MaterialTheme.shapes.small),
                                color = CyanElectric,
                                trackColor = ObsidianBg
                            )
                            Text(
                                text = pipe.detailLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (pipe.modelTaskId != null) {
                                Text(
                                    text = "Task 3D: ${pipe.modelTaskId}" +
                                        (pipe.rigTaskId?.let { " · Rig: $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            is Foto3dPipelineState.Error -> {
                item { ErrorBanner(message = pipe.message) }
            }

            is Foto3dPipelineState.Completed -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, EmeraldPydantic.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewInAr,
                                        contentDescription = null,
                                        tint = EmeraldPydantic,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Visualizador 3D Interativo",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                StackBadgePill(
                                    text = "Rigging OK",
                                    containerColor = EmeraldContainer,
                                    contentColor = EmeraldPydantic
                                )
                            }

                            Text(
                                text = "Arraste para girar e dê pinça para aproximar (<model-viewer>).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            ModelViewerWebView(
                                glbUrl = pipe.previewGlbUrl,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )

                            Button(
                                onClick = {
                                    val ext = pipe.format.lowercase()
                                    createModelFileLauncher.launch("studio3d_rigged_model.$ext")
                                },
                                enabled = !state.isDownloadingFile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("download_model_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPydantic,
                                    contentColor = Color(0xFF002116)
                                )
                            ) {
                                if (state.isDownloadingFile) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF002116)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Baixando arquivo .${pipe.format.uppercase()}...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Baixar Modelo .${pipe.format.uppercase()} com Ossos")
                                }
                            }

                            if (!state.downloadFeedback.isNullOrBlank()) {
                                StackBadgePill(
                                    text = state.downloadFeedback,
                                    containerColor = EmeraldContainer,
                                    contentColor = EmeraldPydantic
                                )
                            }
                        }
                    }
                }
            }

            Foto3dPipelineState.Idle -> Unit
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun Foto3dHeroBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(MaterialTheme.shapes.large)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner_1797443458772),
            contentDescription = "Banner arquitetural Studio 3D e GameDev AI",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x55070B14), Color(0xEB070B14))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                text = "Foto → 3D + Ossos",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tripo3D v2 · image_to_model → animate_rig → <model-viewer>",
                style = MaterialTheme.typography.labelMedium,
                color = CyanElectric
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun ModelViewerWebView(
    glbUrl: String,
    modifier: Modifier = Modifier
) {
    val htmlContent = remember(glbUrl) {
        val safeUrl = glbUrl.replace("\"", "&quot;")
        """
        <!DOCTYPE html>
        <html lang="pt-BR">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <script type="module" src="https://ajax.googleapis.com/ajax/libs/modelviewer/4.0.0/model-viewer.min.js"></script>
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              background-color: #070B14;
              overflow: hidden;
            }
            model-viewer {
              width: 100%;
              height: 100%;
              background-color: #070B14;
              --poster-color: #070B14;
            }
          </style>
        </head>
        <body>
          <model-viewer
            src="$safeUrl"
            alt="Modelo 3D gerado com ossos"
            auto-rotate
            camera-controls
            shadow-intensity="1"
            exposure="1.05"
            touch-action="none"
            crossorigin="anonymous">
          </model-viewer>
        </body>
        </html>
        """.trimIndent()
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                setBackgroundColor(android.graphics.Color.parseColor("#070B14"))
                // Allow 3D orbit touch gestures without parent LazyColumn stealing drag events
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    false
                }
                loadDataWithBaseURL("https://modelviewer.dev/", htmlContent, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            if (webView.tag != glbUrl) {
                webView.tag = glbUrl
                webView.loadDataWithBaseURL("https://modelviewer.dev/", htmlContent, "text/html", "UTF-8", null)
            }
        }
    )
}
