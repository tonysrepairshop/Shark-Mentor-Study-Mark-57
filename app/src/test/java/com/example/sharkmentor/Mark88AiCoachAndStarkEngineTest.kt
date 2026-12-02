package com.example.sharkmentor

import com.example.sharkmentor.core.coaching.BalancedPlanItem
import com.example.sharkmentor.core.coaching.BookCampManager
import com.example.sharkmentor.core.coaching.BookFormatKind
import com.example.sharkmentor.core.coaching.ErrorTopicHint
import com.example.sharkmentor.core.coaching.PlanHourAndDiversityBalancer
import com.example.sharkmentor.core.coaching.ResourceBookMatcher
import com.example.sharkmentor.core.coaching.TopicPrerequisiteGraph
import com.example.sharkmentor.data.local.entity.ResourceEntity
import com.example.sharkmentor.data.local.entity.TopicGoalEntity
import com.example.sharkmentor.data.sync.DeletedFolderTombstoneStore
import com.example.sharkmentor.data.sync.RemoteTopicRecord
import com.example.sharkmentor.data.sync.TopicCloudSyncManager
import com.example.sharkmentor.ui.viewmodel.SharkAiViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mark 88 Comprehensive Pure-JVM Unit Tests covering all 7 pillars:
 * 1. 51-Book Complete Batch Insertion & Format/Subtopic Collision Prevention (`ResourceBookMatcher`)
 * 2. Persistent Deleted Folder Tombstone Shield & Anti-Topic-Resurrection (`DeletedFolderTombstoneStore`, `TopicCloudSyncManager`, `SharkAiViewModel`)
 * 3. Multi-Hop & Cross-Subject Prerequisite DAG (`TopicPrerequisiteGraph`, `BookCampManager`)
 * 4. Absolute Target-Hour Respect (10h/12h+) & Anti-Single-Subject Balancer (`PlanHourAndDiversityBalancer`)
 */
class Mark88AiCoachAndStarkEngineTest {

    // ── Pillar 1: 51 Books -> 51 Saved (No Collisions, Full Bulk Recovery) ──

    @Test
    fun resourceBookMatcher_separatesSamePublisherDifferentBookFormatsAndSubtopics() {
        assertEquals(BookFormatKind.QUESTION_BANK, ResourceBookMatcher.detectBookFormatKind("3D TYT Matematik Soru Bankası"))
        assertEquals(BookFormatKind.CONCEPT_VDD, ResourceBookMatcher.detectBookFormatKind("3D TYT Matematik VDD"))
        assertEquals(BookFormatKind.MOCK_EXAM, ResourceBookMatcher.detectBookFormatKind("3D TYT Matematik Branş Denemesi"))
        assertEquals(BookFormatKind.FASCICLE, ResourceBookMatcher.detectBookFormatKind("Apotemi Türev Fasikülü"))

        val existing = mutableListOf<ResourceEntity>()
        val books = listOf(
            "3D TYT Matematik Soru Bankası" to "TYT Matematik",
            "3D TYT Matematik VDD" to "TYT Matematik",
            "3D TYT Matematik Branş Denemesi" to "TYT Matematik",
            "3D TYT Problemler Fasikülü" to "TYT Matematik",
            "3D AYT Matematik Soru Bankası" to "AYT Matematik",
            "3D AYT Matematik VDD" to "AYT Matematik",
            "Apotemi Limit Fasikülü" to "AYT Matematik",
            "Apotemi Türev Fasikülü" to "AYT Matematik",
            "Apotemi İntegral Fasikülü" to "AYT Matematik",
            "Apotemi Trigonometri Fasikülü" to "AYT Matematik",
            "Apotemi Problemler" to "TYT Matematik",
            "Bilgi Sarmal TYT Türkçe Soru Bankası" to "TYT Türkçe",
            "Bilgi Sarmal Paragraf Soru Bankası" to "TYT Türkçe",
            "Bilgi Sarmal Dil Bilgisi Soru Bankası" to "TYT Türkçe",
            "Bilgi Sarmal TYT Türkçe Branş Denemesi" to "TYT Türkçe"
        )

        var inserted = 0
        books.forEachIndexed { idx, (title, subj) ->
            val match = ResourceBookMatcher.findMatchingResource(
                resources = existing,
                queryTitle = title,
                querySubject = subj,
                strictForBulkInsert = true
            )
            assertNull("Distinct book '$title' must NEVER falsely collide with existing: ${match?.title}", match)
            existing.add(ResourceEntity(id = (idx + 1).toLong(), title = title, subject = subj, totalUnits = 0, completedUnits = 0))
            inserted++
        }
        assertEquals(books.size, inserted)
    }

