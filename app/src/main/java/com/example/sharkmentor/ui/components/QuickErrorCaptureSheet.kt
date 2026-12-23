package com.example.sharkmentor.ui.components

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.ErrorQuestionEntity
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Mark 89 3-Second Quick Error Capture Dialog.
 *
 * Lets the student snap/pick a wrong question photo, choose subject + topic in 1 tap,
 * and drop it directly into Room ErrorQuestionDao (Hata Kumbarası + FSRS queue).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickErrorCaptureDialog(
    defaultSubject: String = "Matematik",
    onDismiss: () -> Unit,
    onSaved: (subject: String, topic: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedSubject by remember { mutableStateOf(defaultSubject.ifBlank { "Matematik" }) }
    var topicText by remember { mutableStateOf("") }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) pickedImageUri = uri
    }

    val subjects = listOf("Matematik", "Türkçe", "Geometri", "Fizik", "Kimya", "Biyoloji", "Tarih", "Coğrafya")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = SharkDesignTokens.CardShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = SharkDesignTokens.cardBorder(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.hig_hata_ekle_4fe2),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.hig_hata_kumbarasi_fsrs_e866),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedButton(
                    onClick = sharkHapticClick({ imagePicker.launch("image/*") }),
                    modifier = Modifier.fillMaxWidth(),
                    shape = SharkDesignTokens.ButtonShape,
                ) {
                    Icon(
                        imageVector = if (pickedImageUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = if (pickedImageUri != null) SharkDesignTokens.SuccessGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (pickedImageUri != null) "Fotoğraf Seçildi" else "Fotoğraf Seç",
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    subjects.forEach { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) },
                        )
                    }
                }

                OutlinedTextField(
                    value = topicText,
                    onValueChange = { topicText = it },
                    label = { Text(stringResource(R.string.hig_konu_128e)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = SharkDesignTokens.SubCardShape,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.hig_vazgec_bf81))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            isSaving = true
                            val cleanTopic = topicText.trim().ifBlank { "Genel Tekrar" }
                            val now = System.currentTimeMillis()
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    val persistedImagePath = pickedImageUri?.let { uri ->
                                        runCatching {
                                            val bmp = com.example.sharkmentor.core.util.ImageStorageManager
                                                .prepareOptimizedBitmapForAi(context.applicationContext, uri, enhanceContrast = false)
                                            if (bmp != null) {
                                                try {
                                                    com.example.sharkmentor.core.util.ImageStorageManager
                                                        .saveCompressedBitmapForErrorBank(context.applicationContext, bmp)
                                                        .first
                                                } finally {
                                                    if (!bmp.isRecycled) runCatching { bmp.recycle() }
                                                }
                                            } else {
                                                uri.toString()
                                            }
                                        }.getOrDefault(uri.toString())
                                    } ?: "quick_capture://${now}/$selectedSubject"

                                    SharkMentorDatabase.getDatabase(context.applicationContext)
                                        .errorQuestionDao()
                                        .insertQuestion(
                                            ErrorQuestionEntity(
                                                subject = selectedSubject,
                                                questionImageUri = persistedImagePath,
                                                topic = cleanTopic,
                                                aiTopic = cleanTopic,
                                                dueDateMillis = now,
                                                createdAtMillis = now,
                                                lastModifiedMillis = now,
                                            )
                                        )
                                }
                                isSaving = false
                                onSaved(selectedSubject, cleanTopic)
                            }
                        },
                        shape = SharkDesignTokens.ButtonShape,
                    ) {
                        Text(if (isSaving) "Kaydediliyor..." else "Kaydet")
                    }
                }
            }
        }
    }
}
