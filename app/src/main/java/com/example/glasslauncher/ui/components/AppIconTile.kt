package com.example.glasslauncher.ui.components

import android.graphics.Rect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.glasslauncher.glass.GlassMath
import com.example.glasslauncher.glass.GlassShapeKind
import com.example.glasslauncher.glass.GlassSpec
import com.example.glasslauncher.glass.LocalGlassScene
import com.example.glasslauncher.platform.AppCatalogManager
import com.example.glasslauncher.platform.AppEntry
import com.example.glasslauncher.ui.glass.liquidGlassSurface
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: AppEntry,
    appCatalog: AppCatalogManager,
    iconSize: Dp,
    showLabel: Boolean,
    onClick: (Rect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "app_icon_${app.packageName}"
) {
    val density = LocalDensity.current
    val iconPx = with(density) { iconSize.toPx().roundToInt() }
    var bitmap by remember(app.stableKey) { mutableStateOf(appCatalog.getCachedIcon(app)) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    LaunchedEffect(app.stableKey, iconPx) {
        if (bitmap == null) {
            bitmap = appCatalog.loadIcon(app, iconPx)
        }
    }

    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag(testTag)
            .semantics {
                role = Role.Button
                contentDescription = if (app.isWorkProfile) "${app.label} (Work)" else app.label
            }
            .onGloballyPositioned { coords = it }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    val rect = coords?.takeIf { it.isAttached }?.let { c ->
                        val p = c.positionInWindow()
                        Rect(
                            p.x.roundToInt(),
                            p.y.roundToInt(),
                            (p.x + c.size.width).roundToInt(),
                            (p.y + c.size.height).roundToInt()
                        )
                    }
                    onClick(rect)
                },
                onLongClick = onLongClick
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(RoundedCornerShape(iconSize * 0.24f)),
            contentAlignment = Alignment.Center
        ) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Fast placeholder while async icon bitmap loads
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = app.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.72f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassFolderTile(
    folderId: String,
    title: String,
    childApps: List<AppEntry>,
    appCatalog: AppCatalogManager,
    iconSize: Dp,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val cornerPx = with(density) { (iconSize * 0.26f).toPx() }
    val previewApps = childApps.take(4)

    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("folder_tile_$folderId")
            .semantics {
                role = Role.Button
                contentDescription = "$title folder, ${childApps.size} apps"
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .liquidGlassSurface(
                    id = "folder_$folderId",
                    specFromBounds = { rect ->
                        val s = scene.activeSettings
                        val p = GlassMath.floatingParams(
                            halfH = rect.height * 0.5f,
                            cornerPx = cornerPx,
                            thickness = s.thickness,
                            refraction = s.refraction,
                            darkGlass = s.darkGlass
                        )
                        GlassSpec(
                            id = "folder_$folderId",
                            cx = rect.center.x,
                            cy = rect.center.y,
                            halfW = rect.width * 0.5f,
                            halfH = rect.height * 0.5f,
                            corner = p.corner,
                            bevel = p.bevel,
                            amp = p.amp,
                            tint = p.tint.coerceAtLeast(0.18f),
                            zOrder = 2.5f,
                            kind = GlassShapeKind.FOLDER
                        )
                    }
                )
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (row in 0..1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (col in 0..1) {
                            val idx = row * 2 + col
                            val app = previewApps.getOrNull(idx)
                            MiniFolderIcon(app = app, appCatalog = appCatalog, size = (iconSize - 18.dp) / 2)
                        }
                    }
                }
            }
        }

        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.72f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MiniFolderIcon(
    app: AppEntry?,
    appCatalog: AppCatalogManager,
    size: Dp
) {
    if (app == null) {
        Box(modifier = Modifier.size(size))
        return
    }
    var bmp by remember(app.stableKey) { mutableStateOf<ImageBitmap?>(appCatalog.getCachedIcon(app)) }
    LaunchedEffect(app.stableKey) {
        if (bmp == null) bmp = appCatalog.loadIcon(app, 72)
    }
    val loaded = bmp
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(4.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.25f))
        )
    }
}
