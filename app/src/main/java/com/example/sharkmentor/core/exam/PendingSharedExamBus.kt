package com.example.sharkmentor.core.exam

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SharedExamAttachment(
    val uri: Uri,
    val mimeType: String,
    val sharedText: String? = null,
    val receivedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Mark 90 Android Share-Menu (`ACTION_SEND`) Bus for Okulizyon PDFs & Scorecard Screenshots.
 */
object PendingSharedExamBus {
    private val _pendingAttachment = MutableStateFlow<SharedExamAttachment?>(null)
    val pendingAttachment: StateFlow<SharedExamAttachment?> = _pendingAttachment.asStateFlow()

    fun post(uri: Uri, mimeType: String, sharedText: String? = null) {
        _pendingAttachment.value = SharedExamAttachment(uri = uri, mimeType = mimeType, sharedText = sharedText)
    }

    fun consume(): SharedExamAttachment? {
        val current = _pendingAttachment.value
        _pendingAttachment.value = null
        return current
    }
}