    @Test
    fun parseBulkBookLinesFromPrompt_extractsAll51BooksWithoutLoss() {
        val sb = StringBuilder("Kütüphaneme şu 51 kitabımı ekle:\n")
        val publishers = listOf("3D", "Bilgi Sarmal", "Orijinal", "Aydın", "Orbital", "Palme", "Apotemi", "Acil", "Barış", "Endemik", "Karekök", "Hız ve Renk", "Toprak", "Çap", "Limit", "Miray", "345")
        val subjects = listOf("TYT Matematik", "AYT Fizik", "AYT Kimya")
        var num = 1
        for (subj in subjects) {
            sb.appendLine("$subj:")
            for (pub in publishers) {
                val suffix = when (num % 3) {
                    0 -> "Soru Bankası"
                    1 -> "Branş Denemesi"
                    else -> "VDD Video Ders Defteri"
                }
                sb.appendLine("$num. $pub $subj $suffix")
                num++
            }
        }
        val parsed = ResourceBookMatcher.parseBulkBookLinesFromPrompt(sb.toString())
        assertEquals("All 51 books must be parsed cleanly", 51, parsed.size)

        // Simulate bulk insert through strict matcher: all 51 must survive as 51 distinct ResourceEntities!
        val db = mutableListOf<ResourceEntity>()
        parsed.forEachIndexed { idx, item ->
            val existing = ResourceBookMatcher.findMatchingResource(db, item.title, item.subject, strictForBulkInsert = true)
            assertNull("Collision at #${idx + 1}: ${item.title} vs ${existing?.title}", existing)
            db.add(ResourceEntity(id = (idx + 1).toLong(), title = item.title, subject = item.subject, totalUnits = item.totalUnits, completedUnits = 0))
        }
        assertEquals(51, db.size)
    }

    // ── Pillar 2: Tombstone Shield & Anti-Repeated Topic Insertion ───────────

    @Test
    fun tombstoneShield_blocksResurrectionOfDeletedSubjectFoldersAndTopics() {
        val deletedAt = 2_000_000L
        val tombstonedSubjects = mapOf(
            DeletedFolderTombstoneStore.normalizeSubjectKey("TYT Fizik") to deletedAt
        )
        val tombstonedTopicKeys = mapOf(
            DeletedFolderTombstoneStore.normalizeTopicKey("AYT Matematik", "Polinomlar") to deletedAt
        )

        val remote = listOf(
            RemoteTopicRecord("d1", null, "TYT Fizik", "Optik", 2, 5, "", false, 1_500_000L, true),
            RemoteTopicRecord("d2", null, "AYT Matematik", "Polinomlar", 3, 5, "", false, 1_900_000L, true),
            RemoteTopicRecord("d3", null, "AYT Matematik", "Türev", 1, 5, "", false, 1_900_000L, true)
        )

        val plan = TopicCloudSyncManager.reconcileMergedTopicsWithLocal(
            localTopics = emptyList(),
            mergedRemote = remote,
            canSafelyPruneSyncedOrphans = true,
            tombstonedSubjects = tombstonedSubjects,
            tombstonedTopicKeys = tombstonedTopicKeys
        )

        assertEquals(1, plan.toInsert.size)
        assertEquals("Türev", plan.toInsert.first().topic)
    }

    @Test
    fun explicitTopicBulkAddGuard_blocksSpuriousTopicReAddDuringPlanRequests() {
        assertFalse(SharkAiViewModel.isExplicitTopicBulkAddRequest("Bu hafta için 10 saatlik çalışma planı yap"))
        assertFalse(SharkAiViewModel.isExplicitTopicBulkAddRequest("Daha önce verdiğim konulara göre haftalık program hazırla"))
        assertFalse(SharkAiViewModel.isExplicitTopicBulkAddRequest("Türev konusundan bir soru çözelim"))
        assertTrue(SharkAiViewModel.isExplicitTopicBulkAddRequest("TYT tüm konular müfredatını ekle"))
        assertTrue(SharkAiViewModel.isExplicitTopicBulkAddRequest("Şu konu listemi kaydet: Fonksiyonlar, Limit, Türev"))
    }

