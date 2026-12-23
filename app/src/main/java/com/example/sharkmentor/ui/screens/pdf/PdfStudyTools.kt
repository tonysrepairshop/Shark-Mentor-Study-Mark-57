package com.example.sharkmentor.ui.screens.pdf

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.ErrorQuestionEntity
import com.example.sharkmentor.ui.theme.AppleGroupedCard
import com.example.sharkmentor.ui.theme.AppleHairlineDivider
import com.example.sharkmentor.ui.theme.AppleSectionHeader
import com.example.sharkmentor.ui.theme.AppleSettingsNavRow
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** PDF başına sayfa işaretleri. */
object PdfStudyStore {
    private const val PREFS = "shark_pdf_study_marks_v1"

    fun bookmarks(context: Context, pdfId: String): Set<Int> =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(pdfId, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSortedSet()

    fun toggle(context: Context, pdfId: String, page: Int): Set<Int> {
        val current = bookmarks(context, pdfId).toMutableSet()
        if (!current.add(page)) current.remove(page)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(pdfId, current.map { it.toString() }.toSet())
            .apply()
        return current.toSortedSet()
    }

    /** Seçilen bölgeyi diske yazar ve Hata Bankası'na ekler. */
    suspend fun saveRegionToErrorBank(
        context: Context,
        bitmap: Bitmap,
        subject: String,
        topic: String
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val appCtx = context.applicationContext
            val dir = File(appCtx.filesDir, "error_crops").apply { mkdirs() }
            val file = File(dir, "pdf_region_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            SharkMentorDatabase.getDatabase(appCtx).errorQuestionDao().insertQuestion(
                ErrorQuestionEntity(
                    subject = subject,
                    questionImageUri = Uri.fromFile(file).toString(),
                    topic = topic.ifBlank { "Genel" }
                )
            )
            true
        }.getOrDefault(false)
    }
}

/** PDF seçenekleri içindeki sade "Çalışma" bölümü. */
@Composable
fun PdfStudySection(
    isCurrentPageBookmarked: Boolean,
    bookmarkedPages: List<Int>,
    onToggleBookmark: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onCreateNoteCard: () -> Unit,
    onStartRegionCrop: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AppleSectionHeader("ÇALIŞMA")
        AppleGroupedCard {
            AppleSettingsNavRow(
                icon = Icons.Default.Bookmark,
                title = if (isCurrentPageBookmarked) "Sayfa İşaretini Kaldır" else "Sayfayı İşaretle",
                onClick = onToggleBookmark,
                showChevron = false,
            )
            if (bookmarkedPages.isNotEmpty()) {
                AppleHairlineDivider()
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(bookmarkedPages) { page ->
                        Box(
                            modifier = Modifier
                                .clickable { onJumpToPage(page) }
                                .border(
                                    SharkDesignTokens.HairlineWidth,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(SharkScale.RadiusMD)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${page + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                AppleHairlineDivider()
                AppleSettingsNavRow(
                    icon = Icons.Default.NoteAdd,
                    title = "İşaretlilerden Not Kartı Oluştur",
                    subtitle = "${bookmarkedPages.size} sayfa tek notta toplanır",
                    onClick = onCreateNoteCard,
                    showChevron = false,
                )
            }
            AppleHairlineDivider()
            AppleSettingsNavRow(
                icon = Icons.Default.ContentCut,
                title = "Bölge Seç, Hata Bankası'na Kaydet",
                onClick = onStartRegionCrop,
                showChevron = false,
            )
        }
    }
}

/** Sayfa görüntüsü üzerinde sürükleyerek dikdörtgen seçme katmanı. */
@Composable
fun PdfRegionCropOverlay(
    pageBitmap: Bitmap,
    onCancel: () -> Unit,
    onConfirm: (Bitmap) -> Unit,
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var start by remember { mutableStateOf<Offset?>(null) }
    var end by remember { mutableStateOf<Offset?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Image(
            bitmap = pageBitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { boxSize = it }
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start = it; end = it },
                        onDrag = { change, _ -> end = change.position }
                    )
                }
        ) {
            val s = start
            val e = end
            if (s != null && e != null) {
                val topLeft = Offset(minOf(s.x, e.x), minOf(s.y, e.y))
                val size = Size(kotlin.math.abs(s.x - e.x), kotlin.math.abs(s.y - e.y))
                drawRect(Color.White.copy(alpha = 0.14f), topLeft, size)
                drawRect(Color.White, topLeft, size, style = Stroke(width = 1.5f * density))
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.hig_vazgec_bf81), color = Color.White) }
            Text(stringResource(R.string.hig_soruyu_cerceveleyin_f36a), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
            TextButton(
                enabled = start != null && end != null,
                onClick = {
                    val s = start ?: return@TextButton
                    val e = end ?: return@TextButton
                    val cropped = cropFromFitted(pageBitmap, boxSize, s, e)
                    if (cropped != null) onConfirm(cropped)
                }
            ) { Text(stringResource(R.string.hig_sec_66e5), color = Color.White, fontWeight = FontWeight.SemiBold) }
        }
    }
}

/** ContentScale.Fit ile gösterilen bitmap üzerindeki ekran seçimini bitmap piksellerine çevirir. */
internal fun cropFromFitted(bitmap: Bitmap, box: IntSize, a: Offset, b: Offset): Bitmap? {
    if (box.width <= 0 || box.height <= 0) return null
    val scale = minOf(box.width.toFloat() / bitmap.width, box.height.toFloat() / bitmap.height)
    val drawnW = bitmap.width * scale
    val drawnH = bitmap.height * scale
    val offX = (box.width - drawnW) / 2f
    val offY = (box.height - drawnH) / 2f
    fun toBmpX(x: Float) = ((x - offX) / scale).coerceIn(0f, bitmap.width.toFloat())
    fun toBmpY(y: Float) = ((y - offY) / scale).coerceIn(0f, bitmap.height.toFloat())
    val left = minOf(toBmpX(a.x), toBmpX(b.x)).toInt()
    val right = maxOf(toBmpX(a.x), toBmpX(b.x)).toInt()
    val top = minOf(toBmpY(a.y), toBmpY(b.y)).toInt()
    val bottom = maxOf(toBmpY(a.y), toBmpY(b.y)).toInt()
    val w = right - left
    val h = bottom - top
    if (w < 24 || h < 24) return null
    return runCatching { Bitmap.createBitmap(bitmap, left, top, w, h) }.getOrNull()
}

/** Seçilen bölge için ders seçimi ve tek dokunuşla kayıt. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfErrorBankSaveSheet(
    cropped: Bitmap,
    onSave: (subject: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val subjects = listOf("Matematik", "Fizik", "Kimya", "Biyoloji", "Türkçe / Edebiyat", "Tarih", "Coğrafya", "Diğer")
    var selected by remember { mutableStateOf(subjects.first()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.hig_hata_bankasi_na_kaydet_768e), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Image(
                bitmap = cropped.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(subjects) { subject ->
                    val isSel = subject == selected
                    Box(
                        modifier = Modifier
                            .clickable { selected = subject }
                            .background(
                                if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                                RoundedCornerShape(SharkScale.RadiusMD)
                            )
                            .border(
                                SharkDesignTokens.HairlineWidth,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(SharkScale.RadiusMD)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            subject,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            TextButton(onClick = sharkHapticClick({ onSave(selected) }), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.hig_kaydet_a927), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
