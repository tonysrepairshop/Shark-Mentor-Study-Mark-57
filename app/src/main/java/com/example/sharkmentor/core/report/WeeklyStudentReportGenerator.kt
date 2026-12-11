package com.example.sharkmentor.core.report

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.sharkmentor.core.exam.MockExamRecord
import com.example.sharkmentor.core.exam.WeakTopicRadarItem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WeeklyReportSnapshot(
    val studentName: String,
    val targetExam: String,
    val weeklyFocusMinutes: Int,
    val dailyGoalMinutes: Int,
    val recentExams: List<MockExamRecord>,
    val topWeakTopics: List<WeakTopicRadarItem>,
    val dailyFocusMinutes: List<Int> = emptyList(),
    val generatedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Mark 89 One-Tap Weekly Student PDF Report Generator.
 *
 * Renders a clean 1-page A4 summary (focus minutes, exam net trend, Top-3 weak topics)
 * suitable for sharing with parents, school coaches, or self-review.
 */
object WeeklyStudentReportGenerator {

    fun generatePdfFile(context: Context, snapshot: WeeklyReportSnapshot): File {
        val document = PdfDocument()
        // A4 at 72 DPI: 595 x 842
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#0F172A") }
        val accentPaint = Paint().apply { color = Color.parseColor("#0D9488") }
        val cardBg = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subHeaderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 11.5f
            isAntiAlias = true
        }
        val kpiPaint = Paint().apply {
            color = Color.parseColor("#0D9488")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // Top Banner
        canvas.drawRect(0f, 0f, 595f, 96f, headerBg)
        canvas.drawRect(0f, 92f, 595f, 96f, accentPaint)
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale("tr", "TR"))
            .format(Date(snapshot.generatedAtMillis))
        canvas.drawText("Shark Mentor Study — Haftalık Gelişim Raporu", 36f, 44f, titlePaint)
        canvas.drawText(
            "${snapshot.studentName.ifBlank { "Öğrenci" }} · Hedef: ${snapshot.targetExam.ifBlank { "YKS" }} · $dateStr",
            36f,
            70f,
            subHeaderPaint,
        )

        // KPI Row
        val weeklyGoal = (snapshot.dailyGoalMinutes * 7).coerceAtLeast(60)
        val hours = snapshot.weeklyFocusMinutes / 60
        val mins = snapshot.weeklyFocusMinutes % 60
        val pct = ((snapshot.weeklyFocusMinutes * 100) / weeklyGoal).coerceIn(0, 999)
        val latestNet = snapshot.recentExams.firstOrNull()?.totalNet

        // Card 1: Focus
        canvas.drawRoundRect(36f, 120f, 286f, 204f, 12f, 12f, cardBg)
        canvas.drawRoundRect(36f, 120f, 286f, 204f, 12f, 12f, borderPaint)
        canvas.drawText("Haftalık Odak Süresi", 52f, 144f, bodyPaint)
        canvas.drawText("${hours}s ${mins}dk (%$pct)", 52f, 178f, kpiPaint)

        // Card 2: Latest Exam
        canvas.drawRoundRect(306f, 120f, 559f, 204f, 12f, 12f, cardBg)
        canvas.drawRoundRect(306f, 120f, 559f, 204f, 12f, 12f, borderPaint)
        canvas.drawText("Son Deneme Toplam Net", 322f, 144f, bodyPaint)
        canvas.drawText(
            if (latestNet != null) String.format(Locale.US, "%.2f Net", latestNet) else "Kayıt Yok",
            322f,
            178f,
            kpiPaint,
        )

        // Section 1: Recent Mock Exams
        var y = 244f
        canvas.drawText("Son Deneme Sınavları (Okulizyon & Ev)", 36f, y, sectionPaint)
        y += 22f
        if (snapshot.recentExams.isEmpty()) {
            canvas.drawText("Henüz deneme sınavı kaydı eklenmedi.", 36f, y, bodyPaint)
            y += 20f
        } else {
            snapshot.recentExams.take(6).forEach { exam ->
                val d = SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date(exam.examDateMillis))
                val line = "• $d | ${exam.title} (${exam.category.displayName}) — ${String.format(Locale.US, "%.2f", exam.totalNet)} Net [${exam.source.label}]"
                canvas.drawText(line.take(88), 42f, y, bodyPaint)
                y += 20f
            }
        }

        // Section 2: Top 3 Score-Draining Weak Topics
        y += 22f
        canvas.drawText("En Çok Puan Kaybettiren 3 Konu (Öncelik Radarı)", 36f, y, sectionPaint)
        y += 22f
        if (snapshot.topWeakTopics.isEmpty()) {
            canvas.drawText("Belirlenen tekrarlayan eksik konu bulunmuyor.", 36f, y, bodyPaint)
            y += 20f
        } else {
            snapshot.topWeakTopics.take(5).forEachIndexed { idx, item ->
                val line = "${idx + 1}. ${item.subject} — ${item.topic} (${item.occurrences} denemede, ~${String.format(Locale.US, "%.2f", item.estimatedLostNet)} net kayıp)"
                canvas.drawText(line.take(88), 42f, y, bodyPaint)
                y += 22f
            }
        }

        // Mini 7-Day Focus Bar Chart (if data present)
        if (snapshot.dailyFocusMinutes.isNotEmpty()) {
            y += 28f
            canvas.drawText("Son 7 Gün Odak Dağılımı (dk)", 36f, y, sectionPaint)
            y += 16f
            val days = listOf("6g", "5g", "4g", "3g", "2g", "Dün", "Bugün")
            val maxVal = (snapshot.dailyFocusMinutes.maxOrNull() ?: 1).coerceAtLeast(30)
            val chartTop = y
            val chartHeight = 76f
            val barWidth = 44f
            val gap = 22f
            snapshot.dailyFocusMinutes.take(7).forEachIndexed { idx, minsVal ->
                val bx = 48f + idx * (barWidth + gap)
                val barH = (minsVal.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f) * chartHeight
                canvas.drawRoundRect(bx, chartTop + (chartHeight - barH), bx + barWidth, chartTop + chartHeight, 6f, 6f, accentPaint)
                canvas.drawText(days.getOrElse(idx) { "" }, bx + 6f, chartTop + chartHeight + 16f, bodyPaint)
            }
        }

        // Footer
        canvas.drawText(
            "Shark Mentor Study (Mark 89) tarafından otomatik oluşturuldu.",
            36f,
            810f,
            Paint().apply {
                color = Color.parseColor("#94A3B8")
                textSize = 9.5f
                isAntiAlias = true
            },
        )

        document.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "shark_haftalik_rapor_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    fun sharePdfFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Shark Mentor Study — Haftalık Gelişim Raporu")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Haftalık Raporu Paylaş"))
    }
}
