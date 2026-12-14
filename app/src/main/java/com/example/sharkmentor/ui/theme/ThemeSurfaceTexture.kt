package com.example.sharkmentor.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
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
import com.example.sharkmentor.core.data.ThemePreferences
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Single draw slice mapping a source sub-rectangle of a studio wallpaper bitmap
 * onto a destination sub-rectangle of the screen canvas.
 */
internal data class WallpaperDrawSlice(
    val srcOffset: IntOffset,
    val srcSize: IntSize,
    val dstOffset: IntOffset,
    val dstSize: IntSize,
)

/**
 * Mark 91 Studio Craft Theme Asset Registry & Adaptive Multi-Orientation Wallpaper Engine.
 *
 * Provides both 9:16 portrait (`bg_theme_*`) and bespoke 16:9 landscape/tablet (`bg_theme_*_wide`)
 * studio WebP artworks for all 4 Signature Pro themes, paired with a 3-band perimeter-preserving
 * projection engine (`computeStudioWallpaperSlices`) so top/bottom/corner engravings remain
 * crisp and visible across phones, foldables, 3:4 portrait tablets, 4:3/16:10 landscape tablets,
 * and 20:9 ultrawide landscape screens — while keeping central reading areas calm.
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
    fun wideBackgroundTextureRes(palette: ThemePalette): Int? = when (palette) {
        ThemePalette.PAPER -> R.drawable.bg_theme_paper_wide
        ThemePalette.OCEAN -> R.drawable.bg_theme_ocean_wide
        ThemePalette.CHRISTMAS -> R.drawable.bg_theme_christmas_wide
        ThemePalette.OBSIDIAN -> R.drawable.bg_theme_obsidian_wide
        else -> null
    }

    /**
     * Picks the 16:9 studio widescreen artwork whenever the viewport is landscape or square-ish
     * (`width >= height * 0.96f`), and the 9:16 studio portrait artwork for vertical viewports.
     */
    @DrawableRes
    fun resolveBackgroundTextureRes(
        palette: ThemePalette,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
    ): Int? {
        if (viewportWidthPx <= 0f || viewportHeightPx <= 0f) return backgroundTextureRes(palette)
        val isWideViewport = (viewportWidthPx / viewportHeightPx) >= 0.96f
        return if (isWideViewport) {
            wideBackgroundTextureRes(palette) ?: backgroundTextureRes(palette)
        } else {
            backgroundTextureRes(palette)
        }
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
            ThemePalette.PAPER -> 0.92f
            ThemePalette.OCEAN -> 0.88f
            ThemePalette.CHRISTMAS -> 0.90f
            ThemePalette.OBSIDIAN -> 0.90f
            else -> 0f
        }
    }

    /**
     * Phase 1.6 adaptive background dose: keeps studio artwork rich in normal browsing,
     * softens gently in Pure Black OLED mode so true-black pixels stay deep, and never
     * overwhelms foreground typography.
     */
    fun effectiveBackgroundAlpha(
        palette: ThemePalette,
        isDarkSurface: Boolean,
        isPureBlackOled: Boolean = false,
    ): Float {
        val base = backgroundAlpha(palette, isDarkSurface)
        if (base <= 0f) return 0f
        return if (isPureBlackOled && isDarkSurface) (base * 0.58f).coerceAtLeast(0.32f) else base
    }

    /**
     * Phase 1.6 card pattern dose: restrained micro-sheen so patterns stay primarily on the
     * background canvas and card typography maintains maximum Apple-grade contrast.
     */
    fun surfaceAlpha(palette: ThemePalette, isDarkSurface: Boolean = !isLightArtwork(palette)): Float {
        if (elevatedSurfaceTextureRes(palette) == null) return 0f
        val artworkMatchesTone = (isLightArtwork(palette) && !isDarkSurface) ||
            (!isLightArtwork(palette) && isDarkSurface)
        if (!artworkMatchesTone) return 0.05f
        return when (palette) {
            ThemePalette.PAPER -> 0.24f
            ThemePalette.OCEAN -> 0.18f
            ThemePalette.CHRISTMAS -> 0.20f
            ThemePalette.OBSIDIAN -> 0.22f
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

/**
 * Perimeter-preserving 3-band wallpaper slice solver.
 *
 * Why this exists:
 * - On portrait tablets (3:4 = 0.75 vs 9:16 = 0.56) and ultrawide landscape phones (20:9 = 2.22 vs 16:9 = 1.78),
 *   a naive center-crop slices off the top and bottom ornamental bands.
 * - On 4:3 landscape tablets (1.33 vs 16:9 = 1.78) and unfolded foldables (~1.0),
 *   a naive center-crop of the 16:9 wide asset slices off the left and right corner ornaments.
 *
 * When the aspect mismatch exceeds 6%, this splits the source into 2 exact-1:1-aspect perimeter caps
 * (preserving 100% of corner/border engravings without distortion) bridged by the calm center zone.
 */
internal fun computeStudioWallpaperSlices(
    srcWidth: Int,
    srcHeight: Int,
    dstWidth: Int,
    dstHeight: Int,
): List<WallpaperDrawSlice> {
    val safeSrcW = srcWidth.coerceAtLeast(1)
    val safeSrcH = srcHeight.coerceAtLeast(1)
    val safeDstW = dstWidth.coerceAtLeast(1)
    val safeDstH = dstHeight.coerceAtLeast(1)

    val srcAspect = safeSrcW.toFloat() / safeSrcH.toFloat()
    val dstAspect = safeDstW.toFloat() / safeDstH.toFloat()

    // Case 1: Viewport is wider/shorter than bitmap (e.g. 3:4 portrait tablet on 9:16, or 20:9 phone on 16:9)
    // Pin top 34% and bottom 34% ornamental caps at 1:1 scale, bridge calm middle 32%.
    if (dstAspect > srcAspect * 1.06f && safeSrcH >= 16 && safeDstH >= 16) {
        val scale = safeDstW.toFloat() / safeSrcW.toFloat()
        val capSrcH = (safeSrcH * 0.34f).roundToInt().coerceIn(1, safeSrcH / 3)
        val capDstH = min((safeDstH * 0.44f).roundToInt(), (capSrcH * scale).roundToInt()).coerceAtLeast(1)
        val midSrcH = (safeSrcH - 2 * capSrcH).coerceAtLeast(1)
        val midDstH = (safeDstH - 2 * capDstH).coerceAtLeast(0)

        return buildList(3) {
            add(
                WallpaperDrawSlice(
                    srcOffset = IntOffset(0, 0),
                    srcSize = IntSize(safeSrcW, capSrcH),
                    dstOffset = IntOffset(0, 0),
                    dstSize = IntSize(safeDstW, capDstH),
                )
            )
            if (midDstH > 0) {
                add(
                    WallpaperDrawSlice(
                        srcOffset = IntOffset(0, capSrcH),
                        srcSize = IntSize(safeSrcW, midSrcH),
                        dstOffset = IntOffset(0, capDstH),
                        dstSize = IntSize(safeDstW, midDstH),
                    )
                )
            }
            add(
                WallpaperDrawSlice(
                    srcOffset = IntOffset(0, safeSrcH - capSrcH),
                    srcSize = IntSize(safeSrcW, capSrcH),
                    dstOffset = IntOffset(0, safeDstH - capDstH),
                    dstSize = IntSize(safeDstW, capDstH),
                )
            )
        }
    }

    // Case 2: Wide 16:9 bitmap on a squarer landscape/tablet viewport (e.g. 4:3 tablet = 1.33 or 1:1 foldable)
    // Pin left 32% and right 32% corner wings at 1:1 scale, bridge calm center 36%.
    if (srcAspect >= 1.2f && dstAspect < srcAspect * 0.94f && safeSrcW >= 16 && safeDstW >= 16) {
        val scale = safeDstH.toFloat() / safeSrcH.toFloat()
        val wingSrcW = (safeSrcW * 0.32f).roundToInt().coerceIn(1, safeSrcW / 3)
        val wingDstW = min((safeDstW * 0.44f).roundToInt(), (wingSrcW * scale).roundToInt()).coerceAtLeast(1)
        val midSrcW = (safeSrcW - 2 * wingSrcW).coerceAtLeast(1)
        val midDstW = (safeDstW - 2 * wingDstW).coerceAtLeast(0)

        return buildList(3) {
            add(
                WallpaperDrawSlice(
                    srcOffset = IntOffset(0, 0),
                    srcSize = IntSize(wingSrcW, safeSrcH),
                    dstOffset = IntOffset(0, 0),
                    dstSize = IntSize(wingDstW, safeDstH),
                )
            )
            if (midDstW > 0) {
                add(
                    WallpaperDrawSlice(
                        srcOffset = IntOffset(wingSrcW, 0),
                        srcSize = IntSize(midSrcW, safeSrcH),
                        dstOffset = IntOffset(wingDstW, 0),
                        dstSize = IntSize(midDstW, safeDstH),
                    )
                )
            }
            add(
                WallpaperDrawSlice(
                    srcOffset = IntOffset(safeSrcW - wingSrcW, 0),
                    srcSize = IntSize(wingSrcW, safeSrcH),
                    dstOffset = IntOffset(safeDstW - wingDstW, 0),
                    dstSize = IntSize(wingDstW, safeDstH),
                )
            )
        }
    }

    // Case 3: Native or taller portrait aspect (e.g. 9:19.5 phone on 9:16 portrait, or 16:9 on 16:9)
    val (srcOffset, srcSize) = computeCenterCropSrc(safeSrcW, safeSrcH, safeDstW.toFloat(), safeDstH.toFloat())
    return listOf(
        WallpaperDrawSlice(
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(safeDstW, safeDstH),
        )
    )
}

private val themeBitmapCache = java.util.concurrent.ConcurrentHashMap<Int, ImageBitmap>()

@androidx.compose.runtime.Composable
private fun rememberCachedThemeBitmap(@DrawableRes resId: Int?): ImageBitmap? {
    if (resId == null || resId == 0) return null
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
    val portraitResId = ThemeSurfaceTexture.backgroundTextureRes(palette) ?: return@composed this
    val wideResId = ThemeSurfaceTexture.wideBackgroundTextureRes(palette)
    val context = androidx.compose.ui.platform.LocalContext.current
    val isPureBlackOled = androidx.compose.runtime.remember(context) {
        runCatching { ThemePreferences.initialize(context.applicationContext) }.getOrNull()
    }?.isPureBlackOled?.let { flow ->
        flow.collectAsState().value
    } ?: false

    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() <= 0.5f
    val alpha = ThemeSurfaceTexture.effectiveBackgroundAlpha(
        palette = palette,
        isDarkSurface = isDarkSurface,
        isPureBlackOled = isPureBlackOled,
    )
    if (alpha <= 0f) return@composed this
    val portraitBitmap = rememberCachedThemeBitmap(portraitResId) ?: return@composed this
    val wideBitmap = rememberCachedThemeBitmap(wideResId) ?: portraitBitmap

    this.drawBehind {
        if (size.width < 1f || size.height < 1f) return@drawBehind
        val dstW = size.width.roundToInt().coerceAtLeast(1)
        val dstH = size.height.roundToInt().coerceAtLeast(1)
        val activeBitmap = if ((size.width / size.height) >= 0.96f) wideBitmap else portraitBitmap
        val slices = computeStudioWallpaperSlices(
            srcWidth = activeBitmap.width,
            srcHeight = activeBitmap.height,
            dstWidth = dstW,
            dstHeight = dstH,
        )
        for (i in slices.indices) {
            val slice = slices[i]
            drawImage(
                image = activeBitmap,
                srcOffset = slice.srcOffset,
                srcSize = slice.srcSize,
                dstOffset = slice.dstOffset,
                dstSize = slice.dstSize,
                alpha = alpha,
            )
        }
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
