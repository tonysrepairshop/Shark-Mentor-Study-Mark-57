package com.example.sharkmentor.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.network.NetworkConnectivityMonitor

/** Çevrimdışıyken tek satırlık sakin bir bilgi; bağlanınca kendiliğinden kaybolur. */
@Composable
fun OfflineSyncPill(modifier: Modifier = Modifier) {
    val online by NetworkConnectivityMonitor.isOnline.collectAsStateWithLifecycle()
    AnimatedVisibility(visible = !online) {
        Box(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "Çevrimdışı · Bağlanınca eşitlenir",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