    // ── Pillar 3: Multi-Hop & Cross-Subject Prerequisite DAG ─────────────────

    @Test
    fun prerequisiteGraph_resolvesMultiHopAndCrossSubjectDependenciesFromFoundationToAdvanced() {
        // 1. Multi-hop Matematik: İntegral -> Fonksiyonlar -> Limit -> Türev
        val weakFonksiyonOnly = listOf(
            TopicGoalEntity(id = 1, subject = "TYT Matematik", topic = "Fonksiyonlar", currentLevel = 1, targetLevel = 5)
        )
        val integralChain = TopicPrerequisiteGraph.resolvePrerequisiteChain(
            subject = "AYT Matematik",
            requestedTopic = "İntegral",
            studentTopicGoals = weakFonksiyonOnly
        )
        assertNotNull(integralChain.blockingWeakPrereq)
        assertEquals("Fonksiyonlar", integralChain.blockingWeakPrereq?.canonicalName)

        // 2. Cross-subject Fizik -> Matematik: Atışlar requires Mat Trigonometri!
        val weakTrig = listOf(
            TopicGoalEntity(id = 2, subject = "AYT Matematik", topic = "Trigonometri", currentLevel = 1, targetLevel = 5),
            TopicGoalEntity(id = 3, subject = "AYT Fizik", topic = "Vektörler", currentLevel = 4, targetLevel = 5),
            TopicGoalEntity(id = 4, subject = "AYT Fizik", topic = "Kuvvet ve Hareket", currentLevel = 4, targetLevel = 5),
            TopicGoalEntity(id = 5, subject = "AYT Fizik", topic = "Newton'un Hareket Yasaları", currentLevel = 4, targetLevel = 5)
        )
        val atislarGate = BookCampManager.enforcePrerequisiteFoundationGate(
            subject = "AYT Fizik",
            requestedTopic = "Atışlar",
            studentTopicGoals = weakTrig
        )
        assertTrue("Weak Matematik Trigonometri must gate Fizik Atışlar", atislarGate.isGatedByPrerequisite)
        assertEquals("Trigonometri", atislarGate.missingPrerequisite)

        // 3. Cross-subject Kimya -> Matematik: Asit-Baz Dengesi (pH) requires Mat Logaritma!
        val weakLog = listOf(
            TopicGoalEntity(id = 6, subject = "AYT Matematik", topic = "Logaritma", currentLevel = 1, targetLevel = 5)
        )
        val phChain = TopicPrerequisiteGraph.resolvePrerequisiteChain(
            subject = "AYT Kimya",
            requestedTopic = "Asit-Baz Dengesi pH",
            studentTopicGoals = weakLog
        )
        assertEquals("Logaritma", phChain.blockingWeakPrereq?.canonicalName)
        assertTrue(phChain.isCrossSubjectDependency)

        // 4. Foundation-to-advanced ordering
        val shuffled = listOf("İntegral", "Türev", "Fonksiyonlar", "Temel Kavramlar", "Limit ve Süreklilik")
        val sorted = TopicPrerequisiteGraph.sortTopicsFoundationToAdvanced("AYT Matematik", shuffled)
        assertEquals(
            listOf("Temel Kavramlar", "Fonksiyonlar", "Limit ve Süreklilik", "Türev", "İntegral"),
            sorted
        )
    }

    // ── Pillar 4: Absolute Target-Hour Respect (10h/12h) & Multi-Subject Diversity ──

