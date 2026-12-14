package com.example.sharkmentor.core.agenda

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.sharkmentor.core.calendar.DeviceCalendarEvent
import com.example.sharkmentor.core.calendar.SharkCalendarManager
import com.example.sharkmentor.data.local.entity.PlanEntity
import com.example.sharkmentor.data.local.entity.StudyTaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class AgendaSource {
    CALENDAR,
    PLANS,
    EMPTY,
}

enum class AgendaItemStatus {
    /** Task currently spans the current time (`startMin <= nowMin < endMin`). */
    ACTIVE_NOW,
    /** Task starts within the next 30 minutes (`nowMin < startMin <= nowMin + 30`). */
    STARTING_SOON,
    /** Next upcoming incomplete task for today. */
    UPCOMING,
    /** Undone task from earlier today (only shown if no upcoming slots remain in Plans). */
    PENDING_TODAY,
}

enum class AgendaTaskOrigin {
    DEVICE_CALENDAR,
    PLAN_ENTITY,
    STUDY_TASK_ENTITY,
}

@Immutable
data class DynamicAgendaItem(
    val id: String,
    val origin: AgendaTaskOrigin,
    val title: String,
    val subtitle: String,
    val focusSubject: String,
    val timeLabel: String,
    val startMinutes: Int?,
    val endMinutes: Int?,
    val status: AgendaItemStatus,
    val startsInMinutes: Int? = null,
    val calendarCompletionKey: String? = null,
    val planEntityId: String? = null,
    val studyTaskLocalId: Long? = null,
)

@Immutable
data class DynamicAgendaResult(
    val source: AgendaSource,
    val items: List<DynamicAgendaItem>,
    val totalRemainingCount: Int,
)

/**
 * Persists daily completion marks for device calendar events (read-only CalendarContract rows)
 * keyed by `yyyy-MM-dd` so completed calendar tasks vanish immediately from Basic Home
 * and never bleed into the next day.
 */
object DailyCalendarCompletionStore {
    private const val PREFS_NAME = "shark_daily_calendar_completions_v1"
    private const val KEY_PREFIX = "done_"
    private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    fun todayKey(date: LocalDate = LocalDate.now()): String = date.format(DATE_FMT)

    fun eventKey(event: DeviceCalendarEvent): String = "${event.id}_${event.startMillis}"

    fun getCompletedKeysForDate(context: Context, date: LocalDate = LocalDate.now()): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayKey(date)
        pruneStaleDays(prefs, today)
        return prefs.getStringSet("$KEY_PREFIX$today", emptySet())?.toSet() ?: emptySet()
    }

    fun markCompleted(context: Context, completionKey: String, date: LocalDate = LocalDate.now()): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayKey(date)
        pruneStaleDays(prefs, today)
        val fullKey = "$KEY_PREFIX$today"
        val updated = (prefs.getStringSet(fullKey, emptySet())?.toMutableSet() ?: mutableSetOf()).apply {
            add(completionKey)
        }
        prefs.edit().putStringSet(fullKey, updated).apply()
        return updated.toSet()
    }

    private fun pruneStaleDays(prefs: android.content.SharedPreferences, today: String) {
        val currentKey = "$KEY_PREFIX$today"
        val staleKeys = prefs.all.keys.filter { it.startsWith(KEY_PREFIX) && it != currentKey }
        if (staleKeys.isNotEmpty()) {
            val editor = prefs.edit()
            staleKeys.forEach { editor.remove(it) }
            editor.apply()
        }
    }
}

/**
 * Mark 91 Wave 2 Pure-JVM Dynamic Agenda Engine for Basic Home.
 *
 * Contract:
 * 1. Primary source: Today's **Device Calendar** ([DeviceCalendarEvent]).
 *    - Strictly excludes completed events ([completedCalendarKeys]) and already-ended timed events.
 * 2. Automatic fallback: When today's calendar has no remaining incomplete tasks (or calendar permission
 *    is not granted), seamlessly switches to **in-app Plans** ([PlanEntity] + [StudyTaskEntity]) for today.
 *    - Strictly excludes `isCompleted == true` tasks from both tables and deduplicates overlaps.
 * 3. Dynamic Window Selection (max 3 tasks shown "tane tane"):
 *    - Anchor = first incomplete task covering current time (`start <= now < end`)
 *      OR starting within `+30 min` (`now < start <= now + 30`).
 *    - Output = `[anchor] + next 2 incomplete tasks` (max 3).
 *    - If no task falls inside `[now, now + 30]`, returns the next up to 3 upcoming incomplete tasks.
 */
