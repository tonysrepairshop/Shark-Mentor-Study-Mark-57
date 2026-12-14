package com.example.sharkmentor.core.crash

import android.content.Context
import com.example.sharkmentor.core.network.NetworkConnectivityMonitor
import com.example.sharkmentor.core.perf.StartupPerformanceTracker
import com.google.firebase.crashlytics.FirebaseCrashlytics

/** Crashlytics sarmalayıcı; çökme öncesi tema, açılış süresi ve bağlantı durumunu ekler. */
object SharkCrashReporter {
    private const val PREFS = "shark_crash_meta"

    fun install(context: Context, paletteName: () -> String) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val crashlytics = FirebaseCrashlytics.getInstance()
                crashlytics.setCustomKey("palette", paletteName())
                crashlytics.setCustomKey("cold_start_ms", StartupPerformanceTracker.coldStartMs.value ?: -1L)
                crashlytics.setCustomKey("is_online", NetworkConnectivityMonitor.isOnline.value)
            }
            runCatching {
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong("last_crash_at", System.currentTimeMillis())
                    .putString("last_crash_type", error.javaClass.simpleName)
                    .commit()
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun breadcrumb(message: String) {
        runCatching { FirebaseCrashlytics.getInstance().log(message) }
    }
}
