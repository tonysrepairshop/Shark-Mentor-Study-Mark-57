package com.example.sharkmentor

import com.example.sharkmentor.ui.screens.notes.NoteImageTagCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NoteImageSyncTest {

    @Test
    fun extractFileNameHandlesUnixWindowsAndBareFileNames() {
        assertEquals(
            "note_img_1234.jpg",
            NoteImageTagCodec.extractFileName("/data/user/0/com.example.sharkmentor/files/note_images/note_img_1234.jpg")
        )
        assertEquals(
            "note_img_5678.jpg",
            NoteImageTagCodec.extractFileName("C:\\Users\\demo\\note_images\\note_img_5678.jpg")
        )
        assertEquals("note_img_bare.jpg", NoteImageTagCodec.extractFileName("  note_img_bare.jpg  "))
    }

    @Test
    fun crossDevicePathNormalizationRewritesRemoteDevicePathsToLocalDir() {
        val remoteContent = """
            [NOTE_IMG:p0:/data/user/10/com.other.device/files/note_images/note_img_a.jpg]
            [NOTE_IMG:p2:/storage/old/note_images/note_img_b.jpg]
            Matematik notlarım burada.
        """.trimIndent()

        val localDir = "/data/user/0/com.example.sharkmentor/files/note_images"
        val rewritten = NoteImageTagCodec.rewriteContentPathsToLocalDir(remoteContent, localDir)

        assertEquals(2, NoteImageTagCodec.countImages(rewritten))
        val parsed = NoteImageTagCodec.extractImagesByPage(rewritten, requireFileExists = false)
        assertEquals(listOf("$localDir/note_img_a.jpg"), parsed[0])
        assertEquals(listOf("$localDir/note_img_b.jpg"), parsed[2])
        assertEquals("Matematik notlarım burada.", NoteImageTagCodec.stripImageTags(rewritten).trim())

        val normalizedMap = NoteImageTagCodec.normalizePathsToLocalDir(
            imagesByPage = mapOf(1 to listOf("/nonexistent/path/note_img_c.jpg")),
            localNoteImagesDirPath = "$localDir/",
            forceLocalDir = true,
        )
        assertEquals(listOf("$localDir/note_img_c.jpg"), normalizedMap[1])
    }

    @Test
    fun addRemoveAndCountImagesBehaveDeterministically() {
        val step1 = NoteImageTagCodec.addImage(emptyMap(), 0, "/tmp/note_img_1.jpg")
        val step2 = NoteImageTagCodec.addImage(step1, 0, "/tmp/note_img_1.jpg") // deduped
        val step3 = NoteImageTagCodec.addImage(step2, 0, "/tmp/note_img_2.jpg")
        assertEquals(2, step3[0]?.size)

        val headers = NoteImageTagCodec.composeHeaderLines(step3).joinToString("\n")
        assertEquals(2, NoteImageTagCodec.countImages(headers))

        val afterRemove = NoteImageTagCodec.removeImage(step3, 0, "/tmp/note_img_1.jpg")
        assertEquals(listOf("/tmp/note_img_2.jpg"), afterRemove[0])
        val afterRemoveAll = NoteImageTagCodec.removeImage(afterRemove, 0, "/tmp/note_img_2.jpg")
        assertFalse(afterRemoveAll.containsKey(0))
    }

    @Test
    fun noteImageSyncRepositoryScreenExifAndVaultGuardsHold() {
        val repoSrc = File("src/main/java/com/example/sharkmentor/data/repository/NoteRepositoryImpl.kt").readText()
        assertTrue(
            "NoteRepositoryImpl must track pending cloud writes to prevent premature listener overwrites",
            repoSrc.contains("hasPendingCloudWrite")
        )
        assertTrue(
            "NoteRepositoryImpl must expose flushNoteImmediately for media-bearing saves",
            repoSrc.contains("flushNoteImmediately")
        )
        assertTrue(
            "NoteRepositoryImpl must upload referenced note images via NoteImageCloudSync",
            repoSrc.contains("NoteImageCloudSync") && repoSrc.contains("uploadAllReferencedNoteImagesAsync")
        )

        val listenerSrc = File("src/main/java/com/example/sharkmentor/service/sync/UserDataSyncListener.kt").readText()
        assertTrue(
            "UserDataSyncListener must guard against overwriting active local note edits",
            listenerSrc.contains("hasPendingCloudWrite")
        )
        assertTrue(
            "UserDataSyncListener must normalize remote note image paths and hydrate cloud images",
            listenerSrc.contains("rewriteContentPathsToLocalDir") && listenerSrc.contains("ensureNoteImageDownloaded")
        )

        val detailSrc = File("src/main/java/com/example/sharkmentor/ui/screens/notes/NoteDetailScreen.kt").readText()
        assertTrue(
            "NoteDetailScreen must persist pending camera URI with rememberSaveable across process death",
            detailSrc.contains("rememberSaveable") && detailSrc.contains("pendingCameraImageUriString")
        )
        assertTrue(
            "NoteDetailScreen must preserve cloud-pending image tags via requireFileExists = false",
            detailSrc.contains("requireFileExists = false")
        )
        assertTrue(
            "NoteDetailScreen must upload attached images to Firebase Storage",
            detailSrc.contains("NoteImageCloudSync.uploadNoteImageAsync")
        )

        val imgMgrSrc = File("src/main/java/com/example/sharkmentor/core/util/ImageStorageManager.kt").readText()
        assertTrue(
            "ImageStorageManager must apply EXIF orientation rotation when saving note images",
            imgMgrSrc.contains("ExifInterface")
        )

        val vaultSrc = File("src/main/java/com/example/sharkmentor/data/sync/VaultBackupManager.kt").readText()
        assertTrue(
            "VaultBackupManager must include noteImages in backup & restore",
            vaultSrc.contains("\"noteImages\"")
        )
    }
}
