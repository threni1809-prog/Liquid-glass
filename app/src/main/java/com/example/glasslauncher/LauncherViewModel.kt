package com.example.glasslauncher

import android.app.Application
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.glasslauncher.data.HomeRepository
import com.example.glasslauncher.data.SettingsRepository
import com.example.glasslauncher.data.db.GlassLauncherDatabase
import com.example.glasslauncher.data.db.HomeItemEntity
import com.example.glasslauncher.glass.FrameMonitor
import com.example.glasslauncher.glass.FrameStats
import com.example.glasslauncher.glass.GlassSettings
import com.example.glasslauncher.glass.WallpaperSource
import com.example.glasslauncher.platform.AppCatalogManager
import com.example.glasslauncher.platform.AppEntry
import com.example.glasslauncher.platform.AppShortcutItem
import com.example.glasslauncher.platform.GlassAccessibilityService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class SettingsTab(val label: String) {
    STYLE("Style"),
    PERFORMANCE("Performance"),
    PLAY("Play")
}

enum class PlaygroundShapeKind(val label: String) {
    CIRCLE("Orb"),
    CARD("Card"),
    CAPSULE("Capsule"),
    TALL_CAPSULE("Pill"),
    SQUARISH("Tile")
}

data class PlaygroundPiece(
    val id: String,
    val shapeKind: PlaygroundShapeKind,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val zOrder: Float
)

data class ContextMenuState(
    val app: AppEntry,
    val homeItem: HomeItemEntity?,
    val shortcuts: List<AppShortcutItem> = emptyList()
)

