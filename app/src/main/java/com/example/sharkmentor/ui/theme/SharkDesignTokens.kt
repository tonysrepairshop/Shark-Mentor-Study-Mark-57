package com.example.sharkmentor.ui.theme

import com.example.sharkmentor.ui.theme.SharkScale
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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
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
            fallback = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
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
                .clip(RoundedCornerShape(SharkScale.RadiusSM))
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
                maxLines = 2,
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
                .clip(RoundedCornerShape(SharkScale.RadiusSM))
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
                maxLines = 2,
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

// ── Phase 1.1 & 1.2: Unified Scale & 5-Role Apple Typography Helpers ─────────

object SharkScale {
    val SpaceXXS = 4.dp
    val SpaceXS = 8.dp
    val SpaceSM = 12.dp
    val SpaceMD = 16.dp
    val SpaceLG = 24.dp
    val SpaceXL = 32.dp
    val MinTouchTarget = 44.dp

    // Mark 92.1: unified corner-radius scale (replaces ~12 ad-hoc radii)
    val RadiusXS = 6.dp
    val RadiusSM = 8.dp
    val RadiusMD = 12.dp
    val RadiusLG = 16.dp
    val RadiusXL = 20.dp
    val RadiusXXL = 24.dp
    val RadiusPill = 999.dp
}

/**
 * Mark 92.1: semantic status colors (single source of truth instead of per-screen hex literals).
 * Values were chosen to stay legible on both light and dark surfaces.
 */
object SharkSemantic {
    val success = Color(0xFF10B981)
    val successSoft = Color(0xFF34D399)
    val warning = Color(0xFFF59E0B)
    val danger = Color(0xFFEF4444)
    val dangerStrong = Color(0xFFDC2626)
    val dangerSoft = Color(0xFFF87171)
    val info = Color(0xFF38BDF8)
    val dangerBorder = Color(0xFFFECACA)
    val dangerContainer = Color(0xFFFEE2E2)
    val onDangerContainer = Color(0xFF7F1D1D)
    val dangerSurfaceDark = Color(0xFF2A0909)
    val slate900 = Color(0xFF0F172A)
    val slate400 = Color(0xFF94A3B8)
    val slate600 = Color(0xFF475569)
    val slate800 = Color(0xFF1E293B)
    val abyss = Color(0xFF06111F)
    val accentTeal = Color(0xFF2EC4B6)
    val accentBlue = Color(0xFF1E88E5)
    val accentBlueDeep = Color(0xFF0288D1)
    val highlightYellow = Color(0xFFFFEB3B)
    val dangerMaterial = Color(0xFFE53935)
    val dangerWash = Color(0xFFFFE4E6)
    val accentGold = Color(0xFFFDB912)
    val warningSoft = Color(0xFFFDE68A)
}

/**
 * Mark 92.1: infinite repeatable spec that freezes (practically never advances) when the system
 * "Remove animations" / Reduce Motion setting is on.
 */
@Composable
fun <T> sharkInfiniteRepeatable(
    animation: androidx.compose.animation.core.DurationBasedAnimationSpec<T>,
    repeatMode: androidx.compose.animation.core.RepeatMode = androidx.compose.animation.core.RepeatMode.Restart,
    initialStartOffset: androidx.compose.animation.core.StartOffset = androidx.compose.animation.core.StartOffset(0)
): androidx.compose.animation.core.InfiniteRepeatableSpec<T> {
    val reduceMotion = SharkAccessibility.rememberReduceMotion()
    return if (reduceMotion) {
        androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 86_400_000),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        )
    } else {
        androidx.compose.animation.core.infiniteRepeatable(animation, repeatMode, initialStartOffset)
    }
}

object SharkAppleTypography {
    val LargeTitle = androidx.compose.ui.text.TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    )
    val Title = androidx.compose.ui.text.TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp,
    )
    val Body = androidx.compose.ui.text.TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal,
    )
    val Secondary = androidx.compose.ui.text.TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
    )
    val Footnote = androidx.compose.ui.text.TextStyle(
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
    )

    fun tabular(style: androidx.compose.ui.text.TextStyle): androidx.compose.ui.text.TextStyle =
        style.copy(fontFeatureSettings = "tnum")
}

// ── Phase 3.1 & 6.1: Unified Spring Motion & Accessibility Helpers ───────────

object SharkAccessibility {
    fun isReduceMotionEnabled(context: android.content.Context): Boolean {
        return runCatching {
            val scale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            scale <= 0.05f
        }.getOrDefault(false)
    }