object TodayDynamicAgendaEngine {

    private const val STARTING_SOON_WINDOW_MINUTES = 30
    private const val DEFAULT_SINGLE_TIME_DURATION_MINUTES = 45
    private const val MAX_DISPLAY_ITEMS = 3

    private val TIME_TOKEN_REGEX = Regex("""\b([01]?\d|2[0-3])[:.]([0-5]\d)\b""")

    private data class CandidateTask(
        val id: String,
        val origin: AgendaTaskOrigin,
        val title: String,
        val subtitle: String,
        val focusSubject: String,
        val startMin: Int?,
        val endMin: Int?,
        val isAllDay: Boolean,
        val timeLabel: String,
        val calendarCompletionKey: String? = null,
        val planEntityId: String? = null,
        val studyTaskLocalId: Long? = null,
    )

    /**
     * Parses a Turkish/ISO schedule time string into `(startMinutesOfDay, endMinutesOfDay)`.
     * Supports `"09:30 - 11:00"`, `"09.30–11.00"`, `"14:00"` (defaults to +45 min block).
     */
    fun parseTimeRangeMinutes(rawTime: String?): Pair<Int, Int>? {
        val text = rawTime?.trim().orEmpty()
        if (text.isBlank()) return null
        val matches = TIME_TOKEN_REGEX.findAll(text).toList()
        if (matches.isEmpty()) return null
        val startH = matches[0].groupValues[1].toIntOrNull() ?: return null
        val startM = matches[0].groupValues[2].toIntOrNull() ?: return null
        val startMin = (startH * 60 + startM).coerceIn(0, 1439)
        val endMin = if (matches.size >= 2) {
            val endH = matches[1].groupValues[1].toIntOrNull() ?: startH
            val endM = matches[1].groupValues[2].toIntOrNull() ?: startM
            val rawEnd = (endH * 60 + endM).coerceIn(0, 1440)
            if (rawEnd > startMin) rawEnd else (startMin + DEFAULT_SINGLE_TIME_DURATION_MINUTES).coerceAtMost(1440)
        } else {
            (startMin + DEFAULT_SINGLE_TIME_DURATION_MINUTES).coerceAtMost(1440)
        }
        return startMin to endMin
    }

    fun formatMinuteOfDay(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 1439)
        return String.format(Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
    }

    fun resolveTodayAgenda(
        calendarEvents: List<DeviceCalendarEvent>,
        completedCalendarKeys: Set<String>,
        planEntities: List<PlanEntity>,
        studyTasks: List<StudyTaskEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): DynamicAgendaResult {
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZoned.toLocalDate()
        val nowMin = nowZoned.hour * 60 + nowZoned.minute
        val todayPlanDayOfWeek = today.dayOfWeek.value // 1 = Monday .. 7 = Sunday
        val todayStudyDayIndex = todayPlanDayOfWeek - 1 // 0 = Monday .. 6 = Sunday

        // 1. Primary Source: Today's Device Calendar (active/upcoming/all-day incomplete events)
        val calendarCandidates = buildCalendarCandidates(
            events = calendarEvents,
            completedKeys = completedCalendarKeys,
            today = today,
            zoneId = zoneId,
        )
        if (calendarCandidates.isNotEmpty()) {
            val selectedLive = selectWindowItems(calendarCandidates, nowMin, allowPastFallback = false)
            if (selectedLive.isNotEmpty()) {
                val liveRemaining = calendarCandidates.count { it.endMin == null || it.endMin > nowMin }
                return DynamicAgendaResult(
                    source = AgendaSource.CALENDAR,
                    items = selectedLive,
                    totalRemainingCount = if (liveRemaining > 0) liveRemaining else calendarCandidates.size,
                )
            }
        }

        // 2. Fallback Source: In-App Plans (active/upcoming first)
        val planCandidates = buildPlanCandidates(
            planEntities = planEntities,
            studyTasks = studyTasks,
            todayPlanDayOfWeek = todayPlanDayOfWeek,
            todayStudyDayIndex = todayStudyDayIndex,
        )
        val livePlans = selectWindowItems(planCandidates, nowMin, allowPastFallback = false)
        if (livePlans.isNotEmpty()) {
            val activeOrUpcomingCount = planCandidates.count { it.endMin == null || it.endMin > nowMin }
            return DynamicAgendaResult(
                source = AgendaSource.PLANS,
                items = livePlans,
                totalRemainingCount = activeOrUpcomingCount.coerceAtLeast(livePlans.size),
            )
        }

        // 3. Earlier-today STILL INCOMPLETE Device Calendar events (so evening study sessions still see undone calendar tasks!)
        if (calendarCandidates.isNotEmpty()) {
            val pendingCal = selectWindowItems(calendarCandidates, nowMin, allowPastFallback = true)
            if (pendingCal.isNotEmpty()) {
                return DynamicAgendaResult(
                    source = AgendaSource.CALENDAR,
                    items = pendingCal,
                    totalRemainingCount = calendarCandidates.size,
                )
            }
        }

        // 4. Earlier-today STILL INCOMPLETE In-App Plans
        if (planCandidates.isNotEmpty()) {
            val pendingPlans = selectWindowItems(planCandidates, nowMin, allowPastFallback = true)
            if (pendingPlans.isNotEmpty()) {
                return DynamicAgendaResult(
                    source = AgendaSource.PLANS,
                    items = pendingPlans,
                    totalRemainingCount = planCandidates.size,
                )
            }
        }

        return DynamicAgendaResult(
            source = AgendaSource.EMPTY,
            items = emptyList(),
            totalRemainingCount = 0,
        )
    }

