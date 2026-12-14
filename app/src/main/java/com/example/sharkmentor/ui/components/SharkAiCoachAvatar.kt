package com.example.sharkmentor.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.sharkmentor.R
import com.example.sharkmentor.ui.theme.SharkDesignTokens

/**
 * Refined circular/rounded Shark AI Coach emblem built from our studio-rendered
 * `ic_shark_ai_coach` artwork with a subtle 0.5dp Apple hairline border.
 */
@Composable
fun SharkAiCoachAvatar(
    size: Dp = 32.dp,
    shape: Shape = CircleShape,
    contentDescription: String? = "Shark AI Koç",
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = R.drawable.ic_shark_ai_coach),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(
                width = SharkDesignTokens.HairlineWidth,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                shape = shape,
            ),
    )
}
