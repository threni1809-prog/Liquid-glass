package com.example.glasslauncher.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.glasslauncher.glass.GlassMath
import com.example.glasslauncher.glass.GlassShapeKind
import com.example.glasslauncher.glass.GlassSpec
import com.example.glasslauncher.glass.LocalGlassScene
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.GlassGreen
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GlassPanel(
    id: String,
    modifier: Modifier = Modifier,
    zOrder: Float = 2f,
    cornerRadius: Dp = 32.dp,
    drawShadow: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadius.toPx() }

    Column(
        modifier = modifier
            .animateContentSize(
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = 0.77f,
                    stiffness = 240f
                )
            )
            .liquidGlassSurface(
                id = id,
                specFromBounds = { rect ->
                    val s = scene.activeSettings
                    val p = GlassMath.panelParams(
                        cornerPx = cornerPx,
                        thickness = s.thickness,
                        refraction = s.refraction,
                        darkGlass = s.darkGlass
                    )
                    GlassSpec(
                        id = id,
                        cx = rect.center.x,
                        cy = rect.center.y,
                        halfW = rect.width * 0.5f,
                        halfH = rect.height * 0.5f,
                        corner = p.corner,
                        bevel = p.bevel,
                        amp = p.amp,
                        tint = p.tint,
                        zOrder = zOrder,
                        kind = GlassShapeKind.PANEL,
                        drawShadow = drawShadow
                    )
                }
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
fun GlassButton(
    id: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = label,
    testTag: String = "glass_button_$id",
    zOrder: Float = 6f,
    enabled: Boolean = true,
    accentColor: Color = Color.Transparent,
    maxWidthDp: Dp = 260.dp
) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressAnim = remember { Animatable(0f) }

    LaunchedEffect(isPressed) {
        pressAnim.animateTo(
            targetValue = if (isPressed) 1f else 0f,
            animationSpec = GlassMath.pressSpring()
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
            .testTag(testTag)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .liquidGlassSurface(
                id = id,
                accentFillColor = accentColor,
                specFromBounds = { rect ->
                    val s = scene.activeSettings
                    val pVal = pressAnim.value
                    val bulge = 1f + 0.05f * pVal
                    val halfW = rect.width * 0.5f * bulge
                    val halfH = rect.height * 0.5f * bulge
                    val lp = GlassMath.smallLensParams(
                        halfH = halfH,
                        refraction = s.refraction,
                        press = 0.28f + 0.72f * pVal
                    )
                    GlassSpec(
                        id = id,
                        cx = rect.center.x,
                        cy = rect.center.y,
                        halfW = halfW,
                        halfH = halfH,
                        corner = lp.corner,
                        bevel = lp.bevel,
                        amp = lp.amp,
                        tint = if (s.darkGlass) 0.14f else 0.04f,
                        zOrder = zOrder,
                        kind = GlassShapeKind.LENS,
                        press = pVal
                    )
                }
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val availPx = with(density) { (maxWidth.coerceAtMost(maxWidthDp) - 40.dp).toPx() }
        AutoFitText(
            text = label,
            desiredFontSize = 14.sp,
            minFontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.45f),
            availableWidthPx = availPx,
            modifier = Modifier.graphicsLayer {
                val scale = GlassMath.lensMagnifyScale(pressAnim.value)
                val inv = if (scale > 0.5f) 1f / scale else 1f
                scaleX = inv
                scaleY = inv
            }
        )
    }
}

@Composable
fun GlassToggle(
    id: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    testTag: String = "glass_toggle_$id",
    zOrderBase: Float = 5f
) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val trackW = 76.dp
    val trackH = 36.dp
    val knobIdleW = 34.dp
    val knobIdleH = 28.dp

    val trackWPx = with(density) { trackW.toPx() }
    val trackHPx = with(density) { trackH.toPx() }
    val knobWPx = with(density) { knobIdleW.toPx() }
    val knobHPx = with(density) { knobIdleH.toPx() }
    val travelPx = (trackWPx - knobWPx - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)

    val progressAnim = remember { Animatable(if (checked) 1f else 0f) }
    val pressAnim = remember { Animatable(0f) }

    LaunchedEffect(checked) {
        progressAnim.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = GlassMath.controlSpring()
        )
    }

    val trackColor by animateColorAsState(
        targetValue = if (checked) GlassGreen.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
        label = "toggle_track_color"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(width = trackW, height = trackH)
                .testTag(testTag)
                .semantics {
                    role = Role.Switch
                    contentDescription = label
                    toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                    stateDescription = if (checked) "On" else "Off"
                }
                .pointerInput(checked) {
                    detectTapGestures(
                        onPress = {
                            scope.launch { pressAnim.animateTo(1f, GlassMath.pressSpring()) }
                            tryAwaitRelease()
                            scope.launch { pressAnim.animateTo(0f, GlassMath.pressSpring()) }
                        },
                        onTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckedChange(!checked)
                        }
                    )
                }
                .pointerInput(checked) {
                    var dragStartProg = progressAnim.value
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragStartProg = progressAnim.value
                            scope.launch { pressAnim.animateTo(1f, GlassMath.pressSpring()) }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            val next = (dragStartProg + dragAmount / travelPx).coerceIn(0f, 1f)
                            dragStartProg = next
                            scope.launch { progressAnim.snapTo(next) }
                        },
                        onDragEnd = {
                            val target = progressAnim.value >= 0.5f
                            scope.launch {
                                pressAnim.animateTo(0f, GlassMath.pressSpring())
                                progressAnim.animateTo(if (target) 1f else 0f, GlassMath.controlSpring())
                            }
                            if (target != checked) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCheckedChange(target)
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                pressAnim.animateTo(0f, GlassMath.pressSpring())
                                progressAnim.animateTo(if (checked) 1f else 0f, GlassMath.controlSpring())
                            }
                        }
                    )
                }
                .liquidGlassSurface(
                    id = "${id}_track",
                    accentFillColor = trackColor,
                    specFromBounds = { rect ->
                        val s = scene.activeSettings
                        GlassSpec(
                            id = "${id}_track",
                            cx = rect.center.x,
                            cy = rect.center.y,
                            halfW = rect.width * 0.5f,
                            halfH = rect.height * 0.5f,
                            corner = rect.height * 0.5f,
                            bevel = 12f,
                            amp = 10f * (0.3f + s.refraction),
                            tint = if (checked) 0.04f else 0.16f,
                            zOrder = zOrderBase
                        )
                    }
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            // Knob registered as a stacked GlassSpec that morphs from white pill -> clear refracting lens on press!
            val padPx = with(density) { 4.dp.toPx() }
            Box(
                modifier = Modifier
                    .size(width = knobIdleW, height = knobIdleH)
                    .offset {
                        IntOffset((padPx + progressAnim.value * travelPx).roundToInt(), 0)
                    }
                    .liquidGlassSurface(
                        id = "${id}_knob",
                        opaqueFillAlpha = GlassMath.knobOpaqueMix(pressAnim.value),
                        specFromBounds = { rect ->
                            val s = scene.activeSettings
                            val pVal = pressAnim.value
                            val dim = GlassMath.knobDimensions(knobWPx, knobHPx, pVal)
                            val halfW = dim.width * 0.5f
                            val halfH = dim.height * 0.5f
                            val lp = GlassMath.smallLensParams(halfH, s.refraction, 0.25f + 0.75f * pVal)
                            GlassSpec(
                                id = "${id}_knob",
                                cx = rect.center.x,
                                cy = rect.center.y,
                                halfW = halfW,
                                halfH = halfH,
                                corner = halfH,
                                bevel = lp.bevel,
                                amp = lp.amp,
                                tint = 0f,
                                zOrder = zOrderBase + 1.5f,
                                kind = GlassShapeKind.KNOB,
                                opaqueMix = GlassMath.knobOpaqueMix(pVal),
                                press = pVal
                            )
                        }
                    )
            )
        }
    }
}

