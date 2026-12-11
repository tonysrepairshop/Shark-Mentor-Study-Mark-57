package com.example.sharkmentor.ui.theme

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharkmentor.core.ai.SharkTokenQuotaManager
import com.example.sharkmentor.core.data.ThemePalette
import kotlin.math.sin

/**
 * Mark 90 Pro Signature Theme Access & Craft Kit.
 *
 * - Signature Pro themes: Paper Pro, Shark Deep Glass Pro (Ocean), Yılbaşı Pro (Christmas).
 * - Currently open for testing (`ENFORCE_PRO_PAYWALL = false`) with `PRO` badges visible.
 * - Wired directly to `SharkTokenQuotaManager`'s personal unlimited quota code so
 *   when paywall enforcement is enabled later, the personal unlimited code unlocks all Pro themes.
 */
object SharkProThemeAccess {
    /** Flip to true when Pro subscription paywall launches; personal unlimited code always bypasses it. */
    const val ENFORCE_PRO_PAYWALL: Boolean = false

    val ChampagneGold = Color(0xFFD4AF37)
    val PaperInk = Color(0xFF2B2822)
    val OceanGlow = Color(0xFF2EC4B6)

    fun isProTheme(palette: ThemePalette): Boolean =
        palette == ThemePalette.PAPER ||
            palette == ThemePalette.CHRISTMAS ||
            palette == ThemePalette.OCEAN

    fun isUnlimitedCodeActive(context: Context): Boolean {
        SharkTokenQuotaManager.ensureInitialized(context.applicationContext)
        return SharkTokenQuotaManager.quotaState.value.isUnlimitedUnlocked
    }

    fun isUnlocked(context: Context): Boolean {
        if (!ENFORCE_PRO_PAYWALL) return true
        return isUnlimitedCodeActive(context)
    }

    fun headingFontFamily(palette: ThemePalette): FontFamily =
        if (palette == ThemePalette.PAPER) FontFamily.Serif else FontFamily.Default

    fun cardBorder(palette: ThemePalette, fallback: Color): BorderStroke = when (palette) {
        ThemePalette.PAPER -> BorderStroke(1.1.dp, PaperInk.copy(alpha = 0.24f))
        ThemePalette.OCEAN -> BorderStroke(1.dp, OceanGlow.copy(alpha = 0.30f))
        ThemePalette.CHRISTMAS -> BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.42f))
        else -> BorderStroke(1.dp, fallback.copy(alpha = 0.14f))
    }

    fun bottomBarBorderColor(palette: ThemePalette, fallback: Color): Color = when (palette) {
        ThemePalette.PAPER -> PaperInk.copy(alpha = 0.20f)
        ThemePalette.OCEAN -> OceanGlow.copy(alpha = 0.28f)
        ThemePalette.CHRISTMAS -> ChampagneGold.copy(alpha = 0.38f)
        else -> fallback.copy(alpha = 0.14f)
    }
}

