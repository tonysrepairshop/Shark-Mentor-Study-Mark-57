package com.example.sharkmentor.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.sharkmentor.R
import com.example.sharkmentor.core.data.ThemePalette
import kotlin.math.roundToInt

/**
 * Mark 91 Studio Craft Theme Asset Registry & Full-Bleed Surface Engine.
 *
 * Renders high-craft, studio-generated WebP artwork with aspect-preserving center-crop
 * (zero tiling seams, zero procedural noise) for the 4 Signature Pro themes:
 * - Paper Pro (archival cotton paper & letterpress engraving)
 * - Shark Ocean Pro (deep midnight caustics & bathymetry contours)
 * - Yılbaşı Pro (evergreen velvet & understated champagne gold-foil)
 * - Obsidian Titanium Pro (OLED matte carbon weave & brushed titanium)
 *
 * All plain accent variants (Sooty, Forest, Coffee, Rainy, etc.) remain completely flat.
 */
object ThemeSurfaceTexture {

    @DrawableRes
    fun backgroundTextureRes(palette: ThemePalette): Int? = when (palette) {
        ThemePalette.PAPER -> R.drawable.bg_theme_paper
        ThemePalette.OCEAN -> R.drawable.bg_theme_ocean
        ThemePalette.CHRISTMAS -> R.drawable.bg_theme_christmas
        ThemePalette.OBSIDIAN -> R.drawable.bg_theme_obsidian
        else -> null
    }

    @DrawableRes
    fun elevatedSurfaceTextureRes(palette: ThemePalette): Int? = when (palette) {
        ThemePalette.PAPER -> R.drawable.card_theme_paper
        ThemePalette.OCEAN -> R.drawable.card_theme_ocean
        ThemePalette.CHRISTMAS -> R.drawable.card_theme_christmas
        ThemePalette.OBSIDIAN -> R.drawable.card_theme_obsidian
        else -> null
    }

    @DrawableRes
    fun buttonTextureRes(palette: ThemePalette): Int? = when (palette) {
        ThemePalette.PAPER -> R.drawable.btn_theme_paper
        ThemePalette.OCEAN -> R.drawable.btn_theme_ocean
        ThemePalette.CHRISTMAS -> R.drawable.btn_theme_christmas
        ThemePalette.OBSIDIAN -> R.drawable.btn_theme_obsidian
        else -> null
    }

    @DrawableRes
    fun logoEmblemRes(palette: ThemePalette): Int? = when (palette) {
        ThemePalette.PAPER -> R.drawable.logo_theme_paper
        ThemePalette.OCEAN -> R.drawable.logo_theme_ocean
        ThemePalette.CHRISTMAS -> R.drawable.logo_theme_christmas
        ThemePalette.OBSIDIAN -> R.drawable.logo_theme_obsidian
        else -> null
    }

    fun isLightArtwork(palette: ThemePalette): Boolean = palette == ThemePalette.PAPER

    fun backgroundAlpha(palette: ThemePalette, isDarkSurface: Boolean = !isLightArtwork(palette)): Float {
        if (backgroundTextureRes(palette) == null) return 0f
        val artworkMatchesTone = (isLightArtwork(palette) && !isDarkSurface) ||
            (!isLightArtwork(palette) && isDarkSurface)
        if (!artworkMatchesTone) return 0.11f
        return when (palette) {
            ThemePalette.PAPER -> 0.94f
            ThemePalette.OCEAN -> 0.90f
            ThemePalette.CHRISTMAS -> 0.92f
            ThemePalette.OBSIDIAN -> 0.92f
            else -> 0f
        }
    }

    fun surfaceAlpha(palette: ThemePalette, isDarkSurface: Boolean = !isLightArtwork(palette)): Float {
        if (elevatedSurfaceTextureRes(palette) == null) return 0f
        val artworkMatchesTone = (isLightArtwork(palette) && !isDarkSurface) ||
            (!isLightArtwork(palette) && isDarkSurface)
        if (!artworkMatchesTone) return 0.08f
        return when (palette) {
            ThemePalette.PAPER -> 0.72f
            ThemePalette.OCEAN -> 0.58f
            ThemePalette.CHRISTMAS -> 0.62f
            ThemePalette.OBSIDIAN -> 0.64f
            else -> 0f
        }
    }

    fun buttonAlpha(palette: ThemePalette): Float = when (palette) {
        ThemePalette.PAPER -> 0.92f
        ThemePalette.OCEAN -> 0.94f
        ThemePalette.CHRISTMAS -> 0.86f
        ThemePalette.OBSIDIAN -> 0.94f
        else -> 0f
    }
}

