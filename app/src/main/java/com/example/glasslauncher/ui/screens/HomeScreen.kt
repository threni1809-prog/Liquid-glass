package com.example.glasslauncher.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.glasslauncher.ContextMenuState
import com.example.glasslauncher.DragState
import com.example.glasslauncher.SettingsTab
import com.example.glasslauncher.data.db.HomeItemEntity
import com.example.glasslauncher.data.db.HomeItemType
import com.example.glasslauncher.glass.GlassMath
import com.example.glasslauncher.glass.GlassSettings
import com.example.glasslauncher.glass.GlassShapeKind
import com.example.glasslauncher.glass.GlassSpec
import com.example.glasslauncher.glass.LocalGlassScene
import com.example.glasslauncher.platform.AppCatalogManager
import com.example.glasslauncher.platform.AppEntry
import com.example.glasslauncher.ui.components.AppIconTile
import com.example.glasslauncher.ui.components.GlassFolderTile
import com.example.glasslauncher.ui.glass.GlassButton
import com.example.glasslauncher.ui.glass.GlassContextMenu
import com.example.glasslauncher.ui.glass.GlassMenuAction
import com.example.glasslauncher.ui.glass.GlassPageDots
import com.example.glasslauncher.ui.glass.GlassPanel
import com.example.glasslauncher.ui.glass.liquidGlassSurface
import com.example.ui.theme.GlassCyan
import kotlin.math.roundToInt

