package com.example.sharkmentor.core.coaching

import com.example.sharkmentor.data.local.entity.ResourceEntity
import com.example.sharkmentor.data.local.entity.TopicGoalEntity
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Unified pure-JVM task representation passed through [PlanHourAndDiversityBalancer]
 * across ALL plan generation pipelines (`SharkAiViewModel`, `AiStudyPlannerViewModel`, and Coaching Rebalancer).
 */
data class BalancedPlanItem(
    val dayOfWeek: Int,
    val subject: String,
    val topic: String,
    val scheduledTime: String,
    val targetQuestions: Int,
    val focusStrategy: String = "Konu & Soru Dengesi"
)

data class ErrorTopicHint(
    val subject: String,
    val topic: String,
    val dueCount: Int = 1
)

/**
 * Mark 88 Deterministic Daily-Hour & Multi-Subject Diversity Enforcer.
 *
 * Permanently eliminates two major AI Coach defects:
 * 1. **6-7 Hour Ceiling Bug:** LLMs frequently output only 4-5 tasks/day (~6h) even when the student
 *    configured 9h, 10h, 12h, or 14h daily goals. This engine deterministically tops up every active
 *    day to 95-100% of the student's true weekday/weekend target (or explicit prompt hours).
 * 2. **Single-Subject Clustering Bug ("Only Math" Days):** Enforces multi-subject variety per day
 *    (at least 2-3 distinct subjects when available) unless the student explicitly asked for a
 *    single-subject camp (e.g., "sadece matematik çalışacağım").
 * 3. **Foundation-to-Advanced Prerequisite Order:** Enforces [TopicPrerequisiteGraph] across days so
 *    advanced topics never precede weak prerequisites.
 */
object PlanHourAndDiversityBalancer {

    private val TR_LOCALE = Locale("tr")

    private val MINUTES_REGEX = Regex("""(\d{2,3})\s*(?:dk|dakika)""", RegexOption.IGNORE_CASE)
    private val HOURS_DECIMAL_REGEX = Regex("""(\d+(?:[.,]\d+)?)\s*(?:saat|sa)\b""", RegexOption.IGNORE_CASE)
    private val CLOCK_RANGE_REGEX = Regex("""(\d{1,2})[:.](\d{2})\s*[-–—]\s*(\d{1,2})[:.](\d{2})""")

    fun parseDurationMinutes(timeSlot: String, fallbackMinutes: Int = 90): Int {
        val raw = timeSlot.trim()
        if (raw.isBlank()) return fallbackMinutes

        // 1. Explicit minutes ("Esnek • 90 dk", "75 dk", "120 dakika")
        MINUTES_REGEX.find(raw)?.let { m ->
            val mins = m.groupValues[1].toIntOrNull()
            if (mins != null && mins in 15..240) return mins
        }

        // 2. Explicit hours ("1.5 saat", "2 saat")
        HOURS_DECIMAL_REGEX.find(raw)?.let { m ->
            val hours = m.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (hours != null && hours > 0.2 && hours <= 4.0) {
                return (hours * 60.0).roundToInt().coerceIn(30, 240)
            }
        }

        // 3. Legacy clock range ("09:00 - 10:30")
        CLOCK_RANGE_REGEX.find(raw)?.let { m ->
            val sH = m.groupValues[1].toIntOrNull() ?: 0
            val sM = m.groupValues[2].toIntOrNull() ?: 0
            val eH = m.groupValues[3].toIntOrNull() ?: 0
            val eM = m.groupValues[4].toIntOrNull() ?: 0
            val diff = (eH * 60 + eM) - (sH * 60 + sM)
            if (diff in 20..240) return diff
        }

        return fallbackMinutes
    }

    fun formatFlexibleMinutes(minutes: Int): String {
        val safe = minutes.coerceIn(30, 150)
        return "Esnek • $safe dk"
    }

