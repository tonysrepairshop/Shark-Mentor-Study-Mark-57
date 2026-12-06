package com.example.sharkmentor.core.sharecard

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.example.sharkmentor.core.badges.SharkBadgeCatalog
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.FocusSessionEntity
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.example.sharkmentor.data.repository.StreakRepository
import com.example.sharkmentor.ui.viewmodel.SharkTier
import com.example.sharkmentor.ui.viewmodel.toTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class SharkCardTheme(val id: String, val label: String) {
    DEEP_OCEAN("deep_ocean", "Derin Okyanus"),
    GOLDEN_SHARK("golden_shark", "Altın Köpekbalığı"),
    MINIMAL_LIGHT("minimal_light", "Minimal Açık")
}

enum class SharkCardFormat(
    val id: String,
    val label: String,
    val widthPx: Int,
    val heightPx: Int
) {
    STORY_9_16("story", "Story (9:16)", 1080, 1920),
    SQUARE_1_1("square", "Kare (1:1)", 1080, 1080)
}

@Immutable
data class SubjectMinuteStat(
    val subject: String,
    val minutes: Long
)

@Immutable
data class WeeklySharkCardData(
    val displayName: String,
    val weekRangeLabel: String,
    val totalMinutes: Long,
    val sessionCount: Int,
    /** Exactly 7 values: Mon (index 0) .. Sun (index 6) in minutes. */
    val dailyMinutesMonToSun: List<Long>,
    val tierLabel: String,
    val leagueRank: Int? = null,
    val leagueTotalInTier: Int? = null,
    val streakDays: Int = 0,
    val streakFreezeCount: Int = 0,
    val mentorPoints: Int = 0,
    val topSubjects: List<SubjectMinuteStat> = emptyList(),
    val archetypeTitle: String = "Yükselen Yüzgeç",
    val archetypeSubtitle: String = "Adım adım istikrar kazanıyor"
)

/**
 * Mark 87 100% Local Weekly "Shark Raporu / Wrapped" Shareable PNG Card Engine.
 * Zero Firebase reads/writes, zero network cost — computes strictly from local Room + SharedPreferences
 * and renders crisp 1080x1920 (Story) or 1080x1080 (Square) PNG cards ready for Instagram/WhatsApp.
 */
object WeeklySharkCardEngine {

    private val DAY_LABELS_TR = listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz")
    private val TR_LOCALE = Locale("tr", "TR")

    // ── Pure-JVM Testable Aggregation & Formatting ───────────────────────────

    fun formatDurationLabel(totalMinutes: Long): String {
        val safe = totalMinutes.coerceAtLeast(0L)
        val h = safe / 60L
        val m = safe % 60L
        return when {
            h > 0L && m > 0L -> "$h sa $m dk"
            h > 0L -> "$h saat"
            else -> "$m dk"
        }
    }

    private val GENERIC_MODE_TOKENS = setOf(
        "POMODORO",
        "STOPWATCH",
        "BLOCK_90",
        "BLOCK90",
        "BLOCK 90",
        "FREE",
        "BREAK",
        "GENEL",
        "ODAK",
        "GENEL ODAK",
        "KRONOMETRE",
        "90 DK DERIN ODAK",
        "ZORUNLU MOLA",
        "PACE/KEEP",
        "PACE KEEP",
        "SERBEST",
        "SERBEST ODAK",
        "DERIN ODAK"
    )

    private fun foldTokenForModeCheck(value: String): String {
        return value.uppercase(Locale.ROOT)
            .replace('İ', 'I')
            .replace('Ş', 'S')
            .replace('Ğ', 'G')
            .replace('Ü', 'U')
            .replace('Ö', 'O')
            .replace('Ç', 'C')
            .trim()
    }

    fun normalizeRealSubjectOrEmpty(rawSubject: String?): String {
        val raw = rawSubject?.trim().orEmpty()
        if (raw.isBlank()) return ""
        if (foldTokenForModeCheck(raw) in GENERIC_MODE_TOKENS) return ""
        val normalized = CoachingEngine.formatCleanLeagueSubject(raw).trim()
        if (normalized.isBlank() || foldTokenForModeCheck(normalized) in GENERIC_MODE_TOKENS) {
            return ""
        }
        return normalized.take(28)
    }