private data class CellTarget(val page: Int, val row: Int, val col: Int, val rect: Rect, val occupant: HomeItemEntity?)
private data class DockTarget(val index: Int, val rect: Rect)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    pagerState: PagerState,
    pageCount: Int,
    settings: GlassSettings,
    apps: List<AppEntry>,
    homeItems: List<HomeItemEntity>,
    appCatalog: AppCatalogManager,
    isDefaultHome: Boolean,
    dragState: DragState?,
    expandedFolderId: String?,
    contextMenu: ContextMenuState?,
    onRequestDefaultHome: () -> Unit,
    onDismissDefaultHome: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: (SettingsTab) -> Unit,
    onSwipeDown: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onLaunchApp: (AppEntry, android.graphics.Rect?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onCloseFolder: () -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onLongPressApp: (AppEntry, HomeItemEntity) -> Unit,
    onStartDrag: (HomeItemEntity, AppEntry?, Float, Float) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onDropToCell: (Int, Int, Int, HomeItemEntity?) -> Unit,
    onDropToDock: (Int) -> Unit,
    onCancelDrag: () -> Unit,
    onDismissContextMenu: () -> Unit,
    onLaunchShortcut: (com.example.glasslauncher.platform.AppShortcutItem) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
    onRemoveFromHome: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scene = LocalGlassScene.current
    val haptics = LocalHapticFeedback.current
    val appByKey = remember(apps) { apps.associateBy { it.stableKey } }

    val cellTargets = remember { mutableStateMapOf<String, CellTarget>() }
    val dockTargets = remember { mutableStateMapOf<Int, DockTarget>() }

    val dockItems = remember(homeItems, settings.dockSize) {
        homeItems.filter { it.isDock && it.dockIndex in 0 until settings.dockSize }
            .associateBy { it.dockIndex }
    }
    val folderChildren = remember(homeItems) {
        homeItems.filter { it.folderId != null }.groupBy { it.folderId!! }
    }
    val topLevelItems = remember(homeItems) {
        homeItems.filter { !it.isDock && it.folderId == null }
    }

    fun resolveDrop(x: Float, y: Float) {
        val hitDock = dockTargets.values.firstOrNull { it.rect.contains(Offset(x, y)) }
        if (hitDock != null) {
            onDropToDock(hitDock.index)
            return
        }
        val hitCell = cellTargets.values.firstOrNull {
            it.page == pagerState.currentPage && it.rect.contains(Offset(x, y))
        }
        if (hitCell != null) {
            onDropToCell(hitCell.page, hitCell.row, hitCell.col, hitCell.occupant)
            return
        }
        onCancelDrag()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(settings.swipeDownAction) {
                var totalDragY = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDragY = 0f },
                    onVerticalDrag = { _, dragAmount -> totalDragY += dragAmount },
                    onDragEnd = {
                        if (totalDragY < -90f) {
                            onOpenDrawer()
                        } else if (totalDragY > 110f) {
                            onSwipeDown()
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.Center)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: quick access to App Drawer & Glass Studio
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassButton(
                    id = "home_apps_pill",
                    label = "All Apps",
                    onClick = onOpenDrawer,
                    contentDescription = "Open app drawer",
                    testTag = "open_drawer_button",
                    zOrder = 3.5f
                )
                GlassButton(
                    id = "home_studio_pill",
                    label = "Glass Studio",
                    onClick = { onOpenSettings(SettingsTab.STYLE) },
                    contentDescription = "Open Glass Studio settings",
                    testTag = "open_settings_button",
                    zOrder = 3.5f
                )
            }

            // Default-home onboarding card
            AnimatedVisibility(visible = !isDefaultHome && !settings.defaultHomePromptDismissed) {
                GlassPanel(
                    id = "default_home_prompt",
                    zOrder = 4f,
                    cornerRadius = 24.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("default_home_card")
                ) {
                    Text(
                        text = "Make this your home app",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Set Glass Launcher as your default Home screen so pressing Home brings you straight back here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            id = "set_default_home_btn",
                            label = "Set Default",
                            onClick = onRequestDefaultHome,
                            testTag = "set_default_home_button",
                            accentColor = GlassCyan.copy(alpha = 0.25f),
                            modifier = Modifier.weight(1f)
                        )
                        GlassButton(
                            id = "dismiss_default_home_btn",
                            label = "Later",
                            onClick = onDismissDefaultHome,
                            testTag = "dismiss_default_home_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Home Pager Grid
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("home_pager")
            ) { pageIndex ->
                val pageItems = remember(topLevelItems, pageIndex) {
                    topLevelItems.filter { it.page == pageIndex }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (r in 0 until settings.rows) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (c in 0 until settings.columns) {
                                val cellItem = pageItems.find { it.row == r && it.col == c }
                                val cellKey = "$pageIndex:$r:$c"
                                val isDragHovered = dragState != null &&
                                    cellTargets[cellKey]?.rect?.contains(Offset(dragState.pointerX, dragState.pointerY)) == true

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .onGloballyPositioned { coords ->
                                            val pos = coords.positionInRoot()
                                            val rect = Rect(
                                                pos.x,
                                                pos.y,
                                                pos.x + coords.size.width,
                                                pos.y + coords.size.height
                                            )
                                            cellTargets[cellKey] = CellTarget(pageIndex, r, c, rect, cellItem)
                                        }
                                        .then(
                                            if (isDragHovered) {
                                                Modifier
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(GlassCyan.copy(alpha = 0.22f))
                                                    .border(
                                                        1.5.dp,
                                                        GlassCyan.copy(alpha = 0.8f),
                                                        RoundedCornerShape(18.dp)
                                                    )
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (cellItem != null && dragState?.item?.id != cellItem.id) {
                                        when (cellItem.type) {
                                            HomeItemType.FOLDER -> {
                                                val children = (folderChildren[cellItem.id] ?: emptyList())
                                                    .sortedBy { it.sortOrderInFolder }
                                                    .mapNotNull { it.componentName?.let { cn -> appByKey["$cn#${it.userSerial}"] } }
                                                Box(
                                                    modifier = Modifier.pointerInput(cellItem.id) {
                                                        var cur = Offset.Zero
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = { offset ->
                                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                val rect = cellTargets[cellKey]?.rect
                                                                cur = if (rect != null) Offset(rect.left + offset.x, rect.top + offset.y) else offset
                                                                onStartDrag(cellItem, null, cur.x, cur.y)
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                cur += dragAmount
                                                                onUpdateDrag(cur.x, cur.y)
                                                            },
                                                            onDragEnd = { resolveDrop(cur.x, cur.y) },
                                                            onDragCancel = onCancelDrag
                                                        )
                                                    }
                                                ) {
                                                    GlassFolderTile(
                                                        folderId = cellItem.id,
                                                        title = cellItem.title ?: "Folder",
                                                        childApps = children,
                                                        appCatalog = appCatalog,
                                                        iconSize = settings.iconSizeDp.dp,
                                                        showLabel = settings.showLabels,
                                                        onClick = { onOpenFolder(cellItem.id) },
                                                        onLongClick = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            onOpenFolder(cellItem.id)
                                                        }
                                                    )
                                                }
                                            }
                                            else -> {
                                                val app = cellItem.componentName?.let { cn ->
                                                    appByKey["$cn#${cellItem.userSerial}"]
                                                }
                                                if (app != null) {
                                                    DraggableHomeAppTile(
                                                        item = cellItem,
                                                        app = app,
                                                        appCatalog = appCatalog,
                                                        settings = settings,
                                                        cellRectProvider = { cellTargets[cellKey]?.rect },
                                                        onLaunch = onLaunchApp,
                                                        onLongClick = { onLongPressApp(app, cellItem) },
                                                        onStartDrag = onStartDrag,
                                                        onUpdateDrag = onUpdateDrag,
                                                        onDrop = { x, y -> resolveDrop(x, y) },
                                                        onCancelDrag = onCancelDrag
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Glass Page Dots Pill
            GlassPageDots(
                id = "home_page_dots",
                pageCount = pageCount,
                currentPage = pagerState.currentPage,
                onSelectPage = onSelectPage,
                zOrder = 3f
            )

            Spacer(Modifier.height(10.dp))

            // Persistent Glass Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .testTag("home_dock")
                    .liquidGlassSurface(
                        id = "home_dock",
                        specFromBounds = { rect ->
                            val s = scene.activeSettings
                            val halfH = rect.height * 0.5f
                            val dp = GlassMath.dockParams(halfH, s.refraction, s.darkGlass)
                            GlassSpec(
                                id = "home_dock",
                                cx = rect.center.x,
                                cy = rect.center.y,
                                halfW = rect.width * 0.5f,
                                halfH = halfH,
                                corner = dp.corner,
                                bevel = dp.bevel,
                                amp = dp.amp,
                                tint = dp.tint,
                                zOrder = 4f,
                                kind = GlassShapeKind.DOCK,
                                minBlurPx = dp.minBlurPx
                            )
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (slot in 0 until settings.dockSize) {
                    val item = dockItems[slot]
                    val isDockHovered = dragState != null &&
                        dockTargets[slot]?.rect?.contains(Offset(dragState.pointerX, dragState.pointerY)) == true
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                dockTargets[slot] = DockTarget(
                                    index = slot,
                                    rect = Rect(pos.x, pos.y, pos.x + coords.size.width, pos.y + coords.size.height)
                                )
                            }
                            .then(
                                if (isDockHovered) {
                                    Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(GlassCyan.copy(alpha = 0.25f))
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item != null && dragState?.item?.id != item.id) {
                            val app = item.componentName?.let { cn -> appByKey["$cn#${item.userSerial}"] }
                            if (app != null) {
                                DraggableHomeAppTile(
                                    item = item,
                                    app = app,
                                    appCatalog = appCatalog,
                                    settings = settings.copy(showLabels = false),
                                    cellRectProvider = { dockTargets[slot]?.rect },
                                    onLaunch = onLaunchApp,
                                    onLongClick = { onLongPressApp(app, item) },
                                    onStartDrag = onStartDrag,
                                    onUpdateDrag = onUpdateDrag,
                                    onDrop = { x, y -> resolveDrop(x, y) },
                                    onCancelDrag = onCancelDrag
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expanded Folder Modal
        val activeFolder = expandedFolderId?.let { fid -> topLevelItems.find { it.id == fid } }
        if (activeFolder != null) {
            val folderApps = (folderChildren[activeFolder.id] ?: emptyList())
                .sortedBy { it.sortOrderInFolder }
                .mapNotNull { item ->
                    val app = item.componentName?.let { cn -> appByKey["$cn#${item.userSerial}"] }
                    if (app != null) item to app else null
                }
            var folderTitleText by remember(activeFolder.id, activeFolder.title) {
                mutableStateOf(activeFolder.title ?: "Folder")
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onRenameFolder(activeFolder.id, folderTitleText)
                        onCloseFolder()
                    },
                contentAlignment = Alignment.Center
            ) {
                GlassPanel(
                    id = "expanded_folder_panel",
                    zOrder = 9f,
                    cornerRadius = 32.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .widthIn(max = 380.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .testTag("expanded_folder_modal")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicTextField(
                            value = folderTitleText,
                            onValueChange = {
                                folderTitleText = it
                                onRenameFolder(activeFolder.id, it)
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(GlassCyan),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "Close folder"
                                }
                                .clickable { onCloseFolder() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    val rows = folderApps.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { (item, app) ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        AppIconTile(
                                            app = app,
                                            appCatalog = appCatalog,
                                            iconSize = settings.iconSizeDp.dp,
                                            showLabel = true,
                                            onClick = { bounds -> onLaunchApp(app, bounds) },
                                            onLongClick = { onLongPressApp(app, item) }
                                        )
                                    }
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Long-press Glass Context Menu
        AnimatedVisibility(
            visible = contextMenu != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (contextMenu != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismissContextMenu
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val actions = buildList {
                        contextMenu.shortcuts.forEach { shortcut ->
                            add(
                                GlassMenuAction(
                                    id = "shortcut_${shortcut.id}",
                                    label = shortcut.shortLabel,
                                    icon = Icons.Rounded.AutoAwesome,
                                    onClick = { onLaunchShortcut(shortcut) }
                                )
                            )
                        }
                        add(
                            GlassMenuAction(
                                id = "app_info",
                                label = "App Info",
                                icon = Icons.Rounded.Info,
                                onClick = { onAppInfo(contextMenu.app) }
                            )
                        )
                        if (contextMenu.homeItem != null) {
                            add(
                                GlassMenuAction(
                                    id = "remove_home",
                                    label = "Remove from Home",
                                    icon = Icons.Rounded.RemoveCircleOutline,
                                    onClick = { onRemoveFromHome(contextMenu.homeItem.id) }
                                )
                            )
                        }
                        add(
                            GlassMenuAction(
                                id = "uninstall",
                                label = "Uninstall",
                                icon = Icons.Rounded.DeleteOutline,
                                destructive = true,
                                onClick = { onUninstall(contextMenu.app) }
                            )
                        )
                    }

                    GlassContextMenu(
                        id = "home_context_menu",
                        title = contextMenu.app.label,
                        subtitle = if (contextMenu.app.isWorkProfile) "Work Profile" else null,
                        actions = actions
                    )
                }
            }
        }

        // Floating Drag Ghost
        if (dragState != null && dragState.app != null) {
            val density = LocalDensity.current
            val halfPx = with(density) { (settings.iconSizeDp.dp * 0.65f).toPx() }
            Box(
                modifier = Modifier.offset {
                    IntOffset(
                        (dragState.pointerX - halfPx).roundToInt(),
                        (dragState.pointerY - halfPx * 2.2f).roundToInt()
                    )
                }
            ) {
                AppIconTile(
                    app = dragState.app,
                    appCatalog = appCatalog,
                    iconSize = (settings.iconSizeDp + 6).dp,
                    showLabel = false,
                    onClick = {},
                    onLongClick = {}
                )
            }
        }
    }
}

@Composable
private fun DraggableHomeAppTile(
    item: HomeItemEntity,
    app: AppEntry,
    appCatalog: AppCatalogManager,
    settings: GlassSettings,
    cellRectProvider: () -> Rect?,
    onLaunch: (AppEntry, android.graphics.Rect?) -> Unit,
    onLongClick: () -> Unit,
    onStartDrag: (HomeItemEntity, AppEntry?, Float, Float) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onDrop: (Float, Float) -> Unit,
    onCancelDrag: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier.pointerInput(item.id) {
            var cur = Offset.Zero
            var movedDistance = 0f
            var openedMenu = false
            detectDragGesturesAfterLongPress(
                onDragStart = { offset ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val rect = cellRectProvider()
                    cur = if (rect != null) Offset(rect.left + offset.x, rect.top + offset.y) else offset
                    movedDistance = 0f
                    openedMenu = false
                    onStartDrag(item, app, cur.x, cur.y)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    cur += dragAmount
                    movedDistance += dragAmount.getDistance()
                    onUpdateDrag(cur.x, cur.y)
                },
                onDragEnd = {
                    if (movedDistance < 28f && !openedMenu) {
                        onCancelDrag()
                        onLongClick()
                    } else {
                        onDrop(cur.x, cur.y)
                    }
                },
                onDragCancel = onCancelDrag
            )
        }
    ) {
        AppIconTile(
            app = app,
            appCatalog = appCatalog,
            iconSize = settings.iconSizeDp.dp,
            showLabel = settings.showLabels,
            onClick = { bounds -> onLaunch(app, bounds) },
            onLongClick = onLongClick
        )
    }
}