data class DragState(
    val item: HomeItemEntity,
    val app: AppEntry?,
    val pointerX: Float,
    val pointerY: Float
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val database = Room.databaseBuilder(
        application,
        GlassLauncherDatabase::class.java,
        "glass_launcher.db"
    ).build()

    val homeRepository = HomeRepository(database.launcherDao())
    val settingsRepository = SettingsRepository(application)
    val frameMonitor = FrameMonitor()

    val appCatalog = AppCatalogManager(
        context = application,
        scope = viewModelScope,
        onAppRemovedFromSystem = { flattened, serial ->
            homeRepository.removeUninstalledApp(flattened, serial)
        }
    )

    val settings: StateFlow<GlassSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GlassSettings())

    val apps: StateFlow<List<AppEntry>> = appCatalog.apps
    val homeItems: StateFlow<List<HomeItemEntity>> = homeRepository.allHomeItems
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val frameStats: StateFlow<FrameStats> = frameMonitor.stats

    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _settingsTab = MutableStateFlow(SettingsTab.STYLE)
    val settingsTab: StateFlow<SettingsTab> = _settingsTab.asStateFlow()

    private val _expandedFolderId = MutableStateFlow<String?>(null)
    val expandedFolderId: StateFlow<String?> = _expandedFolderId.asStateFlow()

    private val _contextMenu = MutableStateFlow<ContextMenuState?>(null)
    val contextMenu: StateFlow<ContextMenuState?> = _contextMenu.asStateFlow()

    private val _dragState = MutableStateFlow<DragState?>(null)
    val dragState: StateFlow<DragState?> = _dragState.asStateFlow()

    private val _drawerSearchQuery = MutableStateFlow("")
    val drawerSearchQuery: StateFlow<String> = _drawerSearchQuery.asStateFlow()

    private val _isDefaultHome = MutableStateFlow(true)
    val isDefaultHome: StateFlow<Boolean> = _isDefaultHome.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _homePageResetSignal = MutableStateFlow(0)
    val homePageResetSignal: StateFlow<Int> = _homePageResetSignal.asStateFlow()

    private val _customWallpaperBitmap = MutableStateFlow<ImageBitmap?>(null)
    val customWallpaperBitmap: StateFlow<ImageBitmap?> = _customWallpaperBitmap.asStateFlow()

    private val _systemWallpaperBitmap = MutableStateFlow<ImageBitmap?>(null)
    val systemWallpaperBitmap: StateFlow<ImageBitmap?> = _systemWallpaperBitmap.asStateFlow()

    private val _playgroundPieces = MutableStateFlow(defaultPlaygroundPieces())
    val playgroundPieces: StateFlow<List<PlaygroundPiece>> = _playgroundPieces.asStateFlow()

    init {
        appCatalog.start()
        refreshDefaultHomeStatus()

        viewModelScope.launch {
            appCatalog.apps.collectLatest { installed ->
                if (installed.isNotEmpty()) {
                    val s = settings.value
                    homeRepository.seedInitialLayoutIfEmpty(
                        apps = installed,
                        columns = s.columns,
                        rows = s.rows,
                        dockSize = s.dockSize
                    )
                }
            }
        }

        viewModelScope.launch {
            settings.collectLatest { s ->
                when (s.wallpaperSource) {
                    WallpaperSource.SYSTEM -> {
                        if (_systemWallpaperBitmap.value == null) {
                            _systemWallpaperBitmap.value = appCatalog.loadSystemWallpaper()
                        }
                    }
                    WallpaperSource.CUSTOM_URI -> {
                        _customWallpaperBitmap.value = appCatalog.loadCustomWallpaperBitmap(s.customWallpaperUri)
                    }
                    else -> Unit
                }
            }
        }
    }

    override fun onCleared() {
        appCatalog.stop()
        frameMonitor.stop()
        super.onCleared()
    }

    fun onStart() {
        frameMonitor.start()
        refreshDefaultHomeStatus()
    }

    fun onStop() {
        frameMonitor.stop()
    }

    fun refreshDefaultHomeStatus() {
        _isDefaultHome.value = appCatalog.isDefaultHomeApp()
    }

    fun createDefaultHomeIntent(): Intent = appCatalog.createDefaultHomeIntent()

    fun dismissDefaultHomePrompt() {
        viewModelScope.launch {
            settingsRepository.update { it.copy(defaultHomePromptDismissed = true) }
        }
    }

    fun onHomeIntentReceived() {
        _isDrawerOpen.value = false
        _isSettingsOpen.value = false
        _expandedFolderId.value = null
        _contextMenu.value = null
        _dragState.value = null
        _drawerSearchQuery.value = ""
        _homePageResetSignal.value += 1
    }

    fun openDrawer() {
        _isSettingsOpen.value = false
        _contextMenu.value = null
        _expandedFolderId.value = null
        _isDrawerOpen.value = true
    }

    fun closeDrawer() {
        _isDrawerOpen.value = false
        _drawerSearchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _drawerSearchQuery.value = query
    }

    fun openSettings(tab: SettingsTab = SettingsTab.STYLE) {
        _isDrawerOpen.value = false
        _contextMenu.value = null
        _expandedFolderId.value = null
        _settingsTab.value = tab
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun selectSettingsTab(tab: SettingsTab) {
        _settingsTab.value = tab
    }

    fun openFolder(folderId: String) {
        _contextMenu.value = null
        _expandedFolderId.value = folderId
    }

    fun closeFolder() {
        _expandedFolderId.value = null
    }

    fun renameFolder(folderId: String, title: String) {
        viewModelScope.launch {
            homeRepository.renameFolder(folderId, title)
        }
    }

    fun openContextMenu(app: AppEntry, homeItem: HomeItemEntity?) {
        _contextMenu.value = ContextMenuState(app = app, homeItem = homeItem)
        viewModelScope.launch {
            val shortcuts = appCatalog.loadShortcuts(app)
            val current = _contextMenu.value
            if (current != null && current.app.stableKey == app.stableKey) {
                _contextMenu.value = current.copy(shortcuts = shortcuts)
            }
        }
    }

    fun closeContextMenu() {
        _contextMenu.value = null
    }

    fun launchApp(app: AppEntry, bounds: Rect? = null) {
        _contextMenu.value = null
        _expandedFolderId.value = null
        if (!appCatalog.launchApp(app, bounds)) {
            showToast("Could not open ${app.label}")
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        _contextMenu.value = null
        appCatalog.launchShortcut(shortcut)
    }

    fun openAppInfo(app: AppEntry) {
        _contextMenu.value = null
        appCatalog.openAppInfo(app)
    }

    fun requestUninstall(app: AppEntry) {
        _contextMenu.value = null
        appCatalog.requestUninstall(app)
    }

    fun addAppToHome(app: AppEntry) {
        _contextMenu.value = null
        val s = settings.value
        viewModelScope.launch {
            homeRepository.addAppToHome(app, s.columns, s.rows)
            showToast("${app.label} added to Home")
        }
    }

    fun removeHomeItem(itemId: String) {
        _contextMenu.value = null
        viewModelScope.launch {
            homeRepository.removeFromHome(itemId)
        }
    }

    fun startDragging(item: HomeItemEntity, app: AppEntry?, x: Float, y: Float) {
        _contextMenu.value = null
        _dragState.value = DragState(item, app, x, y)
    }

    fun updateDragging(x: Float, y: Float) {
        val current = _dragState.value ?: return
        _dragState.value = current.copy(pointerX = x, pointerY = y)
    }

    fun finishDragToCell(page: Int, row: Int, col: Int, occupant: HomeItemEntity?) {
        val drag = _dragState.value ?: return
        _dragState.value = null
        viewModelScope.launch {
            if (occupant != null && occupant.id != drag.item.id && drag.item.type == "APP") {
                homeRepository.mergeIntoFolder(drag.item.id, occupant.id)
                showToast("Folder created")
            } else {
                homeRepository.moveItemToCell(drag.item.id, page, row, col)
            }
        }
    }

    fun finishDragToDock(dockIndex: Int) {
        val drag = _dragState.value ?: return
        _dragState.value = null
        if (drag.item.type == "FOLDER") {
            showToast("Folders cannot be placed in dock")
            return
        }
        viewModelScope.launch {
            homeRepository.moveItemToDock(drag.item.id, dockIndex)
        }
    }

    fun cancelDrag() {
        _dragState.value = null
    }

    fun updateSettings(transform: (GlassSettings) -> GlassSettings) {
        viewModelScope.launch {
            settingsRepository.update(transform)
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            settingsRepository.resetToDefaults()
            showToast("Glass settings reset")
        }
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val path = appCatalog.importCustomWallpaper(uri)
            if (path != null) {
                _customWallpaperBitmap.value = appCatalog.loadCustomWallpaperBitmap(path)
                settingsRepository.update {
                    it.copy(
                        wallpaperSource = WallpaperSource.CUSTOM_URI,
                        customWallpaperUri = path
                    )
                }
                showToast("Custom wallpaper applied")
            } else {
                showToast("Could not load selected image")
            }
        }
    }

    fun selectSystemWallpaper() {
        viewModelScope.launch {
            val bmp = appCatalog.loadSystemWallpaper()
            if (bmp != null) {
                _systemWallpaperBitmap.value = bmp
                settingsRepository.update { it.copy(wallpaperSource = WallpaperSource.SYSTEM) }
            } else {
                showToast("System wallpaper unavailable; keeping app wallpaper")
            }
        }
    }

    fun handleSwipeDown() {
        when (settings.value.swipeDownAction) {
            com.example.glasslauncher.glass.SwipeDownAction.NONE -> Unit
            com.example.glasslauncher.glass.SwipeDownAction.SEARCH -> openDrawer()
            com.example.glasslauncher.glass.SwipeDownAction.NOTIFICATIONS -> {
                if (!GlassAccessibilityService.expandNotificationShade()) {
                    showToast("Enable Glass Launcher in Accessibility to pull shade")
                }
            }
        }
    }

    fun bringPlaygroundPieceToFront(pieceId: String) {
        val current = _playgroundPieces.value
        val maxZ = (current.maxOfOrNull { it.zOrder } ?: 10f) + 0.1f
        _playgroundPieces.value = current.map {
            if (it.id == pieceId) it.copy(zOrder = maxZ) else it
        }
    }

    fun movePlaygroundPiece(pieceId: String, xFraction: Float, yFraction: Float) {
        _playgroundPieces.value = _playgroundPieces.value.map {
            if (it.id == pieceId) {
                it.copy(
                    xFraction = xFraction.coerceIn(0.12f, 0.88f),
                    yFraction = yFraction.coerceIn(0.14f, 0.86f)
                )
            } else it
        }
    }

    fun shufflePlaygroundPieces() {
        val rng = Random(System.currentTimeMillis())
        _playgroundPieces.value = _playgroundPieces.value.mapIndexed { idx, piece ->
            piece.copy(
                xFraction = 0.20f + rng.nextFloat() * 0.60f,
                yFraction = 0.20f + rng.nextFloat() * 0.60f,
                zOrder = 10f + idx * 0.1f
            )
        }
    }

    fun showToast(message: String) {
        viewModelScope.launch {
            _toastMessage.value = message
            delay(2400)
            if (_toastMessage.value == message) {
                _toastMessage.value = null
            }
        }
    }

    private fun defaultPlaygroundPieces(): List<PlaygroundPiece> = listOf(
        PlaygroundPiece("p1", PlaygroundShapeKind.CIRCLE, "Orb", 0.28f, 0.30f, 10.1f),
        PlaygroundPiece("p2", PlaygroundShapeKind.CARD, "Card", 0.62f, 0.34f, 10.2f),
        PlaygroundPiece("p3", PlaygroundShapeKind.CAPSULE, "Capsule", 0.44f, 0.54f, 10.3f),
        PlaygroundPiece("p4", PlaygroundShapeKind.TALL_CAPSULE, "Pill", 0.74f, 0.64f, 10.4f),
        PlaygroundPiece("p5", PlaygroundShapeKind.SQUARISH, "Tile", 0.26f, 0.68f, 10.5f),
        PlaygroundPiece("p6", PlaygroundShapeKind.CIRCLE, "Drop", 0.52f, 0.24f, 10.6f),
        PlaygroundPiece("p7", PlaygroundShapeKind.CARD, "Slab", 0.48f, 0.74f, 10.7f),
        PlaygroundPiece("p8", PlaygroundShapeKind.CAPSULE, "Bar", 0.58f, 0.48f, 10.8f)
    )
}
