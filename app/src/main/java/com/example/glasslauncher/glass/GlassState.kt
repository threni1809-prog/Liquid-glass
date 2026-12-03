package com.example.glasslauncher.glass

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot

class GlassSpecNode(
    val id: String,
    var boundsInBackdrop: Rect = Rect.Zero,
    var specProvider: (Rect) -> GlassSpec? = { null }
)

@Stable
class GlassSceneState {

    var backdropOriginInRoot: Offset = Offset.Zero
    var backdropWidthPx: Float = 0f
    var backdropHeightPx: Float = 0f

    private val nodes = LinkedHashMap<String, GlassSpecNode>()
    private val evaluatedCache = ArrayList<GlassSpec>(16)

    // Read inside outer graphicsLayer / drawWithContent so spring animations never recompose!
    var revision by mutableLongStateOf(0L)
        private set

    var activeSettings by mutableStateOf(GlassSettings())
    var effectiveQuality by mutableStateOf(GlassQualityMode.BALANCED)
    var useAgslShader by mutableStateOf(false)
    var shaderFallbackToastMessage by mutableStateOf<String?>(null)

    fun registerOrUpdateNode(
        id: String,
        bounds: Rect? = null,
        provider: (Rect) -> GlassSpec?
    ) {
        val node = nodes.getOrPut(id) {
            revision++
            GlassSpecNode(id)
        }
        node.specProvider = provider
        if (bounds != null && bounds != node.boundsInBackdrop) {
            node.boundsInBackdrop = bounds
            revision++
        }
    }

    fun updateNodeBounds(id: String, coords: LayoutCoordinates) {
        val rect = toBackdropRect(coords) ?: return
        val node = nodes[id]
        if (node != null) {
            if (node.boundsInBackdrop != rect) {
                node.boundsInBackdrop = rect
                revision++
            }
        } else {
            nodes[id] = GlassSpecNode(id, boundsInBackdrop = rect)
            revision++
        }
    }

    fun removeNode(id: String) {
        if (nodes.remove(id) != null) {
            revision++
        }
    }

    fun nodeCount(): Int = nodes.size

    fun evaluateActiveSpecs(maxShapes: Int): List<GlassSpec> {
        // Read revision to subscribe outer graphicsLayer to structural/bounds updates
        @Suppress("UNUSED_VARIABLE")
        val rev = revision
        evaluatedCache.clear()
        val w = backdropWidthPx
        val h = backdropHeightPx
        for (node in nodes.values) {
            val rect = node.boundsInBackdrop
            if (rect.width <= 1f || rect.height <= 1f) continue
            val spec = node.specProvider(rect) ?: continue
            if (spec.halfW <= 0.5f || spec.halfH <= 0.5f) continue
            if (w > 0f && h > 0f) {
                if (spec.cx + spec.halfW < -24f || spec.cx - spec.halfW > w + 24f) continue
                if (spec.cy + spec.halfH < -24f || spec.cy - spec.halfH > h + 24f) continue
            }
            evaluatedCache.add(spec)
        }
        evaluatedCache.sortBy { it.zOrder }
        return if (evaluatedCache.size > maxShapes) {
            evaluatedCache.subList(evaluatedCache.size - maxShapes, evaluatedCache.size)
        } else {
            evaluatedCache
        }
    }

    fun toBackdropRect(coords: LayoutCoordinates): Rect? {
        if (!coords.isAttached) return null
        val pos = coords.positionInRoot() - backdropOriginInRoot
        val size = coords.size
        return Rect(
            left = pos.x,
            top = pos.y,
            right = pos.x + size.width.toFloat(),
            bottom = pos.y + size.height.toFloat()
        )
    }
}

val LocalGlassScene = compositionLocalOf<GlassSceneState> {
    error("LocalGlassScene not provided")
}
