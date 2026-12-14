package com.example.sharkmentor.core.util

import android.content.Context
import android.graphics.BitmapFactory
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Not görsellerindeki metni cihaz üzerinde (çevrimdışı) okuyup arama için dizinler.
 * Dizin: dosya adı → bulunan metin; `shark_note_image_ocr_index_v1` içinde saklanır.
 */
object NoteImageOcrIndexer {
    private const val PREFS = "shark_note_image_ocr_index_v1"
    private const val KEY = "index"
    private val IMAGE_NAME_REGEX = Regex("""note_img_[0-9a-fA-F\-]+\.jpg""")

    private val index = ConcurrentHashMap<String, String>()
    @Volatile private var loaded = false

    private val _version = MutableStateFlow(0)
    /** Dizin her güncellendiğinde artar; aramanın yeniden hesaplanması için. */
    val version: StateFlow<Int> = _version.asStateFlow()

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            runCatching {
                val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(KEY, null)
                if (!raw.isNullOrBlank()) {
                    val obj = JSONObject(raw)
                    obj.keys().forEach { index[it] = obj.optString(it) }
                }
            }
            loaded = true
            _version.value = _version.value + 1
        }
    }

    private fun persist(context: Context) {
        val obj = JSONObject()
        index.forEach { (k, v) -> obj.put(k, v) }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, obj.toString()).apply()
    }

    fun imageNamesIn(content: String): List<String> =
        IMAGE_NAME_REGEX.findAll(content).map { it.value }.distinct().toList()

    /** Saf eşleştirme: not içeriğinde geçen görsellerin OCR metni sorguyu içeriyor mu. */
    fun contentImagesMatch(content: String, query: String, snapshot: Map<String, String> = index): Boolean {
        val q = query.trim()
        if (q.isBlank()) return false
        return imageNamesIn(content).any { name ->
            snapshot[name]?.contains(q, ignoreCase = true) == true
        }
    }

    /** Henüz dizinlenmemiş not görsellerini arka planda okur. */
    suspend fun indexPending(context: Context) = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        val dir = File(context.applicationContext.filesDir, "note_images")
        val files = dir.listFiles { f -> f.isFile && !index.containsKey(f.name) }.orEmpty()
        if (files.isEmpty()) return@withContext
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            var changed = false
            for (file in files) {
                val text = runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching ""
                    try {
                        Tasks.await(recognizer.process(InputImage.fromBitmap(bmp, 0))).text
                    } finally {
                        bmp.recycle()
                    }
                }.getOrDefault("")
                index[file.name] = text
                changed = true
            }
            if (changed) {
                persist(context)
                _version.value = _version.value + 1
            }
        } finally {
            recognizer.close()
        }
    }
}
