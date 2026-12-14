package com.example.sharkmentor.service.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.sharkmentor.MainActivity
import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase

/**
 * Mark 91 Wave 5 (Phase 4.3) — Android Quick Settings Tile ("Odak Sayacı").
 *
 * Allows 1-tap focus start or returning to an active focus session directly from
 * the Android system Quick Settings shade.
 */
class SharkFocusTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileUi()
    }

    override fun onClick() {
        super.onClick()
        val state = FocusTimerService.timerStateFlow.value
        val isActive = state.timerPhase == TimerPhase.FOCUSING || state.timerPhase == TimerPhase.PAUSED
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_SHORTCUT_START_FOCUS
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_TARGET_ROUTE", "home")
            if (!isActive) {
                putExtra("EXTRA_START_FOCUS", true)
            }
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = PendingIntent.getActivity(
                    this,
                    4041,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                startActivityAndCollapse(pi)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(launchIntent)
            }
        }
    }

    private fun syncTileUi() {
        val tile = qsTile ?: return
        val state = FocusTimerService.timerStateFlow.value
        val isWorking = (state.timerPhase == TimerPhase.FOCUSING || state.timerPhase == TimerPhase.PAUSED) &&
            state.currentMode != TimerMode.BREAK

        if (isWorking) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = if (state.timerPhase == TimerPhase.PAUSED) "Odak Duraklatıldı" else "Odakta"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val mins = (state.displayMillis / 60_000L).coerceAtLeast(0L)
                val subj = state.activeSubject.takeIf { it.isNotBlank() } ?: state.currentMode.displayName
                tile.subtitle = "$subj · ${mins}dk"
            }
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "Odak Başlat"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "SharkMentor"
            }
        }
        runCatching { tile.updateTile() }
    }

    companion object {
        fun requestListeningUpdate(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, SharkFocusTileService::class.java),
                )
            }
        }
    }
}