@Composable
fun ProThemeBadge(
    isUnlockedViaCode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val bg = if (isUnlockedViaCode) SharkProThemeAccess.OceanGlow.copy(alpha = 0.22f)
    else SharkProThemeAccess.ChampagneGold.copy(alpha = 0.22f)
    val fg = if (isUnlockedViaCode) SharkProThemeAccess.OceanGlow else SharkProThemeAccess.ChampagneGold
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Text(
            text = "PRO",
            color = fg,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

/**
 * Tactile Signature Primary Button that adapts its surface texture, rim highlight,
 * and typography to Paper Pro, Shark Deep Glass Pro, and Yılbaşı Pro.
 */
@Composable
fun SharkSignatureButton(
    palette: ThemePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = SharkDesignTokens.ButtonShape
    val containerColor = when (palette) {
        ThemePalette.PAPER -> Color(0xFF2B2822)
        ThemePalette.OCEAN -> Color(0xFF0E3449)
        ThemePalette.CHRISTMAS -> Color(0xFF163525)
        else -> MaterialTheme.colorScheme.primary
    }
    val border = when (palette) {
        ThemePalette.PAPER -> BorderStroke(1.2.dp, Color(0xFF4A443A))
        ThemePalette.OCEAN -> BorderStroke(1.dp, SharkProThemeAccess.OceanGlow.copy(alpha = 0.55f))
        ThemePalette.CHRISTMAS -> BorderStroke(1.2.dp, SharkProThemeAccess.ChampagneGold.copy(alpha = 0.65f))
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(containerColor)
            .tactileThemeCardSurface(palette)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .drawWithContent {
                drawContent()
                if (palette == ThemePalette.OCEAN || palette == ThemePalette.CHRISTMAS) {
                    val rimColor = if (palette == ThemePalette.OCEAN) {
                        SharkProThemeAccess.OceanGlow.copy(alpha = 0.35f)
                    } else {
                        SharkProThemeAccess.ChampagneGold.copy(alpha = 0.32f)
                    }
                    drawLine(
                        color = rimColor,
                        start = Offset(16f, 1.5f),
                        end = Offset(size.width - 16f, 1.5f),
                        strokeWidth = 2f,
                    )
                }
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * Signature Progress Bar:
 * - Paper: Ink-pen warm track
 * - Ocean: Bioluminescent turquoise gradient bar
 * - Christmas: Champagne-gold shimmer bar
 */
@Composable
fun SharkSignatureProgressBar(
    progress: Float,
    palette: ThemePalette,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val trackColor = when (palette) {
        ThemePalette.PAPER -> SharkProThemeAccess.PaperInk.copy(alpha = 0.14f)
        ThemePalette.OCEAN -> SharkProThemeAccess.OceanGlow.copy(alpha = 0.16f)
        ThemePalette.CHRISTMAS -> SharkProThemeAccess.ChampagneGold.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fillBrush = when (palette) {
        ThemePalette.PAPER -> Brush.horizontalGradient(listOf(Color(0xFF3E382F), Color(0xFF1F1C18)))
        ThemePalette.OCEAN -> Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2EC4B6)))
        ThemePalette.CHRISTMAS -> Brush.horizontalGradient(listOf(Color(0xFFB48A28), Color(0xFFE7C86B)))
        else -> Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary))
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(7.dp),
    ) {
        val r = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = r)
        if (clamped > 0f) {
            drawRoundRect(
                brush = fillBrush,
                size = Size(size.width * clamped, size.height),
                cornerRadius = r,
            )
        }
    }
}

/**
 * Ultra-lightweight ambient snow particles (~18 slow flakes) for Yılbaşı Pro theme.
 * Automatically pauses when disabled (e.g. during active focus timer) so battery & FPS stay optimal.
 */
@Composable
fun ChristmasAmbientSnowOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return

    data class Flake(val xFrac: Float, val speed: Float, val radius: Float, val phase: Float, val alpha: Float)
    val flakes = remember {
        List(18) { i ->
            Flake(
                xFrac = ((i * 37 + 13) % 100) / 100f,
                speed = 0.014f + (i % 5) * 0.0045f,
                radius = 2.0f + (i % 3) * 1.1f,
                phase = i * 0.7f,
                alpha = 0.18f + (i % 4) * 0.07f,
            )
        }
    }

    var frameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(enabled) {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            frameNanos = now - start
        }
    }

    val seconds = frameNanos / 1_000_000_000f
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        flakes.forEach { f ->
            val yNorm = (f.phase * 0.15f + seconds * f.speed) % 1f
            val drift = sin(seconds * 0.9f + f.phase) * 14f
            val cx = (f.xFrac * w + drift).coerceIn(0f, w)
            val cy = yNorm * h
            drawCircle(
                color = Color.White.copy(alpha = f.alpha),
                radius = f.radius,
                center = Offset(cx, cy),
            )
        }
    }
}
