package com.example.glasslauncher.glass

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class GlassComputedParams(
    val corner: Float,
    val bevel: Float,
    val amp: Float,
    val tint: Float,
    val minBlurPx: Float = 0f,
    val opaqueMix: Float = 0f
)

data class ScalePair(val scaleX: Float, val scaleY: Float)
data class SizePair(val width: Float, val height: Float)

object GlassMath {

    fun dragSpring(): SpringSpec<Float> = spring(dampingRatio = 0.62f, stiffness = 260f)
    fun pressSpring(): SpringSpec<Float> = spring(dampingRatio = 0.64f, stiffness = 300f)
    fun selectorSpring(): SpringSpec<Float> = spring(dampingRatio = 0.73f, stiffness = 320f)
    fun panelSpring(): SpringSpec<Float> = spring(dampingRatio = 0.77f, stiffness = 240f)
    fun controlSpring(): SpringSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 240f)

    fun panelParams(
        cornerPx: Float,
        thickness: Float,
        refraction: Float,
        darkGlass: Boolean
    ): GlassComputedParams {
        val bevel = 22f + thickness * 30f
        val amp = bevel * (0.2f + 2.2f * refraction)
        val tint = 0.10f + 0.32f * (if (darkGlass) 1f else 0f)
        return GlassComputedParams(
            corner = cornerPx,
            bevel = bevel,
            amp = amp,
            tint = tint
        )
    }

    fun dockParams(
        halfH: Float,
        refraction: Float,
        darkGlass: Boolean
    ): GlassComputedParams {
        val bevel = 22f
        val amp = bevel * (0.2f + 2.2f * refraction)
        val tint = 0.22f + 0.30f * (if (darkGlass) 1f else 0f)
        return GlassComputedParams(
            corner = max(1f, halfH),
            bevel = bevel,
            amp = amp,
            tint = tint,
            minBlurPx = 2f
        )
    }

    fun floatingParams(
        halfH: Float,
        cornerPx: Float,
        thickness: Float,
        refraction: Float,
        darkGlass: Boolean
    ): GlassComputedParams {
        val bevel = min(max(4f, halfH * 0.8f), 26f + thickness * 26f)
        val amp = bevel * (0.2f + 2.2f * refraction)
        val tint = 0.10f + 0.32f * (if (darkGlass) 1f else 0f)
        return GlassComputedParams(
            corner = min(cornerPx, halfH),
            bevel = bevel,
            amp = amp,
            tint = tint
        )
    }

    fun smallLensParams(
        halfH: Float,
        refraction: Float,
        press: Float
    ): GlassComputedParams {
        val clampedPress = press.coerceIn(0f, 1f)
        val bevel = min(max(2f, halfH * 0.75f), 18f)
        val amp = min(halfH, 20f) * 1.1f * (0.4f + refraction) * clampedPress
        return GlassComputedParams(
            corner = max(1f, halfH),
            bevel = bevel,
            amp = amp,
            tint = 0f
        )
    }

    fun lensMagnifyScale(press: Float): Float {
        return 1f - 0.17f * press.coerceIn(0f, 1f)
    }

    fun knobDimensions(baseW: Float, baseH: Float, press: Float): SizePair {
        val p = press.coerceIn(0f, 1f)
        return SizePair(
            width = baseW * (1f + 0.40f * p),
            height = baseH * (1f + 0.25f * p)
        )
    }

    fun knobOpaqueMix(press: Float): Float {
        return 0.78f * (1f - press.coerceIn(0f, 1f))
    }

    fun selectorDimensions(
        baseW: Float,
        baseH: Float,
        press: Float,
        velocityPxPerSec: Float
    ): SizePair {
        val p = press.coerceIn(0f, 1f)
        val s = (abs(velocityPxPerSec) / 2200f).coerceIn(0f, 0.3f)
        return SizePair(
            width = baseW * (1f + 0.16f * p + s),
            height = baseH * (1f - 0.35f * s)
        )
    }

    fun dragSquashStretch(vxPxPerSec: Float, vyPxPerSec: Float): ScalePair {
        val a = (abs(vxPxPerSec) / 3500f).coerceIn(0f, 0.22f)
        val b = (abs(vyPxPerSec) / 3500f).coerceIn(0f, 0.22f)
        return ScalePair(
            scaleX = 1f + a - 0.6f * b,
            scaleY = 1f + b - 0.6f * a
        )
    }

    fun bendCurve(d: Float, bevel: Float): Float {
        if (bevel <= 0.001f) return 0f
        val t = (1f + d / bevel).coerceIn(0f, 1f)
        return 1f - sqrt(max(0f, 1f - t * t))
    }

    fun buildGlassFx(
        settings: GlassSettings,
        effectiveQuality: GlassQualityMode
    ): GlassFx {
        val maxFrostPx = settings.frost.coerceIn(0f, 1f) * 14f
        return when (effectiveQuality) {
            GlassQualityMode.LOW -> GlassFx(
                frostPx = maxFrostPx,
                dispersion = 0f,
                highlights = if (settings.highlights) 0.85f else 0f,
                taps = 8,
                antiAliasing = 0f,
                extraRim = 0f,
                debugViewIndex = if (settings.debugMode) settings.debugViewMode.shaderIndex else 0f,
                renderScale = 0.7f,
                shadowsEnabled = false,
                maxShapes = 6
            )
            GlassQualityMode.BALANCED, GlassQualityMode.AUTO -> GlassFx(
                frostPx = maxFrostPx,
                dispersion = if (settings.dispersion) 1f else 0f,
                highlights = if (settings.highlights) 1f else 0f,
                taps = 16,
                antiAliasing = settings.antiAliasing.coerceIn(0f, 1f),
                extraRim = 0f,
                debugViewIndex = if (settings.debugMode) settings.debugViewMode.shaderIndex else 0f,
                renderScale = 1.0f,
                shadowsEnabled = true,
                maxShapes = 12
            )
            GlassQualityMode.HIGH -> GlassFx(
                frostPx = maxFrostPx,
                dispersion = if (settings.dispersion) 1f else 0f,
                highlights = if (settings.highlights) 1.12f else 0f,
                taps = 16,
                antiAliasing = settings.antiAliasing.coerceIn(0f, 1f),
                extraRim = 1f,
                debugViewIndex = if (settings.debugMode) settings.debugViewMode.shaderIndex else 0f,
                renderScale = 1.0f,
                shadowsEnabled = true,
                maxShapes = 12
            )
        }
    }
}
