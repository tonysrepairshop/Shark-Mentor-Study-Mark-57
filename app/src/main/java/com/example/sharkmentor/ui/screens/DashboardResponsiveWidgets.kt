package com.example.sharkmentor.ui.screens

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.audio.MusicPlaybackState
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.audio.MusicPlayerSkin
import com.example.sharkmentor.core.audio.ZenAudioManager
import com.example.sharkmentor.core.audio.ZenSound
import com.example.sharkmentor.core.calendar.DeviceCalendarEvent
import com.example.sharkmentor.core.calendar.SharkCalendarManager
import com.example.sharkmentor.data.dashboard.WidgetLayoutTier
import com.example.sharkmentor.data.topbar.TopBarPreferences
import com.example.sharkmentor.ui.components.ThemedMusicPlayerPage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DEFAULT_MOTIVATION_QUOTES = listOf(
    "Disiplin, anlık hevesten daha güçlüdür; bugün attığın her adım yarınki sıralamanı yazar.",
    "Zorlandığın konu, seni rakiplerinden ayıracak en büyük fırsattır.",
    "Mükemmel anı bekleme; şu an 25 dakikalık temiz bir odak başlat.",
    "Hatalarından korkma — 1-3-7 tekrarında her yanlış bir nete dönüşür.",
    "Küçük ama kesintisiz tekrarlar, son gece yapılan maratonları her zaman yener.",
    "Sadece dünkü kendinden bir adım önde olman yeterli."
)

/**
 * Unbreakable micro-square (1×1) and narrow-tall (1×2+) responsive tile primitive.
 * Guarantees crisp typography, centered proportions, and zero clipped text/shapes at tiny grid spans.
 */
