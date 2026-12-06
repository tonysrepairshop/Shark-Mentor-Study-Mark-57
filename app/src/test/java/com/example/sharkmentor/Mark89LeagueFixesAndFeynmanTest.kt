package com.example.sharkmentor

import com.example.sharkmentor.core.feynman.FeynmanAudienceLevel
import com.example.sharkmentor.core.feynman.FeynmanMasteryBand
import com.example.sharkmentor.core.feynman.FeynmanSessionRecord
import com.example.sharkmentor.core.feynman.FeynmanStep
import com.example.sharkmentor.core.feynman.FeynmanStudioEngine
import com.example.sharkmentor.core.feynman.FeynmanTurn
import com.example.sharkmentor.core.flashcard.FlashcardSourceType
import com.example.sharkmentor.core.league.SharkLeagueSyncEngine
import com.example.sharkmentor.core.sharecard.WeeklySharkCardEngine
import com.example.sharkmentor.data.local.entity.FocusSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class Mark89LeagueFixesAndFeynmanTest {

    @Test
    fun isoWeekStartMillisIsIdenticalAcrossWholeWeekAndPreventsRollingDrop() {
        val zone = ZoneId.of("Europe/Istanbul")
        val monMorning = LocalDate.of(2026, 11, 23).atTime(8, 30).atZone(zone).toInstant().toEpochMilli()
        val satAfternoon = LocalDate.of(2026, 11, 28).atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
        val sunLateNight = LocalDate.of(2026, 11, 29).atTime(23, 55).atZone(zone).toInstant().toEpochMilli()
        val nextMonStart = LocalDate.of(2026, 11, 30).atTime(0, 5).atZone(zone).toInstant().toEpochMilli()

        val expectedMonday00 = LocalDate.of(2026, 11, 23).atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(expectedMonday00, SharkLeagueSyncEngine.currentIsoWeekStartMillis(monMorning, zone))
        assertEquals(expectedMonday00, SharkLeagueSyncEngine.currentIsoWeekStartMillis(satAfternoon, zone))
        assertEquals(expectedMonday00, SharkLeagueSyncEngine.currentIsoWeekStartMillis(sunLateNight, zone))

        val nextExpectedMonday00 = LocalDate.of(2026, 11, 30).atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(nextExpectedMonday00, SharkLeagueSyncEngine.currentIsoWeekStartMillis(nextMonStart, zone))

        // Simulate a 31h student staying monotonic within the ISO week (never sliding off prev-weekend hours)
        val weekSessions = listOf(
            monMorning to 4L * 3600L, // Monday morning 4h
            satAfternoon to 27L * 3600L // Rest of week 27h -> 31h total
        )
        val totalAtSat = weekSessions.filter { it.first >= SharkLeagueSyncEngine.currentIsoWeekStartMillis(satAfternoon, zone) }
            .sumOf { it.second }
        val totalAtSunNight = weekSessions.filter { it.first >= SharkLeagueSyncEngine.currentIsoWeekStartMillis(sunLateNight, zone) }
            .sumOf { it.second }
        assertEquals(31L * 3600L, totalAtSat)
        assertEquals(31L * 3600L, totalAtSunNight)
    }

    @Test
    fun weeklyTopStudiedSubjectIgnoresTimerModesAndUnstudiedGoalsAndRanksByMostHours() {
        // Turkish and English timer mode display names alone normalize to Genel Odak / empty real subject
        assertEquals("Genel Odak", WeeklySharkCardEngine.extractSubjectFromModeName("Kronometre"))
        assertEquals("Genel Odak", WeeklySharkCardEngine.extractSubjectFromModeName("90 Dk Derin Odak"))
        assertEquals("Genel Odak", WeeklySharkCardEngine.extractSubjectFromModeName("Zorunlu Mola"))
        assertEquals("Genel Odak", WeeklySharkCardEngine.extractSubjectFromModeName("PACE/KEEP"))
        assertEquals("Matematik", WeeklySharkCardEngine.extractSubjectFromModeName("POMODORO • Matematik"))

        val monday = LocalDate.of(2026, 11, 23)
        val monMs = monday.atTime(10, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val tueMs = monday.plusDays(1).atTime(14, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val wedMs = monday.plusDays(2).atTime(16, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

        val sessions = listOf(
            FocusSessionEntity(modeName = "Kronometre", durationSeconds = 10_800L, completedAt = monMs, subject = "Fizik"),
            FocusSessionEntity(modeName = "90 Dk Derin Odak", durationSeconds = 9_000L, completedAt = tueMs, subject = "Fizik"),
            FocusSessionEntity(modeName = "Pomodoro", durationSeconds = 7_200L, completedAt = wedMs, subject = "Kimya"),
            FocusSessionEntity(modeName = "Kronometre", durationSeconds = 25_000L, completedAt = wedMs, subject = "") // Untagged fallback
        )

        // Most-studied real subject is Fizik (19,800s > Kimya 7,200s); untagged Kronometre does not hijack
        assertEquals("Fizik", WeeklySharkCardEngine.resolveTopStudiedSubjectForWeek(sessions))
        assertEquals("", WeeklySharkCardEngine.resolveTopStudiedSubjectForWeek(emptyList()))
        assertEquals(
            "",
            WeeklySharkCardEngine.resolveTopStudiedSubjectForWeek(
                listOf(FocusSessionEntity(modeName = "Kronometre", durationSeconds = 3600L, completedAt = monMs, subject = ""))
            )
        )

        val card = WeeklySharkCardEngine.buildCardDataFromSessions(
            displayName = "Ahmet",
            sessions = sessions,
            weekStartDate = monday,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(listOf("Fizik", "Kimya"), card.topSubjects.map { it.subject })
        assertFalse(card.topSubjects.any { it.subject == "Genel Odak" })
    }

    @Test
    fun leagueFixesAndSchemaMigrationStructuralContractsAreIntact() {
        val syncEngineSrc = File("src/main/java/com/example/sharkmentor/core/league/SharkLeagueSyncEngine.kt").readText()
        assertTrue(syncEngineSrc.contains("val weekStart = currentIsoWeekStartMillis(now)"))

        val vmSrc = File("src/main/java/com/example/sharkmentor/ui/viewmodel/SharkLeagueViewModel.kt").readText()
        assertTrue(vmSrc.contains("SharkLeagueSyncEngine.currentIsoWeekStartMillis(now)"))
        assertTrue(vmSrc.contains(".orderBy(\"timestamp\", Query.Direction.DESCENDING)"))
        assertTrue(vmSrc.contains("last_cloud_sessions_check_\${uid}_\${currentWeekKey}"))
        assertTrue(vmSrc.contains("studentDoc?.getString(\"weeklyBonusWeekKey\") == currentWeekKey"))
        assertTrue(vmSrc.contains("backfillSubjectByCloudId"))

        val cardManagerSrc = File("src/main/java/com/example/sharkmentor/core/league/SharkCardManager.kt").readText()
        assertTrue(cardManagerSrc.contains("resolveTopStudiedSubjectForWeek(weekSessions)"))
        assertFalse(cardManagerSrc.contains("allTopics\n            .groupBy { it.subject.trim() }"))

        val dbSrc = File("src/main/java/com/example/sharkmentor/data/local/SharkMentorDatabase.kt").readText()
        assertTrue(dbSrc.contains("version = 38"))
        assertTrue(dbSrc.contains("MIGRATION_37_38"))
        assertTrue(dbSrc.contains(".addMigrations(MIGRATION_37_38)"))

        val recorderSrc = File("src/main/java/com/example/sharkmentor/core/timer/FocusSessionRecorder.kt").readText()
        assertTrue(recorderSrc.contains("subject = resolvedSubject"))

        val cloudSyncSrc = File("src/main/java/com/example/sharkmentor/data/sync/CloudSyncRepository.kt").readText()
        assertTrue(cloudSyncSrc.contains("put(\"subject\", resolvedSubject)"))

        val workerSrc = File("src/main/java/com/example/sharkmentor/service/sync/SyncWorker.kt").readText()
        assertTrue(workerSrc.contains("sessionData[\"subject\"] = subj"))
    }

    @Test
    fun feynmanStudioEngineJsonParsingFallbacksAndExportsWorkCleanly() {
        assertEquals(FeynmanMasteryBand.MASTERED, FeynmanMasteryBand.fromScore(91))
        assertEquals(FeynmanMasteryBand.SOLID, FeynmanMasteryBand.fromScore(72))
        assertEquals(FeynmanMasteryBand.DEVELOPING, FeynmanMasteryBand.fromScore(48))
        assertEquals(FeynmanMasteryBand.MEMORIZED, FeynmanMasteryBand.fromScore(22))

        val fencedProbeJson = """
            ```json
            {
              "openingObservation": "Ana mantığı yakalamışsın.",
              "questions": [
                {"targetGap": "Nedensellik", "question": "Neden tam bu noktada basınç düşüyor?"}
              ],
              "readyForReport": false
            }
            ```
        """.trimIndent()
        val parsedProbe = FeynmanStudioEngine.parseProbeResponseJson(fencedProbeJson)
        assertNotNull(parsedProbe)
        assertEquals(1, parsedProbe!!.questions.size)
        assertEquals("Nedensellik", parsedProbe.questions.first().targetGap)
        assertFalse(parsedProbe.readyForReport)

        val fencedEvalJson = """
            ```json
            {
              "clarityScore": 80,
              "depthScore": 90,
              "simplicityScore": 70,
              "strongPoints": ["Günlük benzetme başarılı"],
              "gapsFound": ["Sınır koşulunu netleştir"],
              "simplifiedAnalogy": "Basınç farkı rüzgar gibidir.",
              "actionAdvice": "24 saat sonra örneği tekrar kur.",
              "cleanSummaryMarkdown": "## Özet\nBasınç farkı akışı doğurur.",
              "flashcards": [
                {"front": "Akış hızı artınca basınç ne olur?", "back": "Bernoulli gereği düşer.", "topic": "Akışkanlar"}
              ]
            }
            ```
        """.trimIndent()
        val parsedEval = FeynmanStudioEngine.parseEvaluationJson(fencedEvalJson)
        assertNotNull(parsedEval)
        // 80*0.35 + 90*0.35 + 70*0.30 = 28 + 31.5 + 21 = 80.5 -> 81
        assertEquals(81, parsedEval!!.overallScore)
        assertEquals(FeynmanMasteryBand.SOLID, parsedEval.band)
        assertEquals(1, parsedEval.flashcards.size)

        val session = FeynmanSessionRecord(
            id = "fyn_test1",
            topic = "Bernoulli İlkesi",
            subject = "Fizik",
            audienceLevel = FeynmanAudienceLevel.CHILD_12,
            step = FeynmanStep.PROBE,
            initialExplanation = "Bahçe hortumunun ucunu sıktığında su hızlanır çünkü alan daraldı."
        )
        val offlineProbe = FeynmanStudioEngine.buildOfflineProbeFallback(session)
        assertTrue(offlineProbe.isOfflineFallback)
        assertTrue(offlineProbe.questions.isNotEmpty())

        val offlineReport = FeynmanStudioEngine.buildOfflineReportFallback(
            session.copy(turns = listOf(FeynmanTurn(role = "USER_ANSWER", text = "Örneğin kanat üstündeki hava da hızlı akar ancak sürtünme ihmal edilir.")))
        )
        assertTrue(offlineReport.isOfflineFallback)
        assertTrue(offlineReport.overallScore in 1..100)

        val serialized = FeynmanStudioEngine.serializeSessions(listOf(session.copy(report = parsedEval)))
        val restored = FeynmanStudioEngine.deserializeSessions(serialized)
        assertEquals(1, restored.size)
        assertEquals("Bernoulli İlkesi", restored.first().topic)
        assertEquals(81, restored.first().report?.overallScore)

        val noteTitle = FeynmanStudioEngine.buildStudyNoteTitle(session)
        assertTrue(noteTitle.contains("Fizik"))
        assertTrue(noteTitle.contains("Bernoulli İlkesi"))

        val md = FeynmanStudioEngine.buildStudyNoteMarkdown(session, parsedEval)
        assertTrue(md.contains("BETA"))
        assertTrue(md.contains("81/100"))
        assertTrue(md.contains("Basınç farkı rüzgar gibidir."))

        val cards = FeynmanStudioEngine.buildFlashcardsFromReport(session, parsedEval)
        assertEquals(1, cards.size)
        assertEquals(FlashcardSourceType.NOTE, cards.first().sourceType)
        assertEquals("Fizik", cards.first().subject)

        // Studio Beta wiring + Mark 84 structural contract preserved
        val notesScreenSrc = File("src/main/java/com/example/sharkmentor/ui/screens/notes/NotesScreen.kt").readText()
        assertTrue(notesScreenSrc.contains("FEYNMAN"))
        assertTrue(notesScreenSrc.contains("badgeText = \"BETA\""))
        assertTrue(notesScreenSrc.contains("FeynmanStudioView("))
        assertTrue(notesScreenSrc.contains("mutableStateOf(NotesLibraryTab.DISCOVER.name)"))
    }
}
