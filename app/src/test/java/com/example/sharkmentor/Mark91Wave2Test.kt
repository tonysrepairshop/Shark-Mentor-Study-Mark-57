package com.example.sharkmentor

import com.example.sharkmentor.core.agenda.AgendaItemStatus
import com.example.sharkmentor.core.agenda.AgendaSource
import com.example.sharkmentor.core.agenda.DailyCalendarCompletionStore
import com.example.sharkmentor.core.agenda.TodayDynamicAgendaEngine
import com.example.sharkmentor.core.calendar.DeviceCalendarEvent
import com.example.sharkmentor.core.wrapped.SharkWrappedEngine
import com.example.sharkmentor.core.wrapped.WrappedLeagueSnapshot
import com.example.sharkmentor.core.wrapped.WrappedSessionRecord
import com.example.sharkmentor.data.local.entity.PlanEntity
import com.example.sharkmentor.data.local.entity.StudyTaskEntity
import com.example.sharkmentor.ui.screens.notes.NoteImageTagCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class Mark91Wave2Test {

    private val tz: ZoneId = ZoneId.of("Europe/Istanbul")

    private fun epoch(date: LocalDate, hour: Int, minute: Int): Long =
        LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, hour, minute)
            .atZone(tz)
            .toInstant()
            .toEpochMilli()

    @Test
    fun agendaSelectsActiveCalendarTaskPlusNextTwoAndSkipsCompletedAndEnded() {
        val today = LocalDate.of(2026, 12, 13)
        val nowMs = epoch(today, 14, 15)

        val evEnded = DeviceCalendarEvent(1L, "Sabah Paragraf", epoch(today, 9, 0), epoch(today, 10, 0))
        val evActive = DeviceCalendarEvent(2L, "Matematik Türev", epoch(today, 14, 0), epoch(today, 15, 0))
        val evDone = DeviceCalendarEvent(3L, "Fizik Optik", epoch(today, 15, 0), epoch(today, 16, 0))
        val evNext1 = DeviceCalendarEvent(4L, "Kimya Organik", epoch(today, 16, 0), epoch(today, 17, 0))
        val evNext2 = DeviceCalendarEvent(5L, "Biyoloji Sistemler", epoch(today, 17, 30), epoch(today, 18, 30))
        val evNext3 = DeviceCalendarEvent(6L, "Türkçe Deneme", epoch(today, 19, 0), epoch(today, 20, 0))

        val completedKeys = setOf(DailyCalendarCompletionStore.eventKey(evDone))

        val result = TodayDynamicAgendaEngine.resolveTodayAgenda(
            calendarEvents = listOf(evEnded, evActive, evDone, evNext1, evNext2, evNext3),
            completedCalendarKeys = completedKeys,
            planEntities = emptyList(),
            studyTasks = emptyList(),
            nowMillis = nowMs,
            zoneId = tz,
        )

        assertEquals(AgendaSource.CALENDAR, result.source)
        assertEquals(3, result.items.size)
        assertEquals("Matematik Türev", result.items[0].title)
        assertEquals(AgendaItemStatus.ACTIVE_NOW, result.items[0].status)
        assertEquals("Kimya Organik", result.items[1].title)
        assertEquals("Biyoloji Sistemler", result.items[2].title)
    }

    @Test
    fun agendaAnchorsTaskStartingWithin30MinutesAndFallsBackToPlansWhenCalendarEmpty() {
        val today = LocalDate.of(2026, 12, 13) // Sunday -> dayOfWeek=7, dayIndex=6
        val nowMs = epoch(today, 13, 40)

        val plan1Done = PlanEntity(
            id = "p1",
            title = "Eski Biten",
            subject = "Tarih",
            dayOfWeek = 7,
            scheduledTime = "13:00 - 13:30",
            isCompleted = true,
        )
        val planSoon = PlanEntity(
            id = "p2",
            title = "AYT Matematik",
            subject = "Matematik",
            topic = "İntegral",
            dayOfWeek = 7,
            scheduledTime = "14:00 - 15:30",
            isCompleted = false,
        )
        val studyNext1 = StudyTaskEntity(
            localId = 10L,
            dayName = "Pazar",
            dayIndex = 6,
            time = "16:00 - 17:00",
            subject = "Fizik",
            topic = "Elektrik",
            goal = "40 soru",
            isCompleted = false,
        )
        val studyNext2 = StudyTaskEntity(
            localId = 11L,
            dayName = "Pazar",
            dayIndex = 6,
            time = "18:00 - 19:00",
            subject = "Kimya",
            topic = "Denge",
            goal = "30 soru",
            isCompleted = false,
        )

        val result = TodayDynamicAgendaEngine.resolveTodayAgenda(
            calendarEvents = emptyList(),
            completedCalendarKeys = emptySet(),
            planEntities = listOf(plan1Done, planSoon),
            studyTasks = listOf(studyNext1, studyNext2),
            nowMillis = nowMs,
            zoneId = tz,
        )

        assertEquals(AgendaSource.PLANS, result.source)
        assertEquals(3, result.items.size)
        assertEquals(AgendaItemStatus.STARTING_SOON, result.items[0].status)
        assertEquals(20, result.items[0].startsInMinutes)
        assertTrue(result.items[0].title.contains("Matematik"))
        assertTrue(result.items[1].title.contains("Fizik"))
        assertTrue(result.items[2].title.contains("Kimya"))
    }

    @Test
    fun noteImageTagCodecRoundTripsMultiPageImagesAndShiftsOnDelete() {
        val initial = NoteImageTagCodec.addImage(emptyMap(), 0, "/app/files/note_images/a.jpg")
        val withSecond = NoteImageTagCodec.addImage(initial, 2, "/app/files/note_images/b.jpg")
        val header = NoteImageTagCodec.composeHeaderLines(withSecond).joinToString("\n")
        val rawNote = "$header\n\nMerhaba not içeriği"

        val parsed = NoteImageTagCodec.extractImagesByPage(rawNote, requireFileExists = false)
        assertEquals(listOf("/app/files/note_images/a.jpg"), parsed[0])
        assertEquals(listOf("/app/files/note_images/b.jpg"), parsed[2])
        assertEquals("Merhaba not içeriği", NoteImageTagCodec.stripImageTags(rawNote).trim())

        val shifted = NoteImageTagCodec.shiftPagesAfterDelete(parsed, deletedPageIndex = 1)
        assertEquals(listOf("/app/files/note_images/a.jpg"), shifted[0])
        assertEquals(listOf("/app/files/note_images/b.jpg"), shifted[1])
        assertFalse(shifted.containsKey(2))
    }

    @Test
    fun wrappedV2DeduplicatesCloudAndLocalSessionsResolvesModeNameSubjectsAndMatchesLeagueFloor() {
        val jan10 = epoch(LocalDate.of(2026, 1, 10), 21, 30)
        val mar15 = epoch(LocalDate.of(2026, 3, 15), 22, 0)
        val dec12 = epoch(LocalDate.of(2026, 12, 12), 21, 45)

        val localAndCloud = listOf(
            // Local + Cloud duplicate of same session (within 2s & same duration)
            WrappedSessionRecord(cloudId = "s1", completedAtMillis = jan10, durationSeconds = 3600L, subject = "", modeName = "Pomodoro • Matematik"),
            WrappedSessionRecord(cloudId = "s1", completedAtMillis = jan10 + 1500L, durationSeconds = 3600L, subject = "Matematik", modeName = "Pomodoro"),
            // Legacy session with subject only inside modeName
            WrappedSessionRecord(cloudId = "s2", completedAtMillis = mar15, durationSeconds = 5400L, subject = "", modeName = "90 Dk Derin Odak • Fizik"),
            // December session
            WrappedSessionRecord(cloudId = "s3", completedAtMillis = dec12, durationSeconds = 7200L, subject = "Matematik", modeName = "Kronometre"),
            // Break & SharkGame must be excluded
            WrappedSessionRecord(cloudId = "b1", completedAtMillis = dec12 + 9000L, durationSeconds = 600L, subject = "Mola", modeName = "Mola"),
            WrappedSessionRecord(cloudId = "g1", completedAtMillis = dec12 + 18000L, durationSeconds = 1800L, subject = "Matematik", modeName = "SharkGame", source = "sharkgame"),
        )

        val summary = SharkWrappedEngine.aggregateYearSummary(
            year = 2026,
            rawSessions = localAndCloud,
            leagueSnapshot = WrappedLeagueSnapshot(
                totalFocusSeconds = 16_200L,
                weeklyFocusSeconds = 18_000L, // 300 min league weekly floor > 270 min merged sessions
                streakDays = 14,
                mentorPoints = 420,
                tierTitle = "Büyük Beyaz",
                unlockedBadgesCount = 6,
                syncedFromCloud = true,
            ),
            targetExam = "YKS Sayısal",
            primaryFallbackSubject = "Matematik",
            examCount = 4,
            examNetDelta = 12.5,
            bestExamNet = 94.25,
            conqueredErrorCount = 37,
            totalLoggedErrorCount = 52,
            zoneId = tz,
        )

        // Deduped 3 real sessions (60 + 90 + 120 = 270m), reconciled up to League 300m floor!
        assertEquals(3, summary.totalSessions)
        assertEquals(300, summary.totalFocusMinutes)
        assertEquals("Matematik", summary.topSubject)
        assertEquals("Fizik", summary.secondSubject)
        assertEquals(2, summary.topSubjects.size)
        assertEquals(12, summary.monthlyMinutes.size)
        assertEquals(60, summary.monthlyMinutes[0])  // January
        assertEquals(90, summary.monthlyMinutes[2])  // March
        assertEquals("Aralık", summary.peakMonthName)
        assertEquals("Büyük Beyaz", summary.leagueTierTitle)
        assertEquals(14, summary.bestStreakDays)
        assertEquals(420, summary.mentorPoints)
        assertEquals(37, summary.conqueredErrorCount)
        assertTrue(summary.isCloudSynced)
    }
}