    /**
     * Resolves recommended focus session minutes for 1-tap timer launch from an agenda item.
     */
    fun recommendedFocusMinutes(item: DynamicAgendaItem, defaultMinutes: Int = 45): Int {
        val start = item.startMinutes
        val end = item.endMinutes
        if (start != null && end != null && end > start) {
            return (end - start).coerceIn(15, 180)
        }
        return defaultMinutes.coerceIn(15, 180)
    }

    private fun buildCalendarCandidates(
        events: List<DeviceCalendarEvent>,
        completedKeys: Set<String>,
        today: LocalDate,
        zoneId: ZoneId,
    ): List<CandidateTask> {
        val dayStartMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val dayEndMs = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        return events
            .filter { SharkCalendarManager.eventBelongsToDate(it, today, zoneId) }
            .mapNotNull { ev ->
                val cleanTitle = ev.title.replace(SharkCalendarManager.EXPORT_MARKER, "").trim()
                if (cleanTitle.isBlank()) return@mapNotNull null
                val completionKey = DailyCalendarCompletionStore.eventKey(ev)
                if (completionKey in completedKeys) return@mapNotNull null

                if (ev.isAllDay) {
                    CandidateTask(
                        id = "cal_$completionKey",
                        origin = AgendaTaskOrigin.DEVICE_CALENDAR,
                        title = cleanTitle,
                        subtitle = ev.location.trim().ifBlank { ev.calendarName.trim() },
                        focusSubject = extractSubjectFromTitle(cleanTitle),
                        startMin = null,
                        endMin = null,
                        isAllDay = true,
                        timeLabel = "Tüm gün",
                        calendarCompletionKey = completionKey,
                    )
                } else {
                    val clampedStart = ev.startMillis.coerceAtLeast(dayStartMs)
                    val rawEnd = if (ev.endMillis > ev.startMillis) ev.endMillis else ev.startMillis + DEFAULT_SINGLE_TIME_DURATION_MINUTES * 60_000L
                    val clampedEnd = rawEnd.coerceAtMost(dayEndMs)
                    val sZoned = Instant.ofEpochMilli(clampedStart).atZone(zoneId)
                    val eZoned = Instant.ofEpochMilli(clampedEnd).atZone(zoneId)
                    val sMin = sZoned.hour * 60 + sZoned.minute
                    val eMin = if (clampedEnd >= dayEndMs) 1440 else (eZoned.hour * 60 + eZoned.minute).coerceAtLeast(sMin + 1)

                    val label = "${formatMinuteOfDay(sMin)} – ${if (eMin >= 1440) "24:00" else formatMinuteOfDay(eMin)}"
                    CandidateTask(
                        id = "cal_$completionKey",
                        origin = AgendaTaskOrigin.DEVICE_CALENDAR,
                        title = cleanTitle,
                        subtitle = ev.location.trim().ifBlank { ev.calendarName.trim() },
                        focusSubject = extractSubjectFromTitle(cleanTitle),
                        startMin = sMin,
                        endMin = eMin,
                        isAllDay = false,
                        timeLabel = label,
                        calendarCompletionKey = completionKey,
                    )
                }
            }
            .sortedWith(compareBy<CandidateTask>({ it.isAllDay }, { it.startMin ?: Int.MAX_VALUE }, { it.endMin ?: Int.MAX_VALUE }))
    }

