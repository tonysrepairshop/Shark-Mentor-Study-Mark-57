package com.example.sharkmentor.ui.screens
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharkmentor.core.ai.SharkTokenQuotaManager
import com.example.sharkmentor.core.audio.MusicPlaybackState
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.audio.MusicPlayerSkin
import com.example.sharkmentor.core.audio.ZenAudioManager
import com.example.sharkmentor.core.audio.ZenSound
import com.example.sharkmentor.core.calendar.DeviceCalendarEvent
import com.example.sharkmentor.core.calendar.SharkCalendarManager
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.core.dashboard.HomeDashboardEngine
import com.example.sharkmentor.core.dashboard.HomeDashboardSnapshot
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.timer.TimerState
import com.example.sharkmentor.core.util.TimeUtils
import com.example.sharkmentor.data.dashboard.DashboardBoardSurface
import com.example.sharkmentor.data.dashboard.DashboardLayoutPreferences
import com.example.sharkmentor.data.dashboard.DashboardWidgetPlacement
import com.example.sharkmentor.data.dashboard.DashboardWidgetSize
import com.example.sharkmentor.data.dashboard.DashboardWidgetType
import com.example.sharkmentor.data.dashboard.GridBoardLayoutEngine
import com.example.sharkmentor.data.dashboard.WidgetLayoutTier
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.StudyTaskEntity
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.example.sharkmentor.data.repository.StreakRepository
import com.example.sharkmentor.data.weather.WeatherSettings
import com.example.sharkmentor.data.weather.WeatherUiState
import com.example.sharkmentor.domain.engine.DailyFocusEngine
import com.example.sharkmentor.ui.SharkMentorBranding
import com.example.sharkmentor.ui.coaching.DailyGoalConfigDialog
import com.example.sharkmentor.ui.components.TodayCalendarSheet
import com.example.sharkmentor.ui.components.weatherIconForCode
import com.example.sharkmentor.ui.navigation.DashboardEditBusAction
import com.example.sharkmentor.ui.navigation.PendingDashboardEditBus
import com.example.sharkmentor.ui.navigation.Screen
import com.example.sharkmentor.ui.navigation.SmartNavigationResolver
import com.example.sharkmentor.ui.viewmodel.TimerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// Mark 89 Refactor: Extracted Study OS widget cards from DashboardScreen.kt for modular maintainability

