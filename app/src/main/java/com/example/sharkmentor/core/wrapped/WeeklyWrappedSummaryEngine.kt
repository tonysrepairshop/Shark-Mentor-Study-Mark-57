package com.example.sharkmentor.core.wrapped

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sharkmentor.core.coaching.SmartDailyGoalEngine
import com.example.sharkmentor.data.local.entity.FocusSessionEntity
import com.example.sharkmentor.ui.theme.AppleGroupedCard
import com.example.sharkmentor.ui.theme.AppleHairlineDivider
import com.example.sharkmentor.ui.theme.SharkAppleTypography
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class WeeklyFocusRecap(
    val weekRangeLabel: String,
    val thisWeekMinutes: Int,
    val prevWeekMinutes: Int,
    val deltaMinutes: Int,
    val deltaPercent: Int?,
    val dailyMinutesMonToSun: List<Int>,
    val activeDaysCount: Int,
    val completedSessionsCount: Int,
    val topSubject: String,
    val topSubjectMinutes: Int,
    val streakDays: Int,
    val isSundayToday: Boolean,
    val calmHeadline: String,
)

/**
 * Mark 91 Wave 5 (Phase 7.6) — Pure-JVM Weekly Focus Recap Engine.
 *
 * Aggregates Monday..Sunday study sessions against the prior ISO week for a concise
 * Sunday check-in card & sheet. Strictly text/visual only (no audio/TTS).
 */
object WeeklyWrappedSummaryEngine {

    private val DAY_LABELS_TR = listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz")

    fun dayLabels(): List<String> = DAY_LABELS_TR

    fun buildWeeklyRecap(
        sessions: List<FocusSessionEntity>,
        streakDays: Int,
        fallbackSubject: String = "Genel Odak",
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): WeeklyFocusRecap {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        val prevMonday = monday.minusDays(7)
        val nextMonday = monday.plusDays(7)

        val thisWeekStartMs = monday.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val nextWeekStartMs = nextMonday.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val prevWeekStartMs = prevMonday.atStartOfDay(zoneId).toInstant().toEpochMilli()

        val validSessions = sessions.filter { s ->
            s.durationSeconds >= 60L &&
                !s.modeName.equals("Mola", ignoreCase = true) &&
                !s.modeName.contains("Break", ignoreCase = true)
        }

        val thisWeek = validSessions.filter { it.completedAt in thisWeekStartMs until nextWeekStartMs }
        val prevWeek = validSessions.filter { it.completedAt in prevWeekStartMs until thisWeekStartMs }

        val thisWeekMins = (thisWeek.sumOf { it.durationSeconds } / 60L).toInt()
        val prevWeekMins = (prevWeek.sumOf { it.durationSeconds } / 60L).toInt()
        val deltaMins = thisWeekMins - prevWeekMins
        val deltaPct = if (prevWeekMins >= 15) {
            (((thisWeekMins - prevWeekMins).toDouble() / prevWeekMins.toDouble()) * 100.0).roundToInt()
        } else null

        val dailyBuckets = IntArray(7)
        val subjectSeconds = HashMap<String, Long>()

        for (s in thisWeek) {
            val d = Instant.ofEpochMilli(s.completedAt).atZone(zoneId).toLocalDate()
            val idx = (d.dayOfWeek.value - 1).coerceIn(0, 6)
            dailyBuckets[idx] += (s.durationSeconds / 60L).toInt()

            val subj = extractSessionSubject(s.modeName, fallbackSubject)
            subjectSeconds[subj] = (subjectSeconds[subj] ?: 0L) + s.durationSeconds
        }

        val activeDays = dailyBuckets.count { it >= 10 }
        val topEntry = subjectSeconds.maxByOrNull { it.value }
        val topSubj = topEntry?.key ?: fallbackSubject.ifBlank { "Genel Odak" }
        val topSubjMins = ((topEntry?.value ?: 0L) / 60L).toInt()

        val trLocale = Locale("tr", "TR")
        val fmt = DateTimeFormatter.ofPattern("d MMM", trLocale)
        val sunday = monday.plusDays(6)
        val rangeLabel = "${monday.format(fmt)} – ${sunday.format(fmt)}"
        val isSunday = today.dayOfWeek == DayOfWeek.SUNDAY

        val headline = when {
            thisWeekMins == 0 -> "Bu hafta henüz odak kaydı bulunmuyor."
            deltaMins > 15 -> "Geçen haftanın ${SmartDailyGoalEngine.formatDurationShort(deltaMins)} üzerindesin."
            deltaMins < -15 && prevWeekMins > 0 -> "Bu hafta ${activeDays} aktif günde odaklandın."
            else -> "Bu hafta istikrarlı bir çalışma ritmi korudun."
        }

        return WeeklyFocusRecap(
            weekRangeLabel = rangeLabel,
            thisWeekMinutes = thisWeekMins,
            prevWeekMinutes = prevWeekMins,
            deltaMinutes = deltaMins,
            deltaPercent = deltaPct,
            dailyMinutesMonToSun = dailyBuckets.toList(),
            activeDaysCount = activeDays,
            completedSessionsCount = thisWeek.size,
            topSubject = topSubj,
            topSubjectMinutes = topSubjMins,
            streakDays = streakDays.coerceAtLeast(0),
            isSundayToday = isSunday,
            calmHeadline = headline,
        )
    }