    /**
     * Parses explicit weekday/weekend hours if the user states a daily study hour target directly
     * inside their prompt (e.g. "günde 10 saatlik program", "hafta içi 9 hafta sonu 12 saat").
     * Returns `Pair(weekdayMinutes, weekendMinutes)` or `null` if no explicit hours were mentioned.
     */
    fun detectExplicitDailyHoursFromPrompt(prompt: String): Pair<Int, Int>? {
        val lower = prompt.lowercase(TR_LOCALE)
        if (lower.isBlank()) return null

        val weekdayMatch = Regex("""hafta\s*içi[^0-9]{0,20}(\d{1,2}(?:[.,]5)?)\s*saat""").find(lower)
        val weekendMatch = Regex("""hafta\s*sonu[^0-9]{0,20}(\d{1,2}(?:[.,]5)?)\s*saat""").find(lower)
        if (weekdayMatch != null || weekendMatch != null) {
            val wdHours = weekdayMatch?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
            val weHours = weekendMatch?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
            val resolvedWd = ((wdHours ?: weHours ?: return null) * 60.0).roundToInt().coerceIn(60, CoachingEngine.MAX_DAILY_GOAL_MINUTES)
            val resolvedWe = ((weHours ?: wdHours ?: return null) * 60.0).roundToInt().coerceIn(60, CoachingEngine.MAX_DAILY_GOAL_MINUTES)
            return resolvedWd to resolvedWe
        }

        val generalMatch = Regex(
            """(?:günde|günlük|gunluk|en az|toplam|hedefim|gün)?\s*(\d{1,2}(?:[.,]5)?)\s*saat(?:lik)?\s*(?:çalış|calis|plan|program|etüt|etut|hedef|olsun|yap|isterim|hazırla|hazirla)?"""
        ).find(lower)
        val hours = generalMatch?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
        if (hours != null && hours in 2.0..16.0) {
            // Avoid matching clock times like "saat 14" or "3 saat önce"
            val matchText = generalMatch.value
            val beforeIdx = (generalMatch.range.first - 6).coerceAtLeast(0)
            val prefix = lower.substring(beforeIdx, generalMatch.range.first)
            if (!prefix.contains("önce") && !matchText.contains("önce")) {
                val mins = (hours * 60.0).roundToInt().coerceIn(60, CoachingEngine.MAX_DAILY_GOAL_MINUTES)
                return mins to mins
            }
        }
        return null
    }

    /**
     * Detects ONLY when the student explicitly requests a single-subject plan
     * (e.g. "sadece matematik planı", "yalnızca fizik çalışacağım").
     */
    fun detectExplicitSingleSubjectFromPrompt(prompt: String): String? {
        val lower = prompt.lowercase(TR_LOCALE)
        val singleMarkers = listOf("sadece ", "yalnızca ", "yalnizca ", "tek ders ")
        val hasSingleIntent = singleMarkers.any { lower.contains(it) }
        if (!hasSingleIntent) return null

        val subjectPatterns = listOf(
            "Matematik" to listOf("matematik", "mat "),
            "Geometri" to listOf("geometri"),
            "Fizik" to listOf("fizik"),
            "Kimya" to listOf("kimya"),
            "Biyoloji" to listOf("biyoloji"),
            "Türkçe" to listOf("türkçe", "turkce", "paragraf"),
            "Edebiyat" to listOf("edebiyat"),
            "Tarih" to listOf("tarih"),
            "Coğrafya" to listOf("coğrafya", "cografya")
        )
        val matched = subjectPatterns.filter { (_, kws) -> kws.any { lower.contains(it) } }.map { it.first }
        return if (matched.size == 1) matched.first() else null
    }

    fun isSingleDayPlanRequest(prompt: String): Boolean {
        val lower = prompt.lowercase(TR_LOCALE)
        val asksWeekly = lower.contains("haftalık") || lower.contains("haftalik") ||
            lower.contains("7 gün") || lower.contains("7 gun") || lower.contains("bu hafta")
        if (asksWeekly) return false
        return lower.contains("bugün için") || lower.contains("bugun icin") ||
            lower.contains("yarın için") || lower.contains("yarin icin") ||
            lower.contains("1 günlük") || lower.contains("1 gunluk") ||
            lower.contains("günü planla") || lower.contains("bugünü planla")
    }

    private fun coreSubjectFamily(subject: String): String =
        TopicPrerequisiteGraph.normalizeSubjectFamily(subject)