/**
 * Computes source center-crop rectangle (ContentScale.Crop equivalent) so artwork fills
 * any destination viewport without stretching or repeating tile seams.
 */
internal fun computeCenterCropSrc(
    srcWidth: Int,
    srcHeight: Int,
    dstWidth: Float,
    dstHeight: Float,
): Pair<IntOffset, IntSize> {
    if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0f || dstHeight <= 0f) {
        return IntOffset.Zero to IntSize(srcWidth.coerceAtLeast(1), srcHeight.coerceAtLeast(1))
    }
    val srcAspect = srcWidth.toFloat() / srcHeight.toFloat()
    val dstAspect = dstWidth / dstHeight
    return if (srcAspect > dstAspect) {
        val croppedW = (srcHeight * dstAspect).roundToInt().coerceIn(1, srcWidth)
        val xOffset = ((srcWidth - croppedW) / 2).coerceAtLeast(0)
        IntOffset(xOffset, 0) to IntSize(croppedW, srcHeight)
    } else {
        val croppedH = (srcWidth / dstAspect).roundToInt().coerceIn(1, srcHeight)
        val yOffset = ((srcHeight - croppedH) / 2).coerceAtLeast(0)
        IntOffset(0, yOffset) to IntSize(srcWidth, croppedH)
    }
}

private val themeBitmapCache = java.util.concurrent.ConcurrentHashMap<Int, ImageBitmap>()

@androidx.compose.runtime.Composable
private fun rememberCachedThemeBitmap(@DrawableRes resId: Int): ImageBitmap? {
    val context = androidx.compose.ui.platform.LocalContext.current
    return androidx.compose.runtime.remember(resId) {
        themeBitmapCache[resId] ?: runCatching {
            ImageBitmap.imageResource(context.resources, resId).also { decoded ->
                themeBitmapCache[resId] = decoded
            }
        }.getOrNull()
    }
}

fun Modifier.tactileThemeBackground(palette: ThemePalette): Modifier = composed {
    val resId = ThemeSurfaceTexture.backgroundTextureRes(palette) ?: return@composed this
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() <= 0.5f
    val alpha = ThemeSurfaceTexture.backgroundAlpha(palette, isDarkSurface)
    if (alpha <= 0f) return@composed this
    val bitmap: ImageBitmap = rememberCachedThemeBitmap(resId) ?: return@composed this
    this.drawBehind {
        if (size.width < 1f || size.height < 1f) return@drawBehind
        val dstW = size.width.roundToInt().coerceAtLeast(1)
        val dstH = size.height.roundToInt().coerceAtLeast(1)
        val (srcOffset, srcSize) = computeCenterCropSrc(bitmap.width, bitmap.height, size.width, size.height)
        drawImage(
            image = bitmap,
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(dstW, dstH),
            alpha = alpha,
        )
    }
}

fun Modifier.tactileThemeCardSurface(palette: ThemePalette): Modifier = composed {
    val resId = ThemeSurfaceTexture.elevatedSurfaceTextureRes(palette) ?: return@composed this
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    val alpha = ThemeSurfaceTexture.surfaceAlpha(palette, isDarkSurface)
    if (alpha <= 0f) return@composed this
    val bitmap: ImageBitmap = rememberCachedThemeBitmap(resId) ?: return@composed this
    this.drawBehind {
        if (size.width < 1f || size.height < 1f) return@drawBehind
        val dstW = size.width.roundToInt().coerceAtLeast(1)
        val dstH = size.height.roundToInt().coerceAtLeast(1)
        val (srcOffset, srcSize) = computeCenterCropSrc(bitmap.width, bitmap.height, size.width, size.height)
        drawImage(
            image = bitmap,
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(dstW, dstH),
            alpha = alpha,
        )
    }
}

fun Modifier.tactileThemeButtonSurface(palette: ThemePalette): Modifier = composed {
    val resId = ThemeSurfaceTexture.buttonTextureRes(palette) ?: return@composed this
    val alpha = ThemeSurfaceTexture.buttonAlpha(palette)
    if (alpha <= 0f) return@composed this
    val bitmap: ImageBitmap = rememberCachedThemeBitmap(resId) ?: return@composed this
    this.drawBehind {
        if (size.width < 1f || size.height < 1f) return@drawBehind
        val dstW = size.width.roundToInt().coerceAtLeast(1)
        val dstH = size.height.roundToInt().coerceAtLeast(1)
        val (srcOffset, srcSize) = computeCenterCropSrc(bitmap.width, bitmap.height, size.width, size.height)
        drawImage(
            image = bitmap,
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(dstW, dstH),
            alpha = alpha,
        )
    }
}
