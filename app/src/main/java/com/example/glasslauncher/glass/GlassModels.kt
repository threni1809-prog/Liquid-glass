package com.example.glasslauncher.glass

enum class GlassQualityMode(val label: String) {
    LOW("Low"),
    BALANCED("Balanced"),
    HIGH("High"),
    AUTO("Auto")
}

enum class DebugViewMode(val label: String, val shaderIndex: Float) {
    NONE("Off", 0f),
    BOUNDS("Bounds", 1f),
    FIELD("Field", 2f),
    NORMALS("Normals", 3f),
    SHIFT("Shift", 4f)
}

enum class WallpaperSource(val label: String) {
    BUNDLED_AURORA("Aurora"),
    BUNDLED_PRISM("Prism"),
    BUNDLED_HORIZON("Horizon"),
    SYSTEM("System"),
    CUSTOM_URI("Custom")
}

enum class SwipeDownAction(val label: String) {
    NONE("Off"),
    SEARCH("Search"),
    NOTIFICATIONS("Shade")
}

enum class GlassShapeKind {
    PANEL,
    DOCK,
    FLOATING,
    LENS,
    KNOB,
    SELECTOR,
    FOLDER,
    CONTEXT_MENU,
    TOAST
}

data class GlassSettings(
    val refraction: Float = 0.6f,
    val frost: Float = 0.0f,
    val thickness: Float = 0.5f,
    val dispersion: Boolean = true,
    val highlights: Boolean = true,
    val darkGlass: Boolean = false,
    val antiAliasing: Float = 0.8f,
    val performanceMode: GlassQualityMode = GlassQualityMode.AUTO,
    val debugMode: Boolean = false,
    val debugViewMode: DebugViewMode = DebugViewMode.NONE,
    val columns: Int = 5,
    val rows: Int = 6,
    val iconSizeDp: Int = 54,
    val showLabels: Boolean = true,
    val dockSize: Int = 4,
    val wallpaperSource: WallpaperSource = WallpaperSource.BUNDLED_AURORA,
    val customWallpaperUri: String? = null,
    val reduceTransparency: Boolean = false,
    val swipeDownAction: SwipeDownAction = SwipeDownAction.SEARCH,
    val defaultHomePromptDismissed: Boolean = false,
    val playgroundPieceCount: Int = 5
)

data class GlassSpec(
    val id: String,
    val cx: Float,
    val cy: Float,
    val halfW: Float,
    val halfH: Float,
    val corner: Float,
    val bevel: Float,
    val amp: Float,
    val tint: Float,
    val zOrder: Float,
    val kind: GlassShapeKind = GlassShapeKind.PANEL,
    val opaqueMix: Float = 0f,
    val minBlurPx: Float = 0f,
    val press: Float = 0f,
    val drawShadow: Boolean = true
)

data class GlassFx(
    val frostPx: Float,
    val dispersion: Float,
    val highlights: Float,
    val taps: Int,
    val antiAliasing: Float,
    val extraRim: Float,
    val debugViewIndex: Float,
    val renderScale: Float,
    val shadowsEnabled: Boolean,
    val maxShapes: Int
)

data class FrameStats(
    val fps: Int = 60,
    val frameMs: Float = 16.6f,
    val canvasWidthPx: Int = 0,
    val canvasHeightPx: Int = 0,
    val renderScale: Float = 1.0f,
    val activeQuality: GlassQualityMode = GlassQualityMode.BALANCED,
    val isAutoMode: Boolean = true,
    val shapeCount: Int = 0,
    val blurTaps: Int = 16,
    val pieceCount: Int = 0,
    val shaderFallbackActive: Boolean = false
)
