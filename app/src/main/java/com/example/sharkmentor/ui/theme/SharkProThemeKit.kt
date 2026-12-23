package com.example.sharkmentor.ui.theme

import com.example.sharkmentor.ui.theme.SharkScale
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharkmentor.core.ai.SharkTokenQuotaManager
import com.example.sharkmentor.core.data.ThemePalette

/**
 * Mark 91 Pro Signature Theme Access & Studio Craft Kit.
 *
 * 4 Signature Pro themes crafted with bespoke studio WebP backgrounds, patterned logos,
 * tactile primary buttons, and calm card surfaces (zero cheap Canvas gimmicks):
 * - Paper Pro (archival cotton & ink letterpress)
 * - Shark Ocean Pro (deep sapphire caustics & bathymetry)
 * - Yılbaşı Pro (evergreen velvet & champagne gold-foil)
 * - Obsidian Titanium Pro (OLED matte carbon & brushed titanium)
 */
object SharkProThemeAccess {
    /** Flip to true when Pro subscription paywall launches; personal unlimited code always bypasses it. */
    const val ENFORCE_PRO_PAYWALL: Boolean = false

    val ChampagneGold = Color(0xFFD4AF37)
    val PaperInk = Color(0xFF2B2822)
    val OceanGlow = Color(0xFF2EC4B6)
    val TitaniumSilver = Color(0xFFC8CDD4)

    val signaturePalettes: List<ThemePalette> = listOf(
        ThemePalette.OCEAN,
        ThemePalette.PAPER,
        ThemePalette.CHRISTMAS,
        ThemePalette.OBSIDIAN,
    )

    fun isProTheme(palette: ThemePalette): Boolean =
        palette == ThemePalette.PAPER ||
            palette == ThemePalette.CHRISTMAS ||
            palette == ThemePalette.OCEAN ||
            palette == ThemePalette.OBSIDIAN

    fun displayTitle(palette: ThemePalette): String = when (palette) {
        ThemePalette.OCEAN -> "Shark Okyanus"
        ThemePalette.PAPER -> "Paper"
        ThemePalette.CHRISTMAS -> "Yılbaşı"
        ThemePalette.OBSIDIAN -> "Obsidian"
        else -> palette.title
    }

    fun subtitleTag(palette: ThemePalette): String = when (palette) {
        ThemePalette.OCEAN -> "Derin Cam & Batimetri"
        ThemePalette.PAPER -> "Pamuk Kağıt & Gravür"
        ThemePalette.CHRISTMAS -> "Çam Kadife & Altın Varak"
        ThemePalette.OBSIDIAN -> "OLED Karbon & Titanyum"
        else -> palette.desc
    }

    fun isUnlimitedCodeActive(context: Context): Boolean {
        SharkTokenQuotaManager.ensureLoaded(context.applicationContext)
        return SharkTokenQuotaManager.snapshot.value.isUnlimitedUnlocked
    }

    fun isUnlocked(context: Context): Boolean {
        if (!ENFORCE_PRO_PAYWALL) return true
        return isUnlimitedCodeActive(context)
    }

    fun headingFontFamily(palette: ThemePalette): FontFamily =
        if (palette == ThemePalette.PAPER) FontFamily.Serif else FontFamily.Default

    fun cardBorder(palette: ThemePalette, fallback: Color): BorderStroke = when (palette) {
        ThemePalette.PAPER -> BorderStroke(SharkDesignTokens.HairlineWidth, PaperInk.copy(alpha = 0.22f))
        ThemePalette.OCEAN -> BorderStroke(SharkDesignTokens.HairlineWidth, OceanGlow.copy(alpha = 0.28f))
        ThemePalette.CHRISTMAS -> BorderStroke(SharkDesignTokens.HairlineWidth, ChampagneGold.copy(alpha = 0.34f))
        ThemePalette.OBSIDIAN -> BorderStroke(SharkDesignTokens.HairlineWidth, TitaniumSilver.copy(alpha = 0.24f))
        else -> BorderStroke(SharkDesignTokens.HairlineWidth, fallback.copy(alpha = 0.18f))
    }

    fun bottomBarBorderColor(palette: ThemePalette, fallback: Color): Color = when (palette) {
        ThemePalette.PAPER -> PaperInk.copy(alpha = 0.20f)
        ThemePalette.OCEAN -> OceanGlow.copy(alpha = 0.26f)
        ThemePalette.CHRISTMAS -> ChampagneGold.copy(alpha = 0.34f)
        ThemePalette.OBSIDIAN -> TitaniumSilver.copy(alpha = 0.22f)
        else -> fallback.copy(alpha = 0.14f)
    }

