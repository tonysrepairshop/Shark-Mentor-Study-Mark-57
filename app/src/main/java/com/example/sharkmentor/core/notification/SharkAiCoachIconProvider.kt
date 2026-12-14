package com.example.sharkmentor.core.notification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.sharkmentor.R

/**
 * Cached provider for the Shark AI Coach studio emblem used across all AI Coach
 * notifications (`setLargeIcon`) so every nudge, weekly check-in, and AI completion
 * carries a consistent, calm, encouraging visual identity.
 */
object SharkAiCoachIconProvider {
    @Volatile
    private var cachedBitmap: Bitmap? = null

    fun getLargeIcon(context: Context): Bitmap? {
        val current = cachedBitmap
        if (current != null && !current.isRecycled) return current
        return synchronized(this) {
            val recheck = cachedBitmap
            if (recheck != null && !recheck.isRecycled) {
                recheck
            } else {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                    BitmapFactory.decodeResource(
                        context.applicationContext.resources,
                        R.drawable.ic_shark_ai_coach,
                        opts,
                    )
                }.getOrNull().also { cachedBitmap = it }
            }
        }
    }
}
