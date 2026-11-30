package com.example.sharkmentor.core.costudy

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.sharkmentor.core.audio.MusicPlaybackState
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.audio.MusicSourceKind
import com.example.sharkmentor.core.audio.ZenAudioManager
import com.example.sharkmentor.core.audio.ZenSound
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.util.AvatarHelper
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.Locale

enum class CoStudyPomodoroPreset(
    val id: String,
    val label: String,
    val focusMinutes: Int,
    val breakMinutes: Int
) {
    FREE("free", "Serbest", 0, 0),
    POMO_25("25_5", "25 / 5", 25, 5),
    POMO_50("50_10", "50 / 10", 50, 10),
    POMO_90("90_15", "90 / 15", 90, 15);

    companion object {
        fun fromId(raw: String?): CoStudyPomodoroPreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: FREE
    }
}

enum class CoStudyReaction(
    val id: String,
    val emoji: String,
    val label: String
) {
    KEEP_GOING("keep_going", "🔥", "Aynen devam"),
    WATER("water", "💧", "Su molası"),
    NICE("nice", "👏", "Eline sağlık"),
    FOCUS("focus", "⚡", "Odaklan")
}

@Immutable
data class CoStudyMusicInfo(
    val title: String = "",
    val artist: String = "",
    val sourceKind: String = "",
    val sourceLabel: String = "",
    val sourcePackage: String = "",
    val zenSoundId: String = "",
    val isPlaying: Boolean = false
) {
    val isVisible: Boolean
        get() = isPlaying && title.isNotBlank()

    fun displayLine(): String {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        return when {
            cleanTitle.isBlank() -> ""
            cleanArtist.isBlank() || cleanArtist.equals(cleanTitle, ignoreCase = true) -> cleanTitle
            else -> "$cleanTitle — $cleanArtist"
        }
    }
}

@Immutable
data class CoStudyParticipant(
    val uid: String,
    val displayName: String,
    val avatarPresetId: String = "",
    val avatarBase64: String = "",
    val subject: String = "Genel",
    val isFocusing: Boolean = false,
    val focusStartedAtMillis: Long = 0L,
    val accumulatedFocusSec: Long = 0L,
    val timerModeLabel: String = "Hazır",
    val music: CoStudyMusicInfo = CoStudyMusicInfo(),
    val showMusic: Boolean = true,
    val lastUpdatedMillis: Long = 0L
) {
    fun liveElapsedSeconds(nowMillis: Long = System.currentTimeMillis()): Long {
        val base = accumulatedFocusSec.coerceAtLeast(0L)
        if (!isFocusing || focusStartedAtMillis <= 0L) return base
        val delta = ((nowMillis - focusStartedAtMillis) / 1000L).coerceIn(0L, 12L * 3600L)
        return base + delta
    }
}

@Immutable
data class CoStudyRoomState(
    val roomCode: String = "",
    val roomName: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val pomodoroPreset: CoStudyPomodoroPreset = CoStudyPomodoroPreset.FREE,
    val pomodoroPhase: String = "IDLE", // "IDLE", "FOCUS", "BREAK"
    val pomodoroStartedAtMillis: Long = 0L,
    val pomodoroDurationSec: Int = 0,
    val lastReactionId: String = "",
    val lastReactionEmoji: String = "",
    val lastReactionLabel: String = "",
    val lastReactionFrom: String = "",
    val lastReactionAtMillis: Long = 0L,
    val participants: List<CoStudyParticipant> = emptyList(),
    val isJoined: Boolean = false,
    val isConnecting: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    fun remainingSharedPomodoroSec(nowMillis: Long = System.currentTimeMillis()): Long {
        if (pomodoroPhase == "IDLE" || pomodoroDurationSec <= 0 || pomodoroStartedAtMillis <= 0L) {
            return 0L
        }
        val elapsed = ((nowMillis - pomodoroStartedAtMillis) / 1000L).coerceAtLeast(0L)
        return (pomodoroDurationSec.toLong() - elapsed).coerceAtLeast(0L)
    }

    fun activeReaction(nowMillis: Long = System.currentTimeMillis()): Triple<String, String, String>? {
        if (lastReactionEmoji.isBlank() || lastReactionAtMillis <= 0L) return null
        if ((nowMillis - lastReactionAtMillis) !in 0L..CoStudyRoomManager.REACTION_DISPLAY_MS) return null
        return Triple(lastReactionEmoji, lastReactionLabel, lastReactionFrom)
    }
}

