package com.example.sharkmentor.core.wrapped

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.example.sharkmentor.R
import com.example.sharkmentor.core.badges.SharkBadgeCatalog
import com.example.sharkmentor.core.exam.ExamAnalyticsRepository
import com.example.sharkmentor.core.league.SharkLeagueSyncEngine
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.example.sharkmentor.data.repository.StreakRepository
import com.example.sharkmentor.ui.viewmodel.SharkTier
import com.example.sharkmentor.ui.viewmodel.toTier
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class WrappedVisibilityWindow {
    /** Dec 1–31: Prominent banner on Home (Masa) + Profile + Drawer. */
    HOME_BANNER_DECEMBER,
    /** Jan 1–31: Off Home, still highlighted in Profile / Analytics. */
    PROFILE_ONLY_JANUARY,
    /** Feb 1–Nov 30: Off Home banner (always accessible on-demand from Profile & Drawer). */
    HIDDEN,
}

enum class StudyPersona(val title: String, val tagline: String) {
    NIGHT_SHARK("Gece Köpekbalığı", "Sessiz saatlerde derin odak"),
    MORNING_STRATEGIST("Sabah Stratejisti", "Güne herkesten önce başlayan ritim"),
    MARATHON_HUNTER("Maraton Avcısı", "Uzun bloklarda kesintisiz dayanıklılık"),
    SPRINT_MASTER("Sprint Ustası", "Kısa, net ve yüksek tempolu odak"),
}

/**
 * Privacy-safe anonymous Shark Twin match.
 * Contains ZERO PII (no real name, surname, email, school, or city).
 */
@Immutable
data class SharkTwinMatch(
    val codename: String,
    val targetExam: String,
    val sharedSubjects: List<String>,
    val persona: StudyPersona,
    val compatibilityPercent: Int,
)

@Immutable
data class WrappedSubjectShare(
    val subject: String,
    val minutes: Int,
    val percent: Int,
)

/**
 * Pure-JVM normalized focus session record unified from Room + Firestore (`sessions` & `focus_sessions`).
 */
data class WrappedSessionRecord(
    val cloudId: String? = null,
    val completedAtMillis: Long,
    val durationSeconds: Long,
    val subject: String = "",
    val modeName: String = "",
    val source: String = "",
)

/**
 * Authoritative snapshot from Shark League (`students/{uid}` + `weeklyLeague/{uid}` + `StreakRepository`)
 * ensuring Shark Wrapped NEVER contradicts League stats.
 */
data class WrappedLeagueSnapshot(
    val totalFocusSeconds: Long = 0L,
    val weeklyFocusSeconds: Long = 0L,
    val streakDays: Int = 0,
    val mentorPoints: Int = 0,
    val tierTitle: String? = null,
    val unlockedBadgesCount: Int = 0,
    val syncedFromCloud: Boolean = false,
)

enum class WrappedPosterTheme(
    val title: String,
    val bgDrawableRes: Int,
    val bgHex: String,
    val accentHex: String,
    val textHex: String,
    val mutedHex: String,
    val isLight: Boolean,
) {
    OCEAN(
        title = "Okyanus",
        bgDrawableRes = R.drawable.wrapped_bg_6,
        bgHex = "#06111F",
        accentHex = "#5EEAD4",
        textHex = "#FFFFFF",
        mutedHex = "#CBD5E1",
        isLight = false,
    ),
    GOLD(
        title = "Altın Varak",
        bgDrawableRes = R.drawable.bg_theme_christmas,
        bgHex = "#0F1B15",
        accentHex = "#FDE68A",
        textHex = "#FFFFFF",
        mutedHex = "#D6E2DA",
        isLight = false,
    ),
    PAPER(
        title = "Pamuk Kağıt",
        bgDrawableRes = R.drawable.bg_theme_paper,
        bgHex = "#F5F1E6",
        accentHex = "#1E3A5F",
        textHex = "#1F1C18",
        mutedHex = "#575146",
        isLight = true,
    ),
    OBSIDIAN(
        title = "Obsidian",
        bgDrawableRes = R.drawable.bg_theme_obsidian,
        bgHex = "#060709",
        accentHex = "#E2E8F0",
        textHex = "#FFFFFF",
        mutedHex = "#94A3B8",
        isLight = false,
    ),
}

@Immutable
data class WrappedGoldenDay(
    val dateLabel: String,
    val minutes: Int,
    val topSubject: String,
)

@Immutable
data class WrappedStudyEra(
    val periodLabel: String,
    val title: String,
    val dominantSubject: String,
    val minutes: Int,
)

@Immutable
data class WrappedQuizPrompt(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
)

/**
 * Pure-JVM deterministic story playback controller preventing cascade-skip to the final slide.
 */
object WrappedStoryPlaybackMachine {
    const val TOTAL_SLIDES: Int = 10
    const val QUIZ_SLIDE_INDEX: Int = 3
    const val FINALE_SLIDE_INDEX: Int = TOTAL_SLIDES - 1

    fun nextIndex(current: Int, total: Int = TOTAL_SLIDES): Int =
        (current + 1).coerceIn(0, (total - 1).coerceAtLeast(0))

    fun prevIndex(current: Int, total: Int = TOTAL_SLIDES): Int =
        (current - 1).coerceIn(0, (total - 1).coerceAtLeast(0))

    fun jumpTo(target: Int, total: Int = TOTAL_SLIDES): Int =
        target.coerceIn(0, (total - 1).coerceAtLeast(0))

    fun shouldAutoAdvance(
        current: Int,
        isPaused: Boolean,
        isQuizWaitingForAnswer: Boolean = false,
        total: Int = TOTAL_SLIDES,
    ): Boolean {
        if (isPaused) return false
        if (isQuizWaitingForAnswer && current == QUIZ_SLIDE_INDEX) return false
        return current in 0 until (total - 1)
    }

    /**
     * Only allows auto-advance when the progress animation genuinely ran to completion
     * from a freshly reset slide (guards against stale `1f` cascade bugs).
     */
    fun canAdvanceAfterAnimation(
        current: Int,
        animatedProgress: Float,
        finishedNaturally: Boolean,
        isPaused: Boolean,
        isQuizWaitingForAnswer: Boolean = false,
        total: Int = TOTAL_SLIDES,
    ): Boolean {
        if (!finishedNaturally) return false
        if (animatedProgress < 0.995f) return false
        return shouldAutoAdvance(current, isPaused, isQuizWaitingForAnswer, total)
    }
}

