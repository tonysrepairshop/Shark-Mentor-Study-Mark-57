package com.example.sharkmentor.core.bridge

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.example.sharkmentor.BuildConfig
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.audio.MusicPlayerSkin
import com.example.sharkmentor.core.audio.SHARK_MIX_PRESETS
import com.example.sharkmentor.core.audio.ZenAudioManager
import com.example.sharkmentor.core.audio.ZenSound
import com.example.sharkmentor.core.coaching.StudentDossierManager
import com.example.sharkmentor.core.data.BlueLightFilterMode
import com.example.sharkmentor.core.data.ThemePreferences
import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.theme.ThemeManager
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.NoteEntity
import com.example.sharkmentor.data.local.entity.PendingDeletionEntity
import com.example.sharkmentor.data.local.entity.PlanEntity
import com.example.sharkmentor.data.local.entity.PlanFolderEntity
import com.example.sharkmentor.data.local.entity.ResourceEntity
import com.example.sharkmentor.data.local.entity.TargetEntity
import com.example.sharkmentor.data.local.entity.TargetPeriod
import com.example.sharkmentor.data.local.entity.TargetType
import com.example.sharkmentor.data.repository.CountdownRepository
import com.example.sharkmentor.data.sync.DeletedFolderTombstoneStore
import com.example.sharkmentor.service.sync.SyncWorker
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

/**
 * Pure-JVM protocol contract shared with signature-trusted companion apps via
 * `content://com.example.sharkmentor.companion_bridge`.
 */
object StudyCompanionBridgeProtocol {
    const val AUTHORITY = "com.example.sharkmentor.companion_bridge"
    const val PERMISSION = "com.example.sharkmentor.permission.COMPANION_BRIDGE"
    const val BRIDGE_VERSION = 2

    const val ACTION_BIND_BRIDGE = "com.example.sharkmentor.action.COMPANION_BRIDGE_BIND"
    const val ACTION_WAKE_COMPANION = "com.example.sharkmentor.action.COMPANION_WAKE"
    const val EXTRA_OPEN_BATTERY_SETTINGS = "EXTRA_OPEN_BATTERY_SETTINGS"
    const val EXTRA_IGNORING_BATTERY_OPTIMIZATIONS = "ignoring_battery_optimizations"

    const val METHOD_PING = "bridge_ping"
    const val METHOD_GET_SNAPSHOT = "bridge_get_snapshot"
    const val METHOD_EXECUTE_COMMAND = "bridge_execute_command"

    const val EXTRA_COMMAND_JSON = "command_json"
    const val EXTRA_OK = "ok"
    const val EXTRA_SUMMARY = "summary"
    const val EXTRA_SNAPSHOT_JSON = "snapshot_json"
    const val EXTRA_BRIDGE_VERSION = "bridge_version"
    const val EXTRA_APP_VERSION = "app_version"
    const val EXTRA_NEEDS_FG_TIMER_LAUNCH = "needs_fg_timer_launch"
    const val EXTRA_TIMER_MODE = "timer_mode"
    const val EXTRA_TIMER_MINUTES = "timer_minutes"
    const val EXTRA_TIMER_BREAK_MINUTES = "timer_break_minutes"
    const val EXTRA_TIMER_SUBJECT = "timer_subject"

    const val INTENT_EXTRA_BRIDGE_TIMER_START = "EXTRA_BRIDGE_TIMER_START"
    const val INTENT_EXTRA_BRIDGE_TIMER_MODE = "EXTRA_BRIDGE_TIMER_MODE"
    const val INTENT_EXTRA_BRIDGE_TIMER_MINUTES = "EXTRA_BRIDGE_TIMER_MINUTES"
    const val INTENT_EXTRA_BRIDGE_TIMER_BREAK_MINUTES = "EXTRA_BRIDGE_TIMER_BREAK_MINUTES"
    const val INTENT_EXTRA_BRIDGE_TIMER_SUBJECT = "EXTRA_BRIDGE_TIMER_SUBJECT"

    private val gson = Gson()

