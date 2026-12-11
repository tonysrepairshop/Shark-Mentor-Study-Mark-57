package com.example.sharkmentor.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.res.imageResource
import com.example.sharkmentor.R
import com.example.sharkmentor.core.data.ThemePalette

/**
 * Mark 90 Tactile Theme Surface Engine.
 *
 * Applies lightweight 512x512 seamless WebP textures via GPU ImageShader (TileMode.Repeated)
 * ONLY for the 3 signature themes (Paper, Klasik Shark Ocean, Yılbaşı).
 * All plain accent variants (Sooty, Obsidian, Forest, etc.) remain completely flat.
 */
object ThemeSurfaceTexture {

    @DrawableRes
    fun backgroundTextureRes(palette: ThemePalette): Int? = when (palette) {
        ThemePalette.PAPER -> R.drawable.tex_paper_bg
        ThemePalette.OCEAN -> R.drawable.tex_shark_ocean_bg
        ThemePalette.CHRISTMAS -> R.drawable.tex_christmas_bg
        else -> null
    }

    @DrawableRes
    fun elevatedSurfaceTextureRes(palette: ThemePalette): Int? = when (palette) {
        ThemePalette.PAPER -> R.drawable.tex_paper_surface
        ThemePalette.OCEAN -> R.drawable.tex_shark_glass_btn
        ThemePalette.CHRISTMAS -> R.drawable.tex_christmas_gold_btn
        else -> null
    }

    fun backgroundAlpha(palette: ThemePalette): Float = when (palette) {
        ThemePalette.PAPER -> 0.24f
        ThemePalette.OCEAN -> 0.16f
        ThemePalette.CHRISTMAS -> 0.20f
        else -> 0f
    }

    fun surfaceAlpha(palette: ThemePalette): Float = when (palette) {
        ThemePalette.PAPER -> 0.22f
        ThemePalette.OCEAN -> 0.24f
        ThemePalette.CHRISTMAS -> 0.28f
        else -> 0f
    }
}

fun Modifier.tactileThemeBackground(palette: ThemePalette): Modifier = composed {
    val resId = ThemeSurfaceTexture.backgroundTextureRes(palette) ?: return@composed this
    val alpha = ThemeSurfaceTexture.backgroundAlpha(palette)
    val bitmap: ImageBitmap = ImageBitmap.imageResource(id = resId)
    val brush = remember(resId) {
        ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
    }
    this.drawBehind {
        drawRect(brush = brush, alpha = alpha)
    }
}

fun Modifier.tactileThemeCardSurface(palette: ThemePalette): Modifier = composed {
    val resId = ThemeSurfaceTexture.elevatedSurfaceTextureRes(palette) ?: return@composed this
    val alpha = ThemeSurfaceTexture.surfaceAlpha(palette)
    val bitmap: ImageBitmap = ImageBitmap.imageResource(id = resId)
    val brush = remember(resId) {
        ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
    }
    this.drawBehind {
        drawRect(brush = brush, alpha = alpha)
    }
}