    @Test
    fun planHourAndDiversityBalancer_enforces10HourGoalAndBreaksAllMathDays() {
        // Simulate an LLM returning an underfilled 6-hour all-Math Monday (4 x 90 dk = 360 dk)
        val lazyLlmOutput = listOf(
            BalancedPlanItem(1, "AYT Matematik", "Türev", "Esnek • 90 dk", 30),
            BalancedPlanItem(1, "AYT Matematik", "İntegral", "Esnek • 90 dk", 30),
            BalancedPlanItem(1, "AYT Matematik", "Limit", "Esnek • 90 dk", 30),
            BalancedPlanItem(1, "AYT Matematik", "Logaritma", "Esnek • 90 dk", 30)
        )

        val goals = listOf(
            TopicGoalEntity(id = 1, subject = "TYT Matematik", topic = "Fonksiyonlar", currentLevel = 2, targetLevel = 5),
            TopicGoalEntity(id = 2, subject = "AYT Fizik", topic = "Newton'un Hareket Yasaları", currentLevel = 1, targetLevel = 5),
            TopicGoalEntity(id = 3, subject = "AYT Kimya", topic = "Gazlar", currentLevel = 1, targetLevel = 5),
            TopicGoalEntity(id = 4, subject = "TYT Türkçe", topic = "Paragrafta Anlam", currentLevel = 2, targetLevel = 5)
        )

        // Student explicitly chose 10h weekday (600 dk) and 12h weekend (720 dk)!
        val balanced = PlanHourAndDiversityBalancer.balanceWeeklyPlan(
            rawTasks = lazyLlmOutput,
            weekdayGoalMinutes = 600,
            weekendGoalMinutes = 720,
            userPromptText = "Bu hafta için program yap",
            studentTopicGoals = goals,
            errorBankTopics = listOf(ErrorTopicHint("AYT Kimya", "Modern Atom Teorisi", 4))
        )

        val byDay = balanced.groupBy { it.dayOfWeek }
        assertEquals("Weekly plan must cover all 7 days", 7, byDay.size)

        for (day in 1..5) {
            val dayTasks = byDay[day].orEmpty()
            val totalMins = dayTasks.sumOf { PlanHourAndDiversityBalancer.parseDurationMinutes(it.scheduledTime) }
            assertTrue("Weekday $day must reach >= 95% of 600 dk (got $totalMins dk)", totalMins >= 570)
            val distinctSubjects = dayTasks.map { TopicPrerequisiteGraph.normalizeSubjectFamily(it.subject) }.distinct()
            assertTrue("Weekday $day must have >= 2 distinct subjects (got $distinctSubjects)", distinctSubjects.size >= 2)
        }
        for (day in 6..7) {
            val dayTasks = byDay[day].orEmpty()
            val totalMins = dayTasks.sumOf { PlanHourAndDiversityBalancer.parseDurationMinutes(it.scheduledTime) }
            assertTrue("Weekend $day must reach >= 95% of 720 dk (got $totalMins dk)", totalMins >= 684)
        }
    }

    @Test
    fun planHourAndDiversityBalancer_respectsExplicitSingleSubjectAndPromptHours() {
        assertEquals(600 to 600, PlanHourAndDiversityBalancer.detectExplicitDailyHoursFromPrompt("Günde 10 saatlik program hazırla"))
        assertEquals(540 to 720, PlanHourAndDiversityBalancer.detectExplicitDailyHoursFromPrompt("Hafta içi 9 saat hafta sonu 12 saat çalışacağım"))
        assertEquals("Matematik", PlanHourAndDiversityBalancer.detectExplicitSingleSubjectFromPrompt("Bugün için sadece matematik planı yap"))
        assertNull(PlanHourAndDiversityBalancer.detectExplicitSingleSubjectFromPrompt("Matematik ve Fizik ağırlıklı plan yap"))

        val singleSubjPlan = PlanHourAndDiversityBalancer.balanceWeeklyPlan(
            rawTasks = listOf(BalancedPlanItem(1, "AYT Matematik", "Fonksiyonlar", "Esnek • 90 dk", 30)),
            weekdayGoalMinutes = 240,
            weekendGoalMinutes = 240,
            userPromptText = "Bugün için sadece matematik 8 saat plan yap"
        )
        assertTrue(singleSubjPlan.all { TopicPrerequisiteGraph.normalizeSubjectFamily(it.subject) == "Matematik" })
        val totalMins = singleSubjPlan.sumOf { PlanHourAndDiversityBalancer.parseDurationMinutes(it.scheduledTime) }
        assertTrue("Prompt explicit 8h (480 dk) must be honored (got $totalMins dk)", totalMins >= 456)
    }

    // ── Pillar 5: 52-Book Gemini PDF Import (Zero Drop, Zero False Merge, Truncated JSON Recovery) ──