    fun extractSubjectFromModeName(rawModeName: String?): String {
        val raw = rawModeName?.trim().orEmpty()
        if (raw.isBlank()) return "Genel Odak"
        val cleaned = when {
            raw.contains("•") -> raw.substringAfter("•").trim()
            raw.contains("|") -> raw.substringAfter("|").trim()
            raw.contains(" - ") -> raw.substringAfter(" - ").trim()
            raw.contains(":") -> raw.substringAfter(":").trim()
            else -> raw
        }
        return normalizeRealSubjectOrEmpty(cleaned).ifBlank { "Genel Odak" }
    }

    fun resolveSessionSubject(session: FocusSessionEntity): String {
        val fromColumn = normalizeRealSubjectOrEmpty(session.subject)
        if (fromColumn.isNotBlank()) return fromColumn
        return extractSubjectFromModeName(session.modeName)
    }

    fun resolveTopStudiedSubjectForWeek(sessions: List<FocusSessionEntity>): String {
        if (sessions.isEmpty()) return ""
        val subjectSeconds = linkedMapOf<String, Long>()
        for (session in sessions) {
            val sec = session.durationSeconds.coerceAtLeast(0L)
            if (sec <= 0L) continue
            val resolved = resolveSessionSubject(session)
            if (resolved.isNotBlank() && resolved != "Genel Odak") {
                subjectSeconds[resolved] = (subjectSeconds[resolved] ?: 0L) + sec
            }
        }
        return subjectSeconds.entries
            .maxByOrNull { it.value }
            ?.key
            .orEmpty()
    }

    fun computeArchetype(
        totalMinutes: Long,
        activeDaysCount: Int,
        peakHour: Int?,
        streakDays: Int
    ): Pair<String, String> {
        return when {
            totalMinutes >= 1500L -> "⚡ Derin Deniz Maratoncusu" to "Haftalık 25+ saatle durdurulamaz tempo"
            activeDaysCount >= 6 || streakDays >= 14 -> "🔥 İstikrar Makinesi" to "Hemen her gün masaya oturan disiplin"
            peakHour != null && (peakHour >= 21 || peakHour < 5) && totalMinutes >= 180L ->
                "🌙 Gece Avcısı" to "En yüksek odak verimi gece saatlerinde"
            peakHour != null && peakHour in 5..10 && totalMinutes >= 180L ->
                "🌅 Sabah Şampiyonu" to "Güne erken başlayıp fark açan stil"
            totalMinutes >= 600L -> "🦈 Keskin Yüzgeç" to "Güçlü haftalık çalışma ritmi"
            totalMinutes > 0L -> "🌊 Yükselen Dalga" to "Ritim oturuyor, her seans ileri taşır"
            else -> "🧭 Yeni Hafta Başlangıcı" to "İlk odak bloğunla haftayı ateşle"
        }
    }

