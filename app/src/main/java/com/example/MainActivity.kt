package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.ui.apimcp.ApiMcpScreen
import com.example.ui.apimcp.ApiMcpViewModel
import com.example.ui.foto3d.Foto3dScreen
import com.example.ui.foto3d.Foto3dViewModel
import com.example.ui.scripts.ScriptsScreen
import com.example.ui.scripts.ScriptsViewModel
import com.example.ui.theme.StackForgeTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            Studio3dGameDevApp()
        }
    }
}

private enum class StudioTab {
    FOTO_3D,
    SCRIPTS_UI,
    API_MCP
}

private data class StudioNavItem(
    val tab: StudioTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val STUDIO_NAV_ITEMS = listOf(
    StudioNavItem(
        tab = StudioTab.FOTO_3D,
        labelRes = R.string.tab_foto_3d,
        selectedIcon = Icons.Rounded.ViewInAr,
        unselectedIcon = Icons.Outlined.ViewInAr,
        testTag = "nav_tab_foto_3d"
    ),
    StudioNavItem(
        tab = StudioTab.SCRIPTS_UI,
        labelRes = R.string.tab_scripts_ui,
        selectedIcon = Icons.Rounded.Code,
        unselectedIcon = Icons.Outlined.Code,
        testTag = "nav_tab_scripts_ui"
    ),
    StudioNavItem(
        tab = StudioTab.API_MCP,
        labelRes = R.string.tab_api_mcp,
        selectedIcon = Icons.Rounded.Hub,
        unselectedIcon = Icons.Outlined.Hub,
        testTag = "nav_tab_api_mcp"
    )
)

@Composable
fun Studio3dGameDevApp(
    foto3dViewModel: Foto3dViewModel = viewModel(),
    scriptsViewModel: ScriptsViewModel = viewModel(),
    apiMcpViewModel: ApiMcpViewModel = viewModel()
) {
    var activeTab by rememberSaveable { mutableStateOf(StudioTab.FOTO_3D) }
    val foto3dState by foto3dViewModel.uiState.collectAsStateWithLifecycle()
    val scriptsState by scriptsViewModel.uiState.collectAsStateWithLifecycle()
    val apiMcpState by apiMcpViewModel.uiState.collectAsStateWithLifecycle()

    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(id = R.string.copied_to_clipboard)

    val copyToClipboard: (String) -> Unit = { code ->
        clipboard.setText(AnnotatedString(code))
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(copiedMessage)
        }
    }

    if (activeTab != StudioTab.FOTO_3D) {
        BackHandler {
            activeTab = StudioTab.FOTO_3D
        }
    }

    StackForgeTheme(darkTheme = true) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar {
                            STUDIO_NAV_ITEMS.forEach { item ->
                                val selected = activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = item.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(id = item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(id = item.labelRes)) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            STUDIO_NAV_ITEMS.forEach { item ->
                                val selected = activeTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = item.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(id = item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(id = item.labelRes)) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)

                        when (activeTab) {
                            StudioTab.FOTO_3D -> Foto3dScreen(
                                state = foto3dState,
                                onApiKeyChange = foto3dViewModel::updateApiKey,
                                onSelectFormat = foto3dViewModel::selectExportFormat,
                                onImageSelected = foto3dViewModel::selectGalleryImage,
                                onGenerateClick = foto3dViewModel::generateModelWithBones,
                                onSaveFileUriPicked = foto3dViewModel::saveModelToUri,
                                modifier = contentModifier
                            )

                            StudioTab.SCRIPTS_UI -> ScriptsScreen(
                                uiState = scriptsState,
                                onSelectPlatform = scriptsViewModel::selectPlatform,
                                onPromptChange = scriptsViewModel::updatePrompt,
                                onGenerateClick = scriptsViewModel::generateScript,
                                onQuickPresetClick = scriptsViewModel::applyQuickPrompt,
                                onCopyCode = copyToClipboard,
                                modifier = contentModifier
                            )

                            StudioTab.API_MCP -> ApiMcpScreen(
                                uiState = apiMcpState,
                                onToggleBlender = apiMcpViewModel::toggleBlender,
                                onToggleRoblox = apiMcpViewModel::toggleRoblox,
                                onToggleRuStudio = apiMcpViewModel::toggleRuStudio,
                                onToggleAuthToken = apiMcpViewModel::toggleAuthToken,
                                onPortChange = apiMcpViewModel::updatePort,
                                onCopyText = copyToClipboard,
                                onSavePyUriPicked = apiMcpViewModel::savePythonFileToUri,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }
}
