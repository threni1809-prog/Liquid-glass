package com.example.glasslauncher.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.glasslauncher.ContextMenuState
import com.example.glasslauncher.glass.GlassMath
import com.example.glasslauncher.glass.GlassSettings
import com.example.glasslauncher.glass.GlassShapeKind
import com.example.glasslauncher.glass.GlassSpec
import com.example.glasslauncher.glass.LocalGlassScene
import com.example.glasslauncher.platform.AppCatalogManager
import com.example.glasslauncher.platform.AppEntry
import com.example.glasslauncher.platform.AppShortcutItem
import com.example.glasslauncher.ui.components.AppIconTile
import com.example.glasslauncher.ui.glass.GlassContextMenu
import com.example.glasslauncher.ui.glass.GlassMenuAction
import com.example.glasslauncher.ui.glass.GlassSearchField
import com.example.glasslauncher.ui.glass.liquidGlassSurface
import com.example.ui.theme.GlassCyan
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ALPHABET = listOf("#") + ('A'..'Z').map { it.toString() }

@Composable
fun AppDrawerScreen(
    apps: List<AppEntry>,
    searchQuery: String,
    settings: GlassSettings,
    appCatalog: AppCatalogManager,
    contextMenu: ContextMenuState?,
    onSearchQueryChange: (String) -> Unit,
    onCloseDrawer: () -> Unit,
    onLaunchApp: (AppEntry, android.graphics.Rect?) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onDismissContextMenu: () -> Unit,
    onAddAppToHome: (AppEntry) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (contextMenu != null) {
            onDismissContextMenu()
        } else {
            onCloseDrawer()
        }
    }

    val scene = LocalGlassScene.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    val filteredApps = remember(apps, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) apps
        else apps.filter { it.label.contains(q, ignoreCase = true) }
    }

    var activeRailLetter by remember { mutableStateOf<String?>(null) }
    var railHeightPx by remember { mutableStateOf(1f) }

    fun jumpToLetter(letter: String) {
        activeRailLetter = letter
        val targetIndex = if (letter == "#") {
            0
        } else {
            filteredApps.indexOfFirst { app ->
                val ch = app.label.firstOrNull()?.uppercaseChar() ?: '#'
                ch.toString() >= letter
            }.takeIf { it >= 0 } ?: (filteredApps.size - 1).coerceAtLeast(0)
        }
        scope.launch {
            gridState.scrollToItem(targetIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.22f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("app_drawer_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.Center)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassSearchField(
                    id = "drawer_search",
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onImeSearch = {
                        filteredApps.firstOrNull()?.let { onLaunchApp(it, null) }
                    },
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("close_drawer_button")
                        .semantics {
                            role = Role.Button
                            contentDescription = "Close app drawer"
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onCloseDrawer
                        )
                        .liquidGlassSurface(
                            id = "drawer_close_btn",
                            specFromBounds = { rect ->
                                val s = scene.activeSettings
                                val halfH = rect.height * 0.5f
                                val lp = GlassMath.smallLensParams(halfH, s.refraction, 0.45f)
                                GlassSpec(
                                    id = "drawer_close_btn",
                                    cx = rect.center.x,
                                    cy = rect.center.y,
                                    halfW = halfH,
                                    halfH = halfH,
                                    corner = halfH,
                                    bevel = lp.bevel,
                                    amp = lp.amp,
                                    tint = 0.14f,
                                    zOrder = 7f,
                                    kind = GlassShapeKind.LENS
                                )
                            }
                        ),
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

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "Loading installed apps..." else "No apps match \"$searchQuery\"",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(settings.columns),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp, end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("drawer_apps_grid")
                    ) {
                        items(filteredApps, key = { it.stableKey }) { app ->
                            AppIconTile(
                                app = app,
                                appCatalog = appCatalog,
                                iconSize = settings.iconSizeDp.dp,
                                showLabel = true,
                                onClick = { bounds -> onLaunchApp(app, bounds) },
                                onLongClick = { onLongPressApp(app) }
                            )
                        }
                    }
                }

                // Alphabetical fast-scroll rail
                Column(
                    modifier = Modifier
                        .width(26.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                        .pointerInput(filteredApps) {
                            detectVerticalDragGestures(
                                onDragStart = { offset ->
                                    val idx = ((offset.y / railHeightPx) * ALPHABET.size)
                                        .roundToInt()
                                        .coerceIn(0, ALPHABET.lastIndex)
                                    jumpToLetter(ALPHABET[idx])
                                },
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    val idx = ((change.position.y / railHeightPx) * ALPHABET.size)
                                        .roundToInt()
                                        .coerceIn(0, ALPHABET.lastIndex)
                                    jumpToLetter(ALPHABET[idx])
                                },
                                onDragEnd = { activeRailLetter = null },
                                onDragCancel = { activeRailLetter = null }
                            )
                        },
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ALPHABET.forEach { letter ->
                        val active = activeRailLetter == letter
                        Text(
                            text = letter,
                            fontSize = if (active) 12.sp else 9.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) GlassCyan else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                jumpToLetter(letter)
                                activeRailLetter = null
                            }
                        )
                    }
                }
            }
        }

        // Fast-scroll glass letter bubble
        AnimatedVisibility(
            visible = activeRailLetter != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .liquidGlassSurface(
                        id = "drawer_rail_bubble",
                        specFromBounds = { rect ->
                            val s = scene.activeSettings
                            val halfH = rect.height * 0.5f
                            val lp = GlassMath.smallLensParams(halfH, s.refraction, 0.85f)
                            GlassSpec(
                                id = "drawer_rail_bubble",
                                cx = rect.center.x,
                                cy = rect.center.y,
                                halfW = halfH,
                                halfH = halfH,
                                corner = halfH,
                                bevel = lp.bevel,
                                amp = lp.amp,
                                tint = 0.16f,
                                zOrder = 9f,
                                kind = GlassShapeKind.LENS
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = activeRailLetter.orEmpty(),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Drawer long-press GlassContextMenu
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
                                    id = "drawer_shortcut_${shortcut.id}",
                                    label = shortcut.shortLabel,
                                    icon = Icons.Rounded.AutoAwesome,
                                    onClick = { onLaunchShortcut(shortcut) }
                                )
                            )
                        }
                        add(
                            GlassMenuAction(
                                id = "add_to_home",
                                label = "Add to Home",
                                icon = Icons.Rounded.AddToHomeScreen,
                                onClick = { onAddAppToHome(contextMenu.app) }
                            )
                        )
                        add(
                            GlassMenuAction(
                                id = "drawer_app_info",
                                label = "App Info",
                                icon = Icons.Rounded.Info,
                                onClick = { onAppInfo(contextMenu.app) }
                            )
                        )
                        add(
                            GlassMenuAction(
                                id = "drawer_uninstall",
                                label = "Uninstall",
                                icon = Icons.Rounded.DeleteOutline,
                                destructive = true,
                                onClick = { onUninstall(contextMenu.app) }
                            )
                        )
                    }
                    GlassContextMenu(
                        id = "drawer_context_menu",
                        title = contextMenu.app.label,
                        subtitle = if (contextMenu.app.isWorkProfile) "Work Profile" else null,
                        actions = actions
                    )
                }
            }
        }
    }
}