    fun buildCardDataFromSessions(
        displayName: String,
        sessions: List<FocusSessionEntity>,
        weekStartDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        tierLabelOverride: String? = null,
        leagueRank: Int? = null,
        leagueTotalInTier: Int? = null,
        streakDays: Int = 0,
        streakFreezeCount: Int = 0,
        mentorPoints: Int = 0
    ): WeeklySharkCardData {
        val weekEndDate = weekStartDate.plusDays(6)
        val fmt = DateTimeFormatter.ofPattern("d MMM", TR_LOCALE)
        val rangeLabel = "${weekStartDate.format(fmt)} – ${weekEndDate.format(fmt)}"

        val dailySec = LongArray(7) { 0L }
        val subjectSec = LinkedHashMap<String, Long>()
        val hourSec = IntArray(24) { 0 }

        var totalSec = 0L
        sessions.forEach { session ->
            val sec = session.durationSeconds.coerceAtLeast(0L)
            if (sec <= 0L) return@forEach
            val zdt = Instant.ofEpochMilli(session.completedAt).atZone(zoneId)
            val date = zdt.toLocalDate()
            val dayOffset = java.time.temporal.ChronoUnit.DAYS.between(weekStartDate, date).toInt()
            if (dayOffset in 0..6) {
                dailySec[dayOffset] += sec
                totalSec += sec
                hourSec[zdt.hour.coerceIn(0, 23)] += sec.toInt().coerceAtMost(Int.MAX_VALUE / 4)
                val subj = resolveSessionSubject(session)
                subjectSec[subj] = (subjectSec[subj] ?: 0L) + sec
            }
        }

        val dailyMinutes = dailySec.map { it / 60L }
        val totalMinutes = totalSec / 60L
        val activeDays = dailyMinutes.count { it >= 10L }
        val peakHour = hourSec.indices
            .maxByOrNull { hourSec[it] }
            ?.takeIf { hourSec[it] > 0 }

        val realSubjectSec = subjectSec.filterKeys { it != "Genel Odak" }
        val topSubjects = (if (realSubjectSec.isNotEmpty()) realSubjectSec else subjectSec)
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { SubjectMinuteStat(it.key, (it.value / 60L).coerceAtLeast(1L)) }

        val (archTitle, archSub) = computeArchetype(
            totalMinutes = totalMinutes,
            activeDaysCount = activeDays,
            peakHour = peakHour,
            streakDays = streakDays
        )

        val resolvedTier = tierLabelOverride?.takeIf { it.isNotBlank() }
            ?: totalSec.toTier().label

        return WeeklySharkCardData(
            displayName = displayName.trim().ifBlank { "Shark Öğrencisi" }.take(28),
            weekRangeLabel = rangeLabel,
            totalMinutes = totalMinutes,
            sessionCount = sessions.count { it.durationSeconds > 0L },
            dailyMinutesMonToSun = dailyMinutes,
            tierLabel = resolvedTier,
            leagueRank = leagueRank,
            leagueTotalInTier = leagueTotalInTier,
            streakDays = streakDays.coerceAtLeast(0),
            streakFreezeCount = streakFreezeCount.coerceAtLeast(0),
            mentorPoints = mentorPoints.coerceAtLeast(0),
            topSubjects = topSubjects,
            archetypeTitle = archTitle,
            archetypeSubtitle = archSub
        )
    }

    // ── 100% Local Data Loader (0 Firestore Reads) ───────────────────────────

    suspend fun loadWeeklyCardData(
        context: Context,
        displayNameOverride: String? = null,
        tierOverride: SharkTier? = null,
        leagueRank: Int? = null,
        leagueTotalInTier: Int? = null,
        weeklyFocusSecondsHint: Long = 0L
    ): WeeklySharkCardData = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val mondayMs = monday.atStartOfDay(zone).toInstant().toEpochMilli()

        val db = SharkMentorDatabase.getDatabase(appCtx)
        val weekSessions = runCatching { db.sessionDao().getSessionsSince(mondayMs) }.getOrDefault(emptyList())
        val streakRepo = StreakRepository(appCtx)
        val streakState = runCatching { streakRepo.streakState.value }
            .getOrElse { com.example.sharkmentor.data.repository.StreakState() }
        val mentorPts = runCatching { SharkBadgeCatalog.getMentorPoints(appCtx) }.getOrDefault(0)

        val name = displayNameOverride?.takeIf { it.isNotBlank() }
            ?: runCatching { UserPreferences.getInstance(appCtx).studentName }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: GoogleServicesHelper.getCurrentUser(context = appCtx)?.displayName?.takeIf { it.isNotBlank() }
            ?: "Shark Öğrencisi"

        val base = buildCardDataFromSessions(
            displayName = name,
            sessions = weekSessions,
            weekStartDate = monday,
            zoneId = zone,
            tierLabelOverride = tierOverride?.label,
            leagueRank = leagueRank,
            leagueTotalInTier = leagueTotalInTier,
            streakDays = streakState.streakCount,
            streakFreezeCount = streakState.streakFreezeAvailable,
            mentorPoints = mentorPts
        )

