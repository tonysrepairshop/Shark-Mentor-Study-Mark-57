package com.example.sharkmentor.core.timer

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast

/**
 * Mark 91 Wave 5 (Phase 4.4) — State-Preserving Focus Do-Not-Disturb Controller.
 *
 * Saves the user's prior interruption filter before enabling Focus DND and only
 * restores it when SharkMentor itself activated DND — never overriding a user's
 * manually enabled personal Do-Not-Disturb session.
 */
class DndManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isDndPermissionGranted(): Boolean {
        return runCatching { notificationManager.isNotificationPolicyAccessGranted }.getOrDefault(false)
    }

    fun requestDndPermission() {
        runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            appContext.startActivity(intent)
            Toast.makeText(
                appContext,
                "Odak sırasında bildirimleri sessize almak için Rahatsız Etme iznini açın.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun enableFocusDnd(isDeepBlock90: Boolean = false) {
        runCatching {
            if (!isDndPermissionGranted()) return
            val currentFilter = notificationManager.currentInterruptionFilter
            val targetFilter = if (isDeepBlock90) {
                NotificationManager.INTERRUPTION_FILTER_ALARMS
            } else {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            }
            val alreadyOwned = prefs.getBoolean(KEY_DND_OWNED, false)
            if (!alreadyOwned) {
                // If user already manually turned on a DND filter (not ALL), respect their manual DND
                if (currentFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                    currentFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
                ) {
                    return
                }
                prefs.edit()
                    .putInt(KEY_PREV_FILTER, currentFilter)
                    .putBoolean(KEY_DND_OWNED, true)
                    .apply()
            }
            notificationManager.setInterruptionFilter(targetFilter)
        }
    }

    fun enableDeepFocusDnd() {
        enableFocusDnd(isDeepBlock90 = true)
    }

    fun disableDnd() {
        runCatching {
            val owned = prefs.getBoolean(KEY_DND_OWNED, false)
            if (!owned) return
            val restoreFilter = prefs.getInt(KEY_PREV_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
            prefs.edit().putBoolean(KEY_DND_OWNED, false).apply()
            if (isDndPermissionGranted()) {
                notificationManager.setInterruptionFilter(restoreFilter)
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "shark_focus_dnd_state"
        private const val KEY_DND_OWNED = "dnd_owned_by_focus"
        private const val KEY_PREV_FILTER = "prev_interruption_filter"
    }
}