    data class ParsedBridgeCommand(
        val cmd: String,
        val fields: Map<String, Any?>
    ) {
        fun str(key: String, default: String = ""): String =
            fields[key]?.toString()?.trim().orEmpty().ifBlank { default }

        fun intOrNull(key: String): Int? = when (val v = fields[key]) {
            is Number -> v.toInt()
            is String -> v.trim().toIntOrNull()
            else -> null
        }

        fun bool(key: String, default: Boolean): Boolean = when (val v = fields[key]) {
            is Boolean -> v
            is String -> v.trim().equals("true", ignoreCase = true) || v.trim() == "1"
            is Number -> v.toInt() != 0
            else -> default
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun parseCommandJson(rawJson: String?): ParsedBridgeCommand? {
        if (rawJson.isNullOrBlank()) return null
        val map = runCatching { gson.fromJson(rawJson, Map::class.java) as? Map<String, Any?> }
            .getOrNull() ?: return null
        val cmd = (map["cmd"] ?: map["type"] ?: map["action"])?.toString()?.trim()?.uppercase(Locale.US)
            ?.takeIf { it.isNotBlank() } ?: return null
        return ParsedBridgeCommand(cmd = cmd, fields = map)
    }

    fun formatDaysRemaining(targetDateMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (targetDateMillis <= 0L) return ""
        val diffDays = ((targetDateMillis - nowMillis) / (24L * 60L * 60L * 1000L)).toInt()
        return when {
            diffDays > 0 -> "$diffDays gün"
            diffDays == 0 -> "Bugün"
            else -> ""
        }
    }
}

/**
 * Signature-protected ContentProvider exposing live study telemetry & safe remote actions
 * strictly to companion apps signed with the exact same signing certificate.
 */
class StudyCompanionBridgeProvider : ContentProvider() {

    companion object {
        private const val TAG = "StudyCompanionBridge"
        private val TR = Locale("tr", "TR")
    }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val ctx = context?.applicationContext ?: return Bundle().apply {
            putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
            putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Context unavailable")
        }
        return when (method) {
            StudyCompanionBridgeProtocol.METHOD_PING -> Bundle().apply {
                putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, true)
                putInt(StudyCompanionBridgeProtocol.EXTRA_BRIDGE_VERSION, StudyCompanionBridgeProtocol.BRIDGE_VERSION)
                putString(StudyCompanionBridgeProtocol.EXTRA_APP_VERSION, BuildConfig.VERSION_NAME)
                putBoolean(
                    StudyCompanionBridgeProtocol.EXTRA_IGNORING_BATTERY_OPTIMIZATIONS,
                    isIgnoringBatteryOptimizations(ctx)
                )
            }

            StudyCompanionBridgeProtocol.METHOD_GET_SNAPSHOT -> runCatching {
                val json = runBlocking(Dispatchers.IO) {
                    withTimeoutOrNull(4_500L) { buildSnapshotJson(ctx) }
                }
                if (json != null) {
                    Bundle().apply {
                        putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, true)
                        putString(StudyCompanionBridgeProtocol.EXTRA_SNAPSHOT_JSON, json)
                    }
                } else {
                    Bundle().apply {
                        putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
                        putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Snapshot timeout")
                    }
                }
            }.getOrElse { err ->
                Log.w(TAG, "Snapshot query failed: ${err.message}")
                Bundle().apply {
                    putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
                    putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, err.message ?: "Snapshot error")
                }
            }