    private fun extractSessionSubject(modeName: String, fallback: String): String {
        val delimiter = when {
            modeName.contains("•") -> "•"
            modeName.contains("·") -> "·"
            modeName.contains("-") -> "-"
            else -> null
        }
        val candidate = delimiter?.let { modeName.substringAfter(it).trim() }.orEmpty()
        return candidate.takeIf { it.isNotBlank() } ?: fallback.ifBlank { "Genel Odak" }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklySummarySheet(
    recap: WeeklyFocusRecap,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Haftalık Özet",
                        style = SharkAppleTypography.Title,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = recap.weekRangeLabel,
                        style = SharkAppleTypography.Footnote,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                recap.deltaPercent?.let { pct ->
                    val positive = pct >= 0
                    val tint = if (positive) SharkDesignTokens.SuccessGreen else colorScheme.onSurfaceVariant
                    Surface(
                        shape = SharkDesignTokens.PillShape,
                        color = tint.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = if (positive) "+%$pct" else "%$pct",
                            style = SharkAppleTypography.tabular(SharkAppleTypography.Footnote),
                            fontWeight = FontWeight.SemiBold,
                            color = tint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Hero Weekly Total + 7-Day Sparkline Bars
            AppleGroupedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = SmartDailyGoalEngine.formatDurationShort(recap.thisWeekMinutes),
                            style = SharkAppleTypography.tabular(SharkAppleTypography.LargeTitle),
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = recap.calmHeadline,
                            style = SharkAppleTypography.Secondary,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }

                    val maxDay = (recap.dailyMinutesMonToSun.maxOrNull() ?: 60).coerceAtLeast(30)
                    val primary = colorScheme.primary
                    val track = colorScheme.outlineVariant.copy(alpha = 0.28f)
                    val labels = WeeklyWrappedSummaryEngine.dayLabels()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        recap.dailyMinutesMonToSun.forEachIndexed { idx, mins ->
                            val frac = (mins.toFloat() / maxDay.toFloat()).coerceIn(0.06f, 1f)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(60.dp),
                                ) {
                                    val barW = (size.width * 0.56f).coerceAtLeast(8f)
                                    val x = (size.width - barW) / 2f
                                    val barH = size.height * frac
                                    val r = CornerRadius(barW / 2f, barW / 2f)
                                    drawRoundRect(
                                        color = track,
                                        topLeft = Offset(x, 0f),
                                        size = Size(barW, size.height),
                                        cornerRadius = r,
                                    )
                                    drawRoundRect(
                                        color = if (mins > 0) primary else track,
                                        topLeft = Offset(x, size.height - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = r,
                                    )
                                }
                                Text(
                                    text = labels.getOrElse(idx) { "" },
                                    style = SharkAppleTypography.Footnote,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Key Metrics Grouped List
            AppleGroupedCard {
                WeeklyMetricRow("Öne Çıkan Ders", "${recap.topSubject} · ${SmartDailyGoalEngine.formatDurationShort(recap.topSubjectMinutes)}")
                AppleHairlineDivider(startIndent = 16.dp)
                WeeklyMetricRow("Aktif Gün", "${recap.activeDaysCount} / 7 gün")
                AppleHairlineDivider(startIndent = 16.dp)
                WeeklyMetricRow("Tamamlanan Oturum", "${recap.completedSessionsCount}")
                AppleHairlineDivider(startIndent = 16.dp)
                WeeklyMetricRow("Güncel Seri", "${recap.streakDays} gün")
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun WeeklyMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = SharkAppleTypography.Body,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = SharkAppleTypography.tabular(SharkAppleTypography.Secondary),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
