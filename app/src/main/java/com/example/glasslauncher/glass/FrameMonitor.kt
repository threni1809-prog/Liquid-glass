package com.example.glasslauncher.glass

import android.content.Context
import android.provider.Settings
import android.view.Choreographer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Tracks live frame times via Choreographer and manages Auto quality scaling:
 * - Starts Balanced.
 * - Avg frame time > 24 ms over ~90 frames drops a level.
 * - Avg frame time < 17.8 ms for 4 consecutive checks (~90 frames each) raises a level.
 * - 20-check cooldown after any drop.
 * - Pauses cleanly when the launcher Activity is stopped.
 */
class FrameMonitor {

    private val _stats = MutableStateFlow(FrameStats())
    val stats: StateFlow<FrameStats> = _stats.asStateFlow()

    private var running = false
    private var lastFrameNanos = 0L
    private var windowFrames = 0
    private var windowAccumMs = 0f

    private var currentAutoQuality = GlassQualityMode.BALANCED
    private var configuredMode = GlassQualityMode.AUTO
    private var fastChecksStreak = 0
    private var dropCooldownChecks = 0

    private var canvasW = 0
    private var canvasH = 0
    private var shapeCount = 0
    private var blurTaps = 16
    private var pieceCount = 0
    private var renderScale = 1f
    private var fallbackActive = false

    private val choreographer: Choreographer? = try {
        Choreographer.getInstance()
    } catch (_: Throwable) {
        null
    }

    private val callback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (lastFrameNanos != 0L) {
                val dtMs = ((frameTimeNanos - lastFrameNanos) / 1_000_000f).coerceIn(0.5f, 200f)
                windowFrames++
                windowAccumMs += dtMs

                if (windowFrames >= 90) {
                    val avgMs = windowAccumMs / windowFrames
                    val fps = (1000f / avgMs).roundToInt().coerceIn(1, 144)
                    evaluateAutoScaling(avgMs)
                    publish(fps, avgMs)
                    windowFrames = 0
                    windowAccumMs = 0f
                } else if (windowFrames % 20 == 0) {
                    val avgMs = windowAccumMs / windowFrames
                    val fps = (1000f / avgMs).roundToInt().coerceIn(1, 144)
                    publish(fps, avgMs)
                }
            }
            lastFrameNanos = frameTimeNanos
            choreographer?.postFrameCallback(this)
        }
    }

    private fun evaluateAutoScaling(avgMs: Float) {
        if (configuredMode != GlassQualityMode.AUTO) return
        if (dropCooldownChecks > 0) dropCooldownChecks--

        if (avgMs > 24.0f) {
            fastChecksStreak = 0
            val next = when (currentAutoQuality) {
                GlassQualityMode.HIGH -> GlassQualityMode.BALANCED
                GlassQualityMode.BALANCED -> GlassQualityMode.LOW
                else -> GlassQualityMode.LOW
            }
            if (next != currentAutoQuality) {
                currentAutoQuality = next
                dropCooldownChecks = 20
            }
        } else if (avgMs < 17.8f && dropCooldownChecks == 0) {
            fastChecksStreak++
            if (fastChecksStreak >= 4) {
                fastChecksStreak = 0
                currentAutoQuality = when (currentAutoQuality) {
                    GlassQualityMode.LOW -> GlassQualityMode.BALANCED
                    GlassQualityMode.BALANCED -> GlassQualityMode.HIGH
                    else -> GlassQualityMode.HIGH
                }
            }
        } else {
            fastChecksStreak = 0
        }
    }

    fun start() {
        if (running) return
        if (android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
        running = true
        lastFrameNanos = 0L
        choreographer?.postFrameCallback(callback)
    }

    fun stop() {
        running = false
        lastFrameNanos = 0L
        choreographer?.removeFrameCallback(callback)
    }

    fun updateMetadata(
        configuredMode: GlassQualityMode,
        canvasW: Int,
        canvasH: Int,
        shapeCount: Int,
        blurTaps: Int,
        pieceCount: Int,
        renderScale: Float,
        fallbackActive: Boolean
    ) {
        val changed = this.configuredMode != configuredMode ||
            this.canvasW != canvasW ||
            this.canvasH != canvasH ||
            this.shapeCount != shapeCount ||
            this.blurTaps != blurTaps ||
            this.pieceCount != pieceCount ||
            this.renderScale != renderScale ||
            this.fallbackActive != fallbackActive
        this.configuredMode = configuredMode
        this.canvasW = canvasW
        this.canvasH = canvasH
        this.shapeCount = shapeCount
        this.blurTaps = blurTaps
        this.pieceCount = pieceCount
        this.renderScale = renderScale
        this.fallbackActive = fallbackActive
        if (changed) {
            publish(_stats.value.fps, _stats.value.frameMs)
        }
    }

    fun resolvedQuality(mode: GlassQualityMode): GlassQualityMode {
        configuredMode = mode
        return if (mode == GlassQualityMode.AUTO) currentAutoQuality else mode
    }

    private fun publish(fps: Int, frameMs: Float) {
        val active = if (configuredMode == GlassQualityMode.AUTO) currentAutoQuality else configuredMode
        _stats.value = FrameStats(
            fps = fps,
            frameMs = frameMs,
            canvasWidthPx = canvasW,
            canvasHeightPx = canvasH,
            renderScale = renderScale,
            activeQuality = active,
            isAutoMode = configuredMode == GlassQualityMode.AUTO,
            shapeCount = shapeCount,
            blurTaps = blurTaps,
            pieceCount = pieceCount,
            shaderFallbackActive = fallbackActive
        )
    }

    companion object {
        fun getAnimatorDurationScale(context: Context): Float {
            return try {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1.0f
                )
            } catch (_: Throwable) {
                1.0f
            }
        }
    }
}