        val hintMinutes = (weeklyFocusSecondsHint / 60L).coerceAtLeast(0L)
        if (hintMinutes > base.totalMinutes) {
            base.copy(totalMinutes = hintMinutes)
        } else {
            base
        }
    }

    // ── High-Resolution PNG Canvas Renderer (1080x1920 & 1080x1080) ──────────

    fun renderCardBitmap(
        data: WeeklySharkCardData,
        theme: SharkCardTheme,
        format: SharkCardFormat
    ): Bitmap {
        val w = format.widthPx
        val h = format.heightPx
        val isStory = format == SharkCardFormat.STORY_9_16
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val palette = paletteFor(theme)

        // 1. Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(palette.bgStart, palette.bgMid, palette.bgEnd),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle ambient orbs
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentGlow
        }
        canvas.drawCircle(w * 0.88f, h * 0.14f, w * 0.34f, orbPaint)
        canvas.drawCircle(w * 0.12f, h * 0.86f, w * 0.28f, orbPaint)

        val padX = 72f
        val contentW = w - padX * 2f
        var y = if (isStory) 118f else 72f

        // 2. Top Brand Row + Week Range Pill
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentPrimary
            textSize = if (isStory) 30f else 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        canvas.drawText("SHARK MENTOR STUDY", padX, y, brandPaint)

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textSecondary
            textSize = if (isStory) 26f else 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(data.weekRangeLabel, w - padX, y, pillTextPaint)

        y += if (isStory) 76f else 52f

        // 3. Student Name + Tier Headline
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textPrimary
            textSize = if (isStory) 54f else 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(data.displayName, padX, y, namePaint)

        val rankText = if (data.leagueRank != null && data.leagueTotalInTier != null) {
            "${data.tierLabel} Ligi • #${data.leagueRank} / ${data.leagueTotalInTier}"
        } else {
            "${data.tierLabel} Ligi"
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentSecondary
            textSize = if (isStory) 30f else 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        y += if (isStory) 46f else 38f
        canvas.drawText(rankText, padX, y, subPaint)

        y += if (isStory) 62f else 34f

        // 4. Hero Total Focus Card
        val heroHeight = if (isStory) 320f else 228f
        val heroRect = RectF(padX, y, w - padX, y + heroHeight)
        val heroCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
        val heroStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardStroke
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(heroRect, 36f, 36f, heroCardPaint)
        canvas.drawRoundRect(heroRect, 36f, 36f, heroStrokePaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textSecondary
            textSize = if (isStory) 28f else 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("HAFTALIK TOPLAM ODAK", padX + 44f, y + (if (isStory) 62f else 48f), labelPaint)

        val heroNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textPrimary
            textSize = if (isStory) 104f else 78f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            formatDurationLabel(data.totalMinutes),
            padX + 44f,
            y + (if (isStory) 182f else 132f),
            heroNumPaint
        )

        val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentPrimary
            textSize = if (isStory) 32f else 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(data.archetypeTitle, padX + 44f, y + (if (isStory) 244f else 178f), archPaint)

        val archSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textSecondary
            textSize = if (isStory) 24f else 21f
        }
        canvas.drawText(data.archetypeSubtitle, padX + 44f, y + (if (isStory) 282f else 208f), archSubPaint)

        y += heroHeight + (if (isStory) 40f else 24f)

        // 5. Mon-Sun Bar Chart Card
        val chartHeight = if (isStory) 390f else 248f
        val chartRect = RectF(padX, y, w - padX, y + chartHeight)
        canvas.drawRoundRect(chartRect, 32f, 32f, heroCardPaint)
        canvas.drawRoundRect(chartRect, 32f, 32f, heroStrokePaint)

        canvas.drawText("GÜNLÜK RİTİM (PZT – PAZ)", padX + 40f, y + (if (isStory) 54f else 42f), labelPaint)

        val bars = if (data.dailyMinutesMonToSun.size == 7) data.dailyMinutesMonToSun else List(7) { 0L }
        val maxDayMin = (bars.maxOrNull() ?: 0L).coerceAtLeast(30L)
        val chartLeft = padX + 48f
        val chartRight = w - padX - 48f
        val chartBottom = y + chartHeight - (if (isStory) 68f else 50f)
        val chartTop = y + (if (isStory) 105f else 78f)
        val maxBarH = (chartBottom - chartTop).coerceAtLeast(60f)
        val slotW = (chartRight - chartLeft) / 7f
        val barW = slotW * 0.52f

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val dayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textSecondary
            textSize = if (isStory) 26f else 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val barValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textPrimary
            textSize = if (isStory) 22f else 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val peakMin = bars.maxOrNull() ?: 0L
        bars.forEachIndexed { idx, mins ->
            val centerX = chartLeft + slotW * idx + slotW / 2f
            val ratio = (mins.toFloat() / maxDayMin.toFloat()).coerceIn(0f, 1f)
            val bh = if (mins > 0L) (maxBarH * ratio).coerceAtLeast(18f) else 10f
            val left = centerX - barW / 2f
            val right = centerX + barW / 2f
            val top = chartBottom - bh
            barPaint.color = when {
                mins > 0L && mins == peakMin -> palette.accentPrimary
                mins > 0L -> palette.accentSecondary
                else -> palette.barTrack
            }
            canvas.drawRoundRect(RectF(left, top, right, chartBottom), 14f, 14f, barPaint)
            if (mins > 0L) {
                val shortLabel = if (mins >= 60L) "${mins / 60}s" else "${mins}d"
                canvas.drawText(shortLabel, centerX, top - 12f, barValPaint)
            }
            canvas.drawText(DAY_LABELS_TR[idx], centerX, chartBottom + (if (isStory) 40f else 32f), dayTextPaint)
        }

        y += chartHeight + (if (isStory) 40f else 24f)

        // 6. 3-Column KPI Strip (Streak + Freeze | Sessions | Mentor Points)
        val kpiH = if (isStory) 176f else 132f
        val kpiGap = 22f
        val kpiW = (contentW - kpiGap * 2f) / 3f
        val kpis = listOf(
            Triple("SERİ & KALKAN", "${data.streakDays} Gün", "❄️ ${data.streakFreezeCount} dondurma"),
            Triple("SEANS SAYISI", "${data.sessionCount}", "Tamamlanan blok"),
            Triple("MENTOR PUANI", "${data.mentorPoints}", "Toplam puan")
        )
        kpis.forEachIndexed { idx, (kTitle, kVal, kSub) ->
            val left = padX + idx * (kpiW + kpiGap)
            val rect = RectF(left, y, left + kpiW, y + kpiH)
            canvas.drawRoundRect(rect, 26f, 26f, heroCardPaint)
            canvas.drawRoundRect(rect, 26f, 26f, heroStrokePaint)

            val ktPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textSecondary
                textSize = if (isStory) 20f else 17f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val kvPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textPrimary
                textSize = if (isStory) 44f else 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val ksPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentPrimary
                textSize = if (isStory) 22f else 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(kTitle, left + 24f, y + (if (isStory) 44f else 34f), ktPaint)
            canvas.drawText(kVal, left + 24f, y + (if (isStory) 106f else 82f), kvPaint)
            canvas.drawText(kSub, left + 24f, y + (if (isStory) 148f else 112f), ksPaint)
        }

        y += kpiH + (if (isStory) 40f else 22f)

        // 7. Top 3 Subjects Card (full on Story, compact on Square)
        if (isStory) {
            val subjCardH = 340f
            val subjRect = RectF(padX, y, w - padX, y + subjCardH)
            canvas.drawRoundRect(subjRect, 32f, 32f, heroCardPaint)
            canvas.drawRoundRect(subjRect, 32f, 32f, heroStrokePaint)
            canvas.drawText("EN ÇOK ÇALIŞILAN DERSLER", padX + 40f, y + 56f, labelPaint)

            val subjects = data.topSubjects
            if (subjects.isEmpty()) {
                val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textSecondary
                    textSize = 28f
                }
                canvas.drawText("Bu hafta ders seçerek ilk seansını kaydet!", padX + 40f, y + 145f, emptyPaint)
            } else {
                val maxSubjMin = subjects.maxOf { it.minutes }.coerceAtLeast(1L)
                var sy = y + 112f
                subjects.forEach { stat ->
                    val sNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.textPrimary
                        textSize = 30f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val sValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.accentSecondary
                        textSize = 28f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.RIGHT
                    }
                    canvas.drawText(stat.subject, padX + 40f, sy, sNamePaint)
                    canvas.drawText(formatDurationLabel(stat.minutes), w - padX - 40f, sy, sValPaint)

                    val trackRect = RectF(padX + 40f, sy + 16f, w - padX - 40f, sy + 34f)
                    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.barTrack }
                    canvas.drawRoundRect(trackRect, 9f, 9f, trackPaint)

                    val fillW = (trackRect.width() * (stat.minutes.toFloat() / maxSubjMin.toFloat())).coerceAtLeast(24f)
                    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentPrimary }
                    canvas.drawRoundRect(RectF(trackRect.left, trackRect.top, trackRect.left + fillW, trackRect.bottom), 9f, 9f, fillPaint)
                    sy += 76f
                }
            }
        } else if (data.topSubjects.isNotEmpty()) {
            val topLine = data.topSubjects.joinToString("  •  ") { "${it.subject} (${formatDurationLabel(it.minutes)})" }
            val topSubjPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textPrimary
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("📘 $topLine", padX, y + 26f, topSubjPaint)
        }

        // 8. Watermark Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textSecondary
            textSize = if (isStory) 26f else 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Shark Mentor Study • Haftalık Odak Kartı",
            w / 2f,
            h - (if (isStory) 62f else 36f),
            footerPaint
        )

        return bitmap
    }

    // ── Export: Share via FileProvider & Save to Gallery ─────────────────────

    fun shareCardPng(context: Context, bitmap: Bitmap, format: SharkCardFormat): Result<Unit> {
        return runCatching {
            val dir = File(context.cacheDir, "share_cards").apply { if (!exists()) mkdirs() }
            val file = File(dir, "shark_weekly_${format.id}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Bu haftaki Shark Mentor odak raporum! 🦈🔥")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Haftalık Shark Kartını Paylaş").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    suspend fun saveCardToGallery(
        context: Context,
        bitmap: Bitmap,
        format: SharkCardFormat
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "SharkMentor_Haftalik_${format.id}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SharkMentor")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Galeri kaydı oluşturulamadı.")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: throw IllegalStateException("Görsel yazılamadı.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Galeriye kaydedildi (Pictures/SharkMentor)"
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "SharkMentor"
                ).apply { if (!exists()) mkdirs() }
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                "Galeriye kaydedildi: ${outFile.name}"
            }
        }
    }

    private data class CardPalette(
        val bgStart: Int,
        val bgMid: Int,
        val bgEnd: Int,
        val accentGlow: Int,
        val cardBg: Int,
        val cardStroke: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val accentPrimary: Int,
        val accentSecondary: Int,
        val barTrack: Int
    )

    private fun paletteFor(theme: SharkCardTheme): CardPalette = when (theme) {
        SharkCardTheme.DEEP_OCEAN -> CardPalette(
            bgStart = Color.parseColor("#040E21"),
            bgMid = Color.parseColor("#0A2342"),
            bgEnd = Color.parseColor("#0F3D5E"),
            accentGlow = Color.argb(38, 56, 189, 248),
            cardBg = Color.argb(175, 15, 34, 61),
            cardStroke = Color.argb(95, 56, 189, 248),
            textPrimary = Color.parseColor("#F8FAFC"),
            textSecondary = Color.parseColor("#94A3B8"),
            accentPrimary = Color.parseColor("#38BDF8"),
            accentSecondary = Color.parseColor("#2EC4B6"),
            barTrack = Color.argb(90, 30, 58, 95)
        )
        SharkCardTheme.GOLDEN_SHARK -> CardPalette(
            bgStart = Color.parseColor("#0D0F18"),
            bgMid = Color.parseColor("#1D192B"),
            bgEnd = Color.parseColor("#2B1F14"),
            accentGlow = Color.argb(40, 251, 191, 36),
            cardBg = Color.argb(185, 29, 27, 42),
            cardStroke = Color.argb(105, 251, 191, 36),
            textPrimary = Color.parseColor("#FFFBEB"),
            textSecondary = Color.parseColor("#CBD5E1"),
            accentPrimary = Color.parseColor("#FBBF24"),
            accentSecondary = Color.parseColor("#FB923C"),
            barTrack = Color.argb(90, 68, 55, 42)
        )
        SharkCardTheme.MINIMAL_LIGHT -> CardPalette(
            bgStart = Color.parseColor("#F8FAFC"),
            bgMid = Color.parseColor("#EFF6FF"),
            bgEnd = Color.parseColor("#E0F2FE"),
            accentGlow = Color.argb(35, 14, 165, 233),
            cardBg = Color.argb(235, 255, 255, 255),
            cardStroke = Color.argb(90, 14, 165, 233),
            textPrimary = Color.parseColor("#0F172A"),
            textSecondary = Color.parseColor("#475569"),
            accentPrimary = Color.parseColor("#0284C7"),
            accentSecondary = Color.parseColor("#0D9488"),
            barTrack = Color.parseColor("#E2E8F0")
        )
    }
}
