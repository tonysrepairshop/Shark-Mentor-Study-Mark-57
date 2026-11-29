package com.example.sharkmentor

import com.example.sharkmentor.core.calendar.DeviceCalendarEvent
import com.example.sharkmentor.core.calendar.SharkCalendarManager
import com.example.sharkmentor.core.coaching.DossierAiChannel
import com.example.sharkmentor.core.coaching.StudentDossier
import com.example.sharkmentor.core.coaching.StudentDossierManager
import com.example.sharkmentor.data.local.entity.ErrorQuestionEntity
import com.example.sharkmentor.worker.CoachAndErrorNudgePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class Mark81SmartBrainTest {

    @Test
    fun calendarManager_picksNextUpcomingEventAndFormatsBusySlotsForAi() {
        val zone = ZoneId.of("Europe/Istanbul")
        val day = LocalDate.of(2026, 11, 30)
        val ev1 = DeviceCalendarEvent(
            id = 1L,
            title = "Matematik Kursu",
            startMillis = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
            endMillis = day.atTime(11, 0).atZone(zone).toInstant().toEpochMilli()
        )
        val ev2 = DeviceCalendarEvent(
            id = 2L,
            title = "Fizik Etüt",
            startMillis = day.atTime(14, 30).atZone(zone).toInstant().toEpochMilli(),
            endMillis = day.atTime(16, 0).atZone(zone).toInstant().toEpochMilli()
        )
        val nowAtNoon = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val headline = SharkCalendarManager.pickHeadlineEvent(listOf(ev1, ev2), nowAtNoon)
        assertNotNull(headline)
        assertEquals("Fizik Etüt", headline!!.title)
        assertEquals("14:30 - 16:00", SharkCalendarManager.formatEventTimeRange(headline, zone))

        val promptBlock = SharkCalendarManager.formatBusySlotsForAiPrompt(listOf(ev1, ev2), zone)
        assertTrue(promptBlock.contains("Matematik Kursu"))
        assertTrue(promptBlock.contains("14:30 - 16:00"))
    }

    @Test
    fun calendarManager_parsesExplicitAndFlexibleTaskTimeCleanly() {
        val explicit = SharkCalendarManager.parseTaskTimeAndDuration("15:30 - 17:00", 0)
        assertEquals(LocalTime.of(15, 30), explicit.first)
        assertEquals(90, explicit.second)

        val flexible = SharkCalendarManager.parseTaskTimeAndDuration("Esnek • 60 dk", 1)
        assertEquals(LocalTime.of(11, 30), flexible.first)
        assertEquals(60, flexible.second)
    }

    @Test
    fun studentDossier_recordsCoachingMemoryAndExcludesSolverTwinSimulation() {
        assertTrue(
            StudentDossierManager.shouldRecordConversationMemory(
                DossierAiChannel.COACHING_DIRECT,
                "Bu hafta AYT Matematik Türev konusunda çok zorlandım, nasıl planlamalıyım?"
            )
        )
        assertTrue(
            StudentDossierManager.shouldRecordConversationMemory(
                DossierAiChannel.PLAN_ADD_AI,
                "/plan Hafta içi akşamları Fizik ağırlıklı program hazırla"
            )
        )
        assertTrue(
            StudentDossierManager.shouldRecordConversationMemory(
                DossierAiChannel.ZEN_COACH,
                "Deneme sınavından sonra motivasyonum çok düştü ve stresliyim."
            )
        )

        // Strictly excluded models: solver, detailed visual solve, twin, simulation, OTHER_NON_COACHING
        assertFalse(
            StudentDossierManager.shouldRecordConversationMemory(
                DossierAiChannel.OTHER_NON_COACHING,
                "Bu türev sorusunu adım adım çözebilir misin?"
            )
        )
        assertFalse(
            StudentDossierManager.shouldRecordConversationMemory(
                DossierAiChannel.AUTO_CHAT,
                "/soru f(x) = x^2 + 3x türevi nedir?"
            )
        )
        assertFalse(
            StudentDossierManager.shouldRecordConversationMemory(
                DossierAiChannel.AUTO_CHAT,
                "/detayli y = x^2 - 4 parabol grafiğini çiz"
            )
        )
        assertFalse(
            StudentDossierManager.shouldRecordConversationMemory(
                DossierAiChannel.AUTO_CHAT,
                "/simulasyon Atış hareketi simülasyonu yap"
            )
        )
        assertFalse(
            StudentDossierManager.shouldRecordConversationMemory(
                DossierAiChannel.AUTO_CHAT,
                "/benzer Bu sorunun ikizini üret"
            )
        )

        val mem = StudentDossierManager.summarizeConversationTurn(
            channel = DossierAiChannel.COACHING_DIRECT,
            userMessage = "AYT Matematik Türev sorularında çok zaman kaybediyorum, mailim test@example.com",
            aiReply = "Önce temel türev kurallarını pekiştirip 3 gün boyunca günde 25 soruluk kısa bloklarla hızlanmalısın."
        )
        assertNotNull(mem)
        assertEquals("Koçluk", mem!!.channel)
        assertFalse(mem.summary.contains("test@example.com"))
        assertTrue(mem.summary.contains("Türev"))
    }

    @Test
    fun studentDossier_aggregatesErrorTopicDistributionAndInjectsPrompt() {
        val now = 1_000_000L
        val errors = listOf(
            ErrorQuestionEntity(id = 1, subject = "Matematik", topic = "Türev", questionImageUri = "", state = 0, dueDateMillis = now - 1000, lapses = 3),
            ErrorQuestionEntity(id = 2, subject = "Matematik", topic = "Genel", aiTopic = "Türev", questionImageUri = "", state = 2, dueDateMillis = now - 500, lapses = 2),
            ErrorQuestionEntity(id = 3, subject = "Fizik", topic = "Optik", questionImageUri = "", state = 2, dueDateMillis = now + 86_400_000L, lapses = 0)
        )
        val stats = StudentDossierManager.buildErrorTopicDistribution(errors, now)
        assertEquals(2, stats.size)
        assertEquals("Matematik", stats[0].subject)
        assertEquals("Türev", stats[0].topic)
        assertEquals(2, stats[0].totalCount)
        assertEquals(2, stats[0].dueCount)
        assertEquals(5, stats[0].totalLapses)

        val dossier = StudentDossier(
            isCompleted = true,
            consentAccepted = true,
            errorTopicDistribution = stats,
            conversationMemories = listOfNotNull(
                StudentDossierManager.summarizeConversationTurn(
                    DossierAiChannel.PLAN_ADD_AI,
                    "Bu hafta Optik ve Türev tekrarlarını öne alalım",
                    "Haftalık plana Optik ve Türev için 1-3-7 tekrar blokları eklendi."
                )
            )
        )
        val prompt = StudentDossierManager.buildAnonymizedDossierPrompt(dossier)
        assertTrue(prompt.contains("Hata Bankası Konu Dağılımı"))
        assertTrue(prompt.contains("Matematik • Türev"))
        assertTrue(prompt.contains("Görüşme Özetleri"))
        assertTrue(prompt.contains("AKILLI SİMÜLASYON KURALI"))
    }

    @Test
    fun nudgePolicy_strictlyGatesAiCoachBehindComprehensiveSupportEnabled() {
        // When Coaching Path is OFF -> AI Coach NEVER notifies!
        val suppressed = CoachAndErrorNudgePolicy.evaluateAiCoachNudge(
            comprehensiveSupportEnabled = false,
            hourOfDay = 15,
            todayFocusMinutes = 0,
            todayTargetMinutes = 240,
            unfinishedTasksToday = 3,
            nextTaskTitle = "Matematik • Türev"
        )
        assertNull(suppressed)

        // When Coaching Path is ON -> persistent accountability nudge fires with next task!
        val active = CoachAndErrorNudgePolicy.evaluateAiCoachNudge(
            comprehensiveSupportEnabled = true,
            hourOfDay = 15,
            todayFocusMinutes = 10,
            todayTargetMinutes = 240,
            unfinishedTasksToday = 3,
            nextTaskTitle = "Matematik • Türev"
        )
        assertNotNull(active)
        assertTrue(active!!.body.contains("Matematik • Türev"))

        // Quiet hours -> silent
        assertNull(
            CoachAndErrorNudgePolicy.evaluateAiCoachNudge(
                comprehensiveSupportEnabled = true,
                hourOfDay = 2,
                todayFocusMinutes = 0,
                todayTargetMinutes = 240,
                unfinishedTasksToday = 2,
                nextTaskTitle = "Fizik"
            )
        )

        // Error bank 1-3-7 reminder works whenever due questions exist during waking hours
        val errSpec = CoachAndErrorNudgePolicy.evaluateErrorBankNudge(
            hourOfDay = 11,
            dueCount = 4,
            topDueSubject = "Kimya",
            topDueTopic = "Mol Kavramı"
        )
        assertNotNull(errSpec)
        assertTrue(errSpec!!.body.contains("Kimya • Mol Kavramı"))
        assertEquals("error_bank", errSpec.targetRoute)
    }
}
