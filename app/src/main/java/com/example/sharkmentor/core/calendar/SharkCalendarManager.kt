package com.example.sharkmentor.core.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.example.sharkmentor.data.local.entity.StudyTaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone

@Immutable
data class DeviceCalendarEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean = false,
    val calendarName: String = "",
    val location: String = ""
)

data class CalendarExportResult(
    val exportedCount: Int,
    val skippedDuplicateCount: Int,
    val errorMessage: String? = null
)

/**
 * Two-way Android [CalendarContract] integration engine:
 * 1. Read path: Reads today's and upcoming 7-day phone calendar events (Google Calendar, Samsung, Xiaomi, etc.)
 *    so the Dashboard "Bugün" header displays the first/next real event AND Shark AI `/plan` avoids busy slots.
 * 2. Write path: Exports Shark Mentor weekly study plan tasks cleanly into the user's primary writable calendar
 *    with idempotent `[SharkMentor]` deduplication so repeated exports never create duplicate entries.
 */
object SharkCalendarManager {

    private const val TAG = "SharkCalendarManager"
    internal const val EXPORT_MARKER = "[SharkMentor]"
    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm", Locale("tr", "TR"))
    private val DAY_NAMES_TR = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")

    fun hasReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /**
     * Pure-JVM date filter that fixes Android's UTC `ALL_DAY` timezone bleed:
     * Android stores `ALL_DAY=1` events as UTC midnight-to-midnight (`00:00 UTC -> 00:00 UTC`).
     * In Turkey (`UTC+3`), yesterday's all-day event/task ends at `03:00` local time today,
     * causing `CalendarContract.Instances` to return yesterday's items in today's range.
     * Also excludes timed events ending right at `00:00` midnight (`endMillis == dayStartMs`).
     */
    fun eventBelongsToDate(
        event: DeviceCalendarEvent,
        targetDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (event.isAllDay) {
            val utcStart = Instant.ofEpochMilli(event.startMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val utcEnd = Instant.ofEpochMilli(event.endMillis).atZone(ZoneOffset.UTC).toLocalDate()
            return if (utcEnd.isAfter(utcStart)) {
                !targetDate.isBefore(utcStart) && targetDate.isBefore(utcEnd)
            } else {
                utcStart == targetDate
            }
        }
        val dayStartMs = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val dayEndExclusiveMs = targetDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return if (event.endMillis > event.startMillis) {
            event.endMillis > dayStartMs && event.startMillis < dayEndExclusiveMs
        } else {
            event.startMillis in dayStartMs until dayEndExclusiveMs
        }
    }

    fun filterEventsForDate(
        events: List<DeviceCalendarEvent>,
        targetDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DeviceCalendarEvent> = events.filter { eventBelongsToDate(it, targetDate, zoneId) }

    fun filterEventsForDateRange(
        events: List<DeviceCalendarEvent>,
        startDate: LocalDate,
        endDateInclusive: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DeviceCalendarEvent> {
        if (endDateInclusive.isBefore(startDate)) return emptyList()
        return events.filter { ev ->
            var d = startDate
            var matches = false
            while (!d.isAfter(endDateInclusive)) {
                if (eventBelongsToDate(ev, d, zoneId)) {
                    matches = true
                    break
                }
                d = d.plusDays(1)
            }
            matches
        }
    }

    /**
     * Strictly returns today's next incomplete study task (`dayIndex == todayDayIndex`) so yesterday's
     * unfinished tasks (`dayIndex < todayDayIndex`) NEVER leak as today's task on Dashboard or Widget.
     */
    fun pickTodayNextStudyTask(
        allTasks: List<StudyTaskEntity>,
        todayDayIndex: Int
    ): StudyTaskEntity? {
        return allTasks.firstOrNull { !it.isCompleted && it.dayIndex == todayDayIndex }
    }

    fun readTodayEvents(
        context: Context,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DeviceCalendarEvent> {
        val today = LocalDate.now(zoneId)
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        // ±12h buffer ensures UTC all-day & cross-midnight local OEM events are never missed by Instances URI
        val raw = readEventsInRange(context, startMs - 43_200_000L, endMs + 43_200_000L)
        return filterEventsForDate(raw, today, zoneId)
    }

    fun readUpcomingEvents(
        context: Context,
        days: Int = 7,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DeviceCalendarEvent> {
        val safeDays = days.coerceIn(1, 30)
        val today = LocalDate.now(zoneId)
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(safeDays.toLong()).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        val raw = readEventsInRange(context, startMs - 43_200_000L, endMs + 43_200_000L)
        return filterEventsForDateRange(raw, today, today.plusDays((safeDays - 1).toLong()), zoneId)
    }

    private fun readEventsInRange(
        context: Context,
        startMillis: Long,
        endMillis: Long
    ): List<DeviceCalendarEvent> {
        if (!hasReadPermission(context)) return emptyList()
        val fromInstances = runCatching {
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startMillis)
            ContentUris.appendId(builder, endMillis)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.STATUS,
                CalendarContract.Instances.SELF_ATTENDEE_STATUS
            )
            val result = mutableListOf<DeviceCalendarEvent>()
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idxId = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val idxTitle = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val idxBegin = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val idxEnd = cursor.getColumnIndex(CalendarContract.Instances.END)
                val idxAllDay = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val idxCal = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val idxLoc = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val idxStatus = cursor.getColumnIndex(CalendarContract.Instances.STATUS)
                val idxAttendeeStatus = cursor.getColumnIndex(CalendarContract.Instances.SELF_ATTENDEE_STATUS)
                while (cursor.moveToNext()) {
                    val status = if (idxStatus >= 0) cursor.getInt(idxStatus) else CalendarContract.Events.STATUS_CONFIRMED
                    if (status == CalendarContract.Events.STATUS_CANCELED) continue
                    val attendeeStatus = if (idxAttendeeStatus >= 0) cursor.getInt(idxAttendeeStatus) else CalendarContract.Attendees.ATTENDEE_STATUS_NONE
                    if (attendeeStatus == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED) continue

                    val title = if (idxTitle >= 0) cursor.getString(idxTitle)?.trim().orEmpty() else ""
                    if (title.isBlank()) continue
                    val begin = if (idxBegin >= 0) cursor.getLong(idxBegin) else 0L
                    val rawEnd = if (idxEnd >= 0) cursor.getLong(idxEnd) else 0L
                    val end = if (rawEnd > begin) rawEnd else (begin + 45L * 60_000L)
                    val allDay = idxAllDay >= 0 && cursor.getInt(idxAllDay) == 1
                    result.add(
                        DeviceCalendarEvent(
                            id = if (idxId >= 0) cursor.getLong(idxId) else 0L,
                            title = title,
                            startMillis = begin,
                            endMillis = if (allDay && rawEnd >= begin) rawEnd else end,
                            isAllDay = allDay,
                            calendarName = if (idxCal >= 0) cursor.getString(idxCal)?.trim().orEmpty() else "",
                            location = if (idxLoc >= 0) cursor.getString(idxLoc)?.trim().orEmpty() else ""
                        )
                    )
                }
            }
            result.distinctBy { "${it.id}_${it.startMillis}" }
        }.onFailure { e ->
            Log.w(TAG, "Calendar Instances read failed: ${e.message}")
        }.getOrDefault(emptyList())

        if (fromInstances.isNotEmpty()) return fromInstances

        // OEM Fallback: query CalendarContract.Events directly if Instances table hasn't expanded local unsynced calendars
        return runCatching {
            val projection = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.ALL_DAY,
                CalendarContract.Events.CALENDAR_DISPLAY_NAME,
                CalendarContract.Events.EVENT_LOCATION,
                CalendarContract.Events.STATUS,
                CalendarContract.Events.DELETED
            )
            val selection = "${CalendarContract.Events.DELETED} = 0 AND ${CalendarContract.Events.DTSTART} <= ? AND (${CalendarContract.Events.DTEND} >= ? OR ${CalendarContract.Events.DTEND} IS NULL)"
            val args = arrayOf(endMillis.toString(), startMillis.toString())
            val fallback = mutableListOf<DeviceCalendarEvent>()
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                args,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                val idxId = cursor.getColumnIndex(CalendarContract.Events._ID)
                val idxTitle = cursor.getColumnIndex(CalendarContract.Events.TITLE)
                val idxStart = cursor.getColumnIndex(CalendarContract.Events.DTSTART)
                val idxEnd = cursor.getColumnIndex(CalendarContract.Events.DTEND)
                val idxAllDay = cursor.getColumnIndex(CalendarContract.Events.ALL_DAY)
                val idxCal = cursor.getColumnIndex(CalendarContract.Events.CALENDAR_DISPLAY_NAME)
                val idxLoc = cursor.getColumnIndex(CalendarContract.Events.EVENT_LOCATION)
                val idxStatus = cursor.getColumnIndex(CalendarContract.Events.STATUS)
                while (cursor.moveToNext()) {
                    val status = if (idxStatus >= 0) cursor.getInt(idxStatus) else CalendarContract.Events.STATUS_CONFIRMED
                    if (status == CalendarContract.Events.STATUS_CANCELED) continue
                    val title = if (idxTitle >= 0) cursor.getString(idxTitle)?.trim().orEmpty() else ""
                    if (title.isBlank()) continue
                    val begin = if (idxStart >= 0) cursor.getLong(idxStart) else 0L
                    val rawEnd = if (idxEnd >= 0) cursor.getLong(idxEnd) else 0L
                    val allDay = idxAllDay >= 0 && cursor.getInt(idxAllDay) == 1
                    val end = if (rawEnd > begin) rawEnd else (begin + 45L * 60_000L)
                    fallback.add(
                        DeviceCalendarEvent(
                            id = if (idxId >= 0) cursor.getLong(idxId) else 0L,
                            title = title,
                            startMillis = begin,
                            endMillis = if (allDay && rawEnd >= begin) rawEnd else end,
                            isAllDay = allDay,
                            calendarName = if (idxCal >= 0) cursor.getString(idxCal)?.trim().orEmpty() else "",
                            location = if (idxLoc >= 0) cursor.getString(idxLoc)?.trim().orEmpty() else ""
                        )
                    )
                }
            }
            fallback.distinctBy { "${it.id}_${it.startMillis}" }
        }.onFailure { e ->
            Log.w(TAG, "Calendar Events fallback read failed: ${e.message}")
        }.getOrDefault(emptyList())
    }

