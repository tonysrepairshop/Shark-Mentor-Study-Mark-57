package com.example.sharkmentor.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.data.ThemePalette
import com.example.sharkmentor.core.data.ThemePreferences

/**
 * Mark 91 Unified Apple HIG Design System Tokens & Reusable Primitives.
 *
 * Enforces millimeter-level visual consistency across every reachable screen,
 * settings sheet, drawer, modal, and study tool:
 * - 8pt spacing rhythm & 0.5dp hairline separators
 * - Grouped inset translucent cards that harmonize seamlessly with all 4 studio Pro themes
 * - Tabular numerals (`tnum`) for zero-jitter counters & KPIs
 * - Concise scannable typography with zero clutter
 */
object SharkDesignTokens {
    // ── Spacing Scale (Apple 8pt Grid) ───────────────────────────────────────
    val ScreenHorizontalPadding = 16.dp
    val SectionSpacing = 16.dp
    val CardSpacing = 12.dp
    val CardInternalPadding = 16.dp
    val CompactPadding = 10.dp
    val HairlineWidth = 0.5.dp

    // ── Corner Radii ─────────────────────────────────────────────────────────
    val CardRadius = 20.dp
    val SubCardRadius = 14.dp
    val ButtonRadius = 14.dp
    val PillRadius = 999.dp

    val CardShape = RoundedCornerShape(CardRadius)
    val SubCardShape = RoundedCornerShape(SubCardRadius)
    val ButtonShape = RoundedCornerShape(ButtonRadius)
    val PillShape = RoundedCornerShape(PillRadius)

    // ── Semantic Accent Colors ───────────────────────────────────────────────
    val SuccessGreen = Color(0xFF34C759)
    val WarningAmber = Color(0xFFFF9F0A)
    val DangerRed = Color(0xFFFF3B30)
    val InfoBlue = Color(0xFF0A84FF)
    val OkulizyonTeal = Color(0xFF0D9488)

    @Composable
    fun cardBorder(alpha: Float = 0.14f): BorderStroke =
        BorderStroke(HairlineWidth, MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha.coerceAtLeast(0.18f)))

    @Composable
    fun elevatedCardColors(containerColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)) =
        CardDefaults.cardColors(containerColor = containerColor)

    @Composable
    fun subtleTintedCardColors(tint: Color, alpha: Float = 0.08f) =
        CardDefaults.cardColors(containerColor = tint.copy(alpha = alpha))

    /**
     * Returns `Color.Transparent` when a studio Pro theme is active (allowing the full-bleed
     * studio texture painted in `MainScreen` to flow uninterrupted across every screen),
     * or `MaterialTheme.colorScheme.background` for classic solid palettes.
     */
    @Composable
    fun activePalette(): ThemePalette {
        val context = LocalContext.current
        val prefs = remember(context) { ThemePreferences.initialize(context.applicationContext) }
        val palette by prefs.palette.collectAsStateWithLifecycle()
        return palette
    }

    @Composable
    fun screenContainerColor(palette: ThemePalette = activePalette()): Color =
        if (SharkProThemeAccess.isProTheme(palette)) Color.Transparent
        else MaterialTheme.colorScheme.background

    @Composable
    fun groupedSurfaceColor(palette: ThemePalette = activePalette()): Color =
        if (SharkProThemeAccess.isProTheme(palette)) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun topBarColors(palette: ThemePalette = activePalette()) = TopAppBarDefaults.topAppBarColors(
        containerColor = if (SharkProThemeAccess.isProTheme(palette)) Color.Transparent else MaterialTheme.colorScheme.background,
        scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor = MaterialTheme.colorScheme.onSurface,
    )
}

/**
 * Apple iOS Settings-style uppercase/muted section header.
 */
@Composable
fun AppleSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke()
    }
}

/**
 * Apple HIG inset hairline separator (0.5dp, inset to align with row text).
 */
@Composable
fun AppleHairlineDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent),
        thickness = SharkDesignTokens.HairlineWidth,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f),
    )
}

/**
 * Apple HIG grouped inset card container — consistent across Settings, Notes, Plans, League, Profile.
 */
@Composable
fun AppleGroupedCard(
    modifier: Modifier = Modifier,
    palette: ThemePalette = SharkDesignTokens.activePalette(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SharkDesignTokens.CardShape,
        color = SharkDesignTokens.groupedSurfaceColor(palette),
        border = SharkProThemeAccess.cardBorder(
            palette = palette,
            fallbackOutline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

/**
 * Apple Settings toggle row with crisp 30dp tinted icon badge, concise title, optional 1-line hint, and Switch.
 */
@Composable
fun AppleSettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

/**
 * Apple Settings navigation / action row with tinted icon badge, title, optional value, and chevron.
 */
@Composable
fun AppleSettingsNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    valueText: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!valueText.isNullOrBlank()) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