@Composable
fun GlassSlider(
    id: String,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    formatValue: (Float) -> String = { "${((it - valueRange.start) / (valueRange.endInclusive - valueRange.start) * 100f).roundToInt()}%" },
    testTag: String = "glass_slider_$id",
    zOrderBase: Float = 5f
) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val normalizedTarget = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    val normAnim = remember { Animatable(normalizedTarget) }
    val pressAnim = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(normalizedTarget, isDragging) {
        if (!isDragging) {
            normAnim.animateTo(normalizedTarget, GlassMath.controlSpring())
        }
    }

    val thumbIdleW = 38.dp
    val thumbIdleH = 24.dp
    val thumbWPx = with(density) { thumbIdleW.toPx() }
    val thumbHPx = with(density) { thumbIdleH.toPx() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatValue(value),
                style = MaterialTheme.typography.labelMedium,
                color = GlassCyan
            )
        }

        Spacer(Modifier.height(4.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(testTag)
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = value,
                        range = valueRange
                    )
                    setProgress { target ->
                        val clamped = target.coerceIn(valueRange.start, valueRange.endInclusive)
                        onValueChange(clamped)
                        true
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val usablePx = (totalWidthPx - thumbWPx).coerceAtLeast(1f)

            fun updateFromX(xPx: Float) {
                val frac = ((xPx - thumbWPx * 0.5f) / usablePx).coerceIn(0f, 1f)
                scope.launch { normAnim.snapTo(frac) }
                val mapped = valueRange.start + frac * (valueRange.endInclusive - valueRange.start)
                onValueChange(mapped)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pointerInput(valueRange) {
                        detectTapGestures(
                            onPress = { offset ->
                                isDragging = true
                                scope.launch { pressAnim.animateTo(1f, GlassMath.pressSpring()) }
                                updateFromX(offset.x)
                                tryAwaitRelease()
                                isDragging = false
                                scope.launch { pressAnim.animateTo(0f, GlassMath.pressSpring()) }
                            }
                        )
                    }
                    .pointerInput(valueRange) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                scope.launch { pressAnim.animateTo(1f, GlassMath.pressSpring()) }
                                updateFromX(offset.x)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                updateFromX(change.position.x)
                            },
                            onDragEnd = {
                                isDragging = false
                                scope.launch { pressAnim.animateTo(0f, GlassMath.pressSpring()) }
                            },
                            onDragCancel = {
                                isDragging = false
                                scope.launch { pressAnim.animateTo(0f, GlassMath.pressSpring()) }
                            }
                        )
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                // 8px-style track (8dp slim pill)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = normAnim.value.coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(GlassCyan)
                    )
                }

                // Thumb lens
                Box(
                    modifier = Modifier
                        .size(width = thumbIdleW, height = thumbIdleH)
                        .offset {
                            IntOffset((normAnim.value * usablePx).roundToInt(), 0)
                        }
                        .liquidGlassSurface(
                            id = "${id}_thumb",
                            opaqueFillAlpha = GlassMath.knobOpaqueMix(pressAnim.value),
                            specFromBounds = { rect ->
                                val s = scene.activeSettings
                                val pVal = pressAnim.value
                                val dim = GlassMath.knobDimensions(thumbWPx, thumbHPx, pVal)
                                val halfW = dim.width * 0.5f
                                val halfH = dim.height * 0.5f
                                val lp = GlassMath.smallLensParams(halfH, s.refraction, 0.3f + 0.7f * pVal)
                                GlassSpec(
                                    id = "${id}_thumb",
                                    cx = rect.center.x,
                                    cy = rect.center.y,
                                    halfW = halfW,
                                    halfH = halfH,
                                    corner = halfH,
                                    bevel = lp.bevel,
                                    amp = lp.amp,
                                    tint = 0f,
                                    zOrder = zOrderBase + 2f,
                                    kind = GlassShapeKind.KNOB,
                                    opaqueMix = GlassMath.knobOpaqueMix(pVal),
                                    press = pVal
                                )
                            }
                        )
                )
            }
        }
    }
}

