package com.example.glasslauncher.ui.glass

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.glasslauncher.glass.FrameMonitor
import com.example.glasslauncher.glass.GlassMath
import com.example.glasslauncher.glass.GlassQualityMode
import com.example.glasslauncher.glass.GlassSceneState
import com.example.glasslauncher.glass.GlassSettings
import com.example.glasslauncher.glass.GlassShaderEngine
import com.example.glasslauncher.glass.GlassSpec
import com.example.glasslauncher.glass.LocalGlassScene
import kotlin.math.roundToInt

/**
 * Hosts the dual-layer liquid glass pipeline:
 * - Layer A: Wallpaper, home grid, dock, drawer, settings, and all text/tracks.
 *   A single AGSL RenderEffect (with optional FXAA chain and 0.7x Low scaling) runs here.
 * - Layer B: Crisp overlay layer for un-refracted debug HUD, hit-scrims, and fallbacks.
 */
@Composable
fun GlassRootContainer(
    settings: GlassSettings,
    frameMonitor: FrameMonitor,
    pieceCount: Int,
    modifier: Modifier = Modifier,
    overlayLayerB: @Composable BoxScope.() -> Unit = {},
    backdropLayerA: @Composable BoxScope.() -> Unit
) {
    val scene = LocalGlassScene.current
    val resolvedQuality = frameMonitor.resolvedQuality(settings.performanceMode)
    val fx = remember(settings, resolvedQuality) {
        GlassMath.buildGlassFx(settings, resolvedQuality)
    }

    val shaderEngine = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            GlassShaderEngine()
        } else {
            null
        }
    }

    val agslActive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        shaderEngine != null &&
        !shaderEngine.isUsingFallback &&
        !settings.reduceTransparency

    LaunchedEffect(settings, resolvedQuality, agslActive) {
        scene.activeSettings = settings
        scene.effectiveQuality = resolvedQuality
        scene.useAgslShader = agslActive
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            shaderEngine != null &&
            shaderEngine.isUsingFallback &&
            scene.shaderFallbackToastMessage == null
        ) {
            scene.shaderFallbackToastMessage =
                "Shader fallback active: ${shaderEngine.lastError ?: "Using blur glass"}"
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val layerModifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                scene.backdropOriginInRoot = coords.positionInRoot()
                scene.backdropWidthPx = coords.size.width.toFloat()
                scene.backdropHeightPx = coords.size.height.toFloat()
                frameMonitor.updateMetadata(
                    configuredMode = settings.performanceMode,
                    canvasW = coords.size.width,
                    canvasH = coords.size.height,
                    shapeCount = scene.nodeCount(),
                    blurTaps = fx.taps,
                    pieceCount = pieceCount,
                    renderScale = fx.renderScale,
                    fallbackActive = !agslActive
                )
            }
            .then(
                if (agslActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val engine = shaderEngine
                    if (fx.renderScale < 0.99f) {
                        Modifier.drawWithCache {
                            val scaledGraphicsLayer = obtainGraphicsLayer()
                            onDrawWithContent {
                                val specs = scene.evaluateActiveSpecs(fx.maxShapes)
                                val scale = fx.renderScale
                                val w = (size.width * scale).roundToInt().coerceAtLeast(1)
                                val h = (size.height * scale).roundToInt().coerceAtLeast(1)
                                scaledGraphicsLayer.record(size = IntSize(w, h)) {
                                    scale(scale, scale, pivot = Offset.Zero) {
                                        this@onDrawWithContent.drawContent()
                                    }
                                }
                                scaledGraphicsLayer.renderEffect =
                                    engine.buildComposeRenderEffect(specs, fx)
                                scale(1f / scale, 1f / scale, pivot = Offset.Zero) {
                                    drawLayer(scaledGraphicsLayer)
                                }
                            }
                        }
                    } else {
                        Modifier.graphicsLayer {
                            val specs = scene.evaluateActiveSpecs(fx.maxShapes)
                            renderEffect = engine.buildComposeRenderEffect(specs, fx)
                        }
                    }
                } else {
                    Modifier
                }
            )

        Box(modifier = layerModifier, content = backdropLayerA)

        // LAYER B: Un-refracted overlays (Debug HUD, transparent global gesture overlays)
        Box(modifier = Modifier.fillMaxSize(), content = overlayLayerB)
    }
}

private class SpecProviderHolder(var fn: (Rect) -> GlassSpec?)

/**
 * Registers a GlassSpec provider into Layer A's GlassSceneState and draws:
 * - Soft drop shadow in Layer A (so the glass edge refracts its own shadow naturally)
 * - API 26-32 / Reduce-Transparency fallback surface when AGSL is inactive.
 */
