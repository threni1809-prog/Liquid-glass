package com.example.glasslauncher.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.glasslauncher.PlaygroundPiece
import com.example.glasslauncher.PlaygroundShapeKind
import com.example.glasslauncher.SettingsTab
import com.example.glasslauncher.glass.DebugViewMode
import com.example.glasslauncher.glass.GlassMath
import com.example.glasslauncher.glass.GlassQualityMode
import com.example.glasslauncher.glass.GlassSettings
import com.example.glasslauncher.glass.GlassShapeKind
import com.example.glasslauncher.glass.GlassSpec
import com.example.glasslauncher.glass.LocalGlassScene
import com.example.glasslauncher.glass.SwipeDownAction
import com.example.glasslauncher.glass.WallpaperSource
import com.example.glasslauncher.platform.GlassAccessibilityService
import com.example.glasslauncher.ui.glass.GlassButton
import com.example.glasslauncher.ui.glass.GlassPanel
import com.example.glasslauncher.ui.glass.GlassSegmented
import com.example.glasslauncher.ui.glass.GlassSlider
import com.example.glasslauncher.ui.glass.GlassStepper
import com.example.glasslauncher.ui.glass.GlassToggle
import com.example.glasslauncher.ui.glass.liquidGlassSurface
import com.example.ui.theme.GlassAmber
import com.example.ui.theme.GlassCoral
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.GlassGreen
import com.example.ui.theme.GlassIndigo
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsStudioScreen(
    settings: GlassSettings,
    activeTab: SettingsTab,
    playgroundPieces: List<PlaygroundPiece>,
    onSelectTab: (SettingsTab) -> Unit,
    onClose: () -> Unit,
    onUpdateSettings: ((GlassSettings) -> GlassSettings) -> Unit,
    onResetSettings: () -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onSelectSystemWallpaper: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onShufflePieces: () -> Unit,
    onBringPieceToFront: (String) -> Unit,
    onMovePiece: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val scene = LocalGlassScene.current
    val context = LocalContext.current
    val supportsAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .widthIn(max = 680.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("settings_studio_screen")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Glass Studio",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = if (supportsAgsl) "AGSL Liquid Optics" else "Blur & Edge Fallback",
                    style = MaterialTheme.typography.labelMedium,
                    color = GlassCyan
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .testTag("close_settings_button")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Close Glass Studio"
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose
                    )
                    .liquidGlassSurface(
                        id = "settings_close_btn",
                        specFromBounds = { rect ->
                            val s = scene.activeSettings
                            val halfH = rect.height * 0.5f
                            val lp = GlassMath.smallLensParams(halfH, s.refraction, 0.45f)
                            GlassSpec(
                                id = "settings_close_btn",
                                cx = rect.center.x,
                                cy = rect.center.y,
                                halfW = halfH,
                                halfH = halfH,
                                corner = halfH,
                                bevel = lp.bevel,
                                amp = lp.amp,
                                tint = 0.14f,
                                zOrder = 6f,
                                kind = GlassShapeKind.LENS
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        Spacer(Modifier.height(10.dp))

        // 3-Tab Segmented Bar
        GlassSegmented(
            id = "settings_tabs",
            options = SettingsTab.entries,
            selectedOption = activeTab,
            labelFor = { it.label },
            onSelect = onSelectTab,
            testTag = "settings_tab_bar",
            zOrderBase = 5f
        )

        Spacer(Modifier.height(12.dp))

        when (activeTab) {
            SettingsTab.STYLE -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassPanel(id = "style_optics_panel", zOrder = 2f) {
                        Text(
                            text = "Optical Material",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))

                        if (supportsAgsl) {
                            GlassToggle(
                                id = "dispersion",
                                label = "Chromatic dispersion",
                                checked = settings.dispersion,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(dispersion = v) } }
                            )
                        }
                        GlassToggle(
                            id = "highlights",
                            label = "Edge highlights",
                            checked = settings.highlights,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(highlights = v) } }
                        )
                        GlassToggle(
                            id = "dark_glass",
                            label = "Dark glass",
                            checked = settings.darkGlass,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(darkGlass = v) } }
                        )

                        if (supportsAgsl) {
                            GlassSlider(
                                id = "refraction",
                                label = "Refraction",
                                value = settings.refraction,
                                onValueChange = { v -> onUpdateSettings { it.copy(refraction = v) } }
                            )
                        }
                        GlassSlider(
                            id = "frost",
                            label = "Frost blur",
                            value = settings.frost,
                            onValueChange = { v -> onUpdateSettings { it.copy(frost = v) } }
                        )
                        if (supportsAgsl) {
                            GlassSlider(
                                id = "thickness",
                                label = "Thickness",
                                value = settings.thickness,
                                onValueChange = { v -> onUpdateSettings { it.copy(thickness = v) } }
                            )
                            GlassSlider(
                                id = "anti_aliasing",
                                label = "Anti-aliasing",
                                value = settings.antiAliasing,
                                onValueChange = { v -> onUpdateSettings { it.copy(antiAliasing = v) } }
                            )
                        }
                    }

                    GlassPanel(id = "style_launcher_panel", zOrder = 2.5f) {
                        Text(
                            text = "Home & Wallpaper",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))

                        GlassStepper(
                            id = "columns",
                            label = "Grid columns",
                            value = settings.columns,
                            range = 4..6,
                            onValueChange = { v -> onUpdateSettings { it.copy(columns = v) } }
                        )
                        GlassStepper(
                            id = "rows",
                            label = "Grid rows",
                            value = settings.rows,
                            range = 4..7,
                            onValueChange = { v -> onUpdateSettings { it.copy(rows = v) } }
                        )
                        GlassStepper(
                            id = "dock_size",
                            label = "Dock slots",
                            value = settings.dockSize,
                            range = 4..5,
                            onValueChange = { v -> onUpdateSettings { it.copy(dockSize = v) } }
                        )
                        GlassSlider(
                            id = "icon_size",
                            label = "Icon size",
                            value = settings.iconSizeDp.toFloat(),
                            valueRange = 44f..68f,
                            formatValue = { "${it.roundToInt()} dp" },
                            onValueChange = { v -> onUpdateSettings { it.copy(iconSizeDp = v.roundToInt()) } }
                        )
                        GlassToggle(
                            id = "show_labels",
                            label = "Show icon labels",
                            checked = settings.showLabels,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showLabels = v) } }
                        )
                        GlassToggle(
                            id = "reduce_transparency",
                            label = "Reduce transparency",
                            checked = settings.reduceTransparency,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(reduceTransparency = v) } }
                        )

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Swipe-down gesture",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(6.dp))
                        GlassSegmented(
                            id = "swipe_down_seg",
                            options = SwipeDownAction.entries,
                            selectedOption = settings.swipeDownAction,
                            labelFor = { it.label },
                            onSelect = { act -> onUpdateSettings { it.copy(swipeDownAction = act) } }
                        )

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Wallpaper",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(6.dp))
                        val bundled = listOf(
                            WallpaperSource.BUNDLED_AURORA,
                            WallpaperSource.BUNDLED_PRISM,
                            WallpaperSource.BUNDLED_HORIZON
                        )
                        GlassSegmented(
                            id = "wallpaper_seg",
                            options = bundled,
                            selectedOption = if (settings.wallpaperSource in bundled) settings.wallpaperSource else WallpaperSource.BUNDLED_AURORA,
                            labelFor = { it.label },
                            onSelect = { src -> onUpdateSettings { it.copy(wallpaperSource = src) } }
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassButton(
                                id = "btn_system_wallpaper",
                                label = "System",
                                onClick = onSelectSystemWallpaper,
                                modifier = Modifier.weight(1f)
                            )
                            GlassButton(
                                id = "btn_photo_picker",
                                label = "Photo Picker",
                                onClick = onPickCustomWallpaper,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassButton(
                                id = "btn_default_home",
                                label = "Default Home",
                                onClick = onRequestDefaultHome,
                                modifier = Modifier.weight(1f)
                            )
                            GlassButton(
                                id = "btn_shade_service",
                                label = "Shade Access",
                                onClick = { GlassAccessibilityService.openAccessibilitySettings(context) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }

            SettingsTab.PERFORMANCE -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassPanel(id = "perf_panel", zOrder = 2f) {
                        Text(
                            text = "Performance & Diagnostics",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Quality Mode",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(6.dp))
                        GlassSegmented(
                            id = "quality_mode_seg",
                            options = GlassQualityMode.entries,
                            selectedOption = settings.performanceMode,
                            labelFor = { it.label },
                            onSelect = { mode -> onUpdateSettings { it.copy(performanceMode = mode) } }
                        )

                        Spacer(Modifier.height(10.dp))
                        GlassToggle(
                            id = "debug_mode_toggle",
                            label = "Debug HUD",
                            checked = settings.debugMode,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(debugMode = v) } }
                        )

                        if (supportsAgsl) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Shader Debug View",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(6.dp))
                            GlassSegmented(
                                id = "debug_view_seg",
                                options = DebugViewMode.entries,
                                selectedOption = settings.debugViewMode,
                                labelFor = { it.label },
                                onSelect = { mode ->
                                    onUpdateSettings {
                                        it.copy(
                                            debugViewMode = mode,
                                            debugMode = if (mode != DebugViewMode.NONE) true else it.debugMode
                                        )
                                    }
                                }
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        GlassButton(
                            id = "reset_settings_btn",
                            label = "Reset Glass Settings",
                            onClick = onResetSettings,
                            accentColor = GlassCoral.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            SettingsTab.PLAY -> {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassPanel(id = "play_controls_panel", zOrder = 2f) {
                        GlassStepper(
                            id = "play_pieces_stepper",
                            label = "Glass pieces",
                            value = settings.playgroundPieceCount,
                            range = 1..8,
                            onValueChange = { cnt -> onUpdateSettings { it.copy(playgroundPieceCount = cnt) } }
                        )
                        Spacer(Modifier.height(8.dp))
                        GlassButton(
                            id = "shuffle_pieces_btn",
                            label = "Shuffle Pieces",
                            onClick = onShufflePieces,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Interactive refraction & overlap sandbox
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color(0x33070A14))
                            .testTag("playground_canvas")
                    ) {
                        val density = LocalDensity.current
                        val boxW = with(density) { maxWidth.toPx() }
                        val boxH = with(density) { maxHeight.toPx() }

                        // Rich typographic & color specimen backdrop in Layer A for dramatic refraction testing
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "OPTICAL REFRACTION",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SpecimenBadge("CHROMATIC", GlassCyan)
                                SpecimenBadge("DISPERSION", GlassCoral)
                                SpecimenBadge("SPECULAR", GlassAmber)
                            }
                            Text(
                                text = "Drag any glass slab over text or stack pieces on top of each other to see top-down coordinate chaining and rim highlights.",
                                fontSize = 15.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(listOf(GlassCyan, GlassIndigo)))
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(listOf(GlassCoral, GlassAmber)))
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(listOf(GlassGreen, GlassCyan)))
                                )
                            }
                        }

                        // Up to 8 draggable overlapping GlassPieces
                        val activePieces = playgroundPieces.take(settings.playgroundPieceCount)
                        activePieces.forEach { piece ->
                            DraggablePlaygroundPiece(
                                piece = piece,
                                containerWidthPx = boxW,
                                containerHeightPx = boxH,
                                onBringToFront = { onBringPieceToFront(piece.id) },
                                onCommitPosition = { xf, yf -> onMovePiece(piece.id, xf, yf) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecimenBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.82f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF070A14)
        )
    }
}

