package com.example.glasslauncher.ui.components

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.glasslauncher.glass.GlassSettings
import com.example.glasslauncher.glass.WallpaperSource

@Composable
fun WallpaperBackdrop(
    settings: GlassSettings,
    parallaxFraction: Float,
    systemWallpaper: ImageBitmap?,
    customWallpaper: ImageBitmap?,
    blurActiveForApi31Fallback: Boolean,
    modifier: Modifier = Modifier
) {
    val frostBlurDp = if (blurActiveForApi31Fallback && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (settings.frost * 14f).dp
    } else {
        0.dp
    }

    val parallaxModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            scaleX = 1.12f
            scaleY = 1.12f
            translationX = -parallaxFraction.coerceIn(-1f, 2f) * 32.dp.toPx()
        }
        .then(if (frostBlurDp > 0.dp) Modifier.blur(frostBlurDp) else Modifier)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF070A14), Color(0xFF0E172E), Color(0xFF070A14))
                )
            )
    ) {
        when (settings.wallpaperSource) {
            WallpaperSource.SYSTEM -> {
                if (systemWallpaper != null) {
                    Image(
                        bitmap = systemWallpaper,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = parallaxModifier
                    )
                } else {
                    BundledWallpaperImage(R.drawable.img_wallpaper_aurora, parallaxModifier)
                }
            }
            WallpaperSource.CUSTOM_URI -> {
                if (customWallpaper != null) {
                    Image(
                        bitmap = customWallpaper,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = parallaxModifier
                    )
                } else {
                    BundledWallpaperImage(R.drawable.img_wallpaper_aurora, parallaxModifier)
                }
            }
            WallpaperSource.BUNDLED_PRISM -> {
                BundledWallpaperImage(R.drawable.img_wallpaper_prism, parallaxModifier)
            }
            WallpaperSource.BUNDLED_HORIZON -> {
                BundledWallpaperImage(R.drawable.img_wallpaper_horizon, parallaxModifier)
            }
            WallpaperSource.BUNDLED_AURORA -> {
                BundledWallpaperImage(R.drawable.img_wallpaper_aurora, parallaxModifier)
            }
        }
    }
}

@Composable
private fun BundledWallpaperImage(resId: Int, modifier: Modifier) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}
