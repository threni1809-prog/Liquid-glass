package com.example.glasslauncher

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.glasslauncher.glass.GlassSceneState
import com.example.glasslauncher.glass.LocalGlassScene
import com.example.glasslauncher.ui.components.WallpaperBackdrop
import com.example.glasslauncher.ui.glass.GlassDebugHud
import com.example.glasslauncher.ui.glass.GlassRootContainer
import com.example.glasslauncher.ui.glass.GlassToast
import com.example.glasslauncher.ui.screens.AppDrawerScreen
import com.example.glasslauncher.ui.screens.HomeScreen
import com.example.glasslauncher.ui.screens.SettingsStudioScreen
import com.example.ui.theme.GlassLauncherTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            GlassLauncherTheme {
                GlassLauncherApp(viewModel = viewModel)
            }
        }
    }

    public override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN) {
            viewModel.onHomeIntentReceived()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassLauncherApp(viewModel: LauncherViewModel) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val scene = remember { GlassSceneState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val homeItems by viewModel.homeItems.collectAsStateWithLifecycle()
    val frameStats by viewModel.frameStats.collectAsStateWithLifecycle()
    val isDrawerOpen by viewModel.isDrawerOpen.collectAsStateWithLifecycle()
    val isSettingsOpen by viewModel.isSettingsOpen.collectAsStateWithLifecycle()
    val settingsTab by viewModel.settingsTab.collectAsStateWithLifecycle()
    val expandedFolderId by viewModel.expandedFolderId.collectAsStateWithLifecycle()
    val contextMenu by viewModel.contextMenu.collectAsStateWithLifecycle()
    val dragState by viewModel.dragState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.drawerSearchQuery.collectAsStateWithLifecycle()
    val isDefaultHome by viewModel.isDefaultHome.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val pageResetSignal by viewModel.homePageResetSignal.collectAsStateWithLifecycle()
    val customWallpaper by viewModel.customWallpaperBitmap.collectAsStateWithLifecycle()
    val systemWallpaper by viewModel.systemWallpaperBitmap.collectAsStateWithLifecycle()
    val playgroundPieces by viewModel.playgroundPieces.collectAsStateWithLifecycle()

    val pageCount = remember(homeItems) {
        val maxPage = homeItems.filter { !it.isDock && it.folderId == null }.maxOfOrNull { it.page } ?: 0
        (maxPage + 1).coerceAtLeast(2)
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    // Home never exits on Back press
    BackHandler(enabled = true) {
        when {
            contextMenu != null -> viewModel.closeContextMenu()
            expandedFolderId != null -> viewModel.closeFolder()
            isSettingsOpen -> viewModel.closeSettings()
            isDrawerOpen -> viewModel.closeDrawer()
            pagerState.currentPage != 0 -> scope.launch { pagerState.animateScrollToPage(0) }
            else -> Unit // Launcher stays on Home page 0
        }
    }

    LaunchedEffect(pageResetSignal) {
        if (pageResetSignal > 0 && pagerState.currentPage != 0) {
            pagerState.animateScrollToPage(0)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onStart()
                Lifecycle.Event.ON_STOP -> viewModel.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val defaultHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDefaultHomeStatus()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomWallpaper(uri)
        }
    }

    // One-time toast if AGSL shader falls back at runtime
    LaunchedEffect(scene.shaderFallbackToastMessage) {
        val msg = scene.shaderFallbackToastMessage
        if (msg != null) {
            viewModel.showToast(msg)
        }
    }

    CompositionLocalProvider(LocalGlassScene provides scene) {
        GlassRootContainer(
            settings = settings,
            frameMonitor = viewModel.frameMonitor,
            pieceCount = if (isSettingsOpen && settingsTab == SettingsTab.PLAY) settings.playgroundPieceCount else 0,
            overlayLayerB = {
                GlassDebugHud(
                    stats = frameStats,
                    settings = settings,
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }
        ) {
            // LAYER A: Everything drawn here sits behind and inside the unified AGSL RenderEffect
            val parallax = pagerState.currentPage + pagerState.currentPageOffsetFraction
            WallpaperBackdrop(
                settings = settings,
                parallaxFraction = parallax,
                systemWallpaper = systemWallpaper,
                customWallpaper = customWallpaper,
                blurActiveForApi31Fallback = !scene.useAgslShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            )

            // Home workspace (hidden visually when Settings Studio is fullscreen so specs don't clutter)
            AnimatedVisibility(
                visible = !isDrawerOpen && !isSettingsOpen,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                HomeScreen(
                    pagerState = pagerState,
                    pageCount = pageCount,
                    settings = settings,
                    apps = apps,
                    homeItems = homeItems,
                    appCatalog = viewModel.appCatalog,
                    isDefaultHome = isDefaultHome,
                    dragState = dragState,
                    expandedFolderId = expandedFolderId,
                    contextMenu = contextMenu,
                    onRequestDefaultHome = {
                        defaultHomeLauncher.launch(viewModel.createDefaultHomeIntent())
                    },
                    onDismissDefaultHome = viewModel::dismissDefaultHomePrompt,
                    onOpenDrawer = viewModel::openDrawer,
                    onOpenSettings = viewModel::openSettings,
                    onSwipeDown = viewModel::handleSwipeDown,
                    onSelectPage = { page -> scope.launch { pagerState.animateScrollToPage(page) } },
                    onLaunchApp = viewModel::launchApp,
                    onOpenFolder = viewModel::openFolder,
                    onCloseFolder = viewModel::closeFolder,
                    onRenameFolder = viewModel::renameFolder,
                    onLongPressApp = viewModel::openContextMenu,
                    onStartDrag = viewModel::startDragging,
                    onUpdateDrag = viewModel::updateDragging,
                    onDropToCell = viewModel::finishDragToCell,
                    onDropToDock = viewModel::finishDragToDock,
                    onCancelDrag = viewModel::cancelDrag,
                    onDismissContextMenu = viewModel::closeContextMenu,
                    onLaunchShortcut = viewModel::launchShortcut,
                    onAppInfo = viewModel::openAppInfo,
                    onUninstall = viewModel::requestUninstall,
                    onRemoveFromHome = viewModel::removeHomeItem
                )
            }

            // App Drawer sliding over live wallpaper
            AnimatedVisibility(
                visible = isDrawerOpen,
                enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut()
            ) {
                AppDrawerScreen(
                    apps = apps,
                    searchQuery = searchQuery,
                    settings = settings,
                    appCatalog = viewModel.appCatalog,
                    contextMenu = contextMenu,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onCloseDrawer = viewModel::closeDrawer,
                    onLaunchApp = viewModel::launchApp,
                    onLongPressApp = { app -> viewModel.openContextMenu(app, null) },
                    onDismissContextMenu = viewModel::closeContextMenu,
                    onAddAppToHome = viewModel::addAppToHome,
                    onLaunchShortcut = viewModel::launchShortcut,
                    onAppInfo = viewModel::openAppInfo,
                    onUninstall = viewModel::requestUninstall
                )
            }

            // Glass Studio Settings & Playground
            AnimatedVisibility(
                visible = isSettingsOpen,
                enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut()
            ) {
                SettingsStudioScreen(
                    settings = settings,
                    activeTab = settingsTab,
                    playgroundPieces = playgroundPieces,
                    onSelectTab = viewModel::selectSettingsTab,
                    onClose = viewModel::closeSettings,
                    onUpdateSettings = viewModel::updateSettings,
                    onResetSettings = viewModel::resetSettings,
                    onPickCustomWallpaper = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onSelectSystemWallpaper = viewModel::selectSystemWallpaper,
                    onRequestDefaultHome = {
                        defaultHomeLauncher.launch(viewModel.createDefaultHomeIntent())
                    },
                    onShufflePieces = viewModel::shufflePlaygroundPieces,
                    onBringPieceToFront = viewModel::bringPlaygroundPieceToFront,
                    onMovePiece = viewModel::movePlaygroundPiece
                )
            }

            // Glass Toast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(bottom = 94.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                GlassToast(id = "global_glass_toast", message = toastMessage)
            }
        }
    }
}