@Composable
private fun DraggablePlaygroundPiece(
    piece: PlaygroundPiece,
    containerWidthPx: Float,
    containerHeightPx: Float,
    onBringToFront: () -> Unit,
    onCommitPosition: (Float, Float) -> Unit
) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val (wDp: Dp, hDp: Dp, cornerDp: Dp) = when (piece.shapeKind) {
        PlaygroundShapeKind.CIRCLE -> Triple(96.dp, 96.dp, 48.dp)
        PlaygroundShapeKind.CARD -> Triple(148.dp, 98.dp, 24.dp)
        PlaygroundShapeKind.CAPSULE -> Triple(154.dp, 64.dp, 32.dp)
        PlaygroundShapeKind.TALL_CAPSULE -> Triple(74.dp, 140.dp, 37.dp)
        PlaygroundShapeKind.SQUARISH -> Triple(112.dp, 108.dp, 26.dp)
    }

    val wPx = with(density) { wDp.toPx() }
    val hPx = with(density) { hDp.toPx() }
    val cornerPx = with(density) { cornerDp.toPx() }

    val targetOffset = Offset(
        x = (piece.xFraction * containerWidthPx - wPx * 0.5f).coerceIn(0f, (containerWidthPx - wPx).coerceAtLeast(0f)),
        y = (piece.yFraction * containerHeightPx - hPx * 0.5f).coerceIn(0f, (containerHeightPx - hPx).coerceAtLeast(0f))
    )

    val posAnim = remember { Animatable(targetOffset, Offset.VectorConverter) }
    var vx by remember { mutableFloatStateOf(0f) }
    var vy by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(targetOffset) {
        posAnim.animateTo(
            targetOffset,
            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = 260f)
        )
    }

    val tracker = remember { VelocityTracker() }

    Box(
        modifier = Modifier
            .offset { IntOffset(posAnim.value.x.roundToInt(), posAnim.value.y.roundToInt()) }
            .size(width = wDp, height = hDp)
            .testTag("playground_piece_${piece.id}")
            .semantics { contentDescription = "Draggable ${piece.shapeKind.label} glass piece" }
            .pointerInput(piece.id, containerWidthPx, containerHeightPx) {
                detectDragGestures(
                    onDragStart = {
                        tracker.resetTracking()
                        onBringToFront()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        val vel = tracker.calculateVelocity()
                        vx = vel.x
                        vy = vel.y
                        val next = Offset(
                            (posAnim.value.x + dragAmount.x).coerceIn(0f, (containerWidthPx - wPx).coerceAtLeast(0f)),
                            (posAnim.value.y + dragAmount.y).coerceIn(0f, (containerHeightPx - hPx).coerceAtLeast(0f))
                        )
                        scope.launch { posAnim.snapTo(next) }
                    },
                    onDragEnd = {
                        vx = 0f
                        vy = 0f
                        val cx = (posAnim.value.x + wPx * 0.5f) / containerWidthPx.coerceAtLeast(1f)
                        val cy = (posAnim.value.y + hPx * 0.5f) / containerHeightPx.coerceAtLeast(1f)
                        onCommitPosition(cx, cy)
                    },
                    onDragCancel = {
                        vx = 0f
                        vy = 0f
                    }
                )
            }
            .graphicsLayer {
                val scale = GlassMath.dragSquashStretch(vx, vy)
                scaleX = scale.scaleX
                scaleY = scale.scaleY
            }
            .liquidGlassSurface(
                id = "play_${piece.id}",
                specFromBounds = { rect ->
                    val s = scene.activeSettings
                    val stretch = GlassMath.dragSquashStretch(vx, vy)
                    val halfW = rect.width * 0.5f * stretch.scaleX
                    val halfH = rect.height * 0.5f * stretch.scaleY
                    val fp = GlassMath.floatingParams(halfH, cornerPx, s.thickness, s.refraction, s.darkGlass)
                    GlassSpec(
                        id = "play_${piece.id}",
                        cx = rect.center.x,
                        cy = rect.center.y,
                        halfW = halfW,
                        halfH = halfH,
                        corner = fp.corner,
                        bevel = fp.bevel,
                        amp = fp.amp,
                        tint = fp.tint,
                        zOrder = piece.zOrder,
                        kind = GlassShapeKind.FLOATING
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = piece.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.92f)
        )
    }
}