fun Modifier.liquidGlassSurface(
    id: String,
    specFromBounds: (Rect) -> GlassSpec?,
    accentFillColor: Color = Color.Transparent,
    opaqueFillAlpha: Float = 0f
): Modifier = composed {
    val scene = LocalGlassScene.current
    val latestProvider = remember(id) { SpecProviderHolder(specFromBounds) }
    latestProvider.fn = specFromBounds

    DisposableEffect(id) {
        scene.registerOrUpdateNode(id) { rect -> latestProvider.fn(rect) }
        onDispose { scene.removeNode(id) }
    }

    val shadowMaskFilter = remember { BlurMaskFilter(15f, BlurMaskFilter.Blur.NORMAL) }
    val shadowPaint = remember {
        Paint().apply {
            isAntiAlias = true
            asFrameworkPaint().maskFilter = shadowMaskFilter
        }
    }

    this
        .onGloballyPositioned { coords ->
            scene.updateNodeBounds(id, coords)
        }
        .drawBehind {
            val localRect = Rect(0f, 0f, size.width, size.height)
            val spec = latestProvider.fn(
                Rect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height
                )
            )
            val corner = spec?.corner ?: (size.minDimension * 0.25f)
            val settings = scene.activeSettings
            val quality = scene.effectiveQuality
            val shadowsOn = quality != GlassQualityMode.LOW && !settings.reduceTransparency && (spec?.drawShadow != false)

            // 1. Soft shadow (drawn in Layer A so AGSL refracts its own edge)
            if (shadowsOn && size.width > 2f && size.height > 2f) {
                drawSoftShadow(
                    paint = shadowPaint,
                    cornerPx = corner,
                    yOffsetPx = 9f,
                    alpha = 0.25f
                )
            }

            // 2. Optional accent fill (e.g., green toggle track or cyan active fill)
            if (accentFillColor.alpha > 0.01f) {
                drawRoundRect(
                    color = accentFillColor,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(corner, corner)
                )
            }

            // 3. Fallbacks when AGSL is off (API 26-32, shader failure, or Reduce Transparency)
            if (!scene.useAgslShader) {
                drawGlassFallbackSurface(
                    cornerPx = corner,
                    settings = settings,
                    opaqueFillAlpha = opaqueFillAlpha,
                    tintAmount = spec?.tint ?: 0.14f,
                    localRect = localRect
                )
            }
        }
}

private fun DrawScope.drawSoftShadow(
    paint: Paint,
    cornerPx: Float,
    yOffsetPx: Float,
    alpha: Float
) {
    drawIntoCanvas { canvas ->
        val fw = paint.asFrameworkPaint()
        fw.color = Color.Black.copy(alpha = alpha).toArgb()
        canvas.drawRoundRect(
            left = 0f,
            top = yOffsetPx,
            right = size.width,
            bottom = size.height + yOffsetPx,
            radiusX = cornerPx,
            radiusY = cornerPx,
            paint = paint
        )
    }
}

private fun DrawScope.drawGlassFallbackSurface(
    cornerPx: Float,
    settings: GlassSettings,
    opaqueFillAlpha: Float,
    tintAmount: Float,
    localRect: Rect
) {
    val radius = CornerRadius(cornerPx, cornerPx)
    if (settings.reduceTransparency) {
        val solidColor = if (opaqueFillAlpha > 0.4f) {
            Color(0xFFF2F5FF)
        } else {
            Color(0xEB13192B)
        }
        drawRoundRect(
            color = solidColor,
            size = Size(localRect.width, localRect.height),
            cornerRadius = radius
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.34f),
            size = Size(localRect.width, localRect.height),
            cornerRadius = radius,
            style = Stroke(width = 1.5.dp.toPx())
        )
        return
    }

    if (opaqueFillAlpha > 0.05f) {
        drawRoundRect(
            color = Color.White.copy(alpha = opaqueFillAlpha.coerceIn(0.15f, 0.92f)),
            size = Size(localRect.width, localRect.height),
            cornerRadius = radius
        )
    }

    val topAlpha = (if (settings.darkGlass) 0.30f else 0.22f) + tintAmount * 0.25f
    val botAlpha = (if (settings.darkGlass) 0.42f else 0.12f) + tintAmount * 0.30f
    val topColor = if (settings.darkGlass) Color(0xFF0E1322) else Color.White
    val botColor = if (settings.darkGlass) Color(0xFF090D18) else Color(0xFFBAC8EB)

    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                topColor.copy(alpha = topAlpha.coerceIn(0.1f, 0.78f)),
                botColor.copy(alpha = botAlpha.coerceIn(0.1f, 0.78f))
            )
        ),
        size = Size(localRect.width, localRect.height),
        cornerRadius = radius
    )

    // Specular top-left highlight stroke
    if (settings.highlights) {
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.65f),
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.38f)
                ),
                start = Offset.Zero,
                end = Offset(localRect.width, localRect.height)
            ),
            size = Size(localRect.width, localRect.height),
            cornerRadius = radius,
            style = Stroke(width = 1.25.dp.toPx())
        )
    }
}