    /**
     * Deterministic post-processor applied to every generated plan.
     */
    fun balanceWeeklyPlan(
        rawTasks: List<BalancedPlanItem>,
        weekdayGoalMinutes: Int,
        weekendGoalMinutes: Int,
        userPromptText: String = "",
        studentTopicGoals: List<TopicGoalEntity> = emptyList(),
        dueReviews: List<TopicLifecycleRecord> = emptyList(),
        errorBankTopics: List<ErrorTopicHint> = emptyList(),
        activeResources: List<ResourceEntity> = emptyList(),
        bookAssignments: Map<Long, BookCoachingAssignment> = emptyMap(),
        verifiedVideoIds: Set<Long> = emptySet(),
        examType: String = "YKS"
    ): List<BalancedPlanItem> {
        val promptHours = detectExplicitDailyHoursFromPrompt(userPromptText)
        val effectiveWd = (promptHours?.first ?: weekdayGoalMinutes)
            .coerceIn(60, CoachingEngine.MAX_DAILY_GOAL_MINUTES)
        val effectiveWe = (promptHours?.second ?: weekendGoalMinutes)
            .coerceIn(60, CoachingEngine.MAX_DAILY_GOAL_MINUTES)
        val explicitSingleSubject = detectExplicitSingleSubjectFromPrompt(userPromptText)
        val singleDayOnly = isSingleDayPlanRequest(userPromptText) &&
            rawTasks.map { it.dayOfWeek.coerceIn(1, 7) }.distinct().size <= 1

        // 1. Filter out PASSIVE books
        val usableResources = activeResources
            .filter { !it.isDeleted }
            .filter { res ->
                BookCoachingRoleManager.resolveAssignment(res, bookAssignments, res.id in verifiedVideoIds).role != BookCoachingRole.PASSIVE
            }

        // 2. Apply prerequisite gatekeeping on every raw task
        val gatedRaw = rawTasks.map { item ->
            val cleanDay = item.dayOfWeek.coerceIn(1, 7)
            val normMins = parseDurationMinutes(item.scheduledTime, fallbackMinutes = 90)
            val coreTopic = PlanProgressAuditor.extractCoreTopicName(item.topic)
            val chain = TopicPrerequisiteGraph.resolvePrerequisiteChain(
                subject = item.subject,
                requestedTopic = coreTopic,
                studentTopicGoals = studentTopicGoals,
                detectUnrecordedDirectPrereqs = false
            )
            val finalTopic = if (chain.blockingWeakPrereq != null) {
                val prereq = chain.blockingWeakPrereq
                val crossTag = if (chain.isCrossSubjectDependency) " (${prereq.subjectFamily} Ön Koşulu)" else " ($coreTopic Ön Koşulu)"
                "${prereq.canonicalName}$crossTag"
            } else {
                item.topic.ifBlank { "${item.subject} Etüt" }
            }
            item.copy(
                dayOfWeek = cleanDay,
                topic = finalTopic,
                scheduledTime = formatFlexibleMinutes(normMins),
                targetQuestions = if (item.targetQuestions > 0) item.targetQuestions else 30
            )
        }

        // 3. Determine active days (1 day if user explicitly asked for today/tomorrow only; otherwise all 7 days)
        val activeDays: List<Int> = if (singleDayOnly && gatedRaw.isNotEmpty()) {
            listOf(gatedRaw.first().dayOfWeek.coerceIn(1, 7))
        } else {
            (1..7).toList()
        }

        // 4. Build subject pool for diversity + top-up
        val subjectPool = LinkedHashSet<String>()
        if (explicitSingleSubject != null) {
            val matching = (gatedRaw.map { it.subject } + studentTopicGoals.map { it.subject } + usableResources.map { it.subject })
                .firstOrNull { coreSubjectFamily(it).equals(explicitSingleSubject, ignoreCase = true) }
                ?: explicitSingleSubject
            subjectPool.add(matching)
        } else {
            dueReviews.forEach { if (it.subject.isNotBlank()) subjectPool.add(it.subject.trim()) }
            errorBankTopics.forEach { if (it.subject.isNotBlank()) subjectPool.add(it.subject.trim()) }
            studentTopicGoals
                .filter { !it.isDeleted && it.currentLevel <= 3 && it.subject.isNotBlank() }
                .sortedBy { it.currentLevel }
                .forEach { subjectPool.add(it.subject.trim()) }
            usableResources.forEach { if (it.subject.isNotBlank()) subjectPool.add(it.subject.trim()) }
            gatedRaw.forEach { if (it.subject.isNotBlank()) subjectPool.add(it.subject.trim()) }

            // Ensure at least 3 distinct subject families exist when user didn't request single-subject
            val distinctFamilies = subjectPool.map { coreSubjectFamily(it) }.toMutableSet()
            if (distinctFamilies.size < 3) {
                val defaults = defaultSubjectsForExam(examType)
                for (defSubj in defaults) {
                    val fam = coreSubjectFamily(defSubj)
                    if (fam !in distinctFamilies) {
                        subjectPool.add(defSubj)
                        distinctFamilies.add(fam)
                    }
                    if (distinctFamilies.size >= 4) break
                }
            }
        }
        val availableSubjects = subjectPool.toList().ifEmpty { listOf("TYT Matematik", "TYT Türkçe", "AYT Fizik") }

        // 5. Build deterministic per-subject candidate topic queues (foundation -> advanced!)
        val reviewQueue = ArrayDeque(dueReviews)
        val errorQueue = ArrayDeque(errorBankTopics.sortedByDescending { it.dueCount })
        val topicQueuesBySubject = availableSubjects.associateWith { subj ->
            val weakTopics = studentTopicGoals
                .filter { !it.isDeleted && coreSubjectFamily(it.subject).equals(coreSubjectFamily(subj), ignoreCase = true) && it.currentLevel <= 3 }
                .map { it.topic }
            val canonical = BookCampManager.canonicalCurriculumForSubject(subj)
            val combined = (weakTopics + canonical).distinct()
            val ordered = TopicPrerequisiteGraph.sortTopicsFoundationToAdvanced(subj, combined)
            ArrayDeque(ordered.ifEmpty { listOf("$subj Konu Tekrarı", "$subj Soru Çözümü", "$subj Branş Denemesi") })
        }
        val usedTopicsGlobal = gatedRaw.map { "${coreSubjectFamily(it.subject)}::${it.topic.lowercase(TR_LOCALE)}" }.toHashSet()

        fun bookPrefixForSubject(subject: String, isRevision: Boolean = false, isWeekendMock: Boolean = false): String {
            if (isWeekendMock) {
                val mock = BookCoachingRoleManager.getBooksByRoleForSubject(
                    subject, BookCoachingRole.MOCK_EXAM, usableResources, bookAssignments, verifiedVideoIds
                ).firstOrNull()?.first
                if (mock != null) return "${mock.title}: "
            }
            if (isRevision) {
                val rev = BookCoachingRoleManager.getRevisionBooksForSubject(
                    subject, usableResources, bookAssignments, verifiedVideoIds
                ).firstOrNull()?.first
                if (rev != null) return "${rev.title}: "
            }
            val primary = BookCoachingRoleManager.getPrimaryPracticeBooksForSubject(
                subject, usableResources, bookAssignments, verifiedVideoIds
            ).firstOrNull()?.first
                ?: BookCoachingRoleManager.getActiveBooksForSubject(
                    subject, usableResources, bookAssignments, verifiedVideoIds
                ).firstOrNull()?.first
            return if (primary != null) "${primary.title}: " else ""
        }

        fun pickNextBlockForSubject(day: Int, subject: String, blockMinutes: Int, isWeekend: Boolean): BalancedPlanItem {
            val fam = coreSubjectFamily(subject)
            // Check due review for this subject family first
            val revIdx = reviewQueue.indexOfFirst { coreSubjectFamily(it.subject).equals(fam, ignoreCase = true) }
            if (revIdx >= 0) {
                val rev = reviewQueue.removeAt(revIdx)
                val prefix = bookPrefixForSubject(rev.subject, isRevision = true)
                val errSuffix = if (rev.linkedErrorCount > 0) " • Hata Bankası: ${rev.linkedErrorCount} soru" else ""
                return BalancedPlanItem(
                    dayOfWeek = day,
                    subject = rev.subject,
                    topic = "${prefix}${rev.topic} [${rev.currentIntervalLabel()}$errSuffix]",
                    scheduledTime = formatFlexibleMinutes(blockMinutes),
                    targetQuestions = (25 + rev.linkedErrorCount).coerceIn(25, 45),
                    focusStrategy = "1-3-7 Akıllı Tekrar & Pekiştirme"
                )
            }

            // Check Error Bank hint for this subject family
            val errIdx = errorQueue.indexOfFirst { coreSubjectFamily(it.subject).equals(fam, ignoreCase = true) }
            if (errIdx >= 0) {
                val err = errorQueue.removeAt(errIdx)
                val prefix = bookPrefixForSubject(err.subject, isRevision = true)
                return BalancedPlanItem(
                    dayOfWeek = day,
                    subject = err.subject,
                    topic = "${prefix}${err.topic} [Hata Bankası Tekrarı]",
                    scheduledTime = formatFlexibleMinutes(blockMinutes),
                    targetQuestions = (25 + err.dueCount * 2).coerceIn(25, 45),
                    focusStrategy = "Yanlış Soru Analizi & Eksik Kapatma"
                )
            }

            // Otherwise pull next foundation-ordered topic for this subject
            val queue = topicQueuesBySubject[subject]
            var chosenTopic: String? = null
            if (queue != null && queue.isNotEmpty()) {
                var attempts = queue.size
                while (attempts-- > 0) {
                    val candidate = queue.removeFirst()
                    queue.addLast(candidate) // rotate for large 12h+ weeks
                    val key = "${fam}::${candidate.lowercase(TR_LOCALE)}"
                    if (usedTopicsGlobal.add(key)) {
                        chosenTopic = candidate
                        break
                    }
                }
                if (chosenTopic == null) {
                    chosenTopic = queue.first()
                }
            }
            val rawTopic = chosenTopic ?: "$subject Soru Pekiştirme"
            val chain = TopicPrerequisiteGraph.resolvePrerequisiteChain(
                subject = subject,
                requestedTopic = rawTopic,
                studentTopicGoals = studentTopicGoals,
                detectUnrecordedDirectPrereqs = false
            )
            val effectiveTopic = if (chain.blockingWeakPrereq != null) {
                "${chain.blockingWeakPrereq.canonicalName} ($rawTopic Ön Koşulu)"
            } else {
                rawTopic
            }
            val isMock = isWeekend && blockMinutes >= 75 &&
                BookCoachingRoleManager.getBooksByRoleForSubject(
                    subject, BookCoachingRole.MOCK_EXAM, usableResources, bookAssignments, verifiedVideoIds
                ).isNotEmpty()
            val prefix = bookPrefixForSubject(subject, isRevision = false, isWeekendMock = isMock)
            val label = if (isMock) "${prefix}$subject Branş Denemesi [Deneme]" else "${prefix}$effectiveTopic"
            val qCount = when {
                blockMinutes >= 90 -> 40
                blockMinutes >= 70 -> 35
                else -> 25
            }
            return BalancedPlanItem(
                dayOfWeek = day,
                subject = subject,
                topic = label,
                scheduledTime = formatFlexibleMinutes(blockMinutes),
                targetQuestions = qCount,
                focusStrategy = if (isMock) "Zaman Yönetimi & Branş Denemesi" else "Temelden Zora Konu & Soru Bloğu"
            )
        }

        // Group existing tasks by day
        val tasksByDay = LinkedHashMap<Int, MutableList<BalancedPlanItem>>()
        activeDays.forEach { d -> tasksByDay[d] = mutableListOf() }
        gatedRaw.forEach { item ->
            val d = if (item.dayOfWeek in tasksByDay) item.dayOfWeek else activeDays.first()
            tasksByDay[d]!!.add(item)
        }

        val distinctFamiliesAvailable = availableSubjects.map { coreSubjectFamily(it) }.distinct()
        var subjectCursor = 0

        fun chooseNextDiverseSubject(dayTasks: List<BalancedPlanItem>, maxSameFamily: Int): String {
            if (explicitSingleSubject != null) return availableSubjects.first()
            val familyCounts = dayTasks.groupingBy { coreSubjectFamily(it.subject) }.eachCount()

            // First pick a subject whose family has 0 blocks on this day (maximizes daily variety!)
            val zeroCountCandidate = (0 until availableSubjects.size)
                .map { offset -> availableSubjects[(subjectCursor + offset) % availableSubjects.size] }
                .firstOrNull { subj -> (familyCounts[coreSubjectFamily(subj)] ?: 0) == 0 }
            if (zeroCountCandidate != null) {
                subjectCursor = (availableSubjects.indexOf(zeroCountCandidate) + 1) % availableSubjects.size
                return zeroCountCandidate
            }

            // Next pick the least-used subject family on this day respecting maxSameFamily
            val underCapCandidate = (0 until availableSubjects.size)
                .map { offset -> availableSubjects[(subjectCursor + offset) % availableSubjects.size] }
                .filter { subj -> (familyCounts[coreSubjectFamily(subj)] ?: 0) < maxSameFamily }
                .minByOrNull { subj -> familyCounts[coreSubjectFamily(subj)] ?: 0 }
            if (underCapCandidate != null) {
                subjectCursor = (availableSubjects.indexOf(underCapCandidate) + 1) % availableSubjects.size
                return underCapCandidate
            }

            val fallback = availableSubjects[subjectCursor % availableSubjects.size]
            subjectCursor = (subjectCursor + 1) % availableSubjects.size
            return fallback
        }

        // 6. Per-Day Diversity Rebalance + Absolute Target-Hour Enforcement!
        for (day in activeDays) {
            val isWeekend = day == 6 || day == 7
            val dayTargetMins = if (isWeekend) effectiveWe else effectiveWd
            val dayList = tasksByDay[day]!!

            // Target block count estimate for cap computation
            val estimatedBlocks = ceil(dayTargetMins / 90.0).toInt().coerceIn(2, 12)
            val maxSameFamilyPerDay = when {
                explicitSingleSubject != null -> Int.MAX_VALUE
                distinctFamiliesAvailable.size >= 3 -> maxOf(2, (estimatedBlocks * 0.45).toInt())
                distinctFamiliesAvailable.size == 2 -> maxOf(2, (estimatedBlocks + 1) / 2)
                else -> Int.MAX_VALUE
            }

            // 6a. Break up single-subject clustering (e.g., AI put 5 Math blocks on Monday!)
            if (explicitSingleSubject == null && distinctFamiliesAvailable.size >= 2 && dayList.isNotEmpty()) {
                val kept = mutableListOf<BalancedPlanItem>()
                val familyCounter = HashMap<String, Int>()
                var replacedCount = 0
                for (task in dayList) {
                    val fam = coreSubjectFamily(task.subject)
                    val curCount = familyCounter[fam] ?: 0
                    if (curCount < maxSameFamilyPerDay) {
                        kept.add(task)
                        familyCounter[fam] = curCount + 1
                    } else {
                        // Replace excessive same-subject duplicate with a diverse priority subject block of equal duration!
                        val mins = parseDurationMinutes(task.scheduledTime, 90)
                        val altSubject = chooseNextDiverseSubject(kept, maxSameFamilyPerDay)
                        val replacement = pickNextBlockForSubject(day, altSubject, mins, isWeekend)
                        kept.add(replacement)
                        val altFam = coreSubjectFamily(replacement.subject)
                        familyCounter[altFam] = (familyCounter[altFam] ?: 0) + 1
                        replacedCount++
                    }
                }
                if (replacedCount > 0) {
                    dayList.clear()
                    dayList.addAll(kept)
                }
            }

            // 6b. Top up underfilled day to 95-100% of the student's REAL target hours (never capped at 6-7h!)
            var currentMins = dayList.sumOf { parseDurationMinutes(it.scheduledTime, 90) }
            val minAcceptableMins = (dayTargetMins * 0.95).roundToInt()

            var safetyIter = 0
            while (currentMins < minAcceptableMins && safetyIter < 16) {
                safetyIter++
                val remaining = dayTargetMins - currentMins
                val nextBlockMins = when {
                    remaining <= 105 -> remaining.coerceIn(45, 105)
                    remaining in 106..150 -> (remaining / 2).coerceIn(50, 75)
                    else -> 90
                }
                val chosenSubj = chooseNextDiverseSubject(dayList, maxSameFamilyPerDay)
                val newBlock = pickNextBlockForSubject(day, chosenSubj, nextBlockMins, isWeekend)
                dayList.add(newBlock)
                currentMins += nextBlockMins
            }

            // 6c. Guarantee at least 2 distinct subject families on any day with >= 2 blocks (unless single-subject requested)
            if (explicitSingleSubject == null && distinctFamiliesAvailable.size >= 2 && dayList.size >= 2) {
                val familiesOnDay = dayList.map { coreSubjectFamily(it.subject) }.distinct()
                if (familiesOnDay.size < 2) {
                    val lastIdx = dayList.lastIndex
                    val lastMins = parseDurationMinutes(dayList[lastIdx].scheduledTime, 90)
                    val altSubj = availableSubjects.firstOrNull { !coreSubjectFamily(it).equals(familiesOnDay.first(), ignoreCase = true) }
                    if (altSubj != null) {
                        dayList[lastIdx] = pickNextBlockForSubject(day, altSubj, lastMins, isWeekend)
                    }
                }
            }
        }

        // 7. Cross-week pedagogical ordering inside each subject family (foundation topics on earlier days!)
        val flattened = activeDays.flatMap { d -> tasksByDay[d].orEmpty() }
        val orderedAcrossWeek = if (activeDays.size > 1) {
            flattened
                .groupBy { coreSubjectFamily(it.subject) }
                .values
                .flatMap { famTasks ->
                    val slots = famTasks.sortedBy { it.dayOfWeek }
                    val sortedTopics = famTasks.sortedBy {
                        TopicPrerequisiteGraph.pedagogicalSortRank(
                            it.subject,
                            PlanProgressAuditor.extractCoreTopicName(it.topic)
                        )
                    }
                    slots.mapIndexed { idx, slot ->
                        val src = sortedTopics[idx]
                        slot.copy(
                            subject = src.subject,
                            topic = src.topic,
                            targetQuestions = src.targetQuestions,
                            focusStrategy = src.focusStrategy
                        )
                    }
                }
        } else {
            flattened
        }

        // 8. Interleave subjects cleanly inside each day (avoid consecutive identical subject blocks when possible)
        return orderedAcrossWeek
            .groupBy { it.dayOfWeek }
            .toSortedMap()
            .flatMap { (_, dayItems) -> interleaveDaySubjects(dayItems) }
    }

