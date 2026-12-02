package com.example.sharkmentor.core.bridge

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder

/**
 * Lightweight signature-protected bound keep-alive service for trusted companion apps.
 *
 * When a foreground companion app holds a `BIND_AUTO_CREATE` binding to this service,
 * Android elevates this process out of the Cached App Freezer so live bridge queries and
 * remote commands stay responsive without any foreground notification or background wake lock.
 * When the companion app leaves the foreground, it unbinds immediately so normal OS power
 * management resumes.
 */
class StudyCompanionBridgeService : Service() {

    private val localBinder = object : Binder() {}

    override fun onBind(intent: Intent?): IBinder = localBinder

    override fun onUnbind(intent: Intent?): Boolean = false
}
