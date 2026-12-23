package com.example.sharkmentor

import com.example.sharkmentor.core.audio.MusicPlaybackState
import com.example.sharkmentor.core.audio.MusicSourceKind
import com.example.sharkmentor.core.audio.ZenSound
import com.example.sharkmentor.core.calendar.DeviceCalendarEvent
import com.example.sharkmentor.core.calendar.SharkCalendarManager
import com.example.sharkmentor.core.costudy.CoStudyMusicInfo
import com.example.sharkmentor.core.costudy.CoStudyParticipant
import com.example.sharkmentor.core.costudy.CoStudyPomodoroPreset
import com.example.sharkmentor.core.costudy.CoStudyRoomManager
import com.example.sharkmentor.core.costudy.CoStudyRoomState
import com.example.sharkmentor.core.sharecard.SharkCardFormat
import com.example.sharkmentor.core.sharecard.SharkCardTheme
import com.example.sharkmentor.core.sharecard.WeeklySharkCardEngine
import com.example.sharkmentor.core.widget.WidgetSnapshot
import com.example.sharkmentor.data.local.entity.FocusSessionEntity
import com.example.sharkmentor.data.local.entity.StudyTaskEntity
import com.example.sharkmentor.ui.navigation.Screen
import com.example.sharkmentor.ui.navigation.SmartNavigationResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class Mark87CoStudyCardAndWidgetTest {

    @Test
    fun coStudyRoomCodeMusicPrivacyDebounceAndLocalClocksWorkCorrectly() {
        assertEquals("SHK482", CoStudyRoomManager.normalizeRoomCode(" shk-482 "))
        val generated = CoStudyRoomManager.generateRoomCode()
        assertEquals(6, generated.length)
        assertTrue(generated.all { it in 'A'..'Z' || it in '0'..'9' })
        assertEquals("costudy_SHK482", CoStudyRoomManager.roomDocId("shk-482"))
        assertEquals("desk_u1", CoStudyRoomManager.deskDocId("u1"))
        assertEquals(25L, CoStudyRoomManager.MAX_ROOM_PARTICIPANTS)
        assertEquals(15_000L, CoStudyRoomManager.MUSIC_SYNC_DEBOUNCE_MS)

        // Music sharing honors privacy toggle
        val spotifyPlayback = MusicPlaybackState(
            hasActiveSession = true,
            isPlaying = true,
            sourceKind = MusicSourceKind.EXTERNAL_MEDIA,
            sourcePackage = "com.spotify.music",
            sourceLabel = "Spotify",
            title = "Lofi Rain",
            artist = "Study Beats"
        )
        val hiddenMusic = CoStudyRoomManager.buildMusicInfoFromHub(
            playback = spotifyPlayback,
            zenSound = ZenSound.NONE,
            zenPlaying = false,
            shareEnabled = false
        )
        assertFalse(hiddenMusic.isVisible)

        val sharedMusic = CoStudyRoomManager.buildMusicInfoFromHub(
            playback = spotifyPlayback,
            zenSound = ZenSound.NONE,
            zenPlaying = false,
            shareEnabled = true
        )
        assertTrue(sharedMusic.isVisible)
        assertEquals("Lofi Rain — Study Beats", sharedMusic.displayLine())
        assertTrue(CoStudyRoomManager.buildMusicSearchUri(sharedMusic).contains("open.spotify.com/search/"))

        val zenMusic = CoStudyRoomManager.buildMusicInfoFromHub(
            playback = MusicPlaybackState(),
            zenSound = ZenSound.RAIN,
            zenPlaying = true,
            shareEnabled = true
        )
        assertTrue(zenMusic.isVisible)
        assertEquals("rain", zenMusic.zenSoundId)

        // Throttle non-urgent music spam within 15s, allow urgent state changes immediately
        assertTrue(CoStudyRoomManager.shouldThrottlePresenceWrite(10_000L, 18_000L, isUrgentStateChange = false))
        assertFalse(CoStudyRoomManager.shouldThrottlePresenceWrite(10_000L, 26_000L, isUrgentStateChange = false))
        assertFalse(CoStudyRoomManager.shouldThrottlePresenceWrite(10_000L, 12_000L, isUrgentStateChange = true))

        // Local participant clock & Shared Pomodoro countdown + ephemeral reaction window
        val now = 1_750_000_000_000L
        val activePeer = CoStudyParticipant(
            uid = "p1",
            displayName = "Ali",
            subject = "Matematik",
            isFocusing = true,
            focusStartedAtMillis = now - 90_000L,
            accumulatedFocusSec = 30L,
            lastUpdatedMillis = now - 5_000L
        )
        assertEquals(120L, activePeer.liveElapsedSeconds(now))

        val stalePeer = CoStudyParticipant(
            uid = "p2",
            displayName = "Eski",
            isFocusing = true,
            lastUpdatedMillis = now - (4L * 3600L * 1000L)
        )
        val idlePeer = CoStudyParticipant(
            uid = "p3",
            displayName = "Zeynep",
            isFocusing = false,
            lastUpdatedMillis = now - 1_000L
        )
        val filtered = CoStudyRoomManager.filterAndSortParticipants(listOf(idlePeer, stalePeer, activePeer), now)
        assertEquals(listOf("p1", "p3"), filtered.map { it.uid })

        val room = CoStudyRoomState(
            roomCode = "ABC123",
            pomodoroPreset = CoStudyPomodoroPreset.POMO_25,
            pomodoroPhase = "FOCUS",
            pomodoroStartedAtMillis = now - 300_000L,
            pomodoroDurationSec = 1500,
            lastReactionEmoji = "🔥",
            lastReactionLabel = "Aynen devam",
            lastReactionFrom = "Ali",
            lastReactionAtMillis = now - 1_500L
        )
        assertEquals(1200L, room.remainingSharedPomodoroSec(now))
        assertNotNull(room.activeReaction(now))
        assertNull(room.activeReaction(now + 10_000L))
    }

    @Test
    fun weeklySharkCardAggregatesMonToSunTopSubjectsAndArchetypes() {
        assertEquals("Matematik", WeeklySharkCardEngine.extractSubjectFromModeName("POMODORO • Matematik"))
        assertEquals("Fizik", WeeklySharkCardEngine.extractSubjectFromModeName("STOPWATCH | Fizik"))
        assertEquals("Genel Odak", WeeklySharkCardEngine.extractSubjectFromModeName("POMODORO"))
        assertEquals("2 sa 15 dk", WeeklySharkCardEngine.formatDurationLabel(135L))
        assertEquals(1080, SharkCardFormat.STORY_9_16.widthPx)
        assertEquals(1920, SharkCardFormat.STORY_9_16.heightPx)
        assertEquals(1080, SharkCardFormat.SQUARE_1_1.heightPx)
        assertEquals(3, SharkCardTheme.entries.size)

        val monday = LocalDate.of(2026, 11, 23) // Monday
        val zone = ZoneOffset.UTC
        val monNight = monday.atTime(22, 30).toInstant(zone).toEpochMilli()
        val wedNight = monday.plusDays(2).atTime(23, 0).toInstant(zone).toEpochMilli()
        val sunDay = monday.plusDays(6).atTime(15, 0).toInstant(zone).toEpochMilli()

        val sessions = listOf(
            FocusSessionEntity(modeName = "POMODORO • Matematik", durationSeconds = 7200L, completedAt = monNight),
            FocusSessionEntity(modeName = "STOPWATCH • Fizik", durationSeconds = 5400L, completedAt = wedNight),
            FocusSessionEntity(modeName = "BLOCK_90 • Kimya", durationSeconds = 3600L, completedAt = sunDay)
        )

        val card = WeeklySharkCardEngine.buildCardDataFromSessions(
            displayName = "Kerem",
            sessions = sessions,
            weekStartDate = monday,
            zoneId = zone,
            tierLabelOverride = "Mako",
            leagueRank = 2,
            leagueTotalInTier = 12,
            streakDays = 9,
            streakFreezeCount = 2,
            mentorPoints = 420
        )

        assertEquals(270L, card.totalMinutes)
        assertEquals(3, card.sessionCount)
        assertEquals(listOf(120L, 0L, 90L, 0L, 0L, 0L, 60L), card.dailyMinutesMonToSun)
        assertEquals(listOf("Matematik", "Fizik", "Kimya"), card.topSubjects.map { it.subject })
        assertTrue(card.archetypeTitle.contains("Gece Avcısı"))
    }

    @Test
    fun widgetUpgradeAndCoStudyNavigationWiringAreInPlace() {
        val resolved = SmartNavigationResolver.resolve(SmartNavigationResolver.ROUTE_CO_STUDY_ROOM)
        assertEquals(Screen.SharkLeague.route, resolved.route)
        assertTrue(resolved.openCoStudyRoom)

        val snap = WidgetSnapshot(
            streakCount = 12,
            streakFreezeAvailable = 2,
            nextCalendarTitle = "Fizik Etüt",
            nextCalendarTimeLabel = "ŞİMDİ",
            nextCalendarUrgent = true,
            coachingPathEnabled = true,
            nextCoachingTaskTitle = "Türev Test 1",
            nextCoachingTaskSubject = "Matematik"
        )
        assertEquals("Fizik Etüt", snap.nextCalendarTitle)
        assertTrue(snap.coachingPathEnabled)

        val widgetSrc = File("src/main/java/com/example/sharkmentor/core/widget/SharkMentorWidget.kt").readText()
        assertTrue(widgetSrc.contains("ROUTE_CO_STUDY_ROOM"))
        assertTrue(widgetSrc.contains("ROUTE_COACHING_ROADMAP"))
        assertTrue(widgetSrc.contains("EXTRA_START_FOCUS"))
        assertTrue(widgetSrc.contains("streakFreezeAvailable"))

        val coStudyScreenSrc = File("src/main/java/com/example/sharkmentor/ui/screens/costudy/CoStudyRoomScreen.kt").readText()
        assertTrue(coStudyScreenSrc.contains("CoStudyRoomManager.leaveRoom(context)"))
        assertTrue(coStudyScreenSrc.contains("FLAG_KEEP_SCREEN_ON"))
        assertTrue(coStudyScreenSrc.contains("openOrMatchFriendMusic"))

        val leagueSrc = File("src/main/java/com/example/sharkmentor/ui/screens/SharkLeagueScreen.kt").readText()
        assertTrue(leagueSrc.contains("CoStudyRoomScreen("))
        assertTrue(leagueSrc.contains("WeeklySharkCardSheet("))

        val profileSrc = File("src/main/java/com/example/sharkmentor/ui/screens/ProfileScreen.kt").readText()
        assertTrue(profileSrc.contains("WeeklySharkCardSheet("))
    }

    @Test
    fun calendarYesterdayAllDayAndTaskLeakFixesWorkInTurkeyTimezone() {
        val turkeyZone = ZoneId.of("Europe/Istanbul") // UTC+3
        val today = LocalDate.of(2026, 11, 29)
        val yesterday = today.minusDays(1)

        // Android stores ALL_DAY=1 events in UTC midnight -> next UTC midnight.
        // Yesterday's all-day task ends at 2026-11-29T00:00Z = 03:00 Turkey time today!
        val yesterdayAllDay = DeviceCalendarEvent(
            id = 10L,
            title = "Dünkü Tamamlanmamış Görev",
            startMillis = yesterday.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            endMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            isAllDay = true
        )
        val todayAllDay = DeviceCalendarEvent(
            id = 11L,
            title = "Bugünkü Deneme",
            startMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            endMillis = today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            isAllDay = true
        )
        // Yesterday 23:00 - 00:00 local time (ends exactly at today's midnight boundary)
        val yesterdayMidnightTimed = DeviceCalendarEvent(
            id = 12L,
            title = "Gece Biten Eski Etüt",
            startMillis = yesterday.atTime(23, 0).atZone(turkeyZone).toInstant().toEpochMilli(),
            endMillis = today.atStartOfDay(turkeyZone).toInstant().toEpochMilli(),
            isAllDay = false
        )
        val todayTimed = DeviceCalendarEvent(
            id = 13L,
            title = "Bugünkü Matematik",
            startMillis = today.atTime(10, 0).atZone(turkeyZone).toInstant().toEpochMilli(),
            endMillis = today.atTime(11, 30).atZone(turkeyZone).toInstant().toEpochMilli(),
            isAllDay = false
        )

        val filtered = SharkCalendarManager.filterEventsForDate(
            events = listOf(yesterdayAllDay, todayAllDay, yesterdayMidnightTimed, todayTimed),
            targetDate = today,
            zoneId = turkeyZone
        )
        assertEquals(listOf(11L, 13L), filtered.map { it.id })

        // Study plan next task picker must NEVER fall back to yesterday's unfinished task
        val yesterdayTask = StudyTaskEntity(
            localId = 1L,
            dayName = "Cumartesi",
            dayIndex = 5,
            time = "18:00",
            subject = "Fizik",
            topic = "Optik",
            goal = "30 soru",
            isCompleted = false
        )
        val todayCompletedTask = StudyTaskEntity(
            localId = 2L,
            dayName = "Pazar",
            dayIndex = 6,
            time = "10:00",
            subject = "Matematik",
            topic = "Türev",
            goal = "40 soru",
            isCompleted = true
        )
        assertNull(SharkCalendarManager.pickTodayNextStudyTask(listOf(yesterdayTask, todayCompletedTask), todayDayIndex = 6))

        val todayPendingTask = todayCompletedTask.copy(localId = 3L, isCompleted = false)
        assertEquals(
            3L,
            SharkCalendarManager.pickTodayNextStudyTask(listOf(yesterdayTask, todayPendingTask), todayDayIndex = 6)?.localId
        )

        // Verify Mark 87 polish guards (trailing debounce + Sunday weekly card highlight banner)
        val coStudySrc = File("src/main/java/com/example/sharkmentor/ui/screens/costudy/CoStudyRoomScreen.kt").readText()
        assertTrue(coStudySrc.contains("remainingMusicThrottleMs()"))

        val leagueSrc = File("src/main/java/com/example/sharkmentor/ui/screens/SharkLeagueScreen.kt").readText()
        // Mark 92.1: UI literals now live in string resources (HIG localization); banner text must still ship.
        val higStrings = File("src/main/res/values/strings_hig_ui.xml").readText()
        assertTrue(leagueSrc.contains("Haftalık Shark Kartın Hazır!") || higStrings.contains("Haftalık Shark Kartın Hazır!"))
    }
}
