package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SceneBackdrop
import com.example.data.StudioTab
import com.example.ui.StudioViewModel
import com.example.ui.screens.AudioScreen
import com.example.ui.screens.ScenesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.sheets.ClipsGallerySheet
import com.example.ui.sheets.OverlayEditorSheet
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OBSStudioTheme
import com.example.ui.theme.StudioNavBar
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            OBSStudioTheme {
                ObsStudioApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObsStudioApp(
    viewModel: StudioViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val refreshPermissionState = {
        val camGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.updatePermissions(camGranted, micGranted)
    }

    val mediaPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val camGranted = result[Manifest.permission.CAMERA]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
        val micGranted = result[Manifest.permission.RECORD_AUDIO]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
        viewModel.updatePermissions(camGranted, micGranted)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val camGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.updatePermissions(camGranted, granted)
    }

    LaunchedEffect(Unit) {
        refreshPermissionState()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.onAppForegroundChanged(true)
                    refreshPermissionState()
                }
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Return to Studio tab on system Back from secondary tabs
    if (uiState.currentTab != StudioTab.STUDIO) {
        BackHandler {
            viewModel.selectTab(StudioTab.STUDIO)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = StudioObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = StudioSurfaceHigh,
                        contentColor = StudioTextPrimary,
                        actionColor = EmeraldBright
                    )
                }
            },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.studio_version_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.setShowClipsSheet(true) },
                            modifier = Modifier.testTag("topbar_clips_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoLibrary,
                                contentDescription = stringResource(R.string.cd_open_clips),
                                tint = if (uiState.recordings.isNotEmpty()) EmeraldBright else StudioTextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = StudioNavBar,
                        titleContentColor = StudioTextPrimary
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = StudioNavBar,
                        contentColor = StudioTextPrimary,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = uiState.currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldBright,
                                    selectedTextColor = EmeraldBright,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = StudioTextSecondary,
                                    unselectedTextColor = StudioTextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = StudioNavBar,
                        contentColor = StudioTextPrimary,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = uiState.currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldBright,
                                    selectedTextColor = EmeraldBright,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = StudioTextSecondary,
                                    unselectedTextColor = StudioTextSecondary
                                ),
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.currentTab) {
                        StudioTab.STUDIO -> StudioScreen(
                            uiState = uiState,
                            cameraManager = viewModel.cameraManager,
                            onRequestPermissions = {
                                mediaPermissionsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.CAMERA,
                                        Manifest.permission.RECORD_AUDIO
                                    )
                                )
                            },
                            onEnableCamera = { viewModel.setCameraEnabled(true) },
                            onDisableCamera = { viewModel.setCameraEnabled(false) },
                            onCameraBound = viewModel::onCameraBound,
                            onFlipCamera = viewModel::toggleCameraLens,
                            onToggleTorch = viewModel::toggleTorch,
                            onToggleStudioMode = viewModel::toggleStudioMode,
                            onStartRecording = { viewModel.startRecording(context) },
                            onStopRecording = viewModel::stopRecording,
                            onTransition = viewModel::executeTransition,
                            onQuickSelectScene = viewModel::selectSceneFromList,
                            onOpenOverlayEditor = viewModel::openOverlayEditor,
                            onOpenClipsGallery = { viewModel.setShowClipsSheet(true) },
                            onNavigateTab = viewModel::selectTab
                        )
                        StudioTab.SCENES -> ScenesScreen(
                            uiState = uiState,
                            onSelectProgram = viewModel::sendSceneToProgram,
                            onStagePreview = viewModel::stageSceneToPreview,
                            onCreateScene = viewModel::createScene,
                            onDuplicateScene = viewModel::duplicateScene,
                            onRenameScene = viewModel::renameScene,
                            onDeleteScene = viewModel::deleteScene,
                            onOpenOverlayEditor = viewModel::openOverlayEditor,
                            onAddSource = viewModel::addSource,
                            onToggleSourceVisibility = viewModel::toggleSourceVisibility,
                            onDeleteSource = viewModel::deleteSource
                        )
                        StudioTab.AUDIO -> AudioScreen(
                            uiState = uiState,
                            onRequestMicPermission = {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onGainChange = viewModel::setChannelGain,
                            onToggleMute = viewModel::toggleChannelMute,
                            onToggleNoiseGate = viewModel::toggleChannelNoiseGate,
                            onToggleMonitor = viewModel::toggleChannelMonitor
                        )
                        StudioTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onRtmpUrlChange = viewModel::setRtmpUrl,
                            onStreamKeyChange = viewModel::setStreamKey,
                            onVideoQualityChange = viewModel::setVideoQuality,
                            onTargetFpsChange = viewModel::setTargetFps,
                            onTransitionTypeChange = viewModel::setTransitionType,
                            onTransitionDurationChange = viewModel::setTransitionDurationMs,
                            onOpenClipsGallery = { viewModel.setShowClipsSheet(true) }
                        )
                    }
                }
            }
        }
    }

    // Modal bottom sheets
    uiState.activeOverlayDraft?.let { draft ->
        val scene = uiState.scenes.firstOrNull { it.id == draft.sceneId }
        OverlayEditorSheet(
            draft = draft,
            sceneName = scene?.name ?: "Scene",
            sceneBackdrop = scene?.let { SceneBackdrop.fromKey(it.backdropType) } ?: SceneBackdrop.CAMERA,
            onUpdateDraft = viewModel::updateOverlayDraft,
            onSave = viewModel::saveOverlayDraft,
            onDismiss = viewModel::dismissOverlayEditor
        )
    }

    if (uiState.showClipsSheet) {
        ClipsGallerySheet(
            recordings = uiState.recordings,
            selectedClip = uiState.selectedClipForPlayback,
            onSelectClip = viewModel::selectClipForPlayback,
            onDeleteClip = { clip -> viewModel.deleteClip(context, clip) },
            onDismiss = { viewModel.setShowClipsSheet(false) }
        )
    }
}

private fun tabIcon(tab: StudioTab, selected: Boolean) = when (tab) {
    StudioTab.STUDIO -> if (selected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv
    StudioTab.SCENES -> if (selected) Icons.Filled.Layers else Icons.Outlined.Layers
    StudioTab.AUDIO -> if (selected) Icons.Filled.GraphicEq else Icons.Outlined.GraphicEq
    StudioTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
