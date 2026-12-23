package com.example.sharkmentor.ui.components

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sharkmentor.core.calendar.DeviceCalendarEvent
import com.example.sharkmentor.core.calendar.SharkCalendarManager
import com.example.sharkmentor.data.local.entity.StudyTaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Detailed Today Calendar bottom sheet opened when tapping the Dashboard's "Bugün" + first-event header.
 * Shows both device calendar events (via two-way CalendarContract) and today's Shark Mentor study blocks,
 * with runtime permission grant and 1-tap weekly plan calendar export.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayCalendarSheet(
    todayEvents: List<DeviceCalendarEvent>,
    hasCalendarReadPermission: Boolean,
    todayStudyTasks: List<StudyTaskEntity>,
    allWeeklyStudyTasks: List<StudyTaskEntity>,
    onRefreshCalendar: () -> Unit,
    onOpenPlansTab: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isExporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    val dateLabel = remember {
        runCatching {
            val tr = Locale("tr", "TR")
            LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM EEEE", tr))
                .replaceFirstChar { it.titlecase(tr) }
        }.getOrDefault("Bugün")
    }

    fun triggerPlanExport() {
        scope.launch {
            isExporting = true
            val res = withContext(Dispatchers.IO) {
                SharkCalendarManager.exportStudyTasksToCalendar(context, allWeeklyStudyTasks)
            }
            isExporting = false
            exportMessage = when {
                res.errorMessage != null -> res.errorMessage
                res.exportedCount > 0 && res.skippedDuplicateCount > 0 ->
                    "${res.exportedCount} çalışma bloğu takvime aktarıldı (${res.skippedDuplicateCount} zaten mevcuttu)."
                res.exportedCount > 0 ->
                    "${res.exportedCount} haftalık çalışma bloğu telefon takvimine eklendi!"
                else -> "Tüm haftalık çalışma blokların zaten telefon takviminde mevcut."
            }
            onRefreshCalendar()
            runCatching { com.example.sharkmentor.core.widget.WidgetUpdateManager.updateAllWidgets(context) }
        }
    }

    val readPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val canRead = granted[Manifest.permission.READ_CALENDAR] == true || SharkCalendarManager.hasReadPermission(context)
        if (canRead) {
            onRefreshCalendar()
            Toast.makeText(context, "Takvim bağlantısı etkinleştirildi!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Takvim izni verilmedi.", Toast.LENGTH_SHORT).show()
        }
    }

    val writePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val canWrite = granted[Manifest.permission.WRITE_CALENDAR] == true || SharkCalendarManager.hasWritePermission(context)
        if (canWrite) {
            triggerPlanExport()
        } else {
            Toast.makeText(context, "Takvime yazma izni gerekli.", Toast.LENGTH_SHORT).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Bugün • Takvim & Akış",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.padding(10.dp).size(22.dp)
                    )
                }
            }

            // Section 1: Device Calendar Events
            Text(
                text = stringResource(R.string.hig_f_cihaz_takvimi_f9e9, todayEvents.size),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface
            )

            if (!hasCalendarReadPermission) {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusLG),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hig_telefon_takvimini_bagla_26db),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.hig_bugunku_etkinliklerini_panelde_0b6f),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = sharkHapticClick({
                                readPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CALENDAR,
                                        Manifest.permission.WRITE_CALENDAR
                                    )
                                )
                            }),
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.hig_takvim_i_zni_ver_746e), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (todayEvents.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusLG),
                    color = colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.hig_bugun_icin_cihaz_takviminde_b396),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todayEvents.forEach { ev ->
                        val timeText = remember(ev) { SharkCalendarManager.formatEventTimeRange(ev) }
                        Surface(
                            shape = RoundedCornerShape(SharkScale.RadiusLG),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = colorScheme.primary.copy(alpha = 0.12f)
                                ) {
                                    Box(modifier = Modifier.padding(8.dp)) {
                                        Icon(
                                            imageVector = Icons.Rounded.Event,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = buildString {
                                                append(timeText)
                                                if (ev.calendarName.isNotBlank()) append(" • ${ev.calendarName}")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (ev.location.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = ev.location,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Section 2: Today's Shark Study Plan Blocks
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.hig_f_bugunku_calisma_bloklarin_4d3f, todayStudyTasks.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Surface(
                    onClick = {
                        onDismiss()
                        onOpenPlansTab()
                    },
                    shape = RoundedCornerShape(SharkScale.RadiusPill),
                    color = colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = stringResource(R.string.hig_planlari_ac_4907),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (todayStudyTasks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.hig_bugun_icin_tanimli_etut_788a),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    todayStudyTasks.forEach { task ->
                        Surface(
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            color = if (task.isCompleted) {
                                colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                            } else {
                                colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(task.subject.ifBlank { "Etüt" })
                                            if (task.topic.isNotBlank()) append(" • ${task.topic}")
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(task.time.ifBlank { "Esnek" })
                                            if (task.goal.isNotBlank()) append(" • ${task.goal.trim()}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                if (task.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Tamamlandı",
                                        tint = colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (allWeeklyStudyTasks.isNotEmpty()) {
                FilledTonalButton(
                    onClick = sharkHapticClick({
                        if (SharkCalendarManager.hasWritePermission(context)) {
                            triggerPlanExport()
                        } else {
                            writePermLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_CALENDAR,
                                    Manifest.permission.WRITE_CALENDAR
                                )
                            )
                        }
                    }),
                    enabled = !isExporting,
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isExporting) "Takvime Aktarılıyor..." else "Haftalık Planı Telefon Takvimine Aktar",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!exportMessage.isNullOrBlank()) {
                Text(
                    text = exportMessage!!,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}
