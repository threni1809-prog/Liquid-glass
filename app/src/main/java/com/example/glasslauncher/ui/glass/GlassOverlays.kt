package com.example.glasslauncher.ui.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.glasslauncher.glass.FrameStats
import com.example.glasslauncher.glass.GlassMath
import com.example.glasslauncher.glass.GlassShapeKind
import com.example.glasslauncher.glass.GlassSettings
import com.example.glasslauncher.glass.GlassSpec
import com.example.glasslauncher.glass.LocalGlassScene
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun GlassPageDots(
    id: String,
    pageCount: Int,
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    zOrder: Float = 3f
) {
    val scene = LocalGlassScene.current
    val safeCount = pageCount.coerceAtLeast(1)

    Row(
        modifier = modifier
            .height(26.dp)
            .testTag("home_page_dots")
            .liquidGlassSurface(
                id = id,
                specFromBounds = { rect ->
                    val s = scene.activeSettings
                    val halfH = rect.height * 0.5f
                    val lp = GlassMath.smallLensParams(halfH, s.refraction, 0.35f)
                    GlassSpec(
                        id = id,
                        cx = rect.center.x,
                        cy = rect.center.y,
                        halfW = rect.width * 0.5f,
                        halfH = halfH,
                        corner = halfH,
                        bevel = lp.bevel,
                        amp = lp.amp,
                        tint = 0.14f,
                        zOrder = zOrder,
                        kind = GlassShapeKind.LENS,
                        minBlurPx = 1.5f
                    )
                }
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (i in 0 until safeCount) {
            val active = i == currentPage
            Box(
                modifier = Modifier
                    .size(if (active) 9.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (active) Color.White else Color.White.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelectPage(i) }
            )
        }
    }
}

@Composable
fun GlassToast(
    id: String,
    message: String?,
    modifier: Modifier = Modifier,
    zOrder: Float = 11f
) {
    val scene = LocalGlassScene.current
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        if (message != null) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .testTag("glass_toast")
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
                                kind = GlassShapeKind.TOAST,
                                minBlurPx = 3f
                            )
                        }
                    )
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }
    }
}

data class GlassMenuAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun GlassContextMenu(
    id: String,
    title: String,
    subtitle: String? = null,
    actions: List<GlassMenuAction>,
    modifier: Modifier = Modifier,
    zOrder: Float = 10f
) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val cornerPx = with(density) { 26.dp.toPx() }

    Column(
        modifier = modifier
            .width(248.dp)
            .testTag("glass_context_menu")
            .liquidGlassSurface(
                id = id,
                specFromBounds = { rect ->
                    val s = scene.activeSettings
                    val p = GlassMath.panelParams(cornerPx, s.thickness, s.refraction, s.darkGlass)
                    GlassSpec(
                        id = id,
                        cx = rect.center.x,
                        cy = rect.center.y,
                        halfW = rect.width * 0.5f,
                        halfH = rect.height * 0.5f,
                        corner = p.corner,
                        bevel = p.bevel,
                        amp = p.amp,
                        tint = p.tint.coerceAtLeast(0.24f),
                        zOrder = zOrder,
                        kind = GlassShapeKind.CONTEXT_MENU,
                        minBlurPx = 2.5f
                    )
                }
            )
            .padding(vertical = 10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassCyan,
                    maxLines = 1
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.14f))
        )
        actions.forEach { action ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("context_action_${action.id}")
                    .semantics {
                        role = Role.Button
                        contentDescription = action.label
                    }
                    .clickable { action.onClick() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = if (action.destructive) Color(0xFFFF6B81) else Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(12.dp))
                AutoFitText(
                    text = action.label,
                    desiredFontSize = 14.sp,
                    minFontSize = 10.sp,
                    color = if (action.destructive) Color(0xFFFF8899) else Color.White,
                    fontWeight = FontWeight.Medium,
                    availableWidthPx = with(density) { 176.dp.toPx() }
                )
            }
        }
    }
}

@Composable
fun GlassDebugHud(
    stats: FrameStats,
    settings: GlassSettings,
    modifier: Modifier = Modifier
) {
    if (!settings.debugMode) return
    val qualityLabel = buildString {
        append(stats.activeQuality.label)
        if (stats.isAutoMode) append(" (auto)")
    }
    Column(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 8.dp, end = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xC4080B14))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("debug_hud"),
        horizontalAlignment = Alignment.End
    ) {
        val lines = listOf(
            "FPS ${stats.fps} (${String.format("%.1f", stats.frameMs)} ms)",
            "Canvas ${stats.canvasWidthPx}x${stats.canvasHeightPx} @${String.format("%.1fx", stats.renderScale)}",
            "Quality $qualityLabel",
            "Shapes ${stats.shapeCount} | Taps ${stats.blurTaps}",
            "Pieces ${stats.pieceCount} | Debug ${settings.debugViewMode.label}",
            if (stats.shaderFallbackActive) "Mode: Fallback Blur" else "Mode: AGSL Shader"
        )
        lines.forEach { line ->
            Text(
                text = line,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                color = GlassCyan
            )
        }
    }
}