    @Test
    fun pdfBulkBookImport_52BookGeminiPdfTableAndSiblingsSaveAll52WithoutCollision() {
        // 1. Sibling books with extra series/edition words MUST NEVER falsely collide during bulk insert
        val siblingPairs = listOf(
            ("Acil TYT Matematik Soru Bankası" to "TYT Matematik") to ("Acil TYT Matematik İlacı Soru Bankası" to "TYT Matematik"),
            ("Orijinal TYT Matematik 12'li Deneme" to "TYT Matematik") to ("Orijinal TYT Matematik 15'li Deneme" to "TYT Matematik"),
            ("Aydın AYT Kimya Soru Bankası" to "AYT Kimya") to ("Aydın AYT Kimya Ders İşleyiş Modülleri" to "AYT Kimya"),
            ("3D TYT Matematik Soru Bankası" to "TYT Matematik") to ("3D TYT Matematik Simülasyon Denemeleri" to "TYT Matematik")
        )
        for ((first, second) in siblingPairs) {
            val pool = listOf(ResourceEntity(id = 1L, title = first.first, subject = first.second, totalUnits = 0, completedUnits = 0))
            val match = ResourceBookMatcher.findMatchingResource(
                resources = pool,
                queryTitle = second.first,
                querySubject = second.second,
                strictForBulkInsert = true
            )
            assertNull("Sibling '${second.first}' must NOT collide with '${first.first}'", match)
        }

        // 2. Realistic 52-book Gemini PDF table + headers + footers + total summary
        val pdfText = buildString {
            appendLine("YKS Kişisel Kaynak Listesi — Toplam 52 Kitap")
            appendLine("| No | Ders | Kitap Adı | Tür | Durum |")
            appendLine("| --- | --- | --- | --- | --- |")
            val publishers = listOf(
                "3D", "Bilgi Sarmal", "Orijinal", "Aydın", "Orbital", "Palme", "Apotemi",
                "Acil", "Barış", "Endemik", "Karekök", "Hız ve Renk", "Toprak"
            )
            val subjects = listOf("TYT Matematik", "AYT Matematik", "AYT Fizik", "AYT Kimya")
            var idx = 1
            for (subj in subjects) {
                for (pub in publishers) {
                    val format = when (idx % 4) {
                        0 -> "Soru Bankası"
                        1 -> "10'lu Branş Denemesi"
                        2 -> "VDD Video Ders Defteri"
                        else -> "İlacı Soru Bankası"
                    }
                    appendLine("| $idx | $subj | $pub $subj $format | $format | Başlanmadı |")
                    if (idx % 13 == 0) {
                        appendLine("Sayfa ${idx / 13} / 4")
                    }
                    idx++
                }
            }
            appendLine("Toplam: 52 Kitap")
        }

        assertEquals(52, ResourceBookMatcher.detectDeclaredBookCount(pdfText))
        val parsed = ResourceBookMatcher.parseBulkBookLinesFromPrompt(pdfText)
        assertEquals("All 52 books from Gemini PDF table must be parsed cleanly", 52, parsed.size)
        assertFalse("Redundant table format column must not be duplicated", parsed.first().title.contains("Branş Denemesi 10'lu Branş Denemesi"))

        val db = mutableListOf<ResourceEntity>()
        parsed.forEachIndexed { i, item ->
            val existing = ResourceBookMatcher.findMatchingResource(db, item.title, item.subject, strictForBulkInsert = true)
            assertNull("Collision at book #${i + 1}: ${item.title} vs ${existing?.title}", existing)
            db.add(ResourceEntity(id = (i + 1).toLong(), title = item.title, subject = item.subject, totalUnits = item.totalUnits, completedUnits = 0))
        }
        assertEquals("All 52 books must survive strict bulk insert as 52 distinct ResourceEntities", 52, db.size)

        // 3. Intent detector routes PDF book lists to agent (NOT SOLVER_ENGINE) while keeping question PDFs on solver
        assertTrue(ResourceBookMatcher.isBulkBookImportIntent("bunları ekle", extractedPdfText = pdfText, hasPdfAttachment = true))
        assertTrue(ResourceBookMatcher.isBulkBookImportIntent("hepsini kütüphaneme kaydet", extractedPdfText = "", hasPdfAttachment = true))
        assertFalse(ResourceBookMatcher.isBulkBookImportIntent("bu soruyu çöz", extractedPdfText = "", hasPdfAttachment = true))
        assertFalse(ResourceBookMatcher.isBulkBookImportIntent("2. sorunun cevabı ne?", extractedPdfText = "", hasPdfAttachment = true))

        // 4. Truncated INSERT_RESOURCES_BATCH JSON recovery rescues every complete book object before cutoff
        val truncatedAction = """
            #ACTION:{"type":"INSERT_RESOURCES_BATCH","declaredTotal":52,"resources":[
            {"title":"3D TYT Matematik Soru Bankası","subject":"TYT Matematik","totalUnits":0,"completedUnits":0,"unitType":"Test"},
            {"title":"Acil Matematik İlacı","subject":"TYT Matematik","totalUnits":0,"completedUnits":0,"unitType":"Test"},
            {"title":"Apotemi Türev Fasikülü","subject":"AYT Matematik","totalUnits":0,"completedUnits":0,"unitType":"Fasikül"},
            {"title":"Kesilen Kitap","subject":"AYT Fiz
        """.trimIndent()
        val rescued = ResourceBookMatcher.extractBooksFromTruncatedBatchJson(truncatedAction)
        assertEquals(3, rescued.size)
        assertEquals("3D TYT Matematik Soru Bankası", rescued[0].title)
        assertEquals("Acil Matematik İlacı", rescued[1].title)
        assertEquals("Apotemi Türev Fasikülü", rescued[2].title)
    }

