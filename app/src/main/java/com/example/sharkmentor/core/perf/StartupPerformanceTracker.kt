package com.example.sharkmentor.core.perf

import android.os.Process
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Soğuk açılış süresi: süreç başlangıcı → ilk Compose karesi. Disk G/Ç yapmaz. */
object StartupPerformanceTracker {
    private val _coldStartMs = MutableStateFlow<Long?>(null)
    val coldStartMs: StateFlow<Long?> = _coldStartMs.asStateFlow()

    fun markFirstFrame() {
        if (_coldStartMs.value != null) return
        val elapsed = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
        _coldStartMs.value = elapsed.coerceAtLeast(0L)
    }
}