@Composable
fun <T> GlassSegmented(
    id: String,
    options: List<T>,
    selectedOption: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "glass_segmented_$id",
    zOrderBase: Float = 5f
) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val indexAnim = remember { Animatable(selectedIndex.toFloat()) }
    val pressAnim = remember { Animatable(0f) }
    var velocityPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedIndex) {
        indexAnim.animateTo(selectedIndex.toFloat(), GlassMath.selectorSpring())
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(testTag)
            .liquidGlassSurface(
                id = "${id}_track",
                specFromBounds = { rect ->
                    val s = scene.activeSettings
                    GlassSpec(
                        id = "${id}_track",
                        cx = rect.center.x,
                        cy = rect.center.y,
                        halfW = rect.width * 0.5f,
                        halfH = rect.height * 0.5f,
                        corner = rect.height * 0.5f,
                        bevel = 14f,
                        amp = 10f * (0.3f + s.refraction),
                        tint = if (s.darkGlass) 0.34f else 0.16f,
                        zOrder = zOrderBase
                    )
                }
            )
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val count = options.size.coerceAtLeast(1)
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val innerHeightPx = with(density) { maxHeight.toPx() }
        val segWidthPx = innerWidthPx / count
        val segWidthDp = maxWidth / count

        val tracker = remember { VelocityTracker() }

        // Sliding selector lens
        Box(
            modifier = Modifier
                .width(segWidthDp)
                .fillMaxHeight()
                .offset {
                    IntOffset((indexAnim.value * segWidthPx).roundToInt(), 0)
                }
                .liquidGlassSurface(
                    id = "${id}_selector",
                    opaqueFillAlpha = if (scene.useAgslShader) 0f else 0.22f,
                    specFromBounds = { rect ->
                        val s = scene.activeSettings
                        val pVal = (0.35f + 0.65f * pressAnim.value).coerceIn(0f, 1f)
                        val dim = GlassMath.selectorDimensions(
                            baseW = segWidthPx,
                            baseH = innerHeightPx,
                            press = pressAnim.value,
                            velocityPxPerSec = velocityPx
                        )
                        val halfW = dim.width * 0.5f
                        val halfH = dim.height * 0.5f
                        val lp = GlassMath.smallLensParams(halfH, s.refraction, pVal)
                        GlassSpec(
                            id = "${id}_selector",
                            cx = rect.center.x,
                            cy = rect.center.y,
                            halfW = halfW,
                            halfH = halfH,
                            corner = halfH,
                            bevel = lp.bevel,
                            amp = lp.amp,
                            tint = 0.04f,
                            zOrder = zOrderBase + 1.5f,
                            kind = GlassShapeKind.SELECTOR,
                            press = pVal
                        )
                    }
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .pointerInput(options) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            tracker.resetTracking()
                            scope.launch { pressAnim.animateTo(1f, GlassMath.pressSpring()) }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            tracker.addPosition(change.uptimeMillis, change.position)
                            velocityPx = tracker.calculateVelocity().x
                            val targetIdx = ((change.position.x / segWidthPx) - 0.5f)
                                .coerceIn(0f, (count - 1).toFloat())
                            scope.launch { indexAnim.snapTo(targetIdx) }
                        },
                        onDragEnd = {
                            val chosen = indexAnim.value.roundToInt().coerceIn(0, count - 1)
                            velocityPx = 0f
                            scope.launch {
                                pressAnim.animateTo(0f, GlassMath.pressSpring())
                                indexAnim.animateTo(chosen.toFloat(), GlassMath.selectorSpring())
                            }
                            if (options[chosen] != selectedOption) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(options[chosen])
                            }
                        },
                        onDragCancel = {
                            velocityPx = 0f
                            scope.launch {
                                pressAnim.animateTo(0f, GlassMath.pressSpring())
                                indexAnim.animateTo(selectedIndex.toFloat(), GlassMath.selectorSpring())
                            }
                        }
                    )
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val availLabelPx = (segWidthPx - with(density) { 14.dp.toPx() }).coerceAtLeast(16f)
            options.forEachIndexed { idx, option ->
                val isSelected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                            contentDescription = labelFor(option)
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AutoFitText(
                        text = labelFor(option),
                        desiredFontSize = 13.sp,
                        minFontSize = 9.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f),
                        availableWidthPx = availLabelPx
                    )
                }
            }
        }
    }
}

