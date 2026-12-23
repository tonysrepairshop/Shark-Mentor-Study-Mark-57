package com.example.sharkmentor.ui.components

import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.network.NetworkConnectivityMonitor

/**
 * Spotify tarzı altta ince, yüksek kontrastlı çevrimdışı durum şeridi.
 * Bağlantı geldiğinde otomatik olarak kapanır.
 */
@Composable
fun OfflineSyncPill(
    modifier: Modifier = Modifier,
    applyNavBarInset: Boolean = false,
) {
    val online by NetworkConnectivityMonitor.isOnline.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme
    val barBg = colorScheme.inverseSurface
    val barFg = colorScheme.inverseOnSurface

    AnimatedVisibility(
        visible = !online,
        enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
    ) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(barBg)
                .then(
                    if (applyNavBarInset) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(colorScheme.primary, CircleShape)
            )
            Text(
                text = stringResource(R.string.hig_cevrimdisi_baglaninca_esitleni_4e4f),
                color = barFg,
                fontSize = 12.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}
