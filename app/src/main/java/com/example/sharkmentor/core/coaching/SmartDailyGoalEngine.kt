package com.example.sharkmentor.core.coaching

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

@Immutable
data class SmartGoalRecommendation(
    val recommendedMinutes: Int,
    val reasonText: String,
)

/**
 * Mark 91 Wave 5 — Smart Daily Goal & Calm Focus-End Summary Engine (Pure JVM).
 *
 * - Recommends realistic daily focus targets by blending exam countdown urgency
 *   with the student's recent 7-day study habit (+15% progressive stretch, rounded to 15m).
 * - Formats a calm, single-line post-session summary without exclamation marks or clutter.
 */
object SmartDailyGoalEngine {

    fun recommendDailyGoal(
        daysUntilExam: Int?,
        recentDailyMinutes: List<Int>,
        isWeekend: Boolean,
    ): SmartGoalRecommendation {
        val urgencyBase = when {
            daysUntilExam != null && daysUntilExam in 1..60 -> if (isWeekend) 255 else 195
            daysUntilExam != null && daysUntilExam in 61..150 -> if (isWeekend) 210 else 165
            else -> if (isWeekend) 165 else 120
        }

        val activeDays = recentDailyMinutes.filter { it >= 10 }
        val rawMinutes = if (activeDays.isNotEmpty()) {
            val avg = activeDays.average()
            val progressive = avg * 1.15
            // Blend 65% personal rhythm + 35% exam pace so jumps stay achievable
            (progressive * 0.65 + urgencyBase * 0.35).roundToInt()
        } else {
            urgencyBase
        }

        val rounded = (((rawMinutes + 7) / 15) * 15).coerceIn(45, 420)
        val reason = when {
            activeDays.isNotEmpty() && daysUntilExam != null && daysUntilExam > 0 ->
                "Son 7 gün ritmine ve sınava kalan $daysUntilExam güne göre öneri"
            activeDays.isNotEmpty() ->
                "Son 7 gündeki çalışma ritmine göre dengeli öneri"
            daysUntilExam != null && daysUntilExam > 0 ->
                "Sınava kalan $daysUntilExam güne göre başlangıç önerisi"
            else ->
                if (isWeekend) "Hafta sonu temposu için dengeli öneri" else "Hafta içi temposu için dengeli öneri"
        }

        return SmartGoalRecommendation(
            recommendedMinutes = rounded,
            reasonText = reason,
        )
    }

    fun formatDurationShort(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}s ${m}dk"
            h > 0 -> "${h}s"
            else -> "${m}dk"
        }
    }

    /**
     * Phase 2.4: Single-line calm post-focus summary ("süre · seri · hedefe kalan").
     * Strictly zero exclamation marks, zero emojis, zero celebration bloat.
     */
    fun formatFocusEndSummary(
        sessionMinutes: Int,
        streakDays: Int,
        todayTotalMinutes: Int,
        dailyGoalMinutes: Int,
    ): String {
        val safeSession = sessionMinutes.coerceAtLeast(1)
        val safeStreak = streakDays.coerceAtLeast(0)
        val remaining = (dailyGoalMinutes - todayTotalMinutes).coerceAtLeast(0)
        val goalSegment = if (remaining == 0 && dailyGoalMinutes > 0) {
            "Günlük hedef tamamlandı"
        } else {
            "Hedefe ${formatDurationShort(remaining)} kaldı"
        }
        return "${formatDurationShort(safeSession)} odak · ${safeStreak}g seri · $goalSegment"
    }
}