@Immutable
data class SharkWrappedSummary(
    val year: Int,
    val totalFocusMinutes: Int,
    val totalSessions: Int,
    val longestSessionMinutes: Int,
    val topSubject: String,
    val secondSubject: String,
    val persona: StudyPersona,
    val examNetDelta: Double?,
    val examCount: Int,
    val conqueredErrorCount: Int,
    val twinMatch: SharkTwinMatch,
    // ── Mark 91 Wave 2 Full-Year & League Parity Fields ──────────────────────
    val activeStudyDays: Int = 0,
    val avgActiveDayMinutes: Int = 0,
    /** Exactly 12 values: Jan (0) .. Dec (11) focus minutes. */
    val monthlyMinutes: List<Int> = List(12) { 0 },
    val peakMonthName: String = "",
    val peakMonthMinutes: Int = 0,
    val peakHourWindowLabel: String = "20:00 – 23:00",
    val weekendSharePercent: Int = 0,
    val topSubjects: List<WrappedSubjectShare> = emptyList(),
    val bestExamNet: Double? = null,
    val totalLoggedErrorCount: Int = 0,
    val leagueTierTitle: String = SharkTier.CAMGOZ.label,
    val bestStreakDays: Int = 0,
    val weeklyRecordMinutes: Int = 0,
    val mentorPoints: Int = 0,
    val unlockedBadgesCount: Int = 0,
    val isCloudSynced: Boolean = false,
    // ── Mark 91 Wave 4 Spotify Wrapped v3 Storytelling Fields ────────────────
    val firstSessionDateLabel: String = "",
    val realWorldComparison: String = "",
    val goldenDay: WrappedGoldenDay? = null,
    val studyEras: List<WrappedStudyEra> = emptyList(),
    val subjectQuiz: WrappedQuizPrompt = WrappedQuizPrompt(
        question = "Bu yıl en çok hangi derse odaklandın?",
        options = listOf("Matematik", "Fizik", "Türkçe"),
        correctIndex = 0,
    ),
    val leagueComparisonSummary: String = "",
)

object SharkWrappedEngine {

    private const val FIRESTORE_TIMEOUT_MS = 8_000L
    private const val MAX_CLOUD_YEAR_SESSIONS = 3_000L