/**
 * Mark 87 Quota-Safe Live "Birlikte Çalış" (Study With Me) Room Engine.
 *
 * Firebase Cost & Rules Guarantees:
 * 1. Zero `firestore.rules` changes required: uses authorized `league_chats/costudy_{roomCode}`
 *    and `league_chats/costudy_{roomCode}/messages/desk_{uid}` (with `senderUid == uid`).
 * 2. Zero per-second Firestore writes: writes only `focusStartedAtMillis` + `subject` + `music`;
 *    all participant clocks and shared Pomodoro countdowns tick locally on each device.
 * 3. Zero background reads: listeners attach ONLY while the room screen is open and detach immediately on leave.
 * 4. Music change debounce (`15s`) + payload fingerprint deduplication + hard `25` participant query cap.
 */
object CoStudyRoomManager {

    private const val TAG = "CoStudyRoomMgr"
    private const val PREFS_NAME = "shark_costudy_prefs"
    private const val KEY_SHARE_MUSIC = "share_my_music_enabled"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    private const val KEY_SELECTED_SUBJECT = "selected_desk_subject"
    private const val KEY_LAST_ROOM_CODE = "last_room_code"
    private const val KEY_LAST_ROOM_NAME = "last_room_name"

    const val MAX_ROOM_PARTICIPANTS = 25L
    const val MUSIC_SYNC_DEBOUNCE_MS = 15_000L
    const val STALE_PARTICIPANT_MS = 3L * 60L * 60L * 1000L
    const val REACTION_DISPLAY_MS = 4_000L
    const val REACTION_COOLDOWN_MS = 5_000L

    private val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _roomState = MutableStateFlow(CoStudyRoomState())
    val roomState: StateFlow<CoStudyRoomState> = _roomState.asStateFlow()

    private val _shareMyMusicEnabled = MutableStateFlow(true)
    val shareMyMusicEnabled: StateFlow<Boolean> = _shareMyMusicEnabled.asStateFlow()

    private val _keepScreenOnEnabled = MutableStateFlow(true)
    val keepScreenOnEnabled: StateFlow<Boolean> = _keepScreenOnEnabled.asStateFlow()

    private val _selectedSubject = MutableStateFlow("Matematik")
    val selectedSubject: StateFlow<String> = _selectedSubject.asStateFlow()

    private var roomDocListener: ListenerRegistration? = null
    private var participantsListener: ListenerRegistration? = null

    @Volatile
    private var lastSyncedFingerprint: String = ""

    @Volatile
    private var lastSyncedAtMillis: Long = 0L

    @Volatile
    private var lastReactionSentAtMillis: Long = 0L

    @Volatile
    private var prefsLoaded = false

    // ── Pure-JVM Testable Helpers ────────────────────────────────────────────

    fun normalizeRoomCode(raw: String): String {
        return raw.uppercase(Locale.ROOT)
            .replace(Regex("[^A-Z0-9]"), "")
            .take(8)
    }

    fun generateRoomCode(): String {
        val sb = StringBuilder(6)
        repeat(6) {
            sb.append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
        }
        return sb.toString()
    }

    fun roomDocId(roomCode: String): String = "costudy_${normalizeRoomCode(roomCode)}"

    fun deskDocId(uid: String): String = "desk_${uid.trim()}"