    private fun buildPlanCandidates(
        planEntities: List<PlanEntity>,
        studyTasks: List<StudyTaskEntity>,
        todayPlanDayOfWeek: Int,
        todayStudyDayIndex: Int,
    ): List<CandidateTask> {
        val out = mutableListOf<CandidateTask>()
        val dedupSignatures = mutableSetOf<String>()

        // Active StudyTaskEntity rows for today (incomplete only)
        studyTasks
            .filter { !it.isCompleted && it.dayIndex == todayStudyDayIndex }
            .forEach { task ->
                val range = parseTimeRangeMinutes(task.time)
                val cleanSubj = task.subject.trim()
                val cleanTopic = task.topic.trim()
                val cleanGoal = task.goal.trim()
                val displayTitle = listOf(cleanSubj, cleanTopic)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { cleanGoal.ifBlank { "Çalışma Görevi" } }
                val sig = "${cleanSubj.lowercase(Locale("tr"))}|${cleanTopic.lowercase(Locale("tr"))}|${range?.first ?: -1}"
                if (dedupSignatures.add(sig)) {
                    out += CandidateTask(
                        id = "st_${task.localId}",
                        origin = AgendaTaskOrigin.STUDY_TASK_ENTITY,
                        title = displayTitle,
                        subtitle = if (cleanGoal != displayTitle) cleanGoal else "",
                        focusSubject = cleanSubj.ifBlank { extractSubjectFromTitle(displayTitle) },
                        startMin = range?.first,
                        endMin = range?.second,
                        isAllDay = range == null,
                        timeLabel = range?.let { "${formatMinuteOfDay(it.first)} – ${if (it.second >= 1440) "24:00" else formatMinuteOfDay(it.second)}" } ?: "Bugün",
                        studyTaskLocalId = task.localId,
                    )
                }
            }

        // Folder PlanEntity rows for today (incomplete only)
        planEntities
            .filter { !it.isCompleted && it.dayOfWeek == todayPlanDayOfWeek }
            .forEach { plan ->
                val range = parseTimeRangeMinutes(plan.scheduledTime)
                val cleanSubj = plan.subject.trim()
                val cleanTopic = plan.topic.trim()
                val cleanTitle = plan.title.trim()
                val displayTitle = when {
                    cleanTitle.isNotBlank() && !cleanTitle.equals(cleanSubj, ignoreCase = true) ->
                        if (cleanSubj.isNotBlank() && !cleanTitle.contains(cleanSubj, ignoreCase = true)) "$cleanSubj · $cleanTitle" else cleanTitle
                    cleanSubj.isNotBlank() && cleanTopic.isNotBlank() -> "$cleanSubj · $cleanTopic"
                    cleanSubj.isNotBlank() -> cleanSubj
                    else -> cleanTopic.ifBlank { "Plan Görevi" }
                }
                val subtitle = buildList {
                    if (cleanTopic.isNotBlank() && !displayTitle.contains(cleanTopic, ignoreCase = true)) add(cleanTopic)
                    if (plan.targetQuestions > 0) add("${plan.targetQuestions} soru")
                }.joinToString(" · ")

                val sig = "${cleanSubj.lowercase(Locale("tr"))}|${cleanTopic.lowercase(Locale("tr"))}|${range?.first ?: -1}"
                if (dedupSignatures.add(sig)) {
                    out += CandidateTask(
                        id = "pl_${plan.id}",
                        origin = AgendaTaskOrigin.PLAN_ENTITY,
                        title = displayTitle,
                        subtitle = subtitle,
                        focusSubject = cleanSubj.ifBlank { extractSubjectFromTitle(displayTitle) },
                        startMin = range?.first,
                        endMin = range?.second,
                        isAllDay = range == null,
                        timeLabel = range?.let { "${formatMinuteOfDay(it.first)} – ${if (it.second >= 1440) "24:00" else formatMinuteOfDay(it.second)}" } ?: "Bugün",
                        planEntityId = plan.id,
                    )
                }
            }

        return out.sortedWith(compareBy<CandidateTask>({ it.isAllDay }, { it.startMin ?: Int.MAX_VALUE }, { it.endMin ?: Int.MAX_VALUE }))
    }

