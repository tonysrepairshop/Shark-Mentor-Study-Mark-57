package com.example.sharkmentor.core.exam

import java.util.UUID
import kotlin.math.round

enum class ExamCategory(
    val displayName: String,
    val wrongPenaltyDivisor: Double,
    val defaultSubjects: List<Pair<String, Int>>,
) {
    TYT(
        displayName = "TYT",
        wrongPenaltyDivisor = 4.0,
        defaultSubjects = listOf(
            "Türkçe" to 40,
            "Sosyal Bilimler" to 20,
            "Matematik" to 40,
            "Fen Bilimleri" to 20,
        ),
    ),
    AYT_SAY(
        displayName = "AYT Sayısal",
        wrongPenaltyDivisor = 4.0,
        defaultSubjects = listOf(
            "Matematik" to 40,
            "Fizik" to 14,
            "Kimya" to 13,
            "Biyoloji" to 13,
        ),
    ),
    AYT_EA(
        displayName = "AYT Eşit Ağırlık",
        wrongPenaltyDivisor = 4.0,
        defaultSubjects = listOf(
            "Matematik" to 40,
            "Edebiyat" to 24,
            "Tarih-1" to 10,
            "Coğrafya-1" to 6,
        ),
    ),
    AYT_SOZ(
        displayName = "AYT Sözel",
        wrongPenaltyDivisor = 4.0,
        defaultSubjects = listOf(
            "Edebiyat" to 24,
            "Tarih-1" to 10,
            "Coğrafya-1" to 6,
            "Tarih-2" to 11,
            "Coğrafya-2" to 11,
            "Felsefe Grubu" to 12,
            "Din Kültürü" to 6,
        ),
    ),
    LGS(
        displayName = "LGS",
        wrongPenaltyDivisor = 3.0,
        defaultSubjects = listOf(
            "Türkçe" to 20,
            "Matematik" to 20,
            "Fen Bilimleri" to 20,
            "İnkılap Tarihi" to 10,
            "Din Kültürü" to 10,
            "İngilizce" to 10,
        ),
    ),
    KPSS(
        displayName = "KPSS",
        wrongPenaltyDivisor = 4.0,
        defaultSubjects = listOf(
            "Türkçe" to 30,
            "Matematik" to 30,
            "Tarih" to 27,
            "Coğrafya" to 18,
            "Vatandaşlık" to 15,
        ),
    );

    fun computeNet(correct: Int, wrong: Int): Double {
        val raw = correct.toDouble() - (wrong.toDouble() / wrongPenaltyDivisor)
        return round(raw * 100.0) / 100.0
    }
}

enum class ExamSource(val label: String) {
    OKULIZYON_PDF("Okulizyon PDF"),
    OKULIZYON_SCREENSHOT("Okulizyon Karne Fotoğrafı"),
    MANUAL_HOME("Ev Denemesi (Manuel)"),
    INSTITUTION_PORTAL("Kurum Karnesi"),
}

data class ExamSubjectScore(
    val subject: String,
    val questionCount: Int,
    val correct: Int,
    val wrong: Int,
    val blank: Int,
    val net: Double,
    val weakTopics: List<String> = emptyList(),
)

data class MockExamRecord(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val publisher: String = "Genel",
    val examDateMillis: Long = System.currentTimeMillis(),
    val category: ExamCategory = ExamCategory.TYT,
    val source: ExamSource = ExamSource.MANUAL_HOME,
    val subjects: List<ExamSubjectScore> = emptyList(),
    val totalNet: Double = subjects.sumOf { it.net },
    val notes: String = "",
    val syncedToErrorBank: Boolean = false,
)

data class WeakTopicRadarItem(
    val subject: String,
    val topic: String,
    val occurrences: Int,
    val estimatedLostNet: Double,
)