    @Composable
    fun rememberReduceMotion(): Boolean {
        val context = LocalContext.current
        return remember(context) { isReduceMotionEnabled(context) }
    }

    /**
     * Pure-JVM WCAG 2.1 contrast ratio calculator (`1.0 .. 21.0`).
     * WCAG AA normal text requires `>= 4.5`, large text requires `>= 3.0`.
     */
    fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(c: Color): Double {
        fun chan(v: Float): Double {
            val d = v.toDouble().coerceIn(0.0, 1.0)
            return if (d <= 0.03928) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * chan(c.red) + 0.7152 * chan(c.green) + 0.0722 * chan(c.blue)
    }
}

object SharkMotion {
    fun <T> snappySpring() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 0.82f,
        stiffness = 520f,
    )

    fun <T> gentleSpring() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 0.86f,
        stiffness = 340f,
    )
}

/**
 * Subtle Apple spring press-down scale (`0.97f`) that automatically respects system Reduce Motion.
 */
fun Modifier.applePressableScale(enabled: Boolean = true): Modifier = composed {
    val reduceMotion = SharkAccessibility.rememberReduceMotion()
    if (!enabled || reduceMotion) {
        this
    } else {
        var pressed by remember { mutableStateOf(false) }
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.97f else 1f,
            animationSpec = SharkMotion.snappySpring(),
            label = "apple_press_scale",
        )
        this
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressed = true
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    pressed = false
                }
            }
    }
}

// ── Phase 3.2: Subtle Apple Haptic Controller (Respects Settings Toggle) ─────

object SharkHaptics {
    private fun isEnabled(context: android.content.Context): Boolean {
        return runCatching {
            ThemePreferences.initialize(context.applicationContext).hapticsEnabled.value
        }.getOrDefault(true)
    }

    fun selectionTick(view: android.view.View) {
        if (!isEnabled(view.context)) return
        runCatching {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun tabSwitch(view: android.view.View) {
        if (!isEnabled(view.context)) return
        runCatching {
            val constant = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                android.view.HapticFeedbackConstants.SEGMENT_TICK
            } else {
                android.view.HapticFeedbackConstants.CLOCK_TICK
            }
            view.performHapticFeedback(constant)
        }
    }

    /** Mark 92.1: success / warning cues for completed or rejected actions. */
    fun success(view: android.view.View) = focusAction(view)

    fun warning(view: android.view.View) {
        if (!isEnabled(view.context)) return
        runCatching {
            val constant = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                android.view.HapticFeedbackConstants.REJECT
            } else {
                android.view.HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(constant)
        }
    }

    fun focusAction(view: android.view.View) {
        if (!isEnabled(view.context)) return
        runCatching {
            val constant = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                android.view.HapticFeedbackConstants.CONFIRM
            } else {
                android.view.HapticFeedbackConstants.VIRTUAL_KEY
            }
            view.performHapticFeedback(constant)
        }
    }
}

// ── Phase 2.7: Apple Collapsible Large Title Header ──────────────────────────

@Composable
fun AppleCollapsibleLargeTitle(
    title: String,
    collapseFraction: Float,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val clamped = collapseFraction.coerceIn(0f, 1f)
    val fontSizeSp = (28f - 10f * clamped).sp
    val verticalPad = (10f - 5f * clamped).dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SharkDesignTokens.ScreenHorizontalPadding, vertical = verticalPad),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = SharkAppleTypography.LargeTitle.copy(fontSize = fontSizeSp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            trailing?.invoke()
        }
        if (!subtitle.isNullOrBlank() && clamped < 0.55f) {
            Text(
                text = subtitle,
                style = SharkAppleTypography.Secondary,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = (1f - clamped * 1.6f).coerceIn(0f, 0.82f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ── Phase 2.9: Calm Apple Empty State (1 Sentence, 1 Action, Thin Symbol) ────

@Composable
fun AppleEmptyState(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SharkScale.SpaceLG, vertical = SharkScale.SpaceXL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SharkScale.SpaceSM),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f),
            modifier = Modifier.size(30.dp),
        )
        Text(
            text = message,
            style = SharkAppleTypography.Secondary,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Surface(
                onClick = onAction,
                shape = SharkDesignTokens.PillShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun sharkHapticClick(onClick: () -> Unit): () -> Unit {
    val view = androidx.compose.ui.platform.LocalView.current
    return androidx.compose.runtime.remember(onClick, view) {
        {
            SharkHaptics.selectionTick(view)
            onClick()
        }
    }
}
