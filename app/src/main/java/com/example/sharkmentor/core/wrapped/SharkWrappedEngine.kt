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
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.sharkmentor.R
import com.example.sharkmentor.core.exam.ExamAnalyticsRepository
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.preferences.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

enum class WrappedVisibilityWindow {
    /** Dec 1–31: Prominent banner on Home (Masa) + Profile. */
    HOME_BANNER_DECEMBER,
    /** Jan 1–31: Off Home, still accessible from Profile / Analytics. */
    PROFILE_ONLY_JANUARY,
    /** Feb 1–Nov 30: Hidden until next December. */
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
data class SharkTwinMatch(
    val codename: String,
    val targetExam: String,
    val sharedSubjects: List<String>,
    val persona: StudyPersona,
    val compatibilityPercent: Int,
)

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
)

object SharkWrappedEngine {

    private val TWIN_ADJECTIVES = listOf(
        "Kuzey", "Derin", "Mavi", "Gümüş", "Hızlı", "Sessiz", "Çevik", "Okyanus", "Kutup", "Sakin"
    )
    private val TWIN_NOUNS = listOf(
        "Yüzgeç", "Avcı", "Dalga", "Pusula", "Akıntı", "Kaptan", "Gözcü", "Rota"
    )

    /**
     * Spotify-style calendar visibility rule:
     * - December: Home + Profile
     * - January: Profile only (shows previous year's wrapped)
     * - Feb–Nov: Hidden (unless previewOverride is true)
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

    fun resolveWrappedYear(calendar: Calendar = Calendar.getInstance()): Int {
        val year = calendar.get(Calendar.YEAR)
        return if (calendar.get(Calendar.MONTH) == Calendar.JANUARY) year - 1 else year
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

        val shared = listOf(cleanTop, cleanSecond).distinct()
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

    suspend fun buildSummary(context: Context): SharkWrappedSummary = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val db = SharkMentorDatabase.getDatabase(appCtx)
        val prefs = UserPreferences.getInstance(appCtx)
        ExamAnalyticsRepository.ensureLoaded(appCtx)

        val year = resolveWrappedYear()
        val yearStartCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val yearEndCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year + 1)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val yearStartMs = yearStartCal.timeInMillis
        val yearEndMs = yearEndCal.timeInMillis

        // Accurate filtering: only real focus sessions in target year (excludes breaks, SharkGame test runs, <1 min aborts)
        val allRaw = runCatching { db.sessionDao().getAllSessionsRaw() }.getOrDefault(emptyList())
        val sessions = allRaw.filter { s ->
            val inYear = s.completedAt in yearStartMs until yearEndMs
            val isRealFocus = s.durationSeconds >= 60L &&
                !s.modeName.contains("Mola", ignoreCase = true) &&
                !s.modeName.contains("Break", ignoreCase = true) &&
                !s.modeName.contains("SharkGame", ignoreCase = true)
            inYear && isRealFocus
        }

        // Sum seconds first to avoid losing fractional minutes per session
        val totalSeconds = sessions.sumOf { it.durationSeconds.coerceAtLeast(0L) }
        val totalMinutes = (totalSeconds / 60L).toInt()
        val longestMin = ((sessions.maxOfOrNull { it.durationSeconds } ?: 0L) / 60L).toInt()
        val avgMin = if (sessions.isNotEmpty()) ((totalSeconds / sessions.size) / 60L).toInt() else 25

        // Subject ranking (only real non-blank subjects; fallback cleanly if none tagged)
        val bySubject = sessions
            .mapNotNull { s ->
                val clean = s.subject.trim()
                if (clean.isNotBlank() && !clean.equals("Genel", ignoreCase = true)) clean to s.durationSeconds else null
            }
            .groupBy { it.first }
            .mapValues { (_, list) -> list.sumOf { it.second } }
            .entries
            .sortedByDescending { it.value }
        val topSubj = bySubject.getOrNull(0)?.key ?: prefs.primaryFocusSubject.ifBlank { "Genel Odak" }
        val secondSubj = bySubject.getOrNull(1)?.key ?: if (topSubj == "Matematik") "Türkçe" else "Matematik"

        // Time-of-day ratios for Study Persona
        val cal = Calendar.getInstance()
        var nightCount = 0
        var morningCount = 0
        sessions.forEach { s ->
            cal.timeInMillis = s.completedAt
            val h = cal.get(Calendar.HOUR_OF_DAY)
            if (h >= 21 || h < 4) nightCount++
            if (h in 5..10) morningCount++
        }
        val denom = sessions.size.coerceAtLeast(1).toFloat()
        val persona = inferPersona(avgMin, nightCount / denom, morningCount / denom)

        // Exam net delta (target year exams)
        val exams = ExamAnalyticsRepository.examsFlow.value
            .filter { it.examDateMillis in yearStartMs until yearEndMs }
            .sortedBy { it.examDateMillis }
        val netDelta = if (exams.size >= 2) {
            exams.last().totalNet - exams.first().totalNet
        } else null

        // Conquered / tracked errors
        val errorCount = runCatching { db.errorQuestionDao().getAllQuestionsRaw().size }.getOrDefault(0)

        val twin = computeAnonymousSharkTwin(
            targetExam = prefs.studentTargetExam ?: "YKS",
            topSubject = topSubj,
            secondSubject = secondSubj,
            persona = persona,
            totalFocusMinutes = totalMinutes,
        )

        SharkWrappedSummary(
            year = year,
            totalFocusMinutes = totalMinutes,
            totalSessions = sessions.size,
            longestSessionMinutes = longestMin,
            topSubject = topSubj,
            secondSubject = secondSubj,
            persona = persona,
            examNetDelta = netDelta,
            examCount = exams.size,
            conqueredErrorCount = errorCount,
            twinMatch = twin,
        )
    }

    /**
     * Renders a crisp 1080x1920 (9:16) Instagram Story / WhatsApp PNG card
     * backed by the Nano Banana generated wrapped finale artwork.
     */
    fun generateStoryPng(context: Context, summary: SharkWrappedSummary): File {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val artwork = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.wrapped_bg_6)
        }.getOrNull()

        if (artwork != null) {
            canvas.drawBitmap(artwork, null, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
            artwork.recycle()
            val scrimPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        Color.argb(120, 4, 14, 24),
                        Color.argb(95, 4, 14, 24),
                        Color.argb(150, 4, 14, 24),
                    ),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrimPaint)
        } else {
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.parseColor("#071426"),
                        Color.parseColor("#0B253A"),
                        Color.parseColor("#0D3B46"),
                    ),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        }

        val accentPaint = Paint().apply {
            color = Color.parseColor("#2EC4B6")
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val kpiPaint = Paint().apply {
            color = Color.parseColor("#2EC4B6")
            textSize = 112f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 40f
            isAntiAlias = true
        }
        val cardPaint = Paint().apply {
            color = Color.argb(72, 7, 20, 38)
            isAntiAlias = true
        }
        val cardBorderPaint = Paint().apply {
            color = Color.argb(70, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            isAntiAlias = true
        }

        val hours = summary.totalFocusMinutes / 60
        val mins = summary.totalFocusMinutes % 60

        canvas.drawText("SHARK ÖZETİ ${summary.year}", 84f, 180f, labelPaint)
        canvas.drawRect(84f, 208f, 240f, 218f, accentPaint)

        canvas.drawText("Toplam Odak", 84f, 360f, labelPaint)
        canvas.drawText("${hours}s ${mins}dk", 84f, 480f, kpiPaint)

        // Card 1: Persona & Top Subject
        canvas.drawRoundRect(84f, 580f, 996f, 890f, 36f, 36f, cardPaint)
        canvas.drawRoundRect(84f, 580f, 996f, 890f, 36f, 36f, cardBorderPaint)
        canvas.drawText("Çalışma Kişiliğin", 132f, 660f, labelPaint)
        canvas.drawText(summary.persona.title, 132f, 750f, titlePaint)
        canvas.drawText("En çok: ${summary.topSubject} · ${summary.secondSubject}", 132f, 830f, labelPaint)

        // Card 2: Anonymous Shark Twin
        canvas.drawRoundRect(84f, 950f, 996f, 1300f, 36f, 36f, cardPaint)
        canvas.drawRoundRect(84f, 950f, 996f, 1300f, 36f, 36f, cardBorderPaint)
        canvas.drawText("Köpekbalığı İkizin (Anonim)", 132f, 1030f, labelPaint)
        canvas.drawText(summary.twinMatch.codename, 132f, 1120f, titlePaint)
        canvas.drawText(
            "%${summary.twinMatch.compatibilityPercent} uyum · ${summary.twinMatch.sharedSubjects.joinToString(" & ")}",
            132f,
            1210f,
            labelPaint,
        )

        // Card 3: Exams & Errors
        canvas.drawRoundRect(84f, 1360f, 996f, 1620f, 36f, 36f, cardPaint)
        canvas.drawRoundRect(84f, 1360f, 996f, 1620f, 36f, 36f, cardBorderPaint)
        val deltaStr = summary.examNetDelta?.let {
            val s = if (it >= 0) "+" else ""
            "$s${String.format(Locale.US, "%.1f", it)} Net"
        } ?: "${summary.examCount} Deneme"
        canvas.drawText("Deneme Trendi: $deltaStr", 132f, 1465f, labelPaint)
        canvas.drawText("Hata Kumbarası: ${summary.conqueredErrorCount} Soru", 132f, 1550f, labelPaint)

        // Clean brand footer
        canvas.drawText("Shark Mentor Study", 84f, 1810f, labelPaint)

        val dir = File(context.cacheDir, "wrapped").apply { mkdirs() }
        val file = File(dir, "shark_ozeti_${summary.year}.png")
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
        context.startActivity(Intent.createChooser(intent, "Shark Özetini Paylaş"))
    }
}