    // ── Pillar 6: Discreet Personal Unlimited Quota Unlock (JARVIS/FRIDAY) & Reset (ULTRON) ──

    @Test
    fun personalQuotaUnlockCode_liftsAllBuiltInLimitsWhenUnlockedAndKeepsStandardUsersIntact() {
        val mgr = com.example.sharkmentor.core.ai.SharkTokenQuotaManager
        assertTrue(mgr.isUnlimitedAccessCode("JARVIS"))
        assertTrue(mgr.isUnlimitedAccessCode("jarvis"))
        assertTrue(mgr.isUnlimitedAccessCode("JARVİS"))
        assertTrue(mgr.isUnlimitedAccessCode("J.A.R.V.I.S."))
        assertTrue(mgr.isUnlimitedAccessCode("friday"))
        assertTrue(mgr.isResetAccessCode("ultron"))
        assertFalse(mgr.isPersonalQuotaCode("KURUM123"))

        // Standard user hitting limits -> Blocked
        val maxedStandard = com.example.sharkmentor.core.ai.SharkQuotaSnapshot(
            used5hTokens = 90_000L,
            limit5hTokens = 80_000L,
            usedWeeklyTokens = 500_000L,
            limitWeeklyTokens = 450_000L,
            usedHourlyVisual = 2,
            limitHourlyVisual = 2,
            usedHourlySimulation = 2,
            limitHourlySimulation = 2,
            isUnlimitedUnlocked = false
        )
        assertTrue(mgr.evaluateCheck(maxedStandard, com.example.sharkmentor.core.ai.QuotaUsageKind.CHAT) is com.example.sharkmentor.core.ai.QuotaCheckResult.Blocked)
        assertTrue(mgr.evaluateCheck(maxedStandard, com.example.sharkmentor.core.ai.QuotaUsageKind.VISUAL_QUESTION) is com.example.sharkmentor.core.ai.QuotaCheckResult.Blocked)
        assertTrue(mgr.evaluateCheck(maxedStandard, com.example.sharkmentor.core.ai.QuotaUsageKind.SIMULATION) is com.example.sharkmentor.core.ai.QuotaCheckResult.Blocked)

        // Personal unlimited unlocked -> Allowed across ALL quota kinds
        val unlockedSnap = maxedStandard.copy(isUnlimitedUnlocked = true)
        assertEquals(com.example.sharkmentor.core.ai.QuotaCheckResult.Allowed, mgr.evaluateCheck(unlockedSnap, com.example.sharkmentor.core.ai.QuotaUsageKind.CHAT))
        assertEquals(com.example.sharkmentor.core.ai.QuotaCheckResult.Allowed, mgr.evaluateCheck(unlockedSnap, com.example.sharkmentor.core.ai.QuotaUsageKind.VISUAL_QUESTION))
        assertEquals(com.example.sharkmentor.core.ai.QuotaCheckResult.Allowed, mgr.evaluateCheck(unlockedSnap, com.example.sharkmentor.core.ai.QuotaUsageKind.SIMULATION))
    }

}
