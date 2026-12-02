package com.example.sharkmentor.core.bridge

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings

/**
 * Translucent, zero-animation, signature-protected wake gateway for trusted companion apps.
 *
 * - Default mode: clears OEM Deep Sleep / `FLAG_STOPPED` state when the OS has frozen Study
 *   before the companion app opens, then finishes immediately without disturbing the foreground UI.
 * - Battery settings mode (`EXTRA_OPEN_BATTERY_SETTINGS = true`): opens Android's
 *   Unrestricted Battery Optimization prompt for this package so OEMs stop force-sleeping Study.
 */
class StudyCompanionWakeActivity : Activity() {

    @SuppressLint("BatteryLife")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val openBattery = intent?.getBooleanExtra(
            StudyCompanionBridgeProtocol.EXTRA_OPEN_BATTERY_SETTINGS,
            false
        ) == true

        if (openBattery) {
            val pm = getSystemService(POWER_SERVICE) as? PowerManager
            val alreadyIgnoring = runCatching {
                pm?.isIgnoringBatteryOptimizations(packageName) == true
            }.getOrDefault(false)

            if (!alreadyIgnoring) {
                val requested = runCatching {
                    val reqIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(reqIntent)
                    true
                }.getOrDefault(false)

                if (!requested) {
                    runCatching {
                        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:$packageName")
                        }
                        startActivity(details)
                    }
                }
            } else {
                runCatching {
                    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(details)
                }
            }
        }

        finish()
        disableTransitionAnimation()
    }

    override fun finish() {
        super.finish()
        disableTransitionAnimation()
    }

    private fun disableTransitionAnimation() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
                overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
            } else {
                @Suppress("DEPRECATION")
                overridePendingTransition(0, 0)
            }
        }
    }
}