            StudyCompanionBridgeProtocol.METHOD_EXECUTE_COMMAND -> {
                val rawJson = extras?.getString(StudyCompanionBridgeProtocol.EXTRA_COMMAND_JSON) ?: arg
                val parsed = StudyCompanionBridgeProtocol.parseCommandJson(rawJson)
                if (parsed == null) {
                    Bundle().apply {
                        putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
                        putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Geçersiz komut verisi.")
                    }
                } else {
                    runCatching {
                        runBlocking(Dispatchers.IO) {
                            withTimeoutOrNull(5_500L) { executeCommand(ctx, parsed) }
                        } ?: Bundle().apply {
                            putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
                            putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Komut zaman aşımına uğradı.")
                        }
                    }.getOrElse { err ->
                        Log.w(TAG, "Command ${parsed.cmd} failed: ${err.message}")
                        Bundle().apply {
                            putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
                            putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, err.message ?: "Komut hatası.")
                        }
                    }
                }
            }

            else -> Bundle().apply {
                putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
                putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Bilinmeyen metod: $method")
            }
        }
    }

    private fun isIgnoringBatteryOptimizations(appCtx: Context): Boolean = runCatching {
        val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isIgnoringBatteryOptimizations(appCtx.packageName) == true
    }.getOrDefault(false)

    private suspend fun buildSnapshotJson(appCtx: Context): String {
        val root = JsonObject()
        root.addProperty("bridgeVersion", StudyCompanionBridgeProtocol.BRIDGE_VERSION)
        root.addProperty("timestampMs", System.currentTimeMillis())
        root.addProperty("ignoringBatteryOptimizations", isIgnoringBatteryOptimizations(appCtx))

        // 1. Live Timer
        val timer = FocusTimerService.timerStateFlow.value
        val timerObj = JsonObject().apply {
            addProperty("phase", timer.timerPhase.name)
            addProperty("mode", timer.currentMode.name)
            addProperty("modeDisplay", timer.currentMode.displayName)
            addProperty("isRunning", timer.isRunning)
            addProperty("elapsedMs", timer.timeElapsedMillis)
            addProperty("totalMs", timer.totalDurationMillis)
            addProperty("displayMs", timer.displayMillis)
            addProperty("customPomodoroMinutes", timer.customPomodoroDurationMinutes)
            addProperty("subject", timer.activeSubject)
        }
        root.add("timer", timerObj)

        // 2. Live Music & Zen Audio
        runCatching { MusicPlayerHub.ensureInitialized(appCtx) }
        val music = MusicPlayerHub.playbackState.value
        val musicObj = JsonObject().apply {
            addProperty("hasActiveSession", music.hasActiveSession)
            addProperty("isPlaying", music.isPlaying)
            addProperty("title", music.title)
            addProperty("artist", music.artist)
            addProperty("sourceLabel", music.sourceLabel)
            addProperty("zenPlaying", ZenAudioManager.isPlaying.value)
            addProperty("zenSoundId", ZenAudioManager.currentSound.value.id)
            addProperty("zenSoundName", ZenAudioManager.currentSound.value.displayName)
        }
        root.add("music", musicObj)

        // 3. Stats & Room DB (bounded timeouts so cold-wake never stalls Binder)
        val db = SharkMentorDatabase.getDatabase(appCtx)
        val startOfDay = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val todayFocusMinutes = runCatching {
            withTimeoutOrNull(1_500L) {
                (db.sessionDao().getSessionsSince(startOfDay).sumOf { it.durationSeconds } / 60L).toInt()
            }
        }.getOrNull() ?: 0
        val streakDays = runCatching {
            appCtx.getSharedPreferences("shark_streak_prefs", Context.MODE_PRIVATE).getInt("current_streak", 0)
        }.getOrDefault(0)
        val dueErrorQuestions = runCatching {
            withTimeoutOrNull(1_200L) { db.errorQuestionDao().getDueCountFlow().first() }
        }.getOrNull() ?: 0
        val countdownState = runCatching {
            CountdownRepository.getInstance(appCtx).stateFlow.value
        }.getOrNull()
        val countdownText = countdownState?.let {
            val daysStr = StudyCompanionBridgeProtocol.formatDaysRemaining(it.targetDateMillis)
            when {
                daysStr.isNotBlank() && it.title.isNotBlank() -> "${it.title}: $daysStr"
                daysStr.isNotBlank() -> daysStr
                else -> ""
            }
        }.orEmpty()

        val books = runCatching {
            withTimeoutOrNull(1_500L) { db.goalsDao().getAllResourcesRaw() }
        }.getOrNull().orEmpty()
        val activeTargets = runCatching {
            withTimeoutOrNull(1_200L) {
                db.targetDao().getAllActiveTargets().first().filterNot { it.isCompleted }
            }
        }.getOrNull().orEmpty()
        val folders = runCatching {
            withTimeoutOrNull(1_200L) { db.planDao().getAllFoldersSync() }
        }.getOrNull().orEmpty()
        val activeFolder = folders.firstOrNull()
        val todayDow = LocalDate.now().dayOfWeek.value
        val todayTasks = if (activeFolder != null) {
            runCatching {
                withTimeoutOrNull(1_200L) {
                    db.planDao().getTasksForFolder(activeFolder.id).first().filter { it.dayOfWeek == todayDow }
                }
            }.getOrNull().orEmpty()
        } else emptyList()

        val statsObj = JsonObject().apply {
            addProperty("todayFocusMinutes", todayFocusMinutes)
            addProperty("streakDays", streakDays)
            addProperty("dueErrorQuestions", dueErrorQuestions)
            addProperty("countdownText", countdownText)
            addProperty("bookCount", books.size)
            addProperty("activeTargetCount", activeTargets.size)
            addProperty("activePlanTitle", activeFolder?.title.orEmpty())
        }
        root.add("stats", statsObj)

        val tasksArr = JsonArray()
        todayTasks.take(12).forEach { t ->
            tasksArr.add(JsonObject().apply {
                addProperty("id", t.id)
                addProperty("title", t.title)
                addProperty("topic", t.topic)
                addProperty("subject", t.subject)
                addProperty("scheduledTime", t.scheduledTime)
                addProperty("targetQuestions", t.targetQuestions)
                addProperty("isCompleted", t.isCompleted)
            })
        }
        root.add("todayTasks", tasksArr)

        val booksArr = JsonArray()
        books.take(60).forEach { b ->
            booksArr.add(JsonObject().apply {
                addProperty("id", b.id)
                addProperty("title", b.title)
                addProperty("subject", b.subject)
                addProperty("completedUnits", b.completedUnits)
                addProperty("totalUnits", b.totalUnits)
                addProperty("unitType", b.unitType)
            })
        }
        root.add("books", booksArr)

        val targetsArr = JsonArray()
        activeTargets.take(12).forEach { tg ->
            targetsArr.add(JsonObject().apply {
                addProperty("id", tg.id)
                addProperty("title", tg.title)
                addProperty("period", tg.period.name)
                addProperty("targetQuestions", tg.targetQuestions)
            })
        }
        root.add("targets", targetsArr)

        val sessionsArr = JsonArray()
        runCatching {
            withTimeoutOrNull(1_200L) { db.sessionDao().getAllSessionsRaw() }
        }.getOrNull().orEmpty()
            .takeLast(40)
            .forEach { s ->
                sessionsArr.add(JsonObject().apply {
                    addProperty("durationSeconds", s.durationSeconds)
                    addProperty("completedAt", s.completedAt)
                })
            }
        root.add("sessions", sessionsArr)

        return root.toString()
    }

    private suspend fun executeCommand(
        appCtx: Context,
        cmd: StudyCompanionBridgeProtocol.ParsedBridgeCommand
    ): Bundle {
        val result = Bundle()
        result.putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, true)

        when (cmd.cmd) {
            "TIMER_START", "START_FOCUS" -> {
                val mins = (cmd.intOrNull("minutes") ?: 50).coerceIn(5, 180)
                val breakMins = (cmd.intOrNull("breakMinutes") ?: 10).coerceIn(3, 60)
                val subj = cmd.str("subject", "Odak")
                val started = startTimerServiceSafely(
                    appCtx = appCtx,
                    action = FocusTimerService.ACTION_START,
                    mode = TimerMode.POMODORO,
                    pomoMins = mins,
                    breakMins = breakMins,
                    subject = subj
                )
                if (!started) {
                    result.putBoolean(StudyCompanionBridgeProtocol.EXTRA_NEEDS_FG_TIMER_LAUNCH, true)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_TIMER_MODE, TimerMode.POMODORO.name)
                    result.putInt(StudyCompanionBridgeProtocol.EXTRA_TIMER_MINUTES, mins)
                    result.putInt(StudyCompanionBridgeProtocol.EXTRA_TIMER_BREAK_MINUTES, breakMins)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_TIMER_SUBJECT, subj)
                }
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "$mins dakikalık $subj odağı başlatıldı.")
            }

            "TIMER_BREAK", "START_BREAK" -> {
                val mins = (cmd.intOrNull("minutes") ?: 10).coerceIn(3, 60)
                val started = startTimerServiceSafely(
                    appCtx = appCtx,
                    action = FocusTimerService.ACTION_START,
                    mode = TimerMode.BREAK,
                    pomoMins = null,
                    breakMins = mins,
                    subject = "Mola"
                )
                if (!started) {
                    result.putBoolean(StudyCompanionBridgeProtocol.EXTRA_NEEDS_FG_TIMER_LAUNCH, true)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_TIMER_MODE, TimerMode.BREAK.name)
                    result.putInt(StudyCompanionBridgeProtocol.EXTRA_TIMER_BREAK_MINUTES, mins)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_TIMER_SUBJECT, "Mola")
                }
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "$mins dakikalık mola başlatıldı.")
            }

            "TIMER_PAUSE", "PAUSE_FOCUS" -> {
                startTimerServiceSafely(appCtx, FocusTimerService.ACTION_PAUSE)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Sayaç duraklatıldı.")
            }

            "TIMER_RESUME", "RESUME_FOCUS" -> {
                startTimerServiceSafely(appCtx, FocusTimerService.ACTION_RESUME)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Sayaç devam ediyor.")
            }

            "TIMER_STOP", "STOP_FOCUS" -> {
                startTimerServiceSafely(appCtx, FocusTimerService.ACTION_STOP)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Sayaç durduruldu.")
            }

            "MUSIC_PLAY" -> {
                MusicPlayerHub.ensureInitialized(appCtx)
                val state = MusicPlayerHub.playbackState.value
                val msg = when {
                    state.isPlaying -> "Müzik zaten çalıyor."
                    state.hasActiveSession -> { MusicPlayerHub.togglePlayPause(appCtx); "Müzik devam ediyor." }
                    ZenAudioManager.currentSound.value != ZenSound.NONE -> { ZenAudioManager.resumeSound(appCtx); "Ortam sesi devam ediyor." }
                    dispatchMediaKey(appCtx, KeyEvent.KEYCODE_MEDIA_PLAY) -> "Müzik başlatıldı."
                    else -> { ZenAudioManager.playSound(appCtx, ZenSound.CAFE); "Kafe sesi açıldı." }
                }
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, msg)
            }

            "MUSIC_PAUSE", "MUSIC_STOP" -> {
                MusicPlayerHub.ensureInitialized(appCtx)
                val state = MusicPlayerHub.playbackState.value
                if (ZenAudioManager.isPlaying.value) ZenAudioManager.pauseSound(appCtx)
                if (state.isPlaying) MusicPlayerHub.togglePlayPause(appCtx)
                else dispatchMediaKey(appCtx, KeyEvent.KEYCODE_MEDIA_PAUSE)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Müzik duraklatıldı.")
            }

            "MUSIC_TOGGLE", "MUSIC_PLAY_PAUSE" -> {
                MusicPlayerHub.ensureInitialized(appCtx)
                val state = MusicPlayerHub.playbackState.value
                if (state.hasActiveSession) MusicPlayerHub.togglePlayPause(appCtx)
                else if (ZenAudioManager.isPlaying.value) ZenAudioManager.pauseSound(appCtx)
                else dispatchMediaKey(appCtx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Müzik durumu değiştirildi.")
            }

            "MUSIC_NEXT", "NEXT_TRACK" -> {
                MusicPlayerHub.ensureInitialized(appCtx)
                MusicPlayerHub.skipNext(appCtx)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Sonraki parça.")
            }

            "MUSIC_PREV", "MUSIC_PREVIOUS", "PREV_TRACK" -> {
                MusicPlayerHub.ensureInitialized(appCtx)
                MusicPlayerHub.skipPrevious(appCtx)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Önceki parça.")
            }

            "MUSIC_VOLUME" -> {
                val mode = cmd.str("mode", "up").lowercase(Locale.US)
                val cur = MusicPlayerHub.getDeviceVolumeFraction(appCtx)
                val next = when (mode) {
                    "mute" -> 0f
                    "up" -> (cur + 0.15f).coerceIn(0f, 1f)
                    "down" -> (cur - 0.15f).coerceIn(0f, 1f)
                    "set" -> ((cmd.intOrNull("level") ?: 50).coerceIn(0, 100) / 100f)
                    else -> cur
                }
                MusicPlayerHub.setDeviceVolumeFraction(appCtx, next)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Ses %${(next * 100).toInt()}.")
            }

            "MUSIC_OPEN_PLAYER" -> {
                MusicPlayerHub.ensureInitialized(appCtx)
                val open = cmd.bool("open", true)
                MusicPlayerHub.setEnabled(appCtx, true)
                MusicPlayerHub.setHomePanelOpen(open)
                MusicPlayerHub.setFloatingMiniOpen(open)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, if (open) "Müzik çalar açıldı." else "Müzik çalar kapatıldı.")
            }

            "MUSIC_SKIN" -> {
                val skin = MusicPlayerSkin.fromId(cmd.str("skin", "modern_vinyl"))
                MusicPlayerHub.setSkin(appCtx, skin)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Müzik teması güncellendi.")
            }

            "ZEN_PLAY", "SHARKMIX_PLAY", "AMBIENT_PLAY" -> {
                val raw = cmd.str("sound", cmd.str("preset", "rain")).lowercase(TR)
                val preset = SHARK_MIX_PRESETS.firstOrNull {
                    it.id.equals(raw, ignoreCase = true) || it.title.lowercase(TR).contains(raw)
                }
                if (preset != null) {
                    ZenAudioManager.applyPreset(appCtx, preset)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "${preset.title} açıldı.")
                } else {
                    val sound = resolveZenSound(raw)
                    ZenAudioManager.playSound(appCtx, sound)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "${sound.displayName} açıldı.")
                }
            }

            "ZEN_STOP", "SHARKMIX_STOP", "AMBIENT_STOP" -> {
                ZenAudioManager.stopSound(appCtx)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Ortam sesi kapatıldı.")
            }

            "SET_ZEN_MODE" -> {
                val enabled = cmd.bool("enabled", true)
                ThemeManager.setZenMode(appCtx, enabled)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, if (enabled) "Zen modu açıldı." else "Zen modu kapatıldı.")
            }

            "SET_BLUE_LIGHT" -> {
                val enabled = cmd.bool("enabled", true)
                ThemePreferences.initialize(appCtx).setBlueLightMode(
                    if (enabled) BlueLightFilterMode.MANUAL_ON else BlueLightFilterMode.OFF
                )
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, if (enabled) "Göz koruma açıldı." else "Göz koruma kapatıldı.")
            }

            "QUICK_NOTE", "CREATE_NOTE" -> {
                val title = cmd.str("title", "Hızlı Not")
                val content = cmd.str("content", cmd.str("text"))
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val now = System.currentTimeMillis()
                val note = NoteEntity(
                    id = "companion_note_${UUID.randomUUID()}",
                    title = title,
                    content = content,
                    createdAt = now,
                    updatedAt = now,
                    isSynced = false
                )
                db.noteDao().upsertNote(note)
                syncNoteToCloudBestEffort(appCtx, note)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"$title\" notlara kaydedildi.")
            }

            "ADD_BOOK", "ADD_RESOURCE", "INSERT_RESOURCE" -> {
                val title = cmd.str("title", cmd.str("name"))
                val subject = cmd.str("subject", "Genel")
                val totalUnits = (cmd.intOrNull("totalUnits") ?: 0).coerceAtLeast(0)
                val unitType = cmd.str("unitType", "Test")
                if (title.isBlank()) {
                    result.putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Kitap adı boş.")
                } else {
                    val db = SharkMentorDatabase.getDatabase(appCtx)
                    val existing = db.goalsDao().getAllResourcesRaw()
                    val dup = existing.firstOrNull { it.title.equals(title, ignoreCase = true) }
                    if (dup != null) {
                        result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"${dup.title}\" zaten kayıtlı.")
                    } else {
                        val now = System.currentTimeMillis()
                        db.goalsDao().insertResource(
                            ResourceEntity(
                                title = title,
                                subject = subject,
                                totalUnits = totalUnits,
                                completedUnits = 0,
                                unitType = unitType,
                                updatedAtMillis = now,
                                isSynced = false,
                                lastModifiedMillis = now
                            )
                        )
                        SyncWorker.enqueueImmediateSync(appCtx)
                        StudentDossierManager.syncInBackground(appCtx)
                        result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"$title\" eklendi.")
                    }
                }
            }

            "UPDATE_BOOK_PROGRESS", "UPDATE_RESOURCE_PROGRESS" -> {
                val q = cmd.str("title", cmd.str("query")).lowercase(TR)
                val units = (cmd.intOrNull("completedUnits") ?: cmd.intOrNull("units") ?: 0).coerceAtLeast(0)
                val inc = cmd.bool("isIncremental", false)
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val all = db.goalsDao().getAllResourcesRaw()
                val match = all.firstOrNull { it.title.lowercase(TR) == q }
                    ?: all.firstOrNull { it.title.lowercase(TR).contains(q) || q.contains(it.title.lowercase(TR)) }
                if (match != null) {
                    if (inc) db.goalsDao().incrementProgress(match.id, units)
                    else db.goalsDao().setProgress(match.id, units)
                    SyncWorker.enqueueImmediateSync(appCtx)
                    StudentDossierManager.syncInBackground(appCtx)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"${match.title}\" güncellendi.")
                } else {
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Kitap bulunamadı.")
                }
            }

            "ADD_TARGET", "INSERT_TARGET" -> {
                val title = cmd.str("title")
                if (title.isBlank()) {
                    result.putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Hedef başlığı boş.")
                } else {
                    val db = SharkMentorDatabase.getDatabase(appCtx)
                    val period = when (cmd.str("period", "WEEKLY").uppercase(Locale.US)) {
                        "DAILY" -> TargetPeriod.DAILY
                        "MONTHLY" -> TargetPeriod.MONTHLY
                        "SIX_MONTH" -> TargetPeriod.SIX_MONTH
                        else -> TargetPeriod.WEEKLY
                    }
                    val targetType = if (period == TargetPeriod.SIX_MONTH || period == TargetPeriod.MONTHLY) {
                        TargetType.LONG_TERM
                    } else TargetType.SHORT_TERM
                    val now = System.currentTimeMillis()
                    val daysAhead = when (period) {
                        TargetPeriod.DAILY -> 1L
                        TargetPeriod.WEEKLY -> 7L
                        TargetPeriod.MONTHLY -> 30L
                        TargetPeriod.SIX_MONTH -> 180L
                    }
                    db.targetDao().insertTarget(
                        TargetEntity(
                            title = title,
                            description = cmd.str("description"),
                            type = targetType,
                            period = period,
                            deadlineMillis = now + daysAhead * 24L * 60L * 60L * 1000L,
                            targetQuestions = (cmd.intOrNull("targetQuestions") ?: 0).coerceAtLeast(0),
                            priority = cmd.str("priority", "HIGH").uppercase(Locale.US)
                                .takeIf { it in listOf("HIGH", "NORMAL", "LOW") } ?: "HIGH",
                            isSynced = false,
                            lastModifiedMillis = now
                        )
                    )
                    SyncWorker.enqueueImmediateSync(appCtx)
                    StudentDossierManager.syncInBackground(appCtx)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"$title\" hedeflere eklendi.")
                }
            }

            "ADD_PLAN_TASK", "INSERT_PLAN_TASK" -> {
                val topic = cmd.str("topic", cmd.str("title"))
                val subject = cmd.str("subject", "Ders")
                val day = cmd.intOrNull("dayOfWeek")?.takeIf { it in 1..7 } ?: LocalDate.now().dayOfWeek.value
                val timeSlot = cmd.str("timeSlot", "Esnek • 60 dk")
                val questions = (cmd.intOrNull("targetQuestions") ?: 30).coerceAtLeast(10)
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val folder = db.planDao().getAllFoldersSync().firstOrNull() ?: PlanFolderEntity(
                    id = "plan_${UUID.randomUUID()}",
                    title = "Haftalık Çalışma Planı",
                    source = "AI_PLANNER"
                ).also { db.planDao().insertFolder(it) }
                val task = PlanEntity(
                    id = UUID.randomUUID().toString(),
                    folderId = folder.id,
                    title = "$subject: $topic",
                    subject = subject,
                    topic = topic,
                    dayOfWeek = day,
                    scheduledTime = timeSlot,
                    targetQuestions = questions
                )
                db.planDao().insertTasks(listOf(task))
                syncPlanTaskToCloudBestEffort(appCtx, folder, task)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"$topic\" plana eklendi.")
            }

            "TOGGLE_TASK_BY_ID" -> {
                val taskId = cmd.str("taskId")
                val completed = cmd.bool("completed", true)
                if (taskId.isNotBlank()) {
                    val db = SharkMentorDatabase.getDatabase(appCtx)
                    db.planDao().updateTaskCompletion(taskId, completed)
                    syncPlanTaskCompletionToCloudBestEffort(appCtx, taskId, completed)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, if (completed) "Görev tamamlandı." else "Görev açıldı.")
                }
            }

            "MARK_TASK_DONE", "COMPLETE_TASK" -> {
                val q = cmd.str("query", cmd.str("topic")).lowercase(TR)
                val completed = cmd.bool("completed", true)
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val activeFolder = db.planDao().getAllFoldersSync().firstOrNull()
                val match = activeFolder?.let { folder ->
                    db.planDao().getTasksForFolder(folder.id).first().firstOrNull {
                        it.topic.lowercase(TR).contains(q) || it.title.lowercase(TR).contains(q) || it.subject.lowercase(TR).contains(q)
                    }
                }
                if (match != null) {
                    db.planDao().updateTaskCompletion(match.id, completed)
                    syncPlanTaskCompletionToCloudBestEffort(appCtx, match.id, completed)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"${match.topic.ifBlank { match.title }}\" güncellendi.")
                } else {
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Görev bulunamadı.")
                }
            }

            "CLEAN_SLATE" -> {
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val nowHour = LocalTime.now().hour
                val todayDow = LocalDate.now().dayOfWeek.value
                val slotCount = (23 - nowHour).coerceIn(1, 5).coerceIn(2, 3)
                val weakTopics = db.goalsDao().getAllTopicsRaw()
                    .filter { !it.isDeleted && it.currentLevel < it.targetLevel }
                    .sortedBy { it.currentLevel }
                val candidates = weakTopics.distinctBy { it.subject }.take(slotCount).map { it.subject to it.topic }
                    .ifEmpty {
                        listOf(
                            "TYT Matematik" to "Hızlı Soru Tekrarı",
                            "TYT Türkçe" to "Paragraf & Anlam",
                            "TYT Fen" to "Özet & Hata Kontrolü"
                        ).take(slotCount)
                    }
                val folderId = "quick_rescue_${System.currentTimeMillis()}"
                val folder = PlanFolderEntity(
                    id = folderId,
                    title = "Günü Kurtar (${LocalDate.now()})",
                    source = "AI_PLANNER"
                )
                val startH = (nowHour + 1).coerceIn(8, 21)
                val tasks = candidates.mapIndexed { idx, (subj, topic) ->
                    val h = (startH + idx).coerceAtMost(22)
                    PlanEntity(
                        folderId = folderId,
                        title = topic,
                        subject = subj,
                        topic = topic,
                        dayOfWeek = todayDow,
                        scheduledTime = String.format(Locale.ROOT, "%02d:00 - %02d:45", h, h),
                        targetQuestions = 25,
                        orderIndex = idx
                    )
                }
                db.planDao().insertPlanWithTasks(folder, tasks)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "${tasks.size} blok hazırlandı.")
            }

            "DELETE_BOOK", "DELETE_RESOURCE" -> {
                val q = cmd.str("title", cmd.str("query")).lowercase(TR)
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val all = db.goalsDao().getAllResourcesRaw()
                val match = all.firstOrNull { it.title.lowercase(TR) == q }
                    ?: all.firstOrNull { it.title.lowercase(TR).contains(q) || q.contains(it.title.lowercase(TR)) }
                if (match != null) {
                    deleteResourceCloudSafe(appCtx, db, match)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"${match.title}\" silindi.")
                } else {
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Kitap bulunamadı.")
                }
            }

            "DELETE_NOTE" -> {
                val q = cmd.str("title", cmd.str("query")).lowercase(TR)
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val all = db.noteDao().getAllNotesFlow().first()
                val match = all.firstOrNull { it.title.lowercase(TR) == q }
                    ?: all.firstOrNull { it.title.lowercase(TR).contains(q) || it.content.lowercase(TR).contains(q) }
                if (match != null) {
                    db.noteDao().deleteNoteById(match.id)
                    deleteNoteFromCloudBestEffort(appCtx, match.id)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"${match.title}\" silindi.")
                } else {
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Not bulunamadı.")
                }
            }

            "CLEAR_PLAN", "DELETE_PLAN" -> {
                val q = cmd.str("title").lowercase(TR)
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val folders = db.planDao().getAllFoldersSync()
                val target = if (q.isBlank()) folders.firstOrNull()
                else folders.firstOrNull { it.title.lowercase(TR).contains(q) } ?: folders.firstOrNull()
                if (target != null) {
                    deletePlanFolderCloudSafe(appCtx, db, target.id)
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "\"${target.title}\" silindi.")
                } else {
                    result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Aktif plan yok.")
                }
            }

            else -> {
                result.putBoolean(StudyCompanionBridgeProtocol.EXTRA_OK, false)
                result.putString(StudyCompanionBridgeProtocol.EXTRA_SUMMARY, "Desteklenmeyen komut: ${cmd.cmd}")
            }
        }
        return result
    }

    private fun startTimerServiceSafely(
        appCtx: Context,
        action: String,
        mode: TimerMode? = null,
        pomoMins: Int? = null,
        breakMins: Int? = null,
        subject: String? = null
    ): Boolean {
        val intent = Intent(appCtx, FocusTimerService::class.java).apply {
            this.action = action
            mode?.let { putExtra(FocusTimerService.EXTRA_MODE, it.name) }
            pomoMins?.let { putExtra(FocusTimerService.EXTRA_POMODORO_MINUTES, it) }
            breakMins?.let { putExtra(FocusTimerService.EXTRA_BREAK_MINUTES, it) }
            subject?.let { putExtra(FocusTimerService.EXTRA_SUBJECT, it) }
        }
        return runCatching {
            if (action == FocusTimerService.ACTION_START) {
                ContextCompat.startForegroundService(appCtx, intent)
            } else {
                appCtx.startService(intent)
            }
            true
        }.getOrElse { err ->
            Log.w(TAG, "Background timer start deferred to foreground launch: ${err.message}")
            false
        }
    }

    private fun dispatchMediaKey(appCtx: Context, keyCode: Int): Boolean {
        return runCatching {
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            true
        }.getOrDefault(false)
    }

    private fun resolveZenSound(raw: String): ZenSound = when {
        raw.contains("yagmur") || raw.contains("yağmur") || raw.contains("rain") -> ZenSound.RAIN
        raw.contains("orman") || raw.contains("forest") -> ZenSound.FOREST
        raw.contains("okyanus") || raw.contains("deniz") || raw.contains("ocean") -> ZenSound.OCEAN
        raw.contains("tren") || raw.contains("train") -> ZenSound.TRAIN
        raw.contains("kafe") || raw.contains("cafe") -> ZenSound.CAFE
        raw.contains("ates") || raw.contains("ateş") || raw.contains("somine") || raw.contains("şömine") || raw.contains("fire") -> ZenSound.FIRE
        raw.contains("ucak") || raw.contains("uçak") || raw.contains("kabin") || raw.contains("airplane") -> ZenSound.AIRPLANE
        raw.contains("selale") || raw.contains("şelale") || raw.contains("waterfall") -> ZenSound.WATERFALL
        else -> ZenSound.RAIN
    }

    private suspend fun deleteResourceCloudSafe(appCtx: Context, db: SharkMentorDatabase, resource: ResourceEntity) {
        db.goalsDao().softDeleteResource(resource.id)
        val uid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid
        val firestore = GoogleServicesHelper.getFirebaseFirestore(appCtx)
        val docId = resource.cloudId?.takeIf { it.isNotBlank() }
            ?: if (!uid.isNullOrBlank()) "${uid}_${resource.id}" else resource.id.toString()
        var deletedRemote = false
        if (firestore != null && docId.isNotBlank()) {
            val payload = mapOf("isDeleted" to true, "updatedAt" to FieldValue.serverTimestamp())
            deletedRemote = runCatching {
                firestore.collection("resources").document(docId).set(payload, SetOptions.merge()).await()
                if (!uid.isNullOrBlank()) {
                    runCatching {
                        firestore.collection("students").document(uid).collection("resources").document(docId)
                            .set(payload, SetOptions.merge()).await()
                    }
                }
                true
            }.getOrDefault(false)
        }
        if (deletedRemote) db.goalsDao().deleteResourcePermanently(resource.id)
        else SyncWorker.enqueueImmediateSync(appCtx)
        StudentDossierManager.syncInBackground(appCtx)
    }

    private suspend fun deleteNoteFromCloudBestEffort(appCtx: Context, noteId: String) {
        val uid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid ?: return
        val firestore = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return
        runCatching {
            firestore.collection("users").document(uid).collection("notes").document(noteId).delete().await()
        }
    }

    private suspend fun deletePlanFolderCloudSafe(appCtx: Context, db: SharkMentorDatabase, folderId: String) {
        DeletedFolderTombstoneStore.markPlanFolderDeleted(appCtx, folderId)
        val tasks = runCatching { db.planDao().getTasksForFolder(folderId).first() }.getOrDefault(emptyList())
        db.planDao().cascadeDeleteFolder(folderId)
        val uid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid
        val firestore = GoogleServicesHelper.getFirebaseFirestore(appCtx)
        if (!uid.isNullOrBlank() && firestore != null) {
            runCatching {
                val batch = firestore.batch()
                val folderRef = firestore.collection("users").document(uid).collection("plan_folders").document(folderId)
                batch.delete(folderRef)
                tasks.forEach { t ->
                    batch.delete(firestore.collection("users").document(uid).collection("plans").document(t.id))
                }
                batch.commit().await()
            }.onFailure {
                db.pendingDeletionDao().insert(PendingDeletionEntity(entityId = folderId, collectionName = "plan_folders"))
                SyncWorker.enqueueImmediateSync(appCtx)
            }
        }
    }

    private suspend fun syncNoteToCloudBestEffort(appCtx: Context, note: NoteEntity) {
        val uid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid ?: return
        val firestore = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return
        runCatching {
            firestore.collection("users").document(uid).collection("notes").document(note.id)
                .set(
                    mapOf(
                        "id" to note.id,
                        "title" to note.title,
                        "content" to note.content,
                        "createdAt" to note.createdAt,
                        "updatedAt" to note.updatedAt
                    ),
                    SetOptions.merge()
                ).await()
        }
    }

    private suspend fun syncPlanTaskToCloudBestEffort(appCtx: Context, folder: PlanFolderEntity, task: PlanEntity) {
        val uid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid ?: return
        val firestore = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return
        runCatching {
            firestore.collection("users").document(uid).collection("plan_folders").document(folder.id)
                .set(mapOf("id" to folder.id, "title" to folder.title, "source" to folder.source, "isDeleted" to false), SetOptions.merge())
                .await()
            firestore.collection("users").document(uid).collection("plans").document(task.id)
                .set(
                    mapOf(
                        "id" to task.id,
                        "folderId" to task.folderId,
                        "title" to task.title,
                        "subject" to task.subject,
                        "topic" to task.topic,
                        "dayOfWeek" to task.dayOfWeek,
                        "scheduledTime" to task.scheduledTime,
                        "targetQuestions" to task.targetQuestions,
                        "isCompleted" to task.isCompleted
                    ),
                    SetOptions.merge()
                ).await()
        }
    }

    private suspend fun syncPlanTaskCompletionToCloudBestEffort(appCtx: Context, taskId: String, completed: Boolean) {
        val uid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid ?: return
        val firestore = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return
        runCatching {
            firestore.collection("users").document(uid).collection("plans").document(taskId)
                .set(mapOf("isCompleted" to completed), SetOptions.merge()).await()
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