    private val MONTH_NAMES_TR = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
    )

    val MONTH_SHORT_TR = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara",
    )

    private val TWIN_ADJECTIVES = listOf(
        "Kuzey", "Derin", "Mavi", "Gümüş", "Hızlı", "Sessiz", "Çevik", "Okyanus", "Kutup", "Sakin"
    )
    private val TWIN_NOUNS = listOf(
        "Yüzgeç", "Avcı", "Dalga", "Pusula", "Akıntı", "Kaptan", "Gözcü", "Rota"
    )

    private val GENERIC_MODE_TOKENS = setOf(
        "POMODORO", "STOPWATCH", "BLOCK_90", "BLOCK90", "BLOCK 90",
        "FREE", "BREAK", "MOLA", "ZORUNLU MOLA", "GENEL", "ODAK",
        "GENEL ODAK", "KRONOMETRE", "90 DK DERIN ODAK", "90 DK",
        "PACE/KEEP", "PACE KEEP", "SERBEST", "SERBEST ODAK", "DERIN ODAK",
    )

    /**
     * Calendar visibility rule for the Home spotlight banner:
     * - December: Home banner + Profile + Drawer
     * - January: Profile + Drawer (shows previous year's wrapped)
     * - Feb–Nov: Off Home banner (`HIDDEN`), while Profile & Drawer remain accessible year-round.
     */
    fun getVisibilityWindow(
        calendar: Calendar = Calendar.getInstance(),
        previewOverride: Boolean = false,
    ): WrappedVisibilityWindow {
        if (previewOverride) return WrappedVisibilityWindow.HOME_BANNER_DECEMBER
        return when (calendar.get(Calendar.MONTH)) {
            Calendar.DECEMBER -> WrappedVisibilityWindow.HOME_BANNER_DECEMBER
            Calendar.JANUARY -> WrappedVisibilityWindow.PROFILE_ONLY_JANUARY
            else -> WrappedVisibilityWindow.HIDDEN
        }
    }

    /** Profile and Drawer always allow viewing the active year's live Wrapped retrospective. */
    fun isAccessibleInProfileAndDrawer(): Boolean = true

    fun resolveWrappedYear(calendar: Calendar = Calendar.getInstance()): Int {
        val year = calendar.get(Calendar.YEAR)
        return if (calendar.get(Calendar.MONTH) == Calendar.JANUARY) year - 1 else year
    }

    private fun foldToken(value: String): String = value.uppercase(Locale.ROOT)
        .replace('İ', 'I')
        .replace('Ş', 'S')
        .replace('Ğ', 'G')
        .replace('Ü', 'U')
        .replace('Ö', 'O')
        .replace('Ç', 'C')
        .trim()

    /**
     * Canonical subject resolver matching `WeeklySharkCardEngine`:
     * Extracts real subject from `subject` OR embedded `modeName` (e.g. `"Pomodoro • Fizik"` -> `"Fizik"`),
     * filtering out generic timer mode tokens so historical sessions are never misclassified.
     */
    fun resolveCleanSubject(subject: String?, modeName: String?): String? {
        val direct = normalizeSubjectCandidate(subject)
        if (direct != null) return direct
        val rawMode = modeName?.trim().orEmpty()
        if (rawMode.isBlank()) return null
        val delimiters = charArrayOf('•', '|', '-', '—', ':', '/')
        val parts = rawMode.split(*delimiters).map { it.trim() }.filter { it.isNotBlank() }
        for (part in parts.asReversed()) {
            val clean = normalizeSubjectCandidate(part)
            if (clean != null) return clean
        }
        return normalizeSubjectCandidate(rawMode)
    }

    private fun normalizeSubjectCandidate(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.length < 2) return null
        val folded = foldToken(trimmed)
        if (folded in GENERIC_MODE_TOKENS) return null
        if (folded.contains("SHARKGAME") || folded.contains("MOLA") || folded.contains("BREAK")) return null
        return trimmed
    }

    /**
     * Pure-JVM session filter & Room+Firestore deduplicator for [year].
     * Prevents double counting when a session exists in both Room and Firestore `sessions`/`focus_sessions`.
     */
    fun deduplicateAndFilterYearSessions(
        rawSessions: List<WrappedSessionRecord>,
        year: Int,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<WrappedSessionRecord> {
        val yearStartMs = LocalDate.of(year, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val yearEndMs = LocalDate.of(year + 1, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val valid = rawSessions.filter { s ->
            val inYear = s.completedAtMillis in yearStartMs until yearEndMs
            val isRealDuration = s.durationSeconds >= 60L
            val isNotBreakOrGame =
                !s.source.equals("sharkgame", ignoreCase = true) &&
                !s.modeName.contains("SharkGame", ignoreCase = true) &&
                !s.modeName.contains("Mola", ignoreCase = true) &&
                !s.modeName.contains("Break", ignoreCase = true)
            inYear && isRealDuration && isNotBreakOrGame
        }.sortedByDescending {
            // Prefer records carrying explicit subject or cloudId during dedup
            (if (it.subject.isNotBlank()) 2 else 0) + (if (!it.cloudId.isNullOrBlank()) 1 else 0)
        }

        val seenCloudIds = HashSet<String>()
        val kept = mutableListOf<WrappedSessionRecord>()

        for (candidate in valid) {
            val cid = candidate.cloudId?.trim()?.takeIf { it.isNotBlank() }
            if (cid != null && !seenCloudIds.add(cid)) {
                continue
            }
            val duplicateByFingerprint = kept.any { existing ->
                abs(existing.completedAtMillis - candidate.completedAtMillis) <= 5_000L &&
                    existing.durationSeconds == candidate.durationSeconds
            }
            if (duplicateByFingerprint) continue
            kept.add(candidate)
        }

        return kept.sortedBy { it.completedAtMillis }
    }

    /**
     * Pure-JVM full-year aggregation + Shark League parity reconciliation.
     */
    fun aggregateYearSummary(
        year: Int,
        rawSessions: List<WrappedSessionRecord>,
        leagueSnapshot: WrappedLeagueSnapshot,
        targetExam: String,
        primaryFallbackSubject: String,
        examCount: Int,
        examNetDelta: Double?,
        bestExamNet: Double?,
        conqueredErrorCount: Int,
        totalLoggedErrorCount: Int,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): SharkWrappedSummary {
        val sessions = deduplicateAndFilterYearSessions(rawSessions, year, zoneId)
        val mergedSeconds = sessions.sumOf { it.durationSeconds.coerceAtLeast(0L) }

        // League Parity Floor: Wrapped NEVER reports less than the student's live League weekly total,
        // and if historical session subcollections were trimmed/migrated while students/{uid}.totalFocusSeconds
        // holds authoritative total hours, reconcile seamlessly so it never looks like a 1-day summary.
        val leagueWeeklyFloor = leagueSnapshot.weeklyFocusSeconds.coerceAtLeast(0L)
        val leagueTotalFloor = if (sessions.size < 5 && leagueSnapshot.totalFocusSeconds > mergedSeconds) {
            leagueSnapshot.totalFocusSeconds
        } else {
            0L
        }
        val authoritativeYearSeconds = maxOf(mergedSeconds, leagueWeeklyFloor, leagueTotalFloor)
        val totalMinutes = (authoritativeYearSeconds / 60L).toInt()

        val longestMin = ((sessions.maxOfOrNull { it.durationSeconds } ?: 0L) / 60L).toInt()
        val effectiveSessionCount = when {
            sessions.isNotEmpty() -> sessions.size
            totalMinutes > 0 -> (totalMinutes / 30).coerceAtLeast(1)
            else -> 0
        }
        val avgSessionMin = if (sessions.isNotEmpty()) {
            ((mergedSeconds / sessions.size) / 60L).toInt()
        } else 25

        // Monthly 12-bar breakdown (Jan=0 .. Dec=11), active days, Golden Day, Study Eras, weekly record, hour histogram
        val monthlySec = LongArray(12)
        val hourlySec = LongArray(24)
        val dailyTotals = HashMap<LocalDate, Long>()
        val dailySubjectTotals = HashMap<LocalDate, HashMap<String, Long>>()
        val periodTotals = LongArray(3) // 0: Jan-Apr, 1: May-Aug, 2: Sep-Dec
        val periodSubjects = Array(3) { HashMap<String, Long>() }
        val periodNightCounts = IntArray(3)
        val periodSessionCounts = IntArray(3)
        val weeklyTotals = HashMap<String, Long>()
        val weekFields = WeekFields.ISO
        var weekendSec = 0L
        var nightCount = 0
        var morningCount = 0
        var earliestDate: LocalDate? = null

        sessions.forEach { s ->
            val zdt = Instant.ofEpochMilli(s.completedAtMillis).atZone(zoneId)
            val date = zdt.toLocalDate()
            if (earliestDate == null || date.isBefore(earliestDate)) earliestDate = date
            val monthIdx = (date.monthValue - 1).coerceIn(0, 11)
            val periodIdx = (monthIdx / 4).coerceIn(0, 2)
            val hour = zdt.hour.coerceIn(0, 23)
            monthlySec[monthIdx] += s.durationSeconds
            hourlySec[hour] += s.durationSeconds
            dailyTotals[date] = (dailyTotals[date] ?: 0L) + s.durationSeconds
            periodTotals[periodIdx] += s.durationSeconds
            periodSessionCounts[periodIdx]++
            if (hour >= 21 || hour < 4) periodNightCounts[periodIdx]++

            val cleanSubj = resolveCleanSubject(s.subject, s.modeName)
            if (cleanSubj != null) {
                val dayMap = dailySubjectTotals.getOrPut(date) { HashMap() }
                dayMap[cleanSubj] = (dayMap[cleanSubj] ?: 0L) + s.durationSeconds
                periodSubjects[periodIdx][cleanSubj] = (periodSubjects[periodIdx][cleanSubj] ?: 0L) + s.durationSeconds
            }

            val wkKey = "${date.get(weekFields.weekBasedYear())}-W${date.get(weekFields.weekOfWeekBasedYear())}"
            weeklyTotals[wkKey] = (weeklyTotals[wkKey] ?: 0L) + s.durationSeconds

            if (date.dayOfWeek.value >= 6) weekendSec += s.durationSeconds
            if (hour >= 21 || hour < 4) nightCount++
            if (hour in 5..10) morningCount++
        }

        // If reconciled with a League floor when raw sessions were sparse, place delta into current month
        if (authoritativeYearSeconds > mergedSeconds) {
            val currentMonthIdx = (LocalDate.now(zoneId).monthValue - 1).coerceIn(0, 11)
            val deltaSec = authoritativeYearSeconds - mergedSeconds
            monthlySec[currentMonthIdx] += deltaSec
            periodTotals[(currentMonthIdx / 4).coerceIn(0, 2)] += deltaSec
        }

        val monthlyMinutes = monthlySec.map { (it / 60L).toInt() }
        val peakMonthIdx = monthlyMinutes.indices.maxByOrNull { monthlyMinutes[it] } ?: 0
        val peakMonthMin = monthlyMinutes.getOrElse(peakMonthIdx) { 0 }
        val peakMonthName = if (peakMonthMin > 0) MONTH_NAMES_TR[peakMonthIdx] else "—"

        val activeDays = maxOf(
            dailyTotals.count { it.value >= 60L },
            if (totalMinutes > 0) 1 else 0,
        )
        val avgActiveDayMin = if (activeDays > 0) (totalMinutes / activeDays) else 0

        val longestStreakInYear = computeLongestStreakDays(dailyTotals)
        val bestStreakDays = maxOf(longestStreakInYear, leagueSnapshot.streakDays)

        val peakWeekSec = maxOf(weeklyTotals.values.maxOrNull() ?: 0L, leagueWeeklyFloor)
        val weeklyRecordMin = (peakWeekSec / 60L).toInt()

        // Find peak 3-hour rolling focus window (e.g. "21:00 – 00:00")
        var bestWindowStart = 20
        var bestWindowSec = -1L
        for (startH in 0..23) {
            val sum3 = hourlySec[startH] + hourlySec[(startH + 1) % 24] + hourlySec[(startH + 2) % 24]
            if (sum3 > bestWindowSec) {
                bestWindowSec = sum3
                bestWindowStart = startH
            }
        }
        val peakHourWindow = if (bestWindowSec > 0L) {
            val endH = (bestWindowStart + 3) % 24
            String.format(Locale.US, "%02d:00 – %02d:00", bestWindowStart, endH)
        } else {
            "Henüz oluşmadı"
        }

        val weekendPct = if (mergedSeconds > 0L) {
            ((weekendSec.toDouble() / mergedSeconds.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        // Real Subject Ranking (Top 5) using canonical subject + modeName extraction
        val bySubjectSec = LinkedHashMap<String, Long>()
        sessions.forEach { s ->
            val subj = resolveCleanSubject(s.subject, s.modeName)
            if (subj != null) {
                bySubjectSec[subj] = (bySubjectSec[subj] ?: 0L) + s.durationSeconds
            }
        }
        val totalTaggedSec = bySubjectSec.values.sum().coerceAtLeast(1L)
        val topSubjects = bySubjectSec.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (name, sec) ->
                WrappedSubjectShare(
                    subject = name,
                    minutes = (sec / 60L).toInt(),
                    percent = ((sec.toDouble() / totalTaggedSec.toDouble()) * 100.0).roundToInt().coerceIn(1, 100),
                )
            }

        val topSubj = topSubjects.getOrNull(0)?.subject
            ?: primaryFallbackSubject.trim().ifBlank { "Genel Odak" }
        val secondSubj = topSubjects.getOrNull(1)?.subject ?: ""

        val denom = sessions.size.coerceAtLeast(1).toFloat()
        val persona = inferPersona(avgSessionMin, nightCount / denom, morningCount / denom)

        val resolvedTierTitle = leagueSnapshot.tierTitle?.takeIf { it.isNotBlank() }
            ?: peakWeekSec.toTier().label

        val twin = computeAnonymousSharkTwin(
            targetExam = targetExam,
            topSubject = topSubj,
            secondSubject = secondSubj.ifBlank { topSubj },
            persona = persona,
            totalFocusMinutes = totalMinutes,
        )

        // Golden Day (Altın Gün): single day with maximum focus minutes
        val bestDayEntry = dailyTotals.maxByOrNull { it.value }
        val goldenDay = bestDayEntry?.takeIf { it.value >= 60L }?.let { (date, sec) ->
            val domSubj = dailySubjectTotals[date]?.maxByOrNull { it.value }?.key ?: topSubj
            WrappedGoldenDay(
                dateLabel = "${date.dayOfMonth} ${MONTH_NAMES_TR[(date.monthValue - 1).coerceIn(0, 11)]}",
                minutes = (sec / 60L).toInt(),
                topSubject = domSubj,
            )
        }

        // First Session Date label
        val firstSessionDateLabel = earliestDate?.let { d ->
            "${d.dayOfMonth} ${MONTH_NAMES_TR[(d.monthValue - 1).coerceIn(0, 11)]} ${d.year}"
        } ?: "$year"

        // Study Eras (3 seasonal chapters matching Spotify Wrapped Eras)
        val studyEras = buildStudyEras(
            periodTotals = periodTotals,
            periodSubjects = periodSubjects,
            periodNightCounts = periodNightCounts,
            periodSessionCounts = periodSessionCounts,
            fallbackSubject = topSubj,
        )

        val realWorldComparison = computeRealWorldComparison(totalMinutes)
        val subjectQuiz = buildSubjectQuiz(
            topSubject = topSubj,
            topSubjects = topSubjects,
            year = year,
            seedMinutes = totalMinutes,
        )
        val leagueComparisonSummary = computeLeagueComparisonSummary(
            tierTitle = resolvedTierTitle,
            weeklyRecordMinutes = weeklyRecordMin,
            bestStreakDays = bestStreakDays,
            mentorPoints = leagueSnapshot.mentorPoints,
        )

        return SharkWrappedSummary(
            year = year,
            totalFocusMinutes = totalMinutes,
            totalSessions = effectiveSessionCount,
            longestSessionMinutes = longestMin,
            topSubject = topSubj,
            secondSubject = secondSubj,
            persona = persona,
            examNetDelta = examNetDelta,
            examCount = examCount,
            conqueredErrorCount = conqueredErrorCount,
            twinMatch = twin,
            activeStudyDays = activeDays,
            avgActiveDayMinutes = avgActiveDayMin,
            monthlyMinutes = monthlyMinutes,
            peakMonthName = peakMonthName,
            peakMonthMinutes = peakMonthMin,
            peakHourWindowLabel = peakHourWindow,
            weekendSharePercent = weekendPct,
            topSubjects = topSubjects,
            bestExamNet = bestExamNet,
            totalLoggedErrorCount = totalLoggedErrorCount,
            leagueTierTitle = resolvedTierTitle,
            bestStreakDays = bestStreakDays,
            weeklyRecordMinutes = weeklyRecordMin,
            mentorPoints = leagueSnapshot.mentorPoints,
            unlockedBadgesCount = leagueSnapshot.unlockedBadgesCount,
            isCloudSynced = leagueSnapshot.syncedFromCloud,
            firstSessionDateLabel = firstSessionDateLabel,
            realWorldComparison = realWorldComparison,
            goldenDay = goldenDay,
            studyEras = studyEras,
            subjectQuiz = subjectQuiz,
            leagueComparisonSummary = leagueComparisonSummary,
        )
    }

    internal fun computeRealWorldComparison(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        return when {
            safe >= 6_000 -> {
                val flights = (safe / 660).coerceAtLeast(1)
                val lessons = (safe / 45).coerceAtLeast(1)
                "Yaklaşık $flights İstanbul–Tokyo uçuşu veya $lessons tam ders saati"
            }
            safe >= 600 -> {
                val films = (safe / 120).coerceAtLeast(1)
                val lessons = (safe / 45).coerceAtLeast(1)
                "Yaklaşık $films uzun metraj film veya $lessons tam ders saati"
            }
            safe >= 90 -> {
                val lessons = (safe / 45).coerceAtLeast(1)
                "Yaklaşık $lessons tam ders saati kesintisiz emek"
            }
            safe > 0 -> "İlk odak bloklarıyla ritim kuruldu"
            else -> "İlk odak oturumunla hikâyen başlasın"
        }
    }

    internal fun buildStudyEras(
        periodTotals: LongArray,
        periodSubjects: Array<HashMap<String, Long>>,
        periodNightCounts: IntArray,
        periodSessionCounts: IntArray,
        fallbackSubject: String,
    ): List<WrappedStudyEra> {
        val periodLabels = listOf("Ocak – Nisan", "Mayıs – Ağustos", "Eylül – Aralık")
        val defaultTitles = listOf("Temel Kurucu", "Yaz Tempo Avcısı", "Sonbahar Maratonu")
        val maxPeriodSec = periodTotals.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        return (0..2).mapNotNull { idx ->
            val sec = periodTotals.getOrElse(idx) { 0L }
            if (sec < 60L) return@mapNotNull null
            val mins = (sec / 60L).toInt()
            val domSubj = periodSubjects[idx].maxByOrNull { it.value }?.key ?: fallbackSubject
            val nightRatio = periodNightCounts[idx].toFloat() / periodSessionCounts[idx].coerceAtLeast(1).toFloat()
            val eraTitle = when {
                sec == maxPeriodSec && mins >= 600 -> "Zirve Maraton Çağı"
                nightRatio >= 0.45f -> "Gece Derin Odak Çağı"
                mins >= 300 -> "İstikrar ve Hız Dönemi"
                else -> defaultTitles[idx]
            }
            WrappedStudyEra(
                periodLabel = periodLabels[idx],
                title = eraTitle,
                dominantSubject = domSubj,
                minutes = mins,
            )
        }
    }

    internal fun buildSubjectQuiz(
        topSubject: String,
        topSubjects: List<WrappedSubjectShare>,
        year: Int,
        seedMinutes: Int,
    ): WrappedQuizPrompt {
        val cleanTop = topSubject.trim().ifBlank { "Matematik" }
        val pool = LinkedHashSet<String>()
        pool.add(cleanTop)
        topSubjects.drop(1).forEach { if (pool.size < 3) pool.add(it.subject) }
        val defaults = listOf("Matematik", "Fizik", "Türkçe", "Kimya", "Biyoloji", "Tarih")
        defaults.forEach { if (pool.size < 3) pool.add(it) }
        val list = pool.take(3).toMutableList()
        // Deterministic rotation so the correct answer isn't always option A
        val shift = abs((year * 31 + seedMinutes + cleanTop.hashCode())) % list.size
        val rotated = List(list.size) { i -> list[(i + shift) % list.size] }
        val correctIdx = rotated.indexOf(cleanTop).coerceAtLeast(0)
        return WrappedQuizPrompt(
            question = "$year yılında en çok hangi derse odaklandın?",
            options = rotated,
            correctIndex = correctIdx,
        )
    }

    private fun computeLeagueComparisonSummary(
        tierTitle: String,
        weeklyRecordMinutes: Int,
        bestStreakDays: Int,
        mentorPoints: Int,
    ): String {
        val weeklyHours = weeklyRecordMinutes / 60
        return when {
            weeklyHours >= 35 -> "$tierTitle sınıfında haftalık ${weeklyHours}s tempo ile zirve dilimdesin."
            bestStreakDays >= 14 -> "$bestStreakDays günlük su serinle Lig'deki en düzenli ritimlerden biri."
            mentorPoints >= 200 -> "$mentorPoints Mentor puanı ve $tierTitle rütbesiyle güçlü bir sezon."
            else -> "$tierTitle sınıfında adım adım yükselen bir çalışma ritmi."
        }
    }

    private fun computeLongestStreakDays(dailyTotals: Map<LocalDate, Long>): Int {
        val activeDates = dailyTotals
            .filterValues { it >= 600L } // 10 min daily streak rule matching SharkLeagueSyncEngine
            .keys
            .sorted()
        if (activeDates.isEmpty()) return 0
        var best = 1
        var current = 1
        for (i in 1 until activeDates.size) {
            if (activeDates[i] == activeDates[i - 1].plusDays(1)) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    /**
     * Computes a deterministic, 100% privacy-safe anonymous Shark Twin
     * solely from anonymized study-habit buckets (never personal identity).
     */
    fun computeAnonymousSharkTwin(
        targetExam: String,
        topSubject: String,
        secondSubject: String,
        persona: StudyPersona,
        totalFocusMinutes: Int,
    ): SharkTwinMatch {
        val cleanExam = targetExam.trim().ifBlank { "YKS" }
        val cleanTop = topSubject.trim().ifBlank { "Matematik" }
        val cleanSecond = secondSubject.trim().ifBlank { "Türkçe" }
        val hoursBucket = (totalFocusMinutes / 60) / 50
        val fingerprint = "$cleanExam|$cleanTop|$cleanSecond|${persona.name}|$hoursBucket"
        val hash = abs(fingerprint.hashCode())

        val adj = TWIN_ADJECTIVES[hash % TWIN_ADJECTIVES.size]
        val noun = TWIN_NOUNS[(hash / 7) % TWIN_NOUNS.size]
        val tagNum = 101 + (hash % 898)
        val compatibility = 88 + (hash % 11) // 88%..98%

        val shared = listOf(cleanTop, cleanSecond).filter { it.isNotBlank() }.distinct()
        return SharkTwinMatch(
            codename = "$adj $noun #$tagNum",
            targetExam = cleanExam,
            sharedSubjects = shared,
            persona = persona,
            compatibilityPercent = compatibility,
        )
    }

    fun inferPersona(
        avgSessionMinutes: Int,
        nightRatio: Float,
        morningRatio: Float,
    ): StudyPersona = when {
        nightRatio >= 0.40f -> StudyPersona.NIGHT_SHARK
        morningRatio >= 0.40f -> StudyPersona.MORNING_STRATEGIST
        avgSessionMinutes >= 50 -> StudyPersona.MARATHON_HUNTER
        else -> StudyPersona.SPRINT_MASTER
    }

    /**
     * Builds the authoritative full-year [SharkWrappedSummary] combining:
     * 1. Local Room focus sessions,
     * 2. Firestore `students/{uid}/sessions` (+ legacy `focus_sessions`) for the entire target year,
     * 3. Shark League mirror (`students/{uid}`, `weeklyLeague/{uid}`, `SharkLeagueSyncEngine`, `StreakRepository`),
     * 4. Real mastered errors (`reps > 0 || state >= 2`) and Exam Analytics net progression.
     */
    suspend fun buildSummary(context: Context): SharkWrappedSummary = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val db = SharkMentorDatabase.getDatabase(appCtx)
        val prefs = UserPreferences.getInstance(appCtx)
        ExamAnalyticsRepository.ensureLoaded(appCtx)

        val year = resolveWrappedYear()
        val zoneId = ZoneId.systemDefault()
        val yearStartMs = LocalDate.of(year, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val yearEndMs = LocalDate.of(year + 1, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        // 1. Local Room sessions
        val localRecords = runCatching {
            db.sessionDao().getAllSessionsRaw().map { s ->
                WrappedSessionRecord(
                    cloudId = s.cloudId,
                    completedAtMillis = s.completedAt,
                    durationSeconds = s.durationSeconds,
                    subject = s.subject,
                    modeName = s.modeName,
                    source = "",
                )
            }
        }.getOrDefault(emptyList())

        // 2. Local League & Streak baseline
        val localLeagueStats = runCatching {
            SharkLeagueSyncEngine.computeAuthoritativeLocalWeeklyStats(appCtx)
        }.getOrNull()
        val localWaterStreak = runCatching {
            StreakRepository(appCtx).streakState.value.streakCount
        }.getOrDefault(0)
        val localBadgesCount = runCatching {
            SharkBadgeCatalog.getUnlockedBadgeIds(appCtx).size
        }.getOrDefault(0)

        // 3. Authoritative Cloud Fetch (Firestore sessions + legacy focus_sessions + League summary)
        var cloudRecords: List<WrappedSessionRecord> = emptyList()
        var cloudTotalSec = 0L
        var cloudWeeklySec = 0L
        var cloudStreak = 0
        var cloudMentorPoints = 0
        var cloudTierTitle: String? = null
        var cloudBadgesCount = 0
        var syncedFromCloud = false

        val auth = GoogleServicesHelper.getFirebaseAuth(appCtx)
        val uid = GoogleServicesHelper.getCurrentUser(auth, appCtx)
            ?.takeUnless { it.isAnonymous }
            ?.uid
        val firestore = GoogleServicesHelper.getFirebaseFirestore(appCtx)

        if (!uid.isNullOrBlank() && uid != "local_student" && uid != "student_default" && firestore != null) {
            withTimeoutOrNull(FIRESTORE_TIMEOUT_MS) {
                coroutineScope {
                    val studentRef = firestore.collection("students").document(uid)
                    val leagueRef = firestore.collection("institutions")
                        .document("GLOBAL_INDIVIDUAL")
                        .collection("weeklyLeague")
                        .document(uid)

                    val studentDeferred = async { runCatching { studentRef.get().await() }.getOrNull() }
                    val leagueDeferred = async { runCatching { leagueRef.get().await() }.getOrNull() }
                    val primarySessionsDeferred = async {
                        fetchFirestoreYearSessions(studentRef.collection("sessions"), yearStartMs, yearEndMs)
                    }

                    val studentDoc = studentDeferred.await()
                    val leagueDoc = leagueDeferred.await()
                    val primaryCloud = primarySessionsDeferred.await()

                    // Query legacy `focus_sessions` if primary `sessions` is sparse
                    val legacyCloud = if (primaryCloud.size < 5) {
                        fetchFirestoreYearSessions(studentRef.collection("focus_sessions"), yearStartMs, yearEndMs)
                    } else {
                        emptyList()
                    }
                    cloudRecords = primaryCloud + legacyCloud

                    if (studentDoc != null && studentDoc.exists()) {
                        syncedFromCloud = true
                        cloudTotalSec = (studentDoc.getLong("totalFocusSeconds") ?: 0L).coerceAtLeast(0L)
                        cloudWeeklySec = maxOf(
                            cloudWeeklySec,
                            (studentDoc.getLong("weeklyFocusSeconds") ?: 0L).coerceAtLeast(0L),
                        )
                        cloudStreak = maxOf(cloudStreak, (studentDoc.getLong("streakDays") ?: 0L).toInt())
                        cloudMentorPoints = maxOf(cloudMentorPoints, (studentDoc.getLong("mentorPoints") ?: 0L).toInt())
                        val storedTier = studentDoc.getString("assignedTier")
                            ?: studentDoc.getString("tier")
                        cloudTierTitle = parseTierTitle(storedTier) ?: cloudTierTitle
                        val remoteBadges = (studentDoc.get("unlockedBadges") as? List<*>)?.size ?: 0
                        cloudBadgesCount = maxOf(cloudBadgesCount, remoteBadges)
                    }

                    if (leagueDoc != null && leagueDoc.exists()) {
                        syncedFromCloud = true
                        cloudWeeklySec = maxOf(
                            cloudWeeklySec,
                            (leagueDoc.getLong("weeklyFocusSeconds") ?: 0L).coerceAtLeast(0L),
                        )
                        cloudStreak = maxOf(cloudStreak, (leagueDoc.getLong("streakDays") ?: 0L).toInt())
                        cloudMentorPoints = maxOf(cloudMentorPoints, (leagueDoc.getLong("mentorPoints") ?: 0L).toInt())
                        val lgTier = leagueDoc.getString("assignedTier") ?: leagueDoc.getString("tier")
                        cloudTierTitle = parseTierTitle(lgTier) ?: cloudTierTitle
                    }
                }
            }
        }

        val leagueSnapshot = WrappedLeagueSnapshot(
            totalFocusSeconds = cloudTotalSec,
            weeklyFocusSeconds = maxOf(localLeagueStats?.weeklyFocusSeconds ?: 0L, cloudWeeklySec),
            streakDays = maxOf(localLeagueStats?.streakDays ?: 0, localWaterStreak, cloudStreak),
            mentorPoints = cloudMentorPoints,
            tierTitle = cloudTierTitle,
            unlockedBadgesCount = maxOf(localBadgesCount, cloudBadgesCount),
            syncedFromCloud = syncedFromCloud,
        )

        // 4. Target-year Exam progression
        val exams = ExamAnalyticsRepository.examsFlow.value
            .filter { it.examDateMillis in yearStartMs until yearEndMs }
            .sortedBy { it.examDateMillis }
        val netDelta = if (exams.size >= 2) exams.last().totalNet - exams.first().totalNet else null
        val bestNet = exams.maxOfOrNull { it.totalNet }

        // 5. Real mastered/reviewed Error Bank questions (`reps > 0 || state >= 2`)
        val allErrors = runCatching { db.errorQuestionDao().getAllQuestionsRaw() }.getOrDefault(emptyList())
        val masteredErrors = allErrors.count { it.reps > 0 || it.state >= 2 }

        aggregateYearSummary(
            year = year,
            rawSessions = localRecords + cloudRecords,
            leagueSnapshot = leagueSnapshot,
            targetExam = prefs.studentTargetExam ?: "YKS",
            primaryFallbackSubject = prefs.primaryFocusSubject,
            examCount = exams.size,
            examNetDelta = netDelta,
            bestExamNet = bestNet,
            conqueredErrorCount = masteredErrors,
            totalLoggedErrorCount = allErrors.size,
            zoneId = zoneId,
        )
    }

    private suspend fun fetchFirestoreYearSessions(
        collection: com.google.firebase.firestore.CollectionReference,
        yearStartMs: Long,
        yearEndMs: Long,
    ): List<WrappedSessionRecord> {
        val docs = runCatching {
            collection
                .whereGreaterThanOrEqualTo("completedAt", yearStartMs)
                .whereLessThan("completedAt", yearEndMs)
                .orderBy("completedAt", Query.Direction.DESCENDING)
                .limit(MAX_CLOUD_YEAR_SESSIONS)
                .get()
                .await()
                .documents
        }.getOrNull().orEmpty()

        // Fallback query without range filter if legacy docs stored `timestamp` instead of `completedAt`
        val resolvedDocs = if (docs.isNotEmpty()) {
            docs
        } else {
            runCatching {
                collection.limit(600L).get().await().documents
            }.getOrNull().orEmpty()
        }

        return resolvedDocs.mapNotNull { doc -> parseSessionDocument(doc) }
    }

    private fun parseSessionDocument(doc: DocumentSnapshot): WrappedSessionRecord? {
        val completedAt = extractMillis(doc.get("completedAt"))
            ?: extractMillis(doc.get("timestamp"))
            ?: extractMillis(doc.get("endTime"))
            ?: return null
        val durationSec = doc.getLong("durationSeconds")
            ?: (doc.getDouble("durationSeconds")?.toLong())
            ?: ((doc.getLong("durationMinutes") ?: 0L) * 60L)
        if (durationSec < 60L) return null
        return WrappedSessionRecord(
            cloudId = doc.id,
            completedAtMillis = completedAt,
            durationSeconds = durationSec,
            subject = doc.getString("subject").orEmpty(),
            modeName = doc.getString("modeName") ?: doc.getString("mode").orEmpty(),
            source = doc.getString("source").orEmpty(),
        )
    }

    private fun extractMillis(raw: Any?): Long? = when (raw) {
        is Long -> raw.takeIf { it > 0L }
        is Number -> raw.toLong().takeIf { it > 0L }
        is Timestamp -> raw.toDate().time
        else -> null
    }

    private fun parseTierTitle(raw: String?): String? {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank()) return null
        return SharkTier.entries.firstOrNull {
            it.name.equals(clean, ignoreCase = true) || it.label.equals(clean, ignoreCase = true)
        }?.label ?: clean
    }

    /**
     * Renders a crisp, Spotify Wrapped / Apple Replay-grade 1080×1920 (9:16) editorial PNG card
     * supporting 4 poster themes (Ocean, Altın Varak, Pamuk Kağıt, Obsidian) and optional
     * individual slide spotlight sharing.
     */
    fun generateStoryPng(
        context: Context,
        summary: SharkWrappedSummary,
        theme: WrappedPosterTheme = WrappedPosterTheme.OCEAN,
        slideFocusIndex: Int? = null,
    ): File {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val artwork = runCatching {
            BitmapFactory.decodeResource(context.resources, theme.bgDrawableRes)
        }.getOrNull()

        if (artwork != null) {
            canvas.drawBitmap(artwork, null, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
            artwork.recycle()
            val scrimColors = if (theme.isLight) {
                intArrayOf(
                    Color.argb(120, 245, 241, 230),
                    Color.argb(90, 245, 241, 230),
                    Color.argb(150, 245, 241, 230),
                )
            } else {
                intArrayOf(
                    Color.argb(150, 5, 11, 20),
                    Color.argb(115, 5, 11, 20),
                    Color.argb(190, 5, 11, 20),
                )
            }
            val scrimPaint = Paint().apply {
                shader = LinearGradient(0f, 0f, 0f, h.toFloat(), scrimColors, null, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrimPaint)
        } else {
            val baseCol = Color.parseColor(theme.bgHex)
            canvas.drawColor(baseCol)
        }

        val accentColor = Color.parseColor(theme.accentHex)
        val textColor = Color.parseColor(theme.textHex)
        val mutedColor = Color.parseColor(theme.mutedHex)

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isLight) Color.argb(195, 255, 253, 248) else Color.argb(135, 8, 16, 28)
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isLight) Color.argb(55, 31, 28, 24) else Color.argb(65, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val eyebrowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 34f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val heroPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 116f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cardTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 52f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val smallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        fun drawClipped(text: String, x: Float, y: Float, maxW: Float, paint: TextPaint) {
            val safe = TextUtils.ellipsize(text, paint, maxW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(safe, x, y, paint)
        }

        fun fmtDur(mins: Int): String {
            val hPart = mins / 60
            val mPart = mins % 60
            return when {
                hPart > 0 && mPart > 0 -> "${hPart}s ${mPart}dk"
                hPart > 0 -> "${hPart}s"
                else -> "${mPart}dk"
            }
        }

        // Header
        val slideTag = when (slideFocusIndex) {
            2 -> "ALTIN GÜNÜN · ${summary.year}"
            4 -> "TOP 5 DERS · ${summary.year}"
            5 -> "ÇALIŞMA EVRELERİN · ${summary.year}"
            6 -> "ÇALIŞMA KİŞİLİĞİN · ${summary.year}"
            8 -> "KÖPEKBALIĞI İKİZİN · ${summary.year}"
            else -> "SHARK ÖZETİ ${summary.year}"
        }
        drawClipped(slideTag, 84f, 168f, 900f, eyebrowPaint)
        canvas.drawRoundRect(RectF(84f, 194f, 224f, 202f), 4f, 4f, accentPaint)

        // Hero KPI
        val hours = summary.totalFocusMinutes / 60
        val mins = summary.totalFocusMinutes % 60
        drawClipped("Yıllık Toplam Odak", 84f, 290f, 900f, bodyPaint)
        drawClipped("${hours}s ${mins}dk", 84f, 412f, 912f, heroPaint)
        drawClipped(
            summary.realWorldComparison.ifBlank {
                "${summary.activeStudyDays} aktif gün · ${summary.totalSessions} oturum · Seri ${summary.bestStreakDays} gün"
            },
            84f,
            476f,
            912f,
            bodyPaint,
        )

        // Card 1: 12-Month Mini Rhythm Chart + Golden Day
        val c1 = RectF(84f, 540f, 996f, 910f)
        canvas.drawRoundRect(c1, 36f, 36f, cardPaint)
        canvas.drawRoundRect(c1, 36f, 36f, cardBorderPaint)
        val goldenSuffix = summary.goldenDay?.let { " · Altın Gün: ${it.dateLabel}" } ?: ""
        drawClipped("12 Aylık Ritim · Zirve: ${summary.peakMonthName}$goldenSuffix", 126f, 610f, 828f, bodyPaint)

        val maxM = (summary.monthlyMinutes.maxOrNull() ?: 1).coerceAtLeast(1)
        val barAreaLeft = 126f
        val barAreaBottom = 820f
        val barMaxH = 148f
        val slotW = 828f / 12f
        val barW = slotW * 0.56f
        val dimBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isLight) Color.argb(75, 31, 28, 24) else Color.argb(95, 255, 255, 255)
        }
        val peakIdx = summary.monthlyMinutes.indices.maxByOrNull { summary.monthlyMinutes[it] } ?: -1

        summary.monthlyMinutes.forEachIndexed { idx, mVal ->
            val ratio = (mVal.toFloat() / maxM.toFloat()).coerceIn(0f, 1f)
            val bh = (barMaxH * ratio).coerceAtLeast(if (mVal > 0) 10f else 4f)
            val bx = barAreaLeft + idx * slotW + (slotW - barW) / 2f
            val rect = RectF(bx, barAreaBottom - bh, bx + barW, barAreaBottom)
            canvas.drawRoundRect(rect, 8f, 8f, if (idx == peakIdx && mVal > 0) accentPaint else dimBarPaint)
            canvas.drawText(MONTH_SHORT_TR[idx].take(1), bx + barW * 0.22f, barAreaBottom + 36f, smallPaint)
        }

        // Card 2: Top Subjects Podium & Study Persona
        val c2 = RectF(84f, 945f, 996f, 1275f)
        canvas.drawRoundRect(c2, 36f, 36f, cardPaint)
        canvas.drawRoundRect(c2, 36f, 36f, cardBorderPaint)
        drawClipped("En Güçlü Dersler & Kişilik", 126f, 1015f, 828f, bodyPaint)
        drawClipped("1. ${summary.topSubject}", 126f, 1098f, 828f, cardTitlePaint)
        val podiumSub = summary.topSubjects.drop(1).take(2).mapIndexed { i, s ->
            "${i + 2}. ${s.subject} (%${s.percent})"
        }.joinToString("  ·  ")
        drawClipped(
            if (podiumSub.isNotBlank()) podiumSub else "${summary.persona.title} · ${summary.peakHourWindowLabel}",
            126f,
            1168f,
            828f,
            bodyPaint,
        )
        drawClipped(
            "${summary.persona.title} · Zirve saat ${summary.peakHourWindowLabel} · ${summary.activeStudyDays} aktif gün",
            126f,
            1228f,
            828f,
            smallPaint,
        )

        // Card 3: Shark League, Exams & Twin
        val c3 = RectF(84f, 1310f, 996f, 1650f)
        canvas.drawRoundRect(c3, 36f, 36f, cardPaint)
        canvas.drawRoundRect(c3, 36f, 36f, cardBorderPaint)
        drawClipped("Shark Ligi & Köpekbalığı İkizin", 126f, 1380f, 828f, bodyPaint)
        drawClipped("${summary.leagueTierTitle} · ${summary.bestStreakDays} Gün Seri", 126f, 1462f, 828f, cardTitlePaint)
        val examLine = summary.examNetDelta?.let {
            val sign = if (it >= 0) "+" else ""
            "$sign${String.format(Locale.US, "%.1f", it)} Net · ${summary.conqueredErrorCount} çözülen hata · İkiz: ${summary.twinMatch.codename}"
        } ?: "${summary.conqueredErrorCount} çözülen hata · İkiz: ${summary.twinMatch.codename} (%${summary.twinMatch.compatibilityPercent})"
        drawClipped(examLine, 126f, 1540f, 828f, bodyPaint)
        drawClipped(
            "Haftalık Rekor: ${fmtDur(summary.weeklyRecordMinutes)} · ${summary.mentorPoints} Mentor Puanı",
            126f,
            1602f,
            828f,
            smallPaint,
        )

        // Clean Brand Footer
        drawClipped("SharkMentor Study · ${theme.title}", 84f, 1815f, 900f, eyebrowPaint)

        val dir = File(context.cacheDir, "wrapped").apply { mkdirs() }
        val suffix = slideFocusIndex?.let { "_s$it" } ?: ""
        val file = File(dir, "shark_ozeti_${summary.year}_${theme.name.lowercase(Locale.US)}$suffix.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bmp.recycle()
        return file
    }

    fun shareStoryPng(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Shark Özetini Paylaş").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }
}