@Composable
internal fun NextCoachingTaskWidgetCard(
    size: DashboardWidgetSize,
    colSpan: Int,
    rowSpan: Int,
    nextTask: StudyTaskEntity?,
    targetTitle: String,
    onStartTask: () -> Unit,
    onOpenRoadmap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val titleText = if (nextTask != null) {
        buildString {
            append(nextTask.subject.trim().ifBlank { "Etüt Görevi" })
            if (nextTask.topic.isNotBlank()) append(" • ${nextTask.topic.trim()}")
        }
    } else {
        "Koçluk Görevleri Tamam!"
    }
    val subtitleText = if (nextTask != null) {
        buildString {
            if (nextTask.time.isNotBlank()) append(nextTask.time.trim()) else append("Sıradaki Görev")
            if (nextTask.goal.isNotBlank()) append(" • ${nextTask.goal.trim()}")
        }
    } else {
        targetTitle.ifBlank { "Yeni koçluk adımını görmek için yol haritasını aç." }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, maxWidth.value, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = Icons.Rounded.Flag,
                    primaryMetric = nextTask?.subject?.trim()?.ifBlank { "Görev" }?.take(9) ?: "Tamam",
                    label = "Sıradaki",
                    accent = colorScheme.primary,
                    highlighted = nextTask != null,
                    secondaryHint = "Başla ▶",
                    onClick = onStartTask
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                ResponsiveSlimStrip(
                    icon = Icons.Rounded.PlayArrow,
                    title = titleText,
                    subtitle = subtitleText,
                    accent = colorScheme.primary,
                    highlighted = true,
                    trailingBadge = if (nextTask != null) "Başla" else "Aç",
                    onTrailingClick = onStartTask,
                    onClick = onStartTask
                )
            }

            else -> {
                Surface(
                    onClick = onStartTask,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.primaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(0.8.dp, colorScheme.primary.copy(alpha = 0.34f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(13.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusPill),
                                color = colorScheme.primary.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Flag, null, tint = colorScheme.primary, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = stringResource(R.string.hig_siradaki_gorev_9ebe),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (tier == WidgetLayoutTier.EXPANDED) {
                                Surface(
                                    onClick = onOpenRoadmap,
                                    shape = RoundedCornerShape(SharkScale.RadiusPill),
                                    color = colorScheme.surface.copy(alpha = 0.8f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hig_yol_haritasi_9282),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = titleText,
                                style = if (tier == WidgetLayoutTier.EXPANDED) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = if (rowSpan >= 3) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onStartTask,
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (nextTask != null) "Başla" else "Yol Haritası",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CoachingRoadmapWidgetCard(
    size: DashboardWidgetSize,
    colSpan: Int,
    rowSpan: Int,
    targetTitle: String,
    focusProgressPercent: Int,
    onOpenCoachingRoadmap: () -> Unit,
    onOpenTargets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, maxWidth.value, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = Icons.Rounded.Route,
                    primaryMetric = "%$focusProgressPercent",
                    label = "Koçluk",
                    accent = colorScheme.primary,
                    highlighted = false,
                    secondaryHint = "Yol Haritası",
                    onClick = onOpenCoachingRoadmap
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                ResponsiveSlimStrip(
                    icon = Icons.Rounded.Route,
                    title = "Koçluk Yol Haritası",
                    subtitle = "$targetTitle • Günlük odak %$focusProgressPercent",
                    accent = colorScheme.primary,
                    trailingBadge = "Aç",
                    onClick = onOpenCoachingRoadmap
                )
            }

            else -> {
                Surface(
                    onClick = onOpenCoachingRoadmap,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainer.copy(alpha = 0.95f),
                    border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (tier == WidgetLayoutTier.COMPACT_2X2) 12.dp else 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = colorScheme.primary.copy(alpha = 0.14f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Route, null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(SharkScale.RadiusPill),
                                    color = colorScheme.primary.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "%$focusProgressPercent",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.hig_kocluk_yolu_61d7),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.hig_f_adimlarini_ve_odak_ritmini_4925, targetTitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = if (rowSpan >= 3) 3 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (tier == WidgetLayoutTier.EXPANDED || rowSpan >= 3) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onOpenCoachingRoadmap,
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.hig_yol_haritasi_9282), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                                if (tier == WidgetLayoutTier.EXPANDED && rowSpan >= 3) {
                                    OutlinedButton(
                                        onClick = onOpenTargets,
                                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(stringResource(R.string.hig_hedefler_0168), style = MaterialTheme.typography.labelMedium, maxLines = 1)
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

@Composable
internal fun StickyNoteBoardCard(
    size: DashboardWidgetSize,
    colSpan: Int,
    rowSpan: Int,
    noteText: String,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, maxWidth.value, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = Icons.Rounded.PushPin,
                    primaryMetric = noteText.trim().take(8).ifBlank { "Not" },
                    label = "Tahta Notu",
                    accent = colorScheme.secondary,
                    highlighted = true,
                    secondaryHint = "Düzenle",
                    onClick = onEdit
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                Surface(
                    onClick = onEdit,
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.secondaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(0.5.dp, colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.PushPin, null, tint = colorScheme.secondary, modifier = Modifier.size(17.dp))
                        Text(
                            text = noteText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.Edit, contentDescription = "Düzenle", tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(15.dp))
                    }
                }
            }

            else -> {
                Surface(
                    onClick = onEdit,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.secondaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(0.5.dp, colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.PushPin, null, tint = colorScheme.secondary, modifier = Modifier.size(15.dp))
                                Text(stringResource(R.string.hig_tahta_notu_5fcd), style = MaterialTheme.typography.labelMedium, color = colorScheme.secondary)
                            }
                            Icon(Icons.Rounded.Edit, null, tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = noteText,
                            style = if (rowSpan >= 3) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface,
                            maxLines = (rowSpan * 2).coerceIn(3, 9),
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WeatherAmbienceBoardCard(
    size: DashboardWidgetSize,
    colSpan: Int,
    rowSpan: Int,
    weatherState: WeatherUiState,
    formattedTemp: String,
    activeZenSound: ZenSound,
    onWeatherClick: () -> Unit,
    onToggleSound: (ZenSound) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val quickSounds = remember { listOf(ZenSound.RAIN, ZenSound.CAFE, ZenSound.FIRE) }
    val wIcon = weatherIconForCode(weatherState.currentWeatherCode)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cardWidthDp = maxWidth.value
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, cardWidthDp, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = wIcon,
                    primaryMetric = formattedTemp,
                    label = weatherState.city.ifBlank { "Hava" },
                    accent = colorScheme.primary,
                    highlighted = activeZenSound != ZenSound.NONE,
                    secondaryHint = if (activeZenSound != ZenSound.NONE) activeZenSound.displayName.substringBefore(" ") else "Ambiyans",
                    onClick = onWeatherClick
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                Surface(
                    onClick = onWeatherClick,
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(wIcon, null, tint = colorScheme.primary, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formattedTemp,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = weatherState.city.ifBlank { "Canlı Hava" },
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (cardWidthDp >= 210f) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                quickSounds.take(2).forEach { sound ->
                                    val isPlaying = activeZenSound == sound
                                    Surface(
                                        onClick = { onToggleSound(sound) },
                                        shape = RoundedCornerShape(SharkScale.RadiusSM),
                                        color = if (isPlaying) colorScheme.primary else colorScheme.surface
                                    ) {
                                        Text(
                                            text = sound.displayName.substringBefore(" "),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isPlaying) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Surface(
                    onClick = onWeatherClick,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.30f)),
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(wIcon, null, tint = colorScheme.primary, modifier = Modifier.size(22.dp))
                                Column {
                                    Text(formattedTemp, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colorScheme.onSurface, maxLines = 1)
                                    if (weatherState.city.isNotBlank()) {
                                        Text(weatherState.city, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (activeZenSound != ZenSound.NONE) {
                                Surface(shape = RoundedCornerShape(SharkScale.RadiusPill), color = colorScheme.primary.copy(alpha = 0.14f)) {
                                    Text(
                                        text = activeZenSound.displayName.substringBefore(" "),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickSounds.forEach { sound ->
                                val isPlaying = activeZenSound == sound
                                Surface(
                                    onClick = { onToggleSound(sound) },
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = if (isPlaying) colorScheme.primary else colorScheme.surface
                                ) {
                                    Text(
                                        text = sound.displayName.substringBefore(" "),
                                        fontSize = 12.sp,
                                        fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isPlaying) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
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

@Composable
internal fun HeroFocusWidgetCard(
    size: DashboardWidgetSize,
    colSpan: Int,
    rowSpan: Int,
    snapshot: HomeDashboardSnapshot,
    onEditDailyGoal: () -> Unit,
    onOpenStreakDialog: () -> Unit,
    onOpenFocusDesk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.focusProgressFraction,
        animationSpec = tween(600),
        label = "hero_widget_ring"
    )
    val compactDone = HomeDashboardEngine.formatDurationCompact(snapshot.todayFocusMinutes)
    val compactTarget = HomeDashboardEngine.formatDurationCompact(snapshot.todayTargetMinutes)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, maxWidth.value, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = Icons.Rounded.WaterDrop,
                    primaryMetric = "%${snapshot.focusProgressPercent}",
                    label = "${snapshot.streakDays}g • $compactDone",
                    accent = colorScheme.primary,
                    highlighted = snapshot.focusProgressPercent >= 100,
                    secondaryHint = "$compactDone/$compactTarget",
                    onClick = onOpenStreakDialog
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                Surface(
                    onClick = onOpenFocusDesk,
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        colorScheme.primaryContainer.copy(alpha = 0.30f),
                                        colorScheme.surfaceContainer.copy(alpha = 0.96f)
                                    )
                                )
                            )
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = snapshot.greetingTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.hig_f_g_seri_99f1, compactDone, compactTarget, snapshot.streakDays),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            onClick = onEditDailyGoal,
                            shape = RoundedCornerShape(SharkScale.RadiusPill),
                            color = colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "%${snapshot.focusProgressPercent}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            WidgetLayoutTier.COMPACT_2X2 -> {
                Surface(
                    onClick = onOpenFocusDesk,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        colorScheme.primaryContainer.copy(alpha = 0.32f),
                                        colorScheme.surfaceContainer.copy(alpha = 0.96f)
                                    )
                                )
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onOpenStreakDialog,
                                shape = RoundedCornerShape(SharkScale.RadiusPill),
                                color = colorScheme.primary.copy(alpha = 0.13f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.WaterDrop, null, tint = colorScheme.primary, modifier = Modifier.size(11.dp))
                                    Text(stringResource(R.string.hig_f_g_5f3e, snapshot.streakDays), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorScheme.primary)
                                }
                            }
                            Text(
                                text = "%${snapshot.focusProgressPercent}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = compactDone,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = stringResource(R.string.hig_f_hedef_539b, compactTarget),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = colorScheme.primary,
                            trackColor = colorScheme.outlineVariant.copy(alpha = 0.28f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(SharkScale.RadiusPill))
                        )
                    }
                }
            }

            WidgetLayoutTier.EXPANDED -> {
                Surface(
                    onClick = onOpenFocusDesk,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        colorScheme.primaryContainer.copy(alpha = 0.34f),
                                        colorScheme.surfaceContainer.copy(alpha = 0.96f)
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Surface(
                                    onClick = onOpenStreakDialog,
                                    shape = RoundedCornerShape(SharkScale.RadiusPill),
                                    color = colorScheme.primary.copy(alpha = 0.13f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.WaterDrop, null, tint = colorScheme.primary, modifier = Modifier.size(12.dp))
                                        Text(stringResource(R.string.hig_f_gun_seri_4d0e, snapshot.streakDays), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.primary)
                                    }
                                }
                                Text(
                                    text = snapshot.greetingTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = snapshot.greetingSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onEditDailyGoal),
                                contentAlignment = Alignment.Center
                            ) {
                                val trackColor = colorScheme.outlineVariant.copy(alpha = 0.30f)
                                val progressColor = colorScheme.primary
                                Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = progressColor,
                                        startAngle = -90f,
                                        sweepAngle = (360f * animatedProgress).coerceAtLeast(if (snapshot.todayFocusMinutes > 0) 14f else 0f),
                                        useCenter = false,
                                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(compactDone, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                                    Text("/ $compactTarget", fontSize = 12.sp, color = colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (rowSpan >= 3) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onOpenFocusDesk,
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Timer, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.hig_odak_masasi_0bc2), style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = onEditDailyGoal,
                                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                                ) {
                                    Text(stringResource(R.string.hig_hedef_959b), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmbeddedLiveTimerWidgetCard(
    size: DashboardWidgetSize,
    colSpan: Int,
    rowSpan: Int,
    timerState: TimerState,
    selectedMode: TimerMode,
    isTimerActiveNow: Boolean,
    onSelectMode: (TimerMode) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onOpenFullDesk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val displayMode = if (isTimerActiveNow) timerState.currentMode else selectedMode
    val displayMillis = if (isTimerActiveNow) timerState.displayMillis else selectedMode.initialMillis
    val formattedClock = TimeUtils.formatAdaptiveTime(displayMillis)
    val isFocusing = timerState.timerPhase == TimerPhase.FOCUSING
    val isPaused = timerState.timerPhase == TimerPhase.PAUSED
    val modeChoices = remember { listOf(TimerMode.STOPWATCH, TimerMode.POMODORO, TimerMode.BLOCK_90) }
    val primaryAction: () -> Unit = {
        when {
            isFocusing -> onPause()
            isPaused -> onResume()
            else -> onStart()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cardWidthDp = maxWidth.value
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, cardWidthDp, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = if (isFocusing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    primaryMetric = formattedClock,
                    label = if (isFocusing) "Duraklat" else displayMode.displayName.take(8),
                    accent = colorScheme.primary,
                    highlighted = isFocusing,
                    secondaryHint = if (isTimerActiveNow) "Aktif" else "Başlat",
                    onClick = primaryAction
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(
                        width = if (isFocusing) 1.dp else 0.5.dp,
                        color = if (isFocusing) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Timer, null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = formattedClock,
                                    fontSize = if (cardWidthDp < 220f) 16.sp else 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = displayMode.displayName,
                                    fontSize = 9.5.sp,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = primaryAction,
                                shape = CircleShape,
                                color = colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isFocusing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Başlat/Duraklat",
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (isTimerActiveNow && cardWidthDp >= 200f) {
                                Surface(
                                    onClick = onReset,
                                    shape = CircleShape,
                                    color = colorScheme.errorContainer,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Bitir", tint = colorScheme.onErrorContainer, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            WidgetLayoutTier.COMPACT_2X2 -> {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(
                        width = if (isFocusing) 1.dp else 0.5.dp,
                        color = if (isFocusing) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Timer, null, tint = colorScheme.primary, modifier = Modifier.size(17.dp))
                            Text(
                                text = displayMode.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = formattedClock,
                            fontSize = if (rowSpan >= 3) 24.sp else 21.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (rowSpan >= 3 && !isTimerActiveNow) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                modeChoices.forEach { m ->
                                    val selected = selectedMode == m
                                    Surface(
                                        onClick = { onSelectMode(m) },
                                        shape = RoundedCornerShape(SharkScale.RadiusSM),
                                        color = if (selected) colorScheme.primary.copy(alpha = 0.14f) else colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = m.displayName.take(4),
                                            fontSize = 9.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = primaryAction,
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(if (isFocusing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = when {
                                        isFocusing -> "Duraklat"
                                        isPaused -> "Devam"
                                        else -> "Başlat"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            if (isTimerActiveNow) {
                                Surface(
                                    onClick = onReset,
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = colorScheme.errorContainer
                                ) {
                                    Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Bitir", tint = colorScheme.onErrorContainer, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            WidgetLayoutTier.EXPANDED -> {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(
                        width = if (isFocusing) 1.dp else 0.5.dp,
                        color = if (isFocusing) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.primary.copy(alpha = 0.12f),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Timer, null, tint = colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(stringResource(R.string.hig_canli_odak_sayaci_921e), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                            }
                            TextButton(
                                onClick = onOpenFullDesk,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(stringResource(R.string.hig_tam_masa_061f), style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (!isTimerActiveNow) {
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.8f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    modeChoices.forEach { m ->
                                        val selected = selectedMode == m
                                        Surface(
                                            onClick = { onSelectMode(m) },
                                            shape = RoundedCornerShape(11.dp),
                                            color = if (selected) colorScheme.surface else Color.Transparent,
                                            shadowElevation = if (selected) 1.dp else 0.dp,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = m.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formattedClock,
                                    fontSize = if (rowSpan >= 3) 36.sp else 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = colorScheme.onSurface,
                                    maxLines = 1
                                )
                                if (isTimerActiveNow && timerState.activeSubject.isNotBlank()) {
                                    Text(
                                        text = "${displayMode.displayName} • ${timerState.activeSubject}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = primaryAction,
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Icon(if (isFocusing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = when {
                                            isFocusing -> "Duraklat"
                                            isPaused -> "Devam"
                                            else -> "Başlat"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                if (isTimerActiveNow) {
                                    Surface(
                                        onClick = onReset,
                                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                                        color = colorScheme.errorContainer
                                    ) {
                                        Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Stop, contentDescription = "Bitir", tint = colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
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

@Composable
internal fun SharkAiWidgetCard(
    size: DashboardWidgetSize,
    colSpan: Int,
    rowSpan: Int,
    onOpenShark: () -> Unit,
    onLaunchPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cardWidthDp = maxWidth.value
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, cardWidthDp, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = Icons.Rounded.AutoAwesome,
                    primaryMetric = "Shark",
                    label = "AI Koç",
                    accent = colorScheme.primary,
                    highlighted = true,
                    secondaryHint = "/detayli",
                    onClick = onOpenShark
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                Surface(
                    onClick = onOpenShark,
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.primaryContainer.copy(alpha = 0.44f),
                    border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            color = colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = colorScheme.onPrimary, modifier = Modifier.size(17.dp))
                            }
                        }
                        Text(
                            text = stringResource(R.string.hig_shark_ai_18e2),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        if (cardWidthDp >= 215f) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("/detayli" to "/detayli ", "/sim" to "/simulasyon ").forEach { (lbl, prm) ->
                                    Surface(
                                        onClick = { onLaunchPrompt(prm) },
                                        shape = RoundedCornerShape(SharkScale.RadiusSM),
                                        color = colorScheme.surface.copy(alpha = 0.92f)
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Surface(
                    onClick = onOpenShark,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.primaryContainer.copy(alpha = 0.44f),
                    border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (tier == WidgetLayoutTier.COMPACT_2X2) 12.dp else 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                color = colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = if (tier == WidgetLayoutTier.COMPACT_2X2) "Shark AI" else "Shark AI Stüdyosu",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (tier == WidgetLayoutTier.COMPACT_2X2) "Grafikli çözüm & lab" else "Grafik çözücü, simülasyon ve plan koçu.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = if (rowSpan >= 3) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (tier == WidgetLayoutTier.COMPACT_2X2) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Surface(
                                    onClick = { onLaunchPrompt("/detayli ") },
                                    shape = RoundedCornerShape(11.dp),
                                    color = colorScheme.surface.copy(alpha = 0.92f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.hig_grafikli_coz_5efc),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                                    )
                                }
                                if (rowSpan >= 3) {
                                    Surface(
                                        onClick = { onLaunchPrompt("/simulasyon ") },
                                        shape = RoundedCornerShape(11.dp),
                                        color = colorScheme.surface.copy(alpha = 0.85f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.hig_simulasyon_lab_206b),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Triple("Grafikli Çöz", "/detayli", "/detayli "),
                                    Triple("Simülasyon", "/simulasyon", "/simulasyon "),
                                    Triple("Plan Kur", "/plan", "/plan ")
                                ).forEach { (label, badge, prompt) ->
                                    Surface(
                                        onClick = { onLaunchPrompt(prompt) },
                                        shape = RoundedCornerShape(13.dp),
                                        color = colorScheme.surface.copy(alpha = 0.90f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(badge, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorScheme.primary, maxLines = 1)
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

@Composable
internal fun ResizableBentoMetricCard(
    size: DashboardWidgetSize,
    colSpan: Int,
    rowSpan: Int,
    icon: ImageVector,
    badge: String,
    microMetric: String,
    microLabel: String,
    title: String,
    subtitle: String,
    accent: Color,
    highlighted: Boolean,
    progressFraction: Float? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, maxWidth.value, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = icon,
                    primaryMetric = microMetric,
                    label = microLabel,
                    accent = accent,
                    highlighted = highlighted,
                    secondaryHint = actionLabel?.substringBefore(" "),
                    onClick = onClick
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                ResponsiveSlimStrip(
                    icon = icon,
                    title = title,
                    subtitle = subtitle,
                    accent = accent,
                    highlighted = highlighted,
                    trailingBadge = if (onActionClick != null && actionLabel != null && maxWidth.value >= 230f) actionLabel else badge,
                    onTrailingClick = if (onActionClick != null && actionLabel != null && maxWidth.value >= 230f) onActionClick else null,
                    onClick = onClick
                )
            }

            WidgetLayoutTier.COMPACT_2X2 -> {
                Surface(
                    onClick = onClick,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = if (highlighted) colorScheme.tertiaryContainer.copy(alpha = 0.40f) else colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, if (highlighted) accent.copy(alpha = 0.36f) else colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = accent.copy(alpha = 0.13f),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp))
                                }
                            }
                            Surface(shape = RoundedCornerShape(SharkScale.RadiusPill), color = accent.copy(alpha = 0.13f)) {
                                Text(
                                    text = badge,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                maxLines = if (rowSpan >= 3) 3 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (progressFraction != null) {
                                LinearProgressIndicator(
                                    progress = { progressFraction.coerceIn(0f, 1f) },
                                    color = accent,
                                    trackColor = colorScheme.outlineVariant.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(SharkScale.RadiusPill))
                                )
                            }
                            if (actionLabel != null && onActionClick != null) {
                                Surface(
                                    onClick = onActionClick,
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = accent.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = actionLabel,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            WidgetLayoutTier.EXPANDED -> {
                Surface(
                    onClick = onClick,
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = if (highlighted) colorScheme.tertiaryContainer.copy(alpha = 0.40f) else colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, if (highlighted) accent.copy(alpha = 0.36f) else colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = accent.copy(alpha = 0.13f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = accent, modifier = Modifier.size(21.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(shape = RoundedCornerShape(SharkScale.RadiusPill), color = accent.copy(alpha = 0.13f)) {
                                    Text(
                                        text = badge,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = if (rowSpan >= 3) 3 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (progressFraction != null) {
                                LinearProgressIndicator(
                                    progress = { progressFraction.coerceIn(0f, 1f) },
                                    color = accent,
                                    trackColor = colorScheme.outlineVariant.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp).height(5.dp).clip(RoundedCornerShape(SharkScale.RadiusPill))
                                )
                            }
                        }
                        if (actionLabel != null && onActionClick != null) {
                            Surface(
                                onClick = onActionClick,
                                shape = RoundedCornerShape(11.dp),
                                color = accent
                            ) {
                                Text(
                                    text = actionLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = accent.copy(alpha = 0.8f), modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuickToolsWidgetCard(
    size: DashboardWidgetSize,
    colSpan: Int,
    rowSpan: Int,
    onNavigateToRoute: (String) -> Unit,
    onOpenAllTools: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val tools = remember {
        listOf(
            Triple("Koçluk", Icons.Rounded.Route, SmartNavigationResolver.ROUTE_COACHING_ROADMAP),
            Triple("Analiz", Icons.Rounded.BarChart, Screen.DetailedAnalytics.route),
            Triple("Lig", Icons.Rounded.Star, Screen.SharkLeague.route),
            Triple("PACE", Icons.Rounded.Speed, Screen.PaceKeep.route),
            Triple("Zen", Icons.Rounded.SelfImprovement, "zen_room"),
            Triple("Program", Icons.Rounded.Event, Screen.Schedule.route),
            Triple("Geçmiş", Icons.Rounded.History, Screen.History.route)
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tier = WidgetLayoutTier.resolve(colSpan, rowSpan, maxWidth.value, maxHeight.value)
        when (tier) {
            WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.NARROW_TALL -> {
                ResponsiveMicroTile(
                    tier = tier,
                    icon = Icons.Rounded.Bolt,
                    primaryMetric = "Araçlar",
                    label = "Katalog",
                    accent = colorScheme.primary,
                    highlighted = false,
                    secondaryHint = "Tümü",
                    onClick = onOpenAllTools
                )
            }

            WidgetLayoutTier.SLIM_STRIP -> {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        tools.forEach { (label, icon, route) ->
                            Surface(
                                onClick = { onNavigateToRoute(route) },
                                shape = RoundedCornerShape(13.dp),
                                color = colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(icon, null, tint = colorScheme.primary, modifier = Modifier.size(15.dp))
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusXXL),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Bolt, null, tint = colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (tier == WidgetLayoutTier.COMPACT_2X2) "Araçlar" else "Hızlı Araçlar",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                            }
                            Surface(
                                onClick = onOpenAllTools,
                                shape = RoundedCornerShape(SharkScale.RadiusPill),
                                color = colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = stringResource(R.string.hig_tumu_ff12),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (tier == WidgetLayoutTier.EXPANDED && rowSpan >= 3) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                tools.take(6).chunked(3).forEach { rowTools ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        rowTools.forEach { (label, icon, route) ->
                                            Surface(
                                                onClick = { onNavigateToRoute(route) },
                                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                                color = colorScheme.surface,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(icon, null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                                                    Text(label, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                tools.forEach { (label, icon, route) ->
                                    Surface(
                                        onClick = { onNavigateToRoute(route) },
                                        shape = RoundedCornerShape(13.dp),
                                        color = colorScheme.surface
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(icon, null, tint = colorScheme.primary, modifier = Modifier.size(15.dp))
                                            Text(label, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface, maxLines = 1)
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