    fun buildMusicInfoFromHub(
        playback: MusicPlaybackState,
        zenSound: ZenSound,
        zenPlaying: Boolean,
        shareEnabled: Boolean
    ): CoStudyMusicInfo {
        if (!shareEnabled) return CoStudyMusicInfo()

        if (playback.hasActiveSession && playback.isPlaying && playback.title.isNotBlank()) {
            val isZen = playback.sourceKind == MusicSourceKind.ZEN_AUDIO
            return CoStudyMusicInfo(
                title = playback.title.trim().take(72),
                artist = playback.artist.trim().take(56),
                sourceKind = playback.sourceKind.name,
                sourceLabel = playback.sourceLabel.ifBlank {
                    if (isZen) "Shark Zen" else "Müzik"
                }.take(28),
                sourcePackage = playback.sourcePackage.trim().take(64),
                zenSoundId = if (isZen) zenSound.id else "",
                isPlaying = true
            )
        }

        if (zenPlaying && zenSound != ZenSound.NONE) {
            return CoStudyMusicInfo(
                title = zenSound.displayName,
                artist = "SharkMix Ortam Sesi",
                sourceKind = MusicSourceKind.ZEN_AUDIO.name,
                sourceLabel = "Shark Zen",
                sourcePackage = "",
                zenSoundId = zenSound.id,
                isPlaying = true
            )
        }

        return CoStudyMusicInfo()
    }

    fun buildPresenceFingerprint(
        subject: String,
        isFocusing: Boolean,
        timerModeLabel: String,
        music: CoStudyMusicInfo,
        showMusic: Boolean
    ): String {
        return listOf(
            subject.trim(),
            isFocusing.toString(),
            timerModeLabel.trim(),
            showMusic.toString(),
            music.isVisible.toString(),
            music.title.trim(),
            music.artist.trim(),
            music.sourceLabel.trim(),
            music.zenSoundId.trim()
        ).joinToString("|")
    }

    fun shouldThrottlePresenceWrite(
        lastWriteMs: Long,
        nowMs: Long,
        isUrgentStateChange: Boolean
    ): Boolean {
        if (isUrgentStateChange || lastWriteMs <= 0L) return false
        return (nowMs - lastWriteMs) in 0L until MUSIC_SYNC_DEBOUNCE_MS
    }

    fun remainingMusicThrottleMs(nowMs: Long = System.currentTimeMillis()): Long {
        if (lastSyncedAtMillis <= 0L) return 0L
        val elapsed = nowMs - lastSyncedAtMillis
        return (MUSIC_SYNC_DEBOUNCE_MS - elapsed).coerceAtLeast(0L)
    }

    fun filterAndSortParticipants(
        raw: List<CoStudyParticipant>,
        nowMillis: Long = System.currentTimeMillis(),
        staleThresholdMs: Long = STALE_PARTICIPANT_MS
    ): List<CoStudyParticipant> {
        return raw
            .filter { p ->
                p.uid.isNotBlank() &&
                    (p.lastUpdatedMillis <= 0L || (nowMillis - p.lastUpdatedMillis) <= staleThresholdMs)
            }
            .sortedWith(
                compareByDescending<CoStudyParticipant> { it.isFocusing }
                    .thenByDescending { it.liveElapsedSeconds(nowMillis) }
                    .thenBy { it.displayName.lowercase(Locale("tr")) }
            )
    }