@Composable
fun GlassStepper(
    id: String,
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "glass_stepper_$id",
    zOrderBase: Float = 5f
) {
    val scene = LocalGlassScene.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val minusPress = remember { Animatable(0f) }
    val plusPress = remember { Animatable(0f) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTag}_minus")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Decrease $label"
                    }
                    .pointerInput(value, range) {
                        detectTapGestures(
                            onPress = {
                                scope.launch { minusPress.animateTo(1f, GlassMath.pressSpring()) }
                                tryAwaitRelease()
                                scope.launch { minusPress.animateTo(0f, GlassMath.pressSpring()) }
                            },
                            onTap = {
                                if (value > range.first) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onValueChange(value - 1)
                                }
                            }
                        )
                    }
                    .liquidGlassSurface(
                        id = "${id}_minus",
                        specFromBounds = { rect ->
                            val s = scene.activeSettings
                            val p = minusPress.value
                            val halfH = rect.height * 0.5f * (1f + 0.08f * p)
                            val lp = GlassMath.smallLensParams(halfH, s.refraction, 0.35f + 0.65f * p)
                            GlassSpec(
                                id = "${id}_minus",
                                cx = rect.center.x,
                                cy = rect.center.y,
                                halfW = halfH,
                                halfH = halfH,
                                corner = halfH,
                                bevel = lp.bevel,
                                amp = lp.amp,
                                tint = 0.06f,
                                zOrder = zOrderBase + 1f,
                                kind = GlassShapeKind.LENS,
                                press = p
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = null,
                    tint = if (value > range.first) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(28.dp)
            )

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTag}_plus")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Increase $label"
                    }
                    .pointerInput(value, range) {
                        detectTapGestures(
                            onPress = {
                                scope.launch { plusPress.animateTo(1f, GlassMath.pressSpring()) }
                                tryAwaitRelease()
                                scope.launch { plusPress.animateTo(0f, GlassMath.pressSpring()) }
                            },
                            onTap = {
                                if (value < range.last) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onValueChange(value + 1)
                                }
                            }
                        )
                    }
                    .liquidGlassSurface(
                        id = "${id}_plus",
                        specFromBounds = { rect ->
                            val s = scene.activeSettings
                            val p = plusPress.value
                            val halfH = rect.height * 0.5f * (1f + 0.08f * p)
                            val lp = GlassMath.smallLensParams(halfH, s.refraction, 0.35f + 0.65f * p)
                            GlassSpec(
                                id = "${id}_plus",
                                cx = rect.center.x,
                                cy = rect.center.y,
                                halfW = halfH,
                                halfH = halfH,
                                corner = halfH,
                                bevel = lp.bevel,
                                amp = lp.amp,
                                tint = 0.06f,
                                zOrder = zOrderBase + 1f,
                                kind = GlassShapeKind.LENS,
                                press = p
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (value < range.last) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun GlassSearchField(
    id: String,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search apps",
    modifier: Modifier = Modifier,
    zOrder: Float = 7f,
    onImeSearch: () -> Unit = {}
) {
    val scene = LocalGlassScene.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("drawer_search_field")
            .liquidGlassSurface(
                id = id,
                specFromBounds = { rect ->
                    val s = scene.activeSettings
                    val halfH = rect.height * 0.5f
                    val p = GlassMath.dockParams(halfH, s.refraction, s.darkGlass)
                    GlassSpec(
                        id = id,
                        cx = rect.center.x,
                        cy = rect.center.y,
                        halfW = rect.width * 0.5f,
                        halfH = halfH,
                        corner = halfH,
                        bevel = p.bevel,
                        amp = p.amp,
                        tint = p.tint,
                        zOrder = zOrder,
                        kind = GlassShapeKind.DOCK,
                        minBlurPx = 3f
                    )
                }
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Search",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(GlassCyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onImeSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_search_input")
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .testTag("drawer_search_clear")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Clear search"
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onQueryChange("") }
                    .liquidGlassSurface(
                        id = "${id}_clear",
                        specFromBounds = { rect ->
                            val s = scene.activeSettings
                            val halfH = (rect.height * 0.34f).coerceAtLeast(10f)
                            val lp = GlassMath.smallLensParams(halfH, s.refraction, 0.45f)
                            GlassSpec(
                                id = "${id}_clear",
                                cx = rect.center.x,
                                cy = rect.center.y,
                                halfW = halfH,
                                halfH = halfH,
                                corner = halfH,
                                bevel = lp.bevel,
                                amp = lp.amp,
                                tint = 0.08f,
                                zOrder = zOrder + 1f,
                                kind = GlassShapeKind.LENS,
                                drawShadow = false
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