    fun signatureButtonContentColor(palette: ThemePalette, fallback: Color): Color = when (palette) {
        ThemePalette.PAPER -> Color(0xFFF8F4EC)
        ThemePalette.OCEAN -> Color(0xFFF3FAFD)
        ThemePalette.CHRISTMAS -> Color(0xFFFAF3E0)
        ThemePalette.OBSIDIAN -> Color(0xFFF5F7FA)
        else -> fallback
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
        shape = RoundedCornerShape(SharkScale.RadiusXS),
        color = bg,
    ) {
        Text(
            text = "PRO",
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

/**
 * Bespoke patterned theme logo crest for TopAppBar, Splash, and Settings Theme Showcase.
 * Renders null-safely (empty) for flat accent palettes.
 */
@Composable
fun SharkThemeLogoEmblem(
    palette: ThemePalette,
    size: Dp = 28.dp,
    cornerRadius: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val logoRes = ThemeSurfaceTexture.logoEmblemRes(palette) ?: return
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = when (palette) {
        ThemePalette.PAPER -> SharkProThemeAccess.PaperInk.copy(alpha = 0.28f)
        ThemePalette.OCEAN -> SharkProThemeAccess.OceanGlow.copy(alpha = 0.45f)
        ThemePalette.CHRISTMAS -> SharkProThemeAccess.ChampagneGold.copy(alpha = 0.55f)
        ThemePalette.OBSIDIAN -> SharkProThemeAccess.TitaniumSilver.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
    }
    Image(
        painter = painterResource(id = logoRes),
        contentDescription = "${SharkProThemeAccess.displayTitle(palette)} logosu",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(BorderStroke(0.9.dp, borderColor), shape),
    )
}

/**
 * Tactile Signature Primary CTA Button with bespoke studio WebP button texture
 * (linen weave for Paper, deep sapphire glass for Ocean, emerald gold-lattice for Yılbaşı,
 * brushed carbon-titanium for Obsidian). Used exclusively for high-priority primary CTAs.
 */
@Composable
fun SharkSignatureButton(
    palette: ThemePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = SharkDesignTokens.ButtonShape
    val isSignature = SharkProThemeAccess.isProTheme(palette)
    val containerColor = when (palette) {
        ThemePalette.PAPER -> Color(0xFF26221C)
        ThemePalette.OCEAN -> Color(0xFF0C3147)
        ThemePalette.CHRISTMAS -> Color(0xFF102A1E)
        ThemePalette.OBSIDIAN -> Color(0xFF14171D)
        else -> MaterialTheme.colorScheme.primary
    }
    val contentColor = SharkProThemeAccess.signatureButtonContentColor(
        palette = palette,
        fallback = MaterialTheme.colorScheme.onPrimary,
    )
    val border = when (palette) {
        ThemePalette.PAPER -> BorderStroke(1.dp, Color(0xFF5A5144).copy(alpha = 0.72f))
        ThemePalette.OCEAN -> BorderStroke(1.dp, SharkProThemeAccess.OceanGlow.copy(alpha = 0.48f))
        ThemePalette.CHRISTMAS -> BorderStroke(1.1.dp, SharkProThemeAccess.ChampagneGold.copy(alpha = 0.56f))
        ThemePalette.OBSIDIAN -> BorderStroke(1.dp, SharkProThemeAccess.TitaniumSilver.copy(alpha = 0.38f))
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .alpha(if (enabled) 1f else 0.48f)
            .clip(shape)
            .background(containerColor)
            .tactileThemeButtonSurface(palette)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .drawWithContent {
                drawContent()
                if (isSignature) {
                    val rimColor = when (palette) {
                        ThemePalette.PAPER -> Color(0xFFE7DFCF).copy(alpha = 0.16f)
                        ThemePalette.OCEAN -> SharkProThemeAccess.OceanGlow.copy(alpha = 0.30f)
                        ThemePalette.CHRISTMAS -> SharkProThemeAccess.ChampagneGold.copy(alpha = 0.28f)
                        ThemePalette.OBSIDIAN -> Color.White.copy(alpha = 0.22f)
                        else -> Color.Transparent
                    }
                    if (rimColor.alpha > 0f) {
                        drawLine(
                            color = rimColor,
                            start = Offset(18f, 1.5f),
                            end = Offset(size.width - 18f, 1.5f),
                            strokeWidth = 1.6f,
                        )
                    }
                }
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/**
 * Signature Progress Bar adapted to all 4 Signature Pro themes.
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
        ThemePalette.OBSIDIAN -> SharkProThemeAccess.TitaniumSilver.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fillBrush = when (palette) {
        ThemePalette.PAPER -> Brush.horizontalGradient(listOf(Color(0xFF474036), Color(0xFF1F1C18)))
        ThemePalette.OCEAN -> Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2EC4B6)))
        ThemePalette.CHRISTMAS -> Brush.horizontalGradient(listOf(Color(0xFFB48A28), Color(0xFFE7C86B)))
        ThemePalette.OBSIDIAN -> Brush.horizontalGradient(listOf(Color(0xFF9CA3AF), Color(0xFFF3F4F6)))
        else -> Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary))
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp),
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
 * Retained as a clean no-op for API compatibility; Mark 91 replaced procedural Canvas
 * snow circles with genuine gold-foil evergreen studio artwork.
 */
@Composable
fun ChristmasAmbientSnowOverlay(
    @Suppress("UNUSED_PARAMETER") enabled: Boolean,
    @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier,
) = Unit