    fun buildMusicSearchUri(music: CoStudyMusicInfo): String {
        val query = listOf(music.title.trim(), music.artist.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { return "" }
        val encoded = URLEncoder.encode(query, "UTF-8")
        return when {
            music.sourcePackage.contains("spotify", ignoreCase = true) ||
                music.sourceLabel.contains("spotify", ignoreCase = true) ->
                "https://open.spotify.com/search/$encoded"
            music.sourcePackage.contains("youtube", ignoreCase = true) ||
                music.sourceLabel.contains("youtube", ignoreCase = true) ->
                "https://music.youtube.com/search?q=$encoded"
            else ->
                "https://open.spotify.com/search/$encoded"
        }
    }

    fun formatClockSeconds(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val h = safe / 3600L
        val m = (safe % 3600L) / 60L
        val s = safe % 60L
        return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    // ── Preferences & Local State ────────────────────────────────────────────

    fun ensurePrefsLoaded(context: Context) {
        if (prefsLoaded) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _shareMyMusicEnabled.value = sp.getBoolean(KEY_SHARE_MUSIC, true)
        _keepScreenOnEnabled.value = sp.getBoolean(KEY_KEEP_SCREEN_ON, true)
        _selectedSubject.value = sp.getString(KEY_SELECTED_SUBJECT, "Matematik")
            ?.takeIf { it.isNotBlank() } ?: "Matematik"
        prefsLoaded = true
    }

    fun getLastRoomHint(context: Context): Pair<String, String>? {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val code = sp.getString(KEY_LAST_ROOM_CODE, "").orEmpty()
        val name = sp.getString(KEY_LAST_ROOM_NAME, "").orEmpty()
        return if (code.length >= 4) code to name.ifBlank { "Oda $code" } else null
    }

    fun setShareMyMusic(context: Context, enabled: Boolean) {
        ensurePrefsLoaded(context)
        _shareMyMusicEnabled.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SHARE_MUSIC, enabled).apply()
        if (_roomState.value.isJoined) {
            syncMyDeskPresence(context, isUrgentStateChange = true)
        }
    }

    fun setKeepScreenOn(context: Context, enabled: Boolean) {
        ensurePrefsLoaded(context)
        _keepScreenOnEnabled.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
    }

    fun setSelectedSubject(context: Context, subject: String) {
        ensurePrefsLoaded(context)
        val clean = subject.trim().take(40).ifBlank { "Genel" }
        _selectedSubject.value = clean
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_SELECTED_SUBJECT, clean).apply()
        if (_roomState.value.isJoined) {
            syncMyDeskPresence(context, isUrgentStateChange = true)
        }
    }

    fun clearStatusMessage() {
        _roomState.value = _roomState.value.copy(statusMessage = null, errorMessage = null)
    }

    // ── Room Lifecycle (Quota-Safe, Attached ONLY While Screen Is Open) ──────

    fun joinRoom(
        context: Context,
        rawCode: String,
        roomNameHint: String = "",
        createIfMissing: Boolean = true
    ) {
        val appCtx = context.applicationContext
        ensurePrefsLoaded(appCtx)
        val code = normalizeRoomCode(rawCode)
        if (code.length < 4) {
            _roomState.value = _roomState.value.copy(errorMessage = "Geçerli bir oda kodu gir (en az 4 karakter).")
            return
        }

        val user = GoogleServicesHelper.getCurrentUser(context = appCtx)
        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
        if (user == null || db == null) {
            _roomState.value = _roomState.value.copy(errorMessage = "Birlikte Çalış Odası için giriş yapman gerekiyor.")
            return
        }

        detachListenersOnly()
        lastSyncedFingerprint = ""
        lastSyncedAtMillis = 0L

        val displayName = resolveMyDisplayName(appCtx)
        val cleanRoomName = roomNameHint.trim().take(48).ifBlank { "Odak Odası $code" }

        _roomState.value = CoStudyRoomState(
            roomCode = code,
            roomName = cleanRoomName,
            hostUid = user.uid,
            hostName = displayName,
            isJoined = true,
            isConnecting = true
        )

        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_LAST_ROOM_CODE, code)
            .putString(KEY_LAST_ROOM_NAME, cleanRoomName)
            .apply()

        val roomRef = db.collection("league_chats").document(roomDocId(code))

