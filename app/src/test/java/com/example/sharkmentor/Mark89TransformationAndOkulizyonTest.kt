package com.example.sharkmentor

import com.example.sharkmentor.core.exam.ExamAnalyticsRepository
import com.example.sharkmentor.core.exam.ExamCategory
import com.example.sharkmentor.core.exam.ExamSource
import com.example.sharkmentor.core.exam.ExamSubjectScore
import com.example.sharkmentor.core.exam.MockExamRecord
import com.example.sharkmentor.core.exam.OkulizyonReportParser
import com.example.sharkmentor.core.timer.LiveFocusSyncBridge
import com.example.sharkmentor.ui.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Mark89TransformationAndOkulizyonTest {

    @Test
    fun bottomBarHasFourPlusOneCleanStructureWithExamAnalyticsRoute() {
        val items = Screen.bottomBarItems
        assertEquals(5, items.size)
        assertEquals(listOf("Masa", "Plan", "Shark", "Stüdyo", "Lig"), items.map { it.label })
        assertEquals(Screen.Shark, items[2])
        assertEquals("exam_analytics", Screen.ExamAnalytics.route)
    }

    @Test
    fun examCategoryNetCalculationHandlesYksAndLgsCorrectly() {
        assertEquals(30.75, ExamCategory.TYT.computeNet(correct = 32, wrong = 5), 0.001)
        assertEquals(18.0, ExamCategory.LGS.computeNet(correct = 19, wrong = 3), 0.001)
    }

    @Test
    fun okulizyonParserExtractsTurkishScorecardAndWeakTopics() {
        val sample = """
            3D TYT Deneme 4
            Türkçe 32 5 3
            Matematik 28 6 6
            Fen Bilimleri 14 4 2
            Sosyal Bilimler 15 3 2
            Yanlış Konu (Matematik): Fonksiyonlar, Polinomlar
            Yanlış Konu (Türkçe): Yazım Kuralları
        """.trimIndent()

        val record = OkulizyonReportParser.parseScorecardText(sample, ExamSource.OKULIZYON_PDF)
        assertEquals(ExamCategory.TYT, record.category)
        assertEquals("3D", record.publisher)
        assertEquals(4, record.subjects.size)
        assertEquals(30.75, record.subjects.first { it.subject == "Türkçe" }.net, 0.01)
        assertEquals(26.5, record.subjects.first { it.subject == "Matematik" }.net, 0.01)
        assertTrue(record.subjects.first { it.subject == "Matematik" }.weakTopics.contains("Fonksiyonlar"))
        assertTrue(record.subjects.first { it.subject == "Türkçe" }.weakTopics.contains("Yazım Kuralları"))
    }

    @Test
    fun okulizyonParserParsesGeminiVisionJsonPayload() {
        val json = """
            ```json
            {
              "title": "Özdebir TYT-5",
              "publisher": "Özdebir",
              "category": "TYT",
              "subjects": [
                {
                  "subject": "Matematik",
                  "questionCount": 40,
                  "correct": 30,
                  "wrong": 4,
                  "blank": 6,
                  "weakTopics": ["Olasılık", "Permütasyon"]
                }
              ]
            }
            ```
        """.trimIndent()
        val record = OkulizyonReportParser.parseAiExtractedJson(json)
        assertNotNull(record)
        assertEquals("Özdebir TYT-5", record!!.title)
        assertEquals(29.0, record.totalNet, 0.01)
        assertEquals(listOf("Olasılık", "Permütasyon"), record.subjects.first().weakTopics)
    }

    @Test
    fun topWeakTopicsRadarRanksRecurringScoreDrainersFirst() {
        val e1 = MockExamRecord(
            title = "Deneme 1",
            category = ExamCategory.TYT,
            subjects = listOf(
                ExamSubjectScore("Matematik", 40, 25, 8, 7, 23.0, listOf("Fonksiyonlar", "Olasılık")),
                ExamSubjectScore("Türkçe", 40, 30, 6, 4, 28.5, listOf("Paragraf")),
            ),
        )
        val e2 = MockExamRecord(
            title = "Deneme 2",
            category = ExamCategory.TYT,
            subjects = listOf(
                ExamSubjectScore("Matematik", 40, 28, 6, 6, 26.5, listOf("Fonksiyonlar")),
            ),
        )
        val top = ExamAnalyticsRepository.computeTopWeakTopics(listOf(e1, e2), limit = 3)
        assertEquals("Fonksiyonlar", top.first().topic)
        assertEquals(2, top.first().occurrences)
        assertEquals(2.5, top.first().estimatedLostNet, 0.01)
    }

    @Test
    fun liveFocusSyncBridgeClampsFutureClockSkew() {
        val elapsed = LiveFocusSyncBridge.computeLiveElapsedMillis(
            elapsedSeconds = 60L,
            updatedAtMs = 200_000L,
            isPaused = false,
            nowMs = 195_000L, // remote device 5s ahead
        )
        assertEquals(60_000L, elapsed)
        assertTrue(LiveFocusSyncBridge.CLOCK_SKEW_TOLERANCE_MS >= 2_000L)
    }
}
