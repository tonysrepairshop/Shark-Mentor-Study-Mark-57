package com.example.sharkmentor.core.time

import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Cihaz saati elle değiştirilse bile Lig ve Sohbet Odak Kilidi'nin doğru zamanı kullanması için
 * sunucu saatinden türetilen monoton bir ofset tutar.
 *
 * `serverOffsetMs = serverEpoch - monotonicNow` ; `nowMillis = monotonicNow + serverOffsetMs`.
 * Monoton saat (`System.nanoTime`) elle ayar değişikliklerinden etkilenmez.
 */
object ServerTimeAuthority {

    @Volatile private var serverOffsetMs: Long? = null
    @Volatile private var lastSyncMonotonicMs: Long = 0L

    private fun monotonicMs(): Long = System.nanoTime() / 1_000_000L

    /** Saf hesaplama — birim testleri için. */
    fun computeNow(serverOffsetMs: Long?, monotonicNowMs: Long, deviceWallMs: Long): Long =
        if (serverOffsetMs == null) deviceWallMs else monotonicNowMs + serverOffsetMs

    fun hasSynced(): Boolean = serverOffsetMs != null

    fun nowMillis(): Long = computeNow(serverOffsetMs, monotonicMs(), System.currentTimeMillis())

    /** Cihaz saatinin sunucudan sapması (ms). Senkron yoksa 0. */
    fun deviceSkewMillis(): Long = serverOffsetMs?.let { System.currentTimeMillis() - nowMillis() } ?: 0L

    fun recordServerEpoch(serverEpochMs: Long, monotonicNowMs: Long = monotonicMs()) {
        if (serverEpochMs <= 0L) return
        serverOffsetMs = serverEpochMs - monotonicNowMs
        lastSyncMonotonicMs = monotonicNowMs
    }

    fun resetForTest() {
        serverOffsetMs = null
        lastSyncMonotonicMs = 0L
    }

    fun isStale(maxAgeMs: Long = 30L * 60L * 1_000L): Boolean =
        serverOffsetMs == null || (monotonicMs() - lastSyncMonotonicMs) > maxAgeMs

    /** HTTPS `Date` başlığından senkronize eder (arka plan iş parçacığında çağrılmalı). */
    fun syncFromHttpsDateHeader(): Boolean = runCatching {
        val conn = URL("https://firestore.googleapis.com/").openConnection() as HttpURLConnection
        conn.requestMethod = "HEAD"
        conn.connectTimeout = 4_000
        conn.readTimeout = 4_000
        val t0 = monotonicMs()
        conn.connect()
        val header = conn.getHeaderField("Date")
        val t1 = monotonicMs()
        conn.disconnect()
        if (header.isNullOrBlank()) return@runCatching false
        val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("GMT")
        val serverMs = fmt.parse(header)?.time ?: return@runCatching false
        // Yarım gidiş-dönüş süresini telafi et.
        recordServerEpoch(serverMs + (t1 - t0) / 2L, t1)
        true
    }.getOrDefault(false)
}
