package com.example.sharkmentor.core.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

import com.example.sharkmentor.data.focus.FocusSessionManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || 
            intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            
            // After a device reboot FocusTimerService is never running; always clear any stale
            // pre-reboot focus flag instead of launching a restricted BOOT_COMPLETED foreground service.
            runCatching { FocusSessionManager(context).endSession() }

            // Always re-schedule background coaching & reminder workers after reboot
            runCatching {
                com.example.sharkmentor.worker.StreakReminderWorker.schedule(context.applicationContext)
            }
            runCatching {
                com.example.sharkmentor.worker.StudentDossierSyncWorker.schedule(context.applicationContext)
            }
            runCatching {
                com.example.sharkmentor.worker.WeeklyMasteryCheckInWorker.schedule(context.applicationContext)
            }
            runCatching {
                com.example.sharkmentor.worker.CoachAndErrorNudgeWorker.schedule(context.applicationContext)
            }
        }
    }
}