        scope.launch {
            try {
                val existing = runCatching { roomRef.get().await() }.getOrNull()
                if (existing == null || !existing.exists()) {
                    if (!createIfMissing) {
                        _roomState.value = CoStudyRoomState(
                            errorMessage = "$code kodlu aktif oda bulunamadı. İstersen yeni oda kurabilirsin."
                        )
                        return@launch
                    }
                    val roomPayload = hashMapOf<String, Any>(
                        "roomType" to "CO_STUDY",
                        "roomCode" to code,
                        "roomName" to cleanRoomName,
                        "hostUid" to user.uid,
                        "hostName" to displayName,
                        "pomodoroPreset" to CoStudyPomodoroPreset.FREE.id,
                        "pomodoroPhase" to "IDLE",
                        "pomodoroStartedAtMillis" to 0L,
                        "pomodoroDurationSec" to 0,
                        "updatedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    roomRef.set(roomPayload, SetOptions.merge()).await()
                }

                // Attach room metadata listener (1 document)
                roomDocListener = roomRef.addSnapshotListener { snap, error ->
                    if (error != null || snap == null || !snap.exists()) return@addSnapshotListener
                    val preset = CoStudyPomodoroPreset.fromId(snap.getString("pomodoroPreset"))
                    _roomState.value = _roomState.value.copy(
                        roomCode = snap.getString("roomCode")?.takeIf { it.isNotBlank() } ?: code,
                        roomName = snap.getString("roomName")?.takeIf { it.isNotBlank() } ?: cleanRoomName,
                        hostUid = snap.getString("hostUid").orEmpty(),
                        hostName = snap.getString("hostName").orEmpty(),
                        pomodoroPreset = preset,
                        pomodoroPhase = snap.getString("pomodoroPhase") ?: "IDLE",
                        pomodoroStartedAtMillis = snap.getLong("pomodoroStartedAtMillis") ?: 0L,
                        pomodoroDurationSec = (snap.getLong("pomodoroDurationSec") ?: 0L).toInt(),
                        lastReactionId = snap.getString("lastReactionId").orEmpty(),
                        lastReactionEmoji = snap.getString("lastReactionEmoji").orEmpty(),
                        lastReactionLabel = snap.getString("lastReactionLabel").orEmpty(),
                        lastReactionFrom = snap.getString("lastReactionFrom").orEmpty(),
                        lastReactionAtMillis = snap.getLong("lastReactionAtMillis") ?: 0L,
                        isConnecting = false
                    )
                }

                // Attach bounded desk participants listener (max 25 docs, ZERO composite index needed)
                participantsListener = roomRef.collection("messages")
                    .limit(MAX_ROOM_PARTICIPANTS)
                    .addSnapshotListener { snap, error ->
                        if (error != null || snap == null) return@addSnapshotListener
                        val parsed = snap.documents.mapNotNull { doc ->
                            if (doc.getString("docKind") != "DESK_PRESENCE") return@mapNotNull null
                            if (doc.getBoolean("active") == false) return@mapNotNull null
                            val uid = doc.getString("senderUid")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            val musicInfo = CoStudyMusicInfo(
                                title = doc.getString("musicTitle").orEmpty(),
                                artist = doc.getString("musicArtist").orEmpty(),
                                sourceKind = doc.getString("musicSourceKind").orEmpty(),
                                sourceLabel = doc.getString("musicSourceLabel").orEmpty(),
                                sourcePackage = doc.getString("musicSourcePackage").orEmpty(),
                                zenSoundId = doc.getString("musicZenSoundId").orEmpty(),
                                isPlaying = doc.getBoolean("musicIsPlaying") ?: false
                            )
                            CoStudyParticipant(
                                uid = uid,
                                displayName = doc.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Öğrenci",
                                avatarPresetId = doc.getString("avatarPresetId").orEmpty(),
                                avatarBase64 = doc.getString("avatarBase64").orEmpty(),
                                subject = doc.getString("subject")?.takeIf { it.isNotBlank() } ?: "Genel",
                                isFocusing = doc.getBoolean("isFocusing") ?: false,
                                focusStartedAtMillis = doc.getLong("focusStartedAtMillis") ?: 0L,
                                accumulatedFocusSec = doc.getLong("accumulatedFocusSec") ?: 0L,
                                timerModeLabel = doc.getString("timerModeLabel") ?: "Hazır",
                                music = musicInfo,
                                showMusic = doc.getBoolean("showMusic") ?: true,
                                lastUpdatedMillis = doc.getLong("lastUpdatedMillis") ?: 0L
                            )
                        }
                        val sorted = filterAndSortParticipants(parsed)
                        _roomState.value = _roomState.value.copy(
                            participants = sorted,
                            isConnecting = false
                        )
                    }

                // Publish our initial desk presence immediately
                syncMyDeskPresence(appCtx, isUrgentStateChange = true)
            } catch (e: Throwable) {
                Log.w(TAG, "joinRoom failed: ${e.message}")
                _roomState.value = CoStudyRoomState(
                    errorMessage = "Odaya bağlanılamadı: ${e.localizedMessage ?: "bağlantı hatası"}"
                )
            }
        }
    }

