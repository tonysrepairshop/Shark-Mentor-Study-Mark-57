package com.example.sharkmentor.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Mark 89 Unified Design System Tokens.
 *
 * Enforces consistent spacing, radii, hairline borders, and surface elevation
 * across all primary screens (Masa, Plan, Shark AI, Stüdyo, Lig, Deneme Analizi)
 * to eliminate visual drift between older and newer screens.
 */
object SharkDesignTokens {
    // ── Spacing Scale ────────────────────────────────────────────────────────
    val ScreenHorizontalPadding = 16.dp
    val SectionSpacing = 16.dp
    val CardSpacing = 12.dp
    val CardInternalPadding = 16.dp
    val CompactPadding = 10.dp

    // ── Corner Radii ─────────────────────────────────────────────────────────
    val CardRadius = 18.dp
    val SubCardRadius = 14.dp
    val ButtonRadius = 14.dp
    val PillRadius = 999.dp

    val CardShape = RoundedCornerShape(CardRadius)
    val SubCardShape = RoundedCornerShape(SubCardRadius)
    val ButtonShape = RoundedCornerShape(ButtonRadius)
    val PillShape = RoundedCornerShape(PillRadius)

    // ── Semantic Accent Colors ───────────────────────────────────────────────
    val SuccessGreen = Color(0xFF16A34A)
    val WarningAmber = Color(0xFFD97706)
    val DangerRed = Color(0xFFDC2626)
    val InfoBlue = Color(0xFF2563EB)
    val OkulizyonTeal = Color(0xFF0D9488)

    @Composable
    fun cardBorder(alpha: Float = 0.14f): BorderStroke =
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha))

    @Composable
    fun elevatedCardColors(containerColor: Color = MaterialTheme.colorScheme.surface) =
        CardDefaults.cardColors(containerColor = containerColor)

    @Composable
    fun subtleTintedCardColors(tint: Color, alpha: Float = 0.08f) =
        CardDefaults.cardColors(containerColor = tint.copy(alpha = alpha))
}
