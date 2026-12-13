package com.example.sharkmentor.data.focus

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FocusSessionManager(private val context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sharkmentor_focus_session", Context.MODE_PRIVATE)

    init {
        _isRunningFlow.value = computeActiveStateWithoutWrite()
    }

    companion object {
        private const val KEY_IS_FOCUS_ACTIVE = "is_focus_active"
        private const val KEY_SESSION_END_TIMESTAMP = "session_end_timestamp"
        private const val KEY_SELECTED_SUBJECT = "session_subject"

        private val _isRunningFlow = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()
    }

    val isRunning: Boolean
        get() = isSessionActivelyRunning()

    fun getActiveSubject(): String =
        prefs.getString(KEY_SELECTED_SUBJECT, "Genel") ?: "Genel"

    fun getRemainingMillis(): Long {
        val endTimestamp = prefs.getLong(KEY_SESSION_END_TIMESTAMP, 0L)
        return (endTimestamp - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun refreshActiveState(): Boolean = isSessionActivelyRunning()

    private fun computeActiveStateWithoutWrite(): Boolean {
        val isActive = prefs.getBoolean(KEY_IS_FOCUS_ACTIVE, false)
        val endTimestamp = prefs.getLong(KEY_SESSION_END_TIMESTAMP, 0L)
        return isActive && System.currentTimeMillis() < endTimestamp
    }

    fun startSession(durationMinutes: Int, subject: String = "Genel") {
        val safeMinutes = durationMinutes.coerceAtLeast(1)
        syncRemainingMillis(remainingMillis = safeMinutes * 60_000L, subject = subject)
    }

    /**
     * Synchronizes SharedPreferences end-timestamp and live presence with [FocusTimerService]
     * on start, resume, or countdown extend (+5 dk) without introducing wall-clock drift.
     */
    fun syncRemainingMillis(remainingMillis: Long, subject: String? = null) {
        val safeRemaining = remainingMillis.coerceAtLeast(60_000L)
        val endTimestamp = System.currentTimeMillis() + safeRemaining
        val resolvedSubject = subject?.trim()?.takeIf { it.isNotBlank() } ?: getActiveSubject()
        prefs.edit()
            .putBoolean(KEY_IS_FOCUS_ACTIVE, true)
            .putLong(KEY_SESSION_END_TIMESTAMP, endTimestamp)
            .putString(KEY_SELECTED_SUBJECT, resolvedSubject)
            .apply()
        _isRunningFlow.value = true

        // Routed through single deduplicated writer to avoid 3x students/{uid} writes per timer start
        runCatching {
            com.example.sharkmentor.core.coaching.CoachingEngine.updateLivePresenceOfflineFirst(
                context = context.applicationContext,
                isStudying = true,
                subject = resolvedSubject
            )
        }.onFailure { e ->
            Log.w("FocusSessionManager", "Failed to start presence sync: ${e.message}")
        }
    }

    /**
     * Marks focus inactive while paused so FocusChatLockOverlay and widgets never read a ticking
     * wall-clock endTimestamp during pause, while preserving the active subject for resume.
     */
    fun pauseSession() {
        prefs.edit()
            .putBoolean(KEY_IS_FOCUS_ACTIVE, false)
            .putLong(KEY_SESSION_END_TIMESTAMP, 0L)
            .apply()
        _isRunningFlow.value = false

        runCatching {
            com.example.sharkmentor.core.coaching.CoachingEngine.updateLivePresenceOfflineFirst(
                context = context.applicationContext,
                isStudying = false
            )
        }.onFailure { e ->
            Log.w("FocusSessionManager", "Failed to pause presence sync: ${e.message}")
        }
    }

    fun endSession() {
        prefs.edit()
            .putBoolean(KEY_IS_FOCUS_ACTIVE, false)
            .putLong(KEY_SESSION_END_TIMESTAMP, 0L)
            .apply()
        _isRunningFlow.value = false

        // Routed through single deduplicated writer to avoid 3x students/{uid} writes per timer stop
        runCatching {
            com.example.sharkmentor.core.coaching.CoachingEngine.updateLivePresenceOfflineFirst(
                context = context.applicationContext,
                isStudying = false
            )
        }.onFailure { e ->
            Log.w("FocusSessionManager", "Failed to stop presence sync: ${e.message}")
        }
    }

    fun isSessionActivelyRunning(): Boolean {
        val isActive = prefs.getBoolean(KEY_IS_FOCUS_ACTIVE, false)
        val endTimestamp = prefs.getLong(KEY_SESSION_END_TIMESTAMP, 0L)

        // Auto-expire if past the end timestamp
        return if (isActive && System.currentTimeMillis() < endTimestamp) {
            _isRunningFlow.value = true
            true
        } else {
            if (isActive) {
                endSession() // Clean up expired state
            } else {
                _isRunningFlow.value = false
            }
            false
        }
    }
}