    fun leaveRoom(context: Context) {
        val appCtx = context.applicationContext
        val currentCode = _roomState.value.roomCode
        detachListenersOnly()
        lastSyncedFingerprint = ""
        lastSyncedAtMillis = 0L
        _roomState.value = CoStudyRoomState()

        if (currentCode.isBlank()) return
        val uid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid ?: return
        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return
        scope.launch {
            runCatching {
                db.collection("league_chats")
                    .document(roomDocId(currentCode))
                    .collection("messages")
                    .document(deskDocId(uid))
                    .delete()
                    .await()
            }
        }
    }

    private fun detachListenersOnly() {
        runCatching { roomDocListener?.remove() }
        runCatching { participantsListener?.remove() }
        roomDocListener = null
        participantsListener = null
    }

    // ── Live Subject & Music Presence Sync (Debounced + Deduped) ─────────────

    fun syncMyDeskPresence(
        context: Context,
        isUrgentStateChange: Boolean = false
    ) {
        val state = _roomState.value
        if (!state.isJoined || state.roomCode.isBlank()) return
        val appCtx = context.applicationContext
        ensurePrefsLoaded(appCtx)

        val uid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid ?: return
        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return

        val timer = FocusTimerService.timerStateFlow.value
        val isFocusing = timer.timerPhase == TimerPhase.FOCUSING && timer.currentMode != TimerMode.BREAK
        val isPaused = timer.timerPhase == TimerPhase.PAUSED && timer.currentMode != TimerMode.BREAK
        val rawActiveSubject = timer.activeSubject
            .takeIf { isFocusing || isPaused }
            ?.takeIf { it.isNotBlank() && !it.equals("Genel", ignoreCase = true) }
            ?: _selectedSubject.value.ifBlank { "Genel" }
        val cleanSubject = CoachingEngine.formatCleanLeagueSubject(rawActiveSubject).ifBlank { rawActiveSubject }

        val timerModeLabel = when {
            timer.timerPhase == TimerPhase.FOCUSING && timer.currentMode == TimerMode.BREAK -> "Mola"
            isFocusing && timer.currentMode == TimerMode.POMODORO -> "Pomodoro"
            isFocusing && timer.currentMode == TimerMode.BLOCK_90 -> "90 dk Blok"
            isFocusing -> "Odaklanıyor"
            isPaused -> "Duraklatıldı"
            else -> "Masada Hazır"
        }

        val shareMusic = _shareMyMusicEnabled.value
        val musicInfo = buildMusicInfoFromHub(
            playback = MusicPlayerHub.playbackState.value,
            zenSound = ZenAudioManager.currentSound.value,
            zenPlaying = ZenAudioManager.isPlaying.value,
            shareEnabled = shareMusic
        )

        val fingerprint = buildPresenceFingerprint(
            subject = cleanSubject,
            isFocusing = isFocusing,
            timerModeLabel = timerModeLabel,
            music = musicInfo,
            showMusic = shareMusic
        )
        val now = System.currentTimeMillis()
        if (!isUrgentStateChange && fingerprint == lastSyncedFingerprint) return
        if (shouldThrottlePresenceWrite(lastSyncedAtMillis, now, isUrgentStateChange)) return

        lastSyncedFingerprint = fingerprint
        lastSyncedAtMillis = now

        val elapsedSec = (timer.timeElapsedMillis / 1000L).coerceAtLeast(0L)
        val focusStartedAt = if (isFocusing) (now - (elapsedSec * 1000L)).coerceAtLeast(1L) else 0L
        val accumulatedSec = if (isFocusing) 0L else elapsedSec

        val displayName = resolveMyDisplayName(appCtx)
        val avatarPreset = AvatarHelper.getSavedAvatarPresetId(appCtx)
        val avatarBase64 = AvatarHelper.getSavedAvatarBase64(appCtx).take(12_000)

        val deskPayload = hashMapOf<String, Any>(
            "docKind" to "DESK_PRESENCE",
            "active" to true,
            "senderUid" to uid,
            "senderId" to uid,
            "displayName" to displayName,
            "avatarPresetId" to avatarPreset,
            "avatarBase64" to avatarBase64,
            "subject" to cleanSubject,
            "isFocusing" to isFocusing,
            "focusStartedAtMillis" to focusStartedAt,
            "accumulatedFocusSec" to accumulatedSec,
            "timerModeLabel" to timerModeLabel,
            "showMusic" to shareMusic,
            "musicIsPlaying" to musicInfo.isVisible,
            "musicTitle" to musicInfo.title,
            "musicArtist" to musicInfo.artist,
            "musicSourceKind" to musicInfo.sourceKind,
            "musicSourceLabel" to musicInfo.sourceLabel,
            "musicSourcePackage" to musicInfo.sourcePackage,
            "musicZenSoundId" to musicInfo.zenSoundId,
            "lastUpdatedMillis" to now
        )

        scope.launch {
            runCatching {
                db.collection("league_chats")
                    .document(roomDocId(state.roomCode))
                    .collection("messages")
                    .document(deskDocId(uid))
                    .set(deskPayload, SetOptions.merge())
                    .await()
            }.onFailure { e ->
                Log.w(TAG, "syncMyDeskPresence failed: ${e.message}")
            }
        }
    }