    private fun selectWindowItems(
        sortedCandidates: List<CandidateTask>,
        nowMin: Int,
        allowPastFallback: Boolean,
    ): List<DynamicAgendaItem> {
        // Active or future tasks (excludes already-ended timed tasks)
        val livePool = sortedCandidates.filter { c ->
            c.endMin == null || c.endMin > nowMin
        }

        if (livePool.isNotEmpty()) {
            // Rule 1: Anchor covering current time (`start <= now < end`)
            val activeIdx = livePool.indexOfFirst { c ->
                c.startMin != null && c.endMin != null && c.startMin <= nowMin && nowMin < c.endMin
            }
            // Rule 2: Otherwise anchor starting within +30 minutes (`now < start <= now + 30`)
            val soonIdx = if (activeIdx < 0) {
                livePool.indexOfFirst { c ->
                    c.startMin != null && c.startMin > nowMin && c.startMin <= nowMin + STARTING_SOON_WINDOW_MINUTES
                }
            } else -1

            val anchorIdx = when {
                activeIdx >= 0 -> activeIdx
                soonIdx >= 0 -> soonIdx
                else -> 0
            }

            // Take [anchor] + next 2 incomplete tasks (max 3 total)
            val slice = livePool.drop(anchorIdx).take(MAX_DISPLAY_ITEMS)
            return slice.map { c -> toDynamicItem(c, nowMin) }
        }

        // If Plans has only earlier-today undone tasks left late in the evening, still show up to 3 undone tasks
        if (allowPastFallback && sortedCandidates.isNotEmpty()) {
            return sortedCandidates.take(MAX_DISPLAY_ITEMS).map { c ->
                DynamicAgendaItem(
                    id = c.id,
                    origin = c.origin,
                    title = c.title,
                    subtitle = c.subtitle,
                    focusSubject = c.focusSubject,
                    timeLabel = c.timeLabel,
                    startMinutes = c.startMin,
                    endMinutes = c.endMin,
                    status = AgendaItemStatus.PENDING_TODAY,
                    startsInMinutes = null,
                    calendarCompletionKey = c.calendarCompletionKey,
                    planEntityId = c.planEntityId,
                    studyTaskLocalId = c.studyTaskLocalId,
                )
            }
        }

        return emptyList()
    }

    private fun toDynamicItem(c: CandidateTask, nowMin: Int): DynamicAgendaItem {
        val status: AgendaItemStatus
        val startsIn: Int?
        when {
            c.startMin != null && c.endMin != null && c.startMin <= nowMin && nowMin < c.endMin -> {
                status = AgendaItemStatus.ACTIVE_NOW
                startsIn = 0
            }
            c.startMin != null && c.startMin > nowMin && c.startMin <= nowMin + STARTING_SOON_WINDOW_MINUTES -> {
                status = AgendaItemStatus.STARTING_SOON
                startsIn = c.startMin - nowMin
            }
            else -> {
                status = AgendaItemStatus.UPCOMING
                startsIn = c.startMin?.let { (it - nowMin).takeIf { diff -> diff > 0 } }
            }
        }
        return DynamicAgendaItem(
            id = c.id,
            origin = c.origin,
            title = c.title,
            subtitle = c.subtitle,
            focusSubject = c.focusSubject,
            timeLabel = c.timeLabel,
            startMinutes = c.startMin,
            endMinutes = c.endMin,
            status = status,
            startsInMinutes = startsIn,
            calendarCompletionKey = c.calendarCompletionKey,
            planEntityId = c.planEntityId,
            studyTaskLocalId = c.studyTaskLocalId,
        )
    }

    private fun extractSubjectFromTitle(title: String): String {
        val cleaned = title.substringBefore("·").substringBefore("-").substringBefore(":").trim()
        return cleaned.take(28).ifBlank { "Genel Odak" }
    }
}