    /**
     * Exports [tasks] into the user's primary writable Android calendar for the current week.
     * Strictly idempotent: checks existing events in the 7-day range by normalized title + start minute
     * so re-tapping export never creates duplicate blocks.
     */
    fun exportStudyTasksToCalendar(
        context: Context,
        tasks: List<StudyTaskEntity>,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CalendarExportResult {
        if (!hasWritePermission(context)) {
            return CalendarExportResult(0, 0, "Takvim yazma izni verilmedi.")
        }
        if (tasks.isEmpty()) {
            return CalendarExportResult(0, 0, "Aktarılacak çalışma görevi bulunamadı.")
        }
        val calendarId = findPrimaryWritableCalendarId(context)
            ?: return CalendarExportResult(0, 0, "Yazılabilir cihaz takvimi bulunamadı.")

        val monday = referenceDate.minusDays((referenceDate.dayOfWeek.value - 1).toLong())
        val existingRangeStart = monday.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val existingRangeEnd = monday.plusDays(8).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val existingSignatures = if (hasReadPermission(context)) {
            readEventsInRange(context, existingRangeStart, existingRangeEnd)
                .map { buildEventSignature(it.title, it.startMillis) }
                .toHashSet()
        } else {
            HashSet()
        }

        val tzId = TimeZone.getDefault().id
        val slotCursorByDay = HashMap<Int, Int>()
        var exported = 0
        var skipped = 0

        for (task in tasks.sortedWith(compareBy<StudyTaskEntity> { it.dayIndex }.thenBy { it.localId })) {
            val safeDayIdx = task.dayIndex.coerceIn(0, 6)
            val date = monday.plusDays(safeDayIdx.toLong())
            val slotIndex = slotCursorByDay[safeDayIdx] ?: 0
            slotCursorByDay[safeDayIdx] = slotIndex + 1

            val (startTime, durationMinutes) = parseTaskTimeAndDuration(task.time, slotIndex)
            val startMillis = date.atTime(startTime).atZone(zoneId).toInstant().toEpochMilli()
            val endMillis = startMillis + (durationMinutes * 60_000L)

            val topicClean = task.topic.trim()
            val title = buildString {
                append("🦈 ")
                append(task.subject.trim().ifBlank { "Etüt" })
                if (topicClean.isNotBlank()) append(": $topicClean")
            }
            val sig = buildEventSignature(title, startMillis)
            if (sig in existingSignatures) {
                skipped++
                continue
            }

            val description = buildString {
                appendLine("$EXPORT_MARKER Shark Mentor Çalışma Bloğu")
                if (task.goal.isNotBlank()) appendLine("Hedef: ${task.goal.trim()}")
                if (task.time.isNotBlank()) appendLine("Plan Etiketi: ${task.time}")
            }.trim()

            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, title)
                put(CalendarContract.Events.DESCRIPTION, description)
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.DTEND, endMillis)
                put(CalendarContract.Events.EVENT_TIMEZONE, tzId)
            }
            val inserted = runCatching {
                context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            }.getOrNull()
            if (inserted != null) {
                exported++
                existingSignatures.add(sig)
            }
        }
        return CalendarExportResult(exportedCount = exported, skippedDuplicateCount = skipped)
    }

    private fun findPrimaryWritableCalendarId(context: Context): Long? {
        return runCatching {
            val projection = arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.IS_PRIMARY,
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                CalendarContract.Calendars.VISIBLE
            )
            val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
            val selectionArgs = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())
            var fallbackId: Long? = null
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                val idxId = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                val idxPrimary = cursor.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
                val idxVisible = cursor.getColumnIndex(CalendarContract.Calendars.VISIBLE)
                while (cursor.moveToNext()) {
                    if (idxId < 0) continue
                    val id = cursor.getLong(idxId)
                    val isPrimary = idxPrimary >= 0 && cursor.getInt(idxPrimary) == 1
                    val isVisible = idxVisible < 0 || cursor.getInt(idxVisible) == 1
                    if (isPrimary && isVisible) return@runCatching id
                    if (fallbackId == null && isVisible) fallbackId = id
                    if (fallbackId == null) fallbackId = id
                }
            }
            fallbackId
        }.getOrNull()
    }

    // ── Pure JVM-Testable Helpers ─────────────────────────────────────────────

    internal fun buildEventSignature(title: String, startMillis: Long): String {
        val minuteBucket = startMillis / 60_000L
        return "${title.trim().lowercase(Locale("tr"))}@$minuteBucket"
    }

    /**
     * Parses either an explicit clock range (`"14:30 - 16:00"`, `"09:00"`) or a flexible label
     * (`"Esnek • 90 dk"`, `"60 dk"`) into a concrete `(LocalTime, durationMinutes)` for calendar export.
     */
    internal fun parseTaskTimeAndDuration(rawTime: String, daySlotIndex: Int): Pair<LocalTime, Int> {
        val rangeMatch = Regex("""(\d{1,2}):(\d{2})\s*[-–—]\s*(\d{1,2}):(\d{2})""").find(rawTime)
        if (rangeMatch != null) {
            val sh = rangeMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 10
            val sm = rangeMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val eh = rangeMatch.groupValues[3].toIntOrNull()?.coerceIn(0, 23) ?: (sh + 1).coerceAtMost(23)
            val em = rangeMatch.groupValues[4].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val startTotal = sh * 60 + sm
            val endTotal = eh * 60 + em
            val dur = (endTotal - startTotal).takeIf { it in 15..360 } ?: 60
            return LocalTime.of(sh, sm) to dur
        }
        val singleMatch = Regex("""(\d{1,2}):(\d{2})""").find(rawTime)
        val durMatch = Regex("""(\d{2,3})\s*dk""", RegexOption.IGNORE_CASE).find(rawTime)
        val duration = durMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(20, 240) ?: 60
        if (singleMatch != null) {
            val sh = singleMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 10
            val sm = singleMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            return LocalTime.of(sh, sm) to duration
        }
        // Flexible block: distribute cleanly starting at 10:00 in 90-minute spacing up to 21:00
        val offsetMins = (daySlotIndex.coerceAtLeast(0) * 90).coerceAtMost(11 * 60)
        val startLocal = LocalTime.of(10, 0).plusMinutes(offsetMins.toLong())
        return startLocal to duration
    }

    /**
     * Selects the single headline event to display in the Dashboard's "Bugün" header:
     * prefers an ongoing or next upcoming timed event, then all-day events, then the day's first event.
     */
    fun pickHeadlineEvent(
        events: List<DeviceCalendarEvent>,
        nowMillis: Long = System.currentTimeMillis()
    ): DeviceCalendarEvent? {
        if (events.isEmpty()) return null
        val upcomingTimed = events
            .filter { !it.isAllDay && it.endMillis >= nowMillis }
            .minByOrNull { it.startMillis }
        if (upcomingTimed != null) return upcomingTimed
        val allDay = events.firstOrNull { it.isAllDay }
        if (allDay != null) return allDay
        return events.minByOrNull { it.startMillis }
    }

    fun formatEventTimeRange(
        event: DeviceCalendarEvent,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        if (event.isAllDay) return "Tüm Gün"
        val startStr = Instant.ofEpochMilli(event.startMillis).atZone(zoneId).toLocalTime().format(TIME_FMT)
        val endStr = Instant.ofEpochMilli(event.endMillis).atZone(zoneId).toLocalTime().format(TIME_FMT)
        return if (endStr == startStr) startStr else "$startStr - $endStr"
    }

    /**
     * Pure-JVM live status badge for a calendar event (`"ŞİMDİ"`, `"25 dk sonra"`, `"2 sa sonra"`, `"Tüm Gün"`, `"Tamamlandı"`).
     */
    fun describeEventTimingStatus(
        event: DeviceCalendarEvent,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<String, Boolean> {
        if (event.isAllDay) return "TÜM GÜN" to false
        if (nowMillis in event.startMillis..event.endMillis) return "ŞİMDİ" to true
        if (nowMillis > event.endMillis) return "BİTTİ" to false
        val diffMins = ((event.startMillis - nowMillis) / 60_000L).coerceAtLeast(1L)
        return when {
            diffMins < 60L -> "$diffMins dk sonra" to (diffMins <= 30L)
            else -> {
                val hours = diffMins / 60L
                val remMins = diffMins % 60L
                val label = if (remMins >= 15L) "${hours}sa ${remMins}dk sonra" else "${hours} sa sonra"
                label to false
            }
        }
    }

    /**
     * Formats upcoming device calendar events into a concise, anonymized busy-window block
     * for Shark AI `/plan` scheduling so study plans avoid real-life conflicts.
     */
    fun formatBusySlotsForAiPrompt(
        events: List<DeviceCalendarEvent>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val nonSharkEvents = events
            .filter { !it.title.startsWith("🦈") && it.title.isNotBlank() }
            .sortedBy { it.startMillis }
            .take(24)
        if (nonSharkEvents.isEmpty()) return ""

        val grouped = nonSharkEvents.groupBy { ev ->
            Instant.ofEpochMilli(ev.startMillis).atZone(zoneId).toLocalDate()
        }.toSortedMap()

        val sb = StringBuilder()
        sb.appendLine("[CİHAZ TAKVİMİ MEŞGUL SAATLER — ÇAKIŞMA ÖNLEYİCİ]")
        grouped.forEach { (date, dayEvents) ->
            val dayName = DAY_NAMES_TR.getOrElse(date.dayOfWeek.value - 1) { date.dayOfWeek.name }
            val slots = dayEvents.joinToString(", ") { ev ->
                val timeLabel = formatEventTimeRange(ev, zoneId)
                "${ev.title.take(36)} ($timeLabel)"
            }
            sb.appendLine("• $dayName (${date.dayOfMonth}.${date.monthValue}): $slots")
        }
        sb.appendLine("TALİMAT: Öğrencinin takvimindeki bu dolu saatleri göz önünde bulundur; çalışma bloklarını bu etkinliklerle çakışmayacak esnek zamanlara ve yoğunluğu dengeli günlere dağıt.")
        return sb.toString().trim()
    }
}