    // ── Shared Pomodoro & Silent Reactions ───────────────────────────────────

    fun applySharedPomodoroPreset(
        context: Context,
        preset: CoStudyPomodoroPreset,
        startImmediately: Boolean = preset != CoStudyPomodoroPreset.FREE,
        isBreakPhase: Boolean = false
    ) {
        val state = _roomState.value
        if (!state.isJoined || state.roomCode.isBlank()) return
        val db = GoogleServicesHelper.getFirebaseFirestore(context.applicationContext) ?: return
        val now = System.currentTimeMillis()
        val phase = when {
            preset == CoStudyPomodoroPreset.FREE || !startImmediately -> "IDLE"
            isBreakPhase -> "BREAK"
            else -> "FOCUS"
        }
        val durationSec = when (phase) {
            "FOCUS" -> preset.focusMinutes * 60
            "BREAK" -> preset.breakMinutes * 60
            else -> 0
        }

        scope.launch {
            runCatching {
                db.collection("league_chats")
                    .document(roomDocId(state.roomCode))
                    .set(
                        mapOf(
                            "pomodoroPreset" to preset.id,
                            "pomodoroPhase" to phase,
                            "pomodoroStartedAtMillis" to if (phase == "IDLE") 0L else now,
                            "pomodoroDurationSec" to durationSec,
                            "updatedAtMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                    .await()
            }.onFailure { e ->
                Log.w(TAG, "applySharedPomodoroPreset failed: ${e.message}")
            }
        }
    }

    fun sendReaction(context: Context, reaction: CoStudyReaction) {
        val state = _roomState.value
        if (!state.isJoined || state.roomCode.isBlank()) return
        val now = System.currentTimeMillis()
        if ((now - lastReactionSentAtMillis) < REACTION_COOLDOWN_MS) return
        lastReactionSentAtMillis = now

        val appCtx = context.applicationContext
        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return
        val displayName = resolveMyDisplayName(appCtx)

        scope.launch {
            runCatching {
                db.collection("league_chats")
                    .document(roomDocId(state.roomCode))
                    .set(
                        mapOf(
                            "lastReactionId" to "${reaction.id}_$now",
                            "lastReactionEmoji" to reaction.emoji,
                            "lastReactionLabel" to reaction.label,
                            "lastReactionFrom" to displayName,
                            "lastReactionAtMillis" to now,
                            "updatedAtMillis" to now
                        ),
                        SetOptions.merge()
                    )
                    .await()
            }.onFailure { e ->
                Log.w(TAG, "sendReaction failed: ${e.message}")
            }
        }
    }

    fun inviteFriendToCurrentRoom(
        context: Context,
        targetUid: String,
        targetName: String
    ) {
        val state = _roomState.value
        if (!state.isJoined || state.roomCode.isBlank() || targetUid.isBlank()) return
        val appCtx = context.applicationContext
        val myUid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid ?: return
        if (myUid == targetUid) return
        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return
        val myName = resolveMyDisplayName(appCtx)
        val now = System.currentTimeMillis()

        scope.launch {
            runCatching {
                val nudgeId = "costudy_${myUid}_${targetUid}_${state.roomCode}"
                db.collection("nudges").document(nudgeId)
                    .set(
                        mapOf(
                            "senderId" to myUid,
                            "receiverId" to targetUid,
                            "fromUid" to myUid,
                            "toUid" to targetUid,
                            "senderName" to myName,
                            "fromName" to myName,
                            "type" to "CO_STUDY_INVITE",
                            "groupId" to "COSTUDY:${state.roomCode}|${state.roomName}",
                            "roomCode" to state.roomCode,
                            "roomName" to state.roomName,
                            "message" to "$myName seni '${state.roomName}' (${state.roomCode}) Birlikte Çalış Odası'na çağırıyor!",
                            "seen" to false,
                            "status" to "pending",
                            "createdAtMillis" to now,
                            "timestamp" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                    .await()
                _roomState.value = _roomState.value.copy(
                    statusMessage = "$targetName odaya davet edildi! (${state.roomCode})"
                )
            }.onFailure { e ->
                _roomState.value = _roomState.value.copy(
                    errorMessage = "Davet gönderilemedi: ${e.localizedMessage ?: "hata"}"
                )
            }
        }
    }

    /**
     * One-tap "Eşlik Et":
     * - If the friend is playing an in-app Shark Zen sound, immediately starts the exact same ambient sound!
     * - If the friend is listening on Spotify / YouTube Music / external player, opens the track search cleanly.
     */
    fun openOrMatchFriendMusic(context: Context, music: CoStudyMusicInfo): String {
        if (!music.isVisible) return "Şu an çalan müzik yok."
        if (music.sourceKind == MusicSourceKind.ZEN_AUDIO.name && music.zenSoundId.isNotBlank()) {
            val zen = ZenSound.fromId(music.zenSoundId)
            if (zen != ZenSound.NONE) {
                ZenAudioManager.playSound(context.applicationContext, zen)
                return "${zen.displayName} ortam sesi başlatıldı 🎧"
            }
        }
        val uriStr = buildMusicSearchUri(music)
        if (uriStr.isBlank()) return "Parça araması açılamadı."
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "${music.title} açılıyor 🎵"
        }.getOrElse {
            "Müzik uygulaması açılamadı."
        }
    }

    private fun resolveMyDisplayName(context: Context): String {
        val prefName = runCatching { UserPreferences.getInstance(context).studentName }.getOrNull()
            ?.trim()?.takeIf { it.length >= 2 }
        if (prefName != null) return prefName
        val user = GoogleServicesHelper.getCurrentUser(context = context)
        return user?.displayName?.trim()?.takeIf { it.length >= 2 }
            ?: user?.email?.substringBefore("@")?.trim()?.takeIf { it.length >= 2 }
            ?: "Shark Öğrencisi"
    }
}
