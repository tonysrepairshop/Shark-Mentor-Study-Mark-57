package com.example.sharkmentor.core.util

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.sharkmentor.ui.screens.notes.NoteImageTagCodec
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Mark 91 Wave 4 — Cross-Device Firebase Storage Sync Engine for Note Images.
 *
 * Syncs compressed app-private note images (`filesDir/note_images/note_img_<uuid>.jpg`) to
 * `users/{uid}/note_images/{fileName}` in Firebase Storage:
 * - Deduplicates uploads & downloads in-flight so zero bandwidth/quota is wasted.
 * - Remaps cross-device absolute paths cleanly by portable filename.
 * - Never crashes offline; retries automatically on subsequent opens/saves.
 */
object NoteImageCloudSync {

    private const val TAG = "NoteImageCloudSync"
    const val NOTE_IMAGES_DIR_NAME = "note_images"

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val uploadedKeys = ConcurrentHashMap.newKeySet<String>()
    private val inFlightDownloads = ConcurrentHashMap.newKeySet<String>()

    fun noteImagesDir(context: Context): File =
        File(context.applicationContext.filesDir, NOTE_IMAGES_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun resolveLocalFile(context: Context, rawPathOrName: String): File {
        val trimmed = rawPathOrName.trim()
        val direct = File(trimmed)
        if (direct.exists() && direct.length() > 0L) return direct
        val fileName = NoteImageTagCodec.extractFileName(trimmed)
        return File(noteImagesDir(context), fileName)
    }

    private fun resolveAuthenticatedUid(context: Context): String? = runCatching {
        val user = FirebaseAuth.getInstance().currentUser
            ?: GoogleServicesHelper.getFirebaseAuth(context.applicationContext)?.currentUser
        user?.takeUnless { it.isAnonymous }?.uid
    }.getOrNull()

    fun uploadNoteImageAsync(context: Context, localFilePath: String) {
        val appCtx = context.applicationContext
        syncScope.launch {
            uploadNoteImageSuspending(appCtx, localFilePath)
        }
    }

    fun uploadAllReferencedNoteImagesAsync(context: Context, noteContent: String) {
        if (!noteContent.contains("[NOTE_IMG:")) return
        val appCtx = context.applicationContext
        val paths = NoteImageTagCodec.extractAllImagePaths(noteContent, requireFileExists = false)
        if (paths.isEmpty()) return
        syncScope.launch {
            paths.forEach { path ->
                uploadNoteImageSuspending(appCtx, path)
            }
        }
    }

    suspend fun uploadNoteImageSuspending(context: Context, rawPathOrName: String): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val uid = resolveAuthenticatedUid(appCtx) ?: return@withContext false
        val storage = GoogleServicesHelper.getFirebaseStorage(appCtx) ?: return@withContext false
        val file = resolveLocalFile(appCtx, rawPathOrName)
        if (!file.exists() || file.length() <= 0L) return@withContext false

        val fileName = file.name
        val cacheKey = "${uid}_$fileName"
        if (uploadedKeys.contains(cacheKey)) return@withContext true

        runCatching {
            val ref = storage.reference.child("users/$uid/$NOTE_IMAGES_DIR_NAME/$fileName")
            ref.putFile(Uri.fromFile(file)).await()
            uploadedKeys.add(cacheKey)
            true
        }.getOrElse { e ->
            Log.w(TAG, "Note image upload deferred (offline/error) for $fileName: ${e.message}")
            false
        }
    }

    /**
     * Ensures the note image referenced by [rawPathOrName] exists locally on this device.
     * If missing locally (e.g. synced from another device), downloads from Firebase Storage
     * into `filesDir/note_images/{fileName}` and returns the local path.
     */
    suspend fun ensureNoteImageDownloaded(context: Context, rawPathOrName: String): String? = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val localFile = resolveLocalFile(appCtx, rawPathOrName)
        if (localFile.exists() && localFile.length() > 0L) {
            return@withContext localFile.absolutePath
        }

        val uid = resolveAuthenticatedUid(appCtx) ?: return@withContext null
        val storage = GoogleServicesHelper.getFirebaseStorage(appCtx) ?: return@withContext null
        val fileName = localFile.name
        if (fileName.isBlank()) return@withContext null

        val flightKey = "${uid}_$fileName"
        if (!inFlightDownloads.add(flightKey)) {
            return@withContext if (localFile.exists() && localFile.length() > 0L) localFile.absolutePath else null
        }

        try {
            val tmpFile = File(noteImagesDir(appCtx), "$fileName.part")
            val ref = storage.reference.child("users/$uid/$NOTE_IMAGES_DIR_NAME/$fileName")
            ref.getFile(tmpFile).await()
            if (tmpFile.exists() && tmpFile.length() > 0L) {
                if (localFile.exists()) localFile.delete()
                if (tmpFile.renameTo(localFile)) {
                    uploadedKeys.add(flightKey)
                    localFile.absolutePath
                } else {
                    tmpFile.copyTo(localFile, overwrite = true)
                    tmpFile.delete()
                    uploadedKeys.add(flightKey)
                    localFile.absolutePath
                }
            } else {
                tmpFile.delete()
                null
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Note image download unavailable for $fileName: ${e.message}")
            null
        } finally {
            inFlightDownloads.remove(flightKey)
        }
    }

    fun deleteRemoteNoteImageAsync(context: Context, rawPathOrName: String) {
        val appCtx = context.applicationContext
        val fileName = NoteImageTagCodec.extractFileName(rawPathOrName)
        if (fileName.isBlank()) return
        syncScope.launch {
            val uid = resolveAuthenticatedUid(appCtx) ?: return@launch
            val storage = GoogleServicesHelper.getFirebaseStorage(appCtx) ?: return@launch
            uploadedKeys.remove("${uid}_$fileName")
            runCatching {
                storage.reference.child("users/$uid/$NOTE_IMAGES_DIR_NAME/$fileName").delete().await()
            }.onFailure { e ->
                Log.w(TAG, "Remote note image delete skipped for $fileName: ${e.message}")
            }
        }
    }
}
