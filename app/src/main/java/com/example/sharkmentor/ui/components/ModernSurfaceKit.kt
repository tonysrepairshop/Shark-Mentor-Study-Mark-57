package com.example.sharkmentor.ui.components

import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Descriptor for a single segment inside [ModernSegmentedBar].
 */
@Immutable
data class ModernSegmentOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val badgeCount: Int = 0,
    val badgeText: String? = null
)

/**
 * 2026 floating tonal segmented control — replaces heavy Material 2 underlined TabRows
 * and `|` pipe separators with a serene pill track and elevated active capsule.
 */
@Composable
fun <T> ModernSegmentedBar(
    options: List<ModernSegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val useScrollableRow = options.size >= 6 || options.any { !it.badgeText.isNullOrBlank() }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.25f))
    ) {
        val rowModifier = if (useScrollableRow) {
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(4.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(4.dp)
        }
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(if (useScrollableRow) 4.dp else 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option.value == selected
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.surface else Color.Transparent,
                    animationSpec = tween(180),
                    label = "seg_bg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "seg_fg"
                )
                Surface(
                    onClick = { onSelect(option.value) },
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = containerColor,
                    shadowElevation = if (isSelected) 1.5.dp else 0.dp,
                    modifier = if (useScrollableRow) {
                        Modifier.widthIn(min = 54.dp)
                    } else {
                        Modifier.weight(1f)
                    }
                ) {
                    val innerPadModifier = if (useScrollableRow) {
                        Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (options.size >= 5) 3.dp else 6.dp, vertical = 8.dp)
                    }
                    Row(
                        modifier = innerPadModifier,
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = if (isSelected) colorScheme.primary else contentColor,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(14.dp)
                            )
                        }
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!option.badgeText.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 5.dp)
                                    .clip(RoundedCornerShape(SharkScale.RadiusXS))
                                    .background(colorScheme.tertiaryContainer)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.badgeText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colorScheme.onTertiaryContainer,
                                    lineHeight = 14.sp
                                )
                            }
                        } else if (option.badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 5.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primary)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (option.badgeCount > 99) "99+" else option.badgeCount.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimary,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Calm borderless tonal search bar (Apple Notes / Craft / Linear style) —
 * eliminates heavy box outlines while staying crystal-clear across all 13 Light & Dark themes.
 */
@Composable
fun ModernSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(15.dp),
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    cursorBrush = SolidColor(colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(SharkScale.MinTouchTarget)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHighest)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onQueryChange("") }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Temizle",
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