@Composable
internal fun ResponsiveMicroTile(
    tier: WidgetLayoutTier,
    icon: ImageVector,
    primaryMetric: String,
    label: String,
    accent: Color,
    highlighted: Boolean = false,
    secondaryHint: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val corner = if (tier == WidgetLayoutTier.MICRO_1X1) 18.dp else 20.dp
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = if (highlighted) accent.copy(alpha = 0.14f) else colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(
            width = if (highlighted) 0.9.dp else 0.5.dp,
            color = if (highlighted) accent.copy(alpha = 0.42f) else colorScheme.outlineVariant.copy(alpha = 0.28f)
        ),
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(if (tier == WidgetLayoutTier.MICRO_1X1) 28.dp else 34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(if (tier == WidgetLayoutTier.MICRO_1X1) 16.dp else 19.dp)
                    )
                }
            }
            Spacer(Modifier.height(if (tier == WidgetLayoutTier.MICRO_1X1) 4.dp else 8.dp))
            Text(
                text = primaryMetric,
                fontSize = if (tier == WidgetLayoutTier.MICRO_1X1) 12.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (tier == WidgetLayoutTier.NARROW_TALL && !secondaryHint.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusPill),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = secondaryHint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Unbreakable single-row horizontal strip (2×1, 3×1, 4×1) that never overflows vertically.
 */
@Composable
internal fun ResponsiveSlimStrip(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    highlighted: Boolean = false,
    trailingBadge: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(SharkScale.RadiusXL),
        color = if (highlighted) accent.copy(alpha = 0.13f) else colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(
            width = if (highlighted) 0.9.dp else 0.5.dp,
            color = if (highlighted) accent.copy(alpha = 0.40f) else colorScheme.outlineVariant.copy(alpha = 0.28f)
        ),
        modifier = modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!trailingBadge.isNullOrBlank()) {
                Surface(
                    onClick = onTrailingClick ?: onClick,
                    shape = RoundedCornerShape(SharkScale.RadiusPill),
                    color = if (onTrailingClick != null) accent else accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = trailingBadge,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (onTrailingClick != null) colorScheme.onPrimary else accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Mark 84 Full-Featured Music Player Widget (`MUSIC_PLAYER`):
 * Exposes 100% of Shark Music Player features directly on the Study Board:
 * - Track artwork, title, artist, play/pause, previous/next, live progress & scrubbing
 * - All skins (Vinyl/Cassette/Modern), Theme Sync, Queue & Zen Ambient Sounds
 * - Embeds the complete [ThemedMusicPlayerPage] inline at 3×3+ / 4×3+ sizes and opens the
 *   full studio player sheet with 1 tap at smaller sizes (1×1, 2×1, 2×2, 4×2).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FullMusicPlayerWidgetCard(
    colSpan: Int,
    rowSpan: Int,
    playbackState: MusicPlaybackState,
    selectedSkin: MusicPlayerSkin,
    activeZenSound: ZenSound,
    onSelectSkin: (MusicPlayerSkin) -> Unit,
    onToggleZenSound: (ZenSound) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    var showFullPlayerSheet by remember { mutableStateOf(false) }

    val trackTitle = playbackState.title.ifBlank {
        if (activeZenSound != ZenSound.NONE) activeZenSound.displayName else "Müzik Çalar"
    }
    val trackArtist = playbackState.artist.ifBlank {
        if (playbackState.hasActiveSession) playbackState.sourceLabel.ifBlank { "Bağlı Oynatıcı" }
        else if (activeZenSound != ZenSound.NONE) "Odak Ambiyansı"
        else "Spotify • YT Music • Zen"
    }
    val isPlaying = playbackState.isPlaying || activeZenSound != ZenSound.NONE

    if (showFullPlayerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFullPlayerSheet = false },
            sheetState = sheetState,
            containerColor = colorScheme.surface
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .navigationBarsPadding()
            ) {
                ThemedMusicPlayerPage(
                    playbackState = playbackState,
                    selectedSkin = selectedSkin,
                    onSelectSkin = onSelectSkin,
                    onSlideToDesk = { showFullPlayerSheet = false },
                    compactMode = false,
                    showSlideToDeskHint = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthDp = maxWidth.value
        val heightDp = maxHeight.value
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, widthDp, heightDp)
        val canEmbedFullPage = widthDp >= 255f && heightDp >= 245f

        when {
            canEmbedFullPage -> {
                // Full inline ThemedMusicPlayerPage (spinning vinyl/cassette, scrub, skins, queue, Zen sounds!)
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.6.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    ThemedMusicPlayerPage(
                        playbackState = playbackState,
                        selectedSkin = selectedSkin,
                        onSelectSkin = onSelectSkin,
                        onSlideToDesk = { showFullPlayerSheet = true },
                        compactMode = heightDp < 360f,
                        showSlideToDeskHint = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            tier == WidgetLayoutTier.MICRO_1X1 -> {
                Surface(
                    onClick = {
                        if (playbackState.hasActiveSession) {
                            MusicPlayerHub.togglePlayPause(context)
                        } else {
                            showFullPlayerSheet = true
                        }
                    },
                    shape = RoundedCornerShape(SharkScale.RadiusLG),
                    color = if (isPlaying) colorScheme.primaryContainer.copy(alpha = 0.55f) else colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(
                        width = if (isPlaying) 1.dp else 0.5.dp,
                        color = if (isPlaying) colorScheme.primary.copy(alpha = 0.5f) else colorScheme.outlineVariant.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val art = playbackState.artwork
                        if (art != null) {
                            Image(
                                bitmap = art.asImageBitmap(),
                                contentDescription = trackTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.42f))
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (art != null) Color.White.copy(alpha = 0.9f) else colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Oynat/Duraklat",
                                        tint = if (art != null) Color.Black else colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = trackTitle,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (art != null) Color.White else colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            tier == WidgetLayoutTier.NARROW_TALL -> {
                Surface(
                    onClick = { showFullPlayerSheet = true },
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(0.6.dp, colorScheme.primary.copy(alpha = if (isPlaying) 0.45f else 0.22f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(SharkScale.RadiusMD))
                                .background(colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val art = playbackState.artwork
                            if (art != null) {
                                Image(
                                    bitmap = art.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.MusicNote, null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Text(
                            text = trackTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (playbackState.hasActiveSession) MusicPlayerHub.togglePlayPause(context)
                                    else showFullPlayerSheet = true
                                },
                                shape = CircleShape,
                                color = colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = sharkHapticClick({ MusicPlayerHub.skipNext(context) }),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Rounded.SkipNext, null, tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            tier == WidgetLayoutTier.SLIM_STRIP -> {
                Surface(
                    onClick = { showFullPlayerSheet = true },
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(0.6.dp, if (isPlaying) colorScheme.primary.copy(alpha = 0.42f) else colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val art = playbackState.artwork
                            if (art != null) {
                                Image(
                                    bitmap = art.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.MusicNote, null, tint = colorScheme.primary, modifier = Modifier.size(19.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = trackTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = trackArtist,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (widthDp >= 220f) {
                            IconButton(
                                onClick = sharkHapticClick({ MusicPlayerHub.skipPrevious(context) }),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, null, tint = colorScheme.onSurface, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            onClick = {
                                if (playbackState.hasActiveSession) MusicPlayerHub.togglePlayPause(context)
                                else showFullPlayerSheet = true
                            },
                            shape = CircleShape,
                            color = colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Oynat/Duraklat",
                                    tint = colorScheme.onPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (widthDp >= 220f) {
                            IconButton(
                                onClick = sharkHapticClick({ MusicPlayerHub.skipNext(context) }),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.SkipNext, null, tint = colorScheme.onSurface, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            else -> {
                // COMPACT_2X2 & EXPANDED (3×2, 4×2): Full controls + Skin switcher + Zen sound + Open full studio player
                val progressFraction = if (playbackState.durationMs > 0L) {
                    (playbackState.estimateCurrentPositionMs().toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Surface(
                    onClick = { showFullPlayerSheet = true },
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(0.6.dp, if (isPlaying) colorScheme.primary.copy(alpha = 0.42f) else colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        colorScheme.primaryContainer.copy(alpha = 0.22f),
                                        colorScheme.surfaceContainerLow
                                    )
                                )
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (tier == WidgetLayoutTier.COMPACT_2X2) 40.dp else 48.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                val art = playbackState.artwork
                                if (art != null) {
                                    Image(
                                        bitmap = art.asImageBitmap(),
                                        contentDescription = trackTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.MusicNote, null, tint = colorScheme.primary, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = trackTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = trackArtist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = { showFullPlayerSheet = true },
                                shape = CircleShape,
                                color = colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.OpenInFull, contentDescription = "Tam Oynatıcı", tint = colorScheme.primary, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        if (playbackState.durationMs > 0L) {
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = colorScheme.primary,
                                trackColor = colorScheme.outlineVariant.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(SharkScale.RadiusPill))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = sharkHapticClick({ MusicPlayerHub.skipPrevious(context) }),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.SkipPrevious, null, tint = colorScheme.onSurface, modifier = Modifier.size(19.dp))
                                }
                                Surface(
                                    onClick = {
                                        if (playbackState.hasActiveSession) MusicPlayerHub.togglePlayPause(context)
                                        else showFullPlayerSheet = true
                                    },
                                    shape = CircleShape,
                                    color = colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "Oynat/Duraklat",
                                            tint = colorScheme.onPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = sharkHapticClick({ MusicPlayerHub.skipNext(context) }),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.SkipNext, null, tint = colorScheme.onSurface, modifier = Modifier.size(19.dp))
                                }
                            }

                            if (tier == WidgetLayoutTier.EXPANDED) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    // Cycle skin directly on widget
                                    Surface(
                                        onClick = {
                                            val all = MusicPlayerSkin.entries
                                            val next = all[(all.indexOf(selectedSkin) + 1) % all.size]
                                            onSelectSkin(next)
                                        },
                                        shape = RoundedCornerShape(SharkScale.RadiusPill),
                                        color = colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = selectedSkin.displayTitle.substringBefore(" "),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    // Quick Zen ambient toggle
                                    Surface(
                                        onClick = {
                                            val nextSound = if (activeZenSound == ZenSound.NONE) ZenSound.RAIN else ZenSound.NONE
                                            onToggleZenSound(nextSound)
                                        },
                                        shape = RoundedCornerShape(SharkScale.RadiusPill),
                                        color = if (activeZenSound != ZenSound.NONE) colorScheme.primary.copy(alpha = 0.16f) else colorScheme.surfaceContainerHigh
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.GraphicEq,
                                                null,
                                                tint = if (activeZenSound != ZenSound.NONE) colorScheme.primary else colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (activeZenSound != ZenSound.NONE) activeZenSound.displayName.substringBefore(" ") else "Zen",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (activeZenSound != ZenSound.NONE) colorScheme.primary else colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mark 84 Motivation Quote Widget (`MOTIVATION_QUOTE`):
 * Connects directly to [TopBarPreferences] AI quotes & rotating daily motivations, with built-in
 * topic picker (AI quote generator) and 1-tap next quote rotation across all 5 responsive sizes.
 */
@Composable
internal fun MotivationQuoteWidgetCard(
    colSpan: Int,
    rowSpan: Int,
    onLaunchSharkAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val topBarPrefs = remember(context) { TopBarPreferences.getInstance(context) }
    val topBarSettings by topBarPrefs.settings.collectAsStateWithLifecycle()

    val quotePool = remember(topBarSettings.aiQuotes, topBarSettings.customTexts) {
        val ai = topBarSettings.aiQuotes.map { it.trim() }.filter { it.isNotBlank() }
        val custom = topBarSettings.customTexts.map { it.trim() }.filter { it.isNotBlank() }
        when {
            ai.isNotEmpty() -> ai
            custom.isNotEmpty() -> custom
            else -> DEFAULT_MOTIVATION_QUOTES
        }
    }
    var quoteIndex by rememberSaveable { mutableIntStateOf(0) }
    val activeQuote = quotePool[quoteIndex % quotePool.size]
    val activeTopicLabel = topBarSettings.aiQuotesTopic.trim().ifBlank { "Günün Sözü" }

    // Gentle auto-rotation every 35 seconds
    LaunchedEffect(quotePool.size) {
        while (true) {
            delay(35_000L)
            quoteIndex = (quoteIndex + 1) % quotePool.size
        }
    }

    var showTopicDialog by remember { mutableStateOf(false) }
    var topicDraft by remember(topBarSettings.aiQuotesTopic) { mutableStateOf(topBarSettings.aiQuotesTopic) }
    var isFetchingQuotes by remember { mutableStateOf(false) }

    if (showTopicDialog) {
        AlertDialog(
            onDismissRequest = { if (!isFetchingQuotes) showTopicDialog = false },
            title = { Text(stringResource(R.string.hig_motivasyon_konusu_sec_6e67), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.hig_i_stedigin_bir_film_6296),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = topicDraft,
                        onValueChange = { topicDraft = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.hig_tema_karakter_0e97)) },
                        placeholder = { Text(stringResource(R.string.hig_orn_interstellar_veya_yks_0005)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isFetchingQuotes) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(stringResource(R.string.hig_sozler_getiriliyor_7336), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isFetchingQuotes && topicDraft.trim().isNotBlank(),
                    onClick = {
                        isFetchingQuotes = true
                        scope.launch {
                            val res = topBarPrefs.fetchMotivationalQuotes(topicDraft.trim())
                            isFetchingQuotes = false
                            res.onSuccess { list ->
                                quoteIndex = 0
                                showTopicDialog = false
                                Toast.makeText(context, "${list.size} motivasyon sözü güncellendi", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Sözler alınamadı", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.hig_sozleri_getir_a27b))
                }
            },
            dismissButton = {
                TextButton(enabled = !isFetchingQuotes, onClick = { showTopicDialog = false }) {
                    Text(stringResource(R.string.hig_kapat_4336))
                }
            }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, maxWidth.value, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = Icons.Rounded.FormatQuote,
                    primaryMetric = activeTopicLabel.take(10),
                    label = "Motivasyon",
                    accent = colorScheme.tertiary,
                    highlighted = true,
                    secondaryHint = "Değiştir ↻",
                    onClick = { quoteIndex = (quoteIndex + 1) % quotePool.size }
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                Surface(
                    onClick = { quoteIndex = (quoteIndex + 1) % quotePool.size },
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.tertiaryContainer.copy(alpha = 0.36f),
                    border = BorderStroke(0.6.dp, colorScheme.tertiary.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            color = colorScheme.tertiary.copy(alpha = 0.16f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.FormatQuote, null, tint = colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = "“$activeQuote”",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = sharkHapticClick({ showTopicDialog = true }),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Konu Seç", tint = colorScheme.tertiary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            else -> {
                Surface(
                    onClick = { quoteIndex = (quoteIndex + 1) % quotePool.size },
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.tertiaryContainer.copy(alpha = 0.36f),
                    border = BorderStroke(0.6.dp, colorScheme.tertiary.copy(alpha = 0.32f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusPill),
                                color = colorScheme.tertiary.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.FormatQuote, null, tint = colorScheme.tertiary, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = activeTopicLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.tertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = sharkHapticClick({ quoteIndex = (quoteIndex + 1) % quotePool.size }),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Sonraki Söz", tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = sharkHapticClick({ showTopicDialog = true }),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Konu Seç", tint = colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Text(
                            text = "“$activeQuote”",
                            style = if (tier == WidgetLayoutTier.EXPANDED) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                            maxLines = if (rowSpan >= 3) 5 else 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (tier == WidgetLayoutTier.EXPANDED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${(quoteIndex % quotePool.size) + 1} / ${quotePool.size}",
                                    fontSize = 12.sp,
                                    color = colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    onClick = onLaunchSharkAi,
                                    shape = RoundedCornerShape(SharkScale.RadiusPill),
                                    color = colorScheme.surface.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hig_shark_ai_a_sor_c5a8),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mark 85 Prominent Panel Calendar Spotlight Banner:
 * Always surfaces the student's live device calendar event (with bold date badge,
 * live timing chip `ŞİMDİ` / `25 dk sonra`, exact time range, location, and next event preview)
 * clearly right below the Logo + Hamburger row on the Panel screen.
 */
@Composable
internal fun PanelCalendarSpotlightBanner(
    todayEvents: List<DeviceCalendarEvent>,
    headlineEvent: DeviceCalendarEvent?,
    hasCalendarPermission: Boolean,
    pendingStudyTasksToday: Int,
    onOpenTodayCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    val dayNumber = remember(today) { today.dayOfMonth.toString() }
    val monthShort = remember(today) {
        today.format(DateTimeFormatter.ofPattern("MMM", Locale("tr", "TR"))).uppercase(Locale("tr", "TR"))
    }
    val weekdayShort = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEE", Locale("tr", "TR"))).uppercase(Locale("tr", "TR"))
    }
    val timingInfo = remember(headlineEvent) {
        headlineEvent?.let { SharkCalendarManager.describeEventTimingStatus(it) }
    }
    val isUrgentOrLive = timingInfo?.second == true
    val secondaryEvent = remember(todayEvents, headlineEvent) {
        todayEvents.firstOrNull { ev -> headlineEvent == null || ev.id != headlineEvent.id || ev.startMillis != headlineEvent.startMillis }
    }

    val containerBg = when {
        isUrgentOrLive -> colorScheme.primaryContainer.copy(alpha = 0.88f)
        headlineEvent != null -> colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
        else -> colorScheme.surfaceContainerLow.copy(alpha = 0.94f)
    }
    val borderColor = when {
        isUrgentOrLive -> colorScheme.primary.copy(alpha = 0.65f)
        headlineEvent != null -> colorScheme.primary.copy(alpha = 0.36f)
        else -> colorScheme.outlineVariant.copy(alpha = 0.38f)
    }

    Surface(
        onClick = onOpenTodayCalendar,
        shape = RoundedCornerShape(SharkScale.RadiusXXL),
        color = containerBg,
        border = BorderStroke(if (isUrgentOrLive) 1.3.dp else 0.9.dp, borderColor),
        shadowElevation = if (headlineEvent != null) 2.dp else 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bold Calendar Date Tile
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = colorScheme.primary,
                modifier = Modifier.size(width = 52.dp, height = 56.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = monthShort,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = colorScheme.onPrimary.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                    Text(
                        text = dayNumber,
                        fontSize = 21.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = weekdayShort,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimary.copy(alpha = 0.82f),
                        maxLines = 1
                    )
                }
            }

            // Center Event Headline & Time Range
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statusLabel = when {
                        timingInfo != null -> timingInfo.first
                        !hasCalendarPermission -> "TAKVİM BAĞLA"
                        else -> "BUGÜN"
                    }
                    Surface(
                        shape = RoundedCornerShape(SharkScale.RadiusPill),
                        color = if (isUrgentOrLive) colorScheme.primary else colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = statusLabel,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = if (isUrgentOrLive) colorScheme.onPrimary else colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                    if (headlineEvent != null) {
                        Text(
                            text = SharkCalendarManager.formatEventTimeRange(headlineEvent),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isUrgentOrLive) colorScheme.onPrimaryContainer else colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = when {
                        headlineEvent != null -> headlineEvent.title
                        !hasCalendarPermission -> "Cihaz takvimini bağla"
                        pendingStudyTasksToday > 0 -> "Takvim boş • Bugün $pendingStudyTasksToday plan görevi var"
                        else -> "Bugün takviminde kayıtlı etkinlik yok"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isUrgentOrLive) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val footerMeta = when {
                    headlineEvent != null && headlineEvent.location.isNotBlank() ->
                        "${headlineEvent.location}" + if (secondaryEvent != null) " • Sonraki: ${secondaryEvent.title}" else ""
                    secondaryEvent != null -> {
                        val more = if (todayEvents.size > 2) " (+${todayEvents.size - 2})" else ""
                        "Sonraki: ${SharkCalendarManager.formatEventTimeRange(secondaryEvent)} ${secondaryEvent.title}$more"
                    }
                    headlineEvent != null && headlineEvent.calendarName.isNotBlank() ->
                        "${headlineEvent.calendarName} • Detay için dokun"
                    !hasCalendarPermission ->
                        "Ders, sınav ve randevuların panelde canlı görünsün"
                    else ->
                        "Günün tüm programını ve planlarını görmek için dokun"
                }
                Text(
                    text = footerMeta,
                    fontSize = 12.sp,
                    color = if (isUrgentOrLive) colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Right Count Badge & Arrow
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (todayEvents.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(SharkScale.RadiusPill),
                        color = colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = stringResource(R.string.hig_f_is_7ef2, todayEvents.size),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.Event,
                    contentDescription = "Takvimi Aç",
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Mark 84/85 Bugün & Takvim Widget (`TODAY_CALENDAR`):
 * High-contrast live calendar card showing today's date, timing status, and bordered event rows.
 */
@Composable
internal fun TodayCalendarWidgetCard(
    colSpan: Int,
    rowSpan: Int,
    todayEvents: List<DeviceCalendarEvent>,
    headlineEvent: DeviceCalendarEvent?,
    hasPermission: Boolean,
    onOpenCalendarSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    val dayNumber = remember(today) { today.dayOfMonth.toString() }
    val monthShort = remember(today) {
        today.format(DateTimeFormatter.ofPattern("MMM", Locale("tr", "TR")))
    }
    val dateHeader = remember(today) {
        today.format(DateTimeFormatter.ofPattern("d MMMM EEEE", Locale("tr", "TR")))
    }
    val headlineTiming = remember(headlineEvent) {
        headlineEvent?.let { SharkCalendarManager.describeEventTimingStatus(it) }
    }
    val subtitleText = remember(headlineEvent, todayEvents.size, hasPermission) {
        when {
            headlineEvent != null -> {
                val range = SharkCalendarManager.formatEventTimeRange(headlineEvent)
                val extra = if (todayEvents.size > 1) " (+${todayEvents.size - 1})" else ""
                "$range • ${headlineEvent.title}$extra"
            }
            hasPermission -> "Bugün takvim boş • Planını incele"
            else -> "Takvimini bağla • Bugünü gör"
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, maxWidth.value, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = Icons.Rounded.Event,
                    primaryMetric = "$dayNumber $monthShort",
                    label = if (headlineEvent != null) headlineEvent.title else "Bugün",
                    accent = colorScheme.primary,
                    highlighted = headlineEvent != null,
                    secondaryHint = headlineTiming?.first
                        ?: if (todayEvents.isNotEmpty()) "${todayEvents.size} iş" else "Takvim",
                    onClick = onOpenCalendarSheet
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                ResponsiveSlimStrip(
                    icon = Icons.Rounded.Event,
                    title = if (headlineEvent != null) headlineEvent.title else "Bugün • $dayNumber $monthShort",
                    subtitle = if (headlineEvent != null) {
                        val badge = headlineTiming?.first?.let { "$it • " }.orEmpty()
                        "$badge${SharkCalendarManager.formatEventTimeRange(headlineEvent)}"
                    } else subtitleText,
                    accent = colorScheme.primary,
                    highlighted = headlineEvent != null,
                    trailingBadge = if (todayEvents.isNotEmpty()) "${todayEvents.size} iş" else "Aç",
                    onClick = onOpenCalendarSheet
                )
            }

            else -> {
                Surface(
                    onClick = onOpenCalendarSheet,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.36f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = dayNumber,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onPrimary
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.hig_takvim_bugun_860c),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = dateHeader,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusPill),
                                color = if (headlineTiming?.second == true) colorScheme.primary else colorScheme.primary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = headlineTiming?.first
                                        ?: if (todayEvents.isNotEmpty()) "${todayEvents.size} etkinlik" else "Takvim",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (headlineTiming?.second == true) colorScheme.onPrimary else colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (todayEvents.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                color = colorScheme.surface.copy(alpha = 0.72f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                todayEvents.take(if (rowSpan >= 3) 4 else 2).forEachIndexed { idx, ev ->
                                    val isHeadline = headlineEvent != null && ev.id == headlineEvent.id && ev.startMillis == headlineEvent.startMillis
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = if (isHeadline) colorScheme.primaryContainer.copy(alpha = 0.75f) else colorScheme.surface.copy(alpha = 0.75f),
                                        border = BorderStroke(
                                            0.7.dp,
                                            if (isHeadline) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant.copy(alpha = 0.3f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(SharkScale.RadiusXS),
                                                color = if (isHeadline) colorScheme.primary else colorScheme.primary.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = SharkCalendarManager.formatEventTimeRange(ev),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isHeadline) colorScheme.onPrimary else colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = ev.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isHeadline || idx == 0) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isHeadline) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