    private fun interleaveDaySubjects(dayItems: List<BalancedPlanItem>): List<BalancedPlanItem> {
        if (dayItems.size <= 2) return dayItems
        val buckets = dayItems.groupBy { coreSubjectFamily(it.subject) }
            .values
            .map { ArrayDeque(it) }
            .sortedByDescending { it.size }
            .toMutableList()
        val result = mutableListOf<BalancedPlanItem>()
        var lastFam = ""
        while (buckets.any { it.isNotEmpty() }) {
            val nextBucket = buckets
                .filter { it.isNotEmpty() }
                .firstOrNull { coreSubjectFamily(it.first().subject) != lastFam }
                ?: buckets.first { it.isNotEmpty() }
            val item = nextBucket.removeFirst()
            result.add(item)
            lastFam = coreSubjectFamily(item.subject)
            buckets.sortByDescending { it.size }
        }
        return result
    }

    private fun defaultSubjectsForExam(examType: String): List<String> {
        val upper = examType.uppercase(Locale.ROOT)
        return when {
            upper.contains("LGS") -> listOf("LGS Matematik", "LGS Fen Bilimleri", "LGS Türkçe", "LGS İnkılap")
            upper.contains("KPSS") -> listOf("KPSS Matematik", "KPSS Türkçe", "KPSS Tarih", "KPSS Coğrafya")
            upper.contains("TUS") -> listOf("TUS Anatomi", "TUS Biyokimya", "TUS Dahiliye", "TUS Patoloji")
            else -> listOf("TYT Matematik", "TYT Türkçe", "AYT Fizik", "AYT Kimya", "AYT Biyoloji", "Geometri")
        }
    }
}
