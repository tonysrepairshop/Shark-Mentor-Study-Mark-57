package com.example.sharkmentor.ui.screens.exam

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.exam.ExamAnalyticsRepository
import com.example.sharkmentor.core.exam.ExamCategory
import com.example.sharkmentor.core.exam.ExamSource
import com.example.sharkmentor.core.exam.ExamSubjectScore
import com.example.sharkmentor.core.exam.MockExamRecord
import com.example.sharkmentor.core.exam.OkulizyonReportParser
import com.example.sharkmentor.core.report.WeeklyReportSnapshot
import com.example.sharkmentor.core.report.WeeklyStudentReportGenerator
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mark 89 Mock Exam Analytics & 3-Layer Okulizyon Integration Screen.
 *
 * Features:
 * 1. Okulizyon Official Portal Quick Open (KVKK-safe, zero password harvesting)
 * 2. Okulizyon PDF / Scorecard Text Smart Importer
 * 3. 15-Second Home Mock Exam Quick Entry (TYT/AYT/LGS/KPSS templates)
 * 4. Net Trend Chart + Top-3 Score-Draining Weak Topics Radar
 * 5. Closed Learning Loop -> Push Weak Topics to Hata Kumbarası & FSRS Queue
 * 6. One-Tap Weekly A4 PDF Report Export
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamAnalyticsScreen(
    onBackClick: () -> Unit,
    onOpenErrorBank: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        ExamAnalyticsRepository.ensureLoaded(context)
    }

    val exams by ExamAnalyticsRepository.examsFlow.collectAsStateWithLifecycle()
    val topWeakTopics = remember(exams) {
        ExamAnalyticsRepository.computeTopWeakTopics(exams, limit = 3)
    }

    var showOkulizyonImportDialog by remember { mutableStateOf(false) }
    var showManualEntryDialog by remember { mutableStateOf(false) }
    var showTimedExamDialog by remember { mutableStateOf(false) }
    var prefillSharedText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val shared = com.example.sharkmentor.core.exam.PendingSharedExamBus.consume()
        if (shared != null) {
            val extractedFromUri = shared.uri?.let { sharedUri ->
                withContext(Dispatchers.IO) {
                    runCatching {
                        val mime = shared.mimeType.orEmpty().lowercase(Locale.ROOT)
                        when {
                            mime.startsWith("image/") -> {
                                val inputImage = com.google.mlkit.vision.common.InputImage.fromFilePath(context, sharedUri)
                                val recognizer = com.google.mlkit.vision.text.TextRecognition.getClient(
                                    com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS
                                )
                                try {
                                    com.google.android.gms.tasks.Tasks.await(recognizer.process(inputImage)).text.orEmpty()
                                } finally {
                                    runCatching { recognizer.close() }
                                }
                            }
                            else -> {
                                com.example.sharkmentor.core.util.DocumentTextExtractor.extractCleanText(
                                    context = context,
                                    uri = sharedUri,
                                    displayName = "okulizyon_karne.pdf",
                                    mimeType = shared.mimeType,
                                )
                            }
                        }
                    }.getOrDefault("")
                }
            }.orEmpty()

            prefillSharedText = listOf(shared.sharedText.orEmpty(), extractedFromUri)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString("\n")
            showOkulizyonImportDialog = true
            Toast.makeText(
                context,
                if (prefillSharedText.isNotBlank()) "Okulizyon karnesi okundu" else "Okulizyon dosyası alındı",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val examPalette = com.example.sharkmentor.ui.theme.SharkDesignTokens.activePalette()
    Scaffold(
        containerColor = com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor(examPalette),
        topBar = {
            TopAppBar(
                colors = com.example.sharkmentor.ui.theme.SharkDesignTokens.topBarColors(examPalette),
                title = {
                    Column {
                        Text(stringResource(R.string.hig_deneme_analizi_466d), fontWeight = FontWeight.SemiBold)
                        Text(
                            "Okulizyon & Net Takibi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(
                        onClick = sharkHapticClick({
                            scope.launch {
                                runCatching {
                                    val prefs = UserPreferences.getInstance(context)
                                    val file = withContext(Dispatchers.IO) {
                                        val now = System.currentTimeMillis()
                                        val sevenDaysAgo = now - 7L * 24L * 60L * 60L * 1_000L
                                        val recentSessions = runCatching {
                                            com.example.sharkmentor.data.local.SharkMentorDatabase
                                                .getDatabase(context.applicationContext)
                                                .sessionDao()
                                                .getSessionsSince(sevenDaysAgo)
                                        }.getOrDefault(emptyList())
                                        val totalWeeklyMins = recentSessions.sumOf { (it.durationSeconds / 60L).toInt() }
                                        val dailyBuckets = IntArray(7)
                                        recentSessions.forEach { sess ->
                                            val daysAgo = ((now - sess.completedAt) / (24L * 60L * 60L * 1_000L)).toInt()
                                            val bucket = (6 - daysAgo).coerceIn(0, 6)
                                            dailyBuckets[bucket] += (sess.durationSeconds / 60L).toInt()
                                        }
                                        WeeklyStudentReportGenerator.generatePdfFile(
                                            context = context,
                                            snapshot = WeeklyReportSnapshot(
                                                studentName = prefs.studentName ?: "Öğrenci",
                                                targetExam = prefs.studentTargetExam ?: "YKS",
                                                weeklyFocusMinutes = totalWeeklyMins,
                                                dailyGoalMinutes = prefs.dailyGoalMinutes,
                                                recentExams = exams,
                                                topWeakTopics = topWeakTopics,
                                                dailyFocusMinutes = dailyBuckets.toList(),
                                            ),
                                        )
                                    }
                                    WeeklyStudentReportGenerator.sharePdfFile(context, file)
                                }.onFailure {
                                    Toast.makeText(context, "Rapor oluşturulamadı: ${it.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        })
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Haftalık PDF Rapor")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(SharkDesignTokens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(SharkDesignTokens.CardSpacing),
        ) {
            // ── 3-Layer Okulizyon & Exam Bridge Card ─────────────────────────
            item {
                Card(
                    shape = SharkDesignTokens.CardShape,
                    border = SharkDesignTokens.cardBorder(),
                    colors = SharkDesignTokens.subtleTintedCardColors(SharkDesignTokens.OkulizyonTeal, 0.08f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SharkDesignTokens.CardInternalPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Okulizyon & Deneme Köprüsü",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SharkDesignTokens.OkulizyonTeal,
                        )
                        Text(
                            text = stringResource(R.string.hig_pdf_veya_karne_metnini_b31f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = sharkHapticClick({ showOkulizyonImportDialog = true }),
                                modifier = Modifier.weight(1f),
                                shape = SharkDesignTokens.ButtonShape,
                                colors = ButtonDefaults.buttonColors(containerColor = SharkDesignTokens.OkulizyonTeal),
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.hig_okulizyon_aktar_ce29))
                            }
                            OutlinedButton(
                                onClick = sharkHapticClick({
                                    runCatching {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(OkulizyonReportParser.OKULIZYON_STUDENT_PORTAL_URL),
                                        )
                                        context.startActivity(intent)
                                    }
                                }),
                                shape = SharkDesignTokens.ButtonShape,
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.hig_siteyi_ac_3103))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = sharkHapticClick({ showManualEntryDialog = true }),
                                modifier = Modifier.weight(1f),
                                shape = SharkDesignTokens.ButtonShape,
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.hig_hizli_ekle_078e))
                            }
                            OutlinedButton(
                                onClick = sharkHapticClick({ showTimedExamDialog = true }),
                                modifier = Modifier.weight(1f),
                                shape = SharkDesignTokens.ButtonShape,
                            ) {
                                Text(stringResource(R.string.hig_sureli_deneme_1ccf))
                            }
                        }
                    }
                }
            }

            // ── Net Trend Chart ──────────────────────────────────────────────
            if (exams.size >= 2) {
                item {
                    NetProgressionChartCard(exams = exams.take(8).reversed())
                }
            }

            // ── Top-3 Weak Topics Radar ──────────────────────────────────────
            if (topWeakTopics.isNotEmpty()) {
                item {
                    Card(
                        shape = SharkDesignTokens.CardShape,
                        border = SharkDesignTokens.cardBorder(),
                        colors = SharkDesignTokens.subtleTintedCardColors(SharkDesignTokens.WarningAmber, 0.08f),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(SharkDesignTokens.CardInternalPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = SharkDesignTokens.WarningAmber,
                                )
                                Text(
                                    text = stringResource(R.string.hig_en_cok_puan_kaybettiren_b636),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            topWeakTopics.forEachIndexed { idx, item ->
                                Text(
                                    text = "${idx + 1}. ${item.subject} · ${item.topic} (${item.occurrences} deneme · ~${String.format(Locale.US, "%.2f", item.estimatedLostNet)} net kayıp)",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            TextButton(onClick = onOpenErrorBank) {
                                Text(stringResource(R.string.hig_hata_kumbarasinda_calis_7370))
                            }
                        }
                    }
                }
            }

            // ── Exam List ────────────────────────────────────────────────────
            if (exams.isEmpty()) {
                item {
                    Card(
                        shape = SharkDesignTokens.CardShape,
                        border = SharkDesignTokens.cardBorder(),
                        colors = SharkDesignTokens.elevatedCardColors(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoGraph,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(stringResource(R.string.hig_henuz_deneme_kaydi_yok_d4d4), fontWeight = FontWeight.SemiBold)
                            Text(
                                stringResource(R.string.hig_i_lk_denemeni_ekleyerek_6504),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(exams, key = { it.id }) { exam ->
                    MockExamRecordCard(
                        record = exam,
                        onSyncWeakTopics = {
                            scope.launch {
                                val count = ExamAnalyticsRepository.pushWeakTopicsToErrorBankAndFsrs(context, exam)
                                val msg = if (count > 0) {
                                    "$count eksik konu Hata Kumbarası + FSRS sırasına eklendi!"
                                } else {
                                    "Bu denemede kayıtlı eksik konu bulunmuyor."
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDelete = { ExamAnalyticsRepository.deleteExam(context, exam.id) },
                    )
                }
            }
        }
    }

    if (showOkulizyonImportDialog) {
        OkulizyonTextImportDialog(
            onDismiss = { showOkulizyonImportDialog = false },
            onImported = { record ->
                ExamAnalyticsRepository.saveExam(context, record)
                showOkulizyonImportDialog = false
                Toast.makeText(context, "${record.title} kaydedildi (${record.totalNet} Net)", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showTimedExamDialog) {
        TimedExamCountdownDialog(
            onDismiss = { showTimedExamDialog = false },
            onFinishedProceedToEntry = {
                showTimedExamDialog = false
                showManualEntryDialog = true
            },
        )
    }

    if (showManualEntryDialog) {
        ManualQuickExamDialog(
            onDismiss = { showManualEntryDialog = false },
            onSaved = { record ->
                ExamAnalyticsRepository.saveExam(context, record)
                showManualEntryDialog = false
                Toast.makeText(context, "${record.title} eklendi (${record.totalNet} Net)", Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun NetProgressionChartCard(exams: List<MockExamRecord>) {
    val lineColor = SharkDesignTokens.OkulizyonTeal
    val minNet = exams.minOf { it.totalNet }
    val maxNet = exams.maxOf { it.totalNet }.coerceAtLeast(minNet + 1.0)

    Card(
        shape = SharkDesignTokens.CardShape,
        border = SharkDesignTokens.cardBorder(),
        colors = SharkDesignTokens.elevatedCardColors(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SharkDesignTokens.CardInternalPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.hig_net_gelisim_grafigi_d198), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val delta = exams.last().totalNet - exams.first().totalNet
                val sign = if (delta >= 0) "+" else ""
                Text(
                    text = "$sign${String.format(Locale.US, "%.2f", delta)} Net",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (delta >= 0) SharkDesignTokens.SuccessGreen else SharkDesignTokens.DangerRed,
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
            ) {
                val pad = 16f
                val w = (size.width - pad * 2).coerceAtLeast(1f)
                val h = (size.height - pad * 2).coerceAtLeast(1f)
                val path = Path()
                exams.forEachIndexed { i, exam ->
                    val x = pad + (w * i / (exams.size - 1).coerceAtLeast(1))
                    val norm = ((exam.totalNet - minNet) / (maxNet - minNet)).toFloat().coerceIn(0f, 1f)
                    val y = pad + h * (1f - norm)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(color = lineColor, radius = 6f, center = Offset(x, y))
                }
                drawPath(path = path, color = lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun MockExamRecordCard(
    record: MockExamRecord,
    onSyncWeakTopics: () -> Unit,
    onDelete: () -> Unit,
) {
    val dateStr = remember(record.examDateMillis) {
        SimpleDateFormat("dd MMM yyyy", Locale("tr", "TR")).format(Date(record.examDateMillis))
    }
    Card(
        shape = SharkDesignTokens.CardShape,
        border = SharkDesignTokens.cardBorder(),
        colors = SharkDesignTokens.elevatedCardColors(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SharkDesignTokens.CardInternalPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(record.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "$dateStr · ${record.category.displayName} · ${record.source.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = String.format(Locale.US, "%.2f Net", record.totalNet),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = SharkDesignTokens.OkulizyonTeal,
                )
            }

            record.subjects.forEach { subj ->
                Text(
                    text = "• ${subj.subject}: ${subj.correct}D ${subj.wrong}Y ${subj.blank}B → ${String.format(Locale.US, "%.2f", subj.net)} Net",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onSyncWeakTopics) {
                    Icon(
                        imageVector = if (record.syncedToErrorBank) Icons.Rounded.CheckCircle else Icons.Rounded.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (record.syncedToErrorBank) "FSRS'ye Aktarıldı" else "Yanlışları FSRS'ye Aktar")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Sil",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun OkulizyonTextImportDialog(
    onDismiss: () -> Unit,
    onImported: (MockExamRecord) -> Unit,
) {
    var rawText by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = SharkDesignTokens.CardShape,
            color = MaterialTheme.colorScheme.surface,
            border = SharkDesignTokens.cardBorder(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.hig_okulizyon_karne_metni_yapistir_55dd), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.hig_karne_metnini_yapistir_786c),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    placeholder = {
                        Text("Örn:\n3D TYT Deneme 4\nTürkçe 32 5 3\nMatematik 28 6 6\nYanlış Konu (Matematik): Fonksiyonlar, Polinomlar")
                    },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    shape = SharkDesignTokens.SubCardShape,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.hig_vazgec_bf81)) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = rawText.isNotBlank(),
                        onClick = {
                            val parsed = OkulizyonReportParser.parseScorecardText(rawText, ExamSource.OKULIZYON_PDF)
                            onImported(parsed)
                        },
                        shape = SharkDesignTokens.ButtonShape,
                    ) {
                        Text("Ayrıştır & Kaydet")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualQuickExamDialog(
    onDismiss: () -> Unit,
    onSaved: (MockExamRecord) -> Unit,
) {
    var title by remember { mutableStateOf("Ev Denemesi") }
    var selectedCategory by remember { mutableStateOf(ExamCategory.TYT) }
    var correctInput by remember { mutableStateOf("75") }
    var wrongInput by remember { mutableStateOf("15") }
    var weakTopicsInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = SharkDesignTokens.CardShape,
            color = MaterialTheme.colorScheme.surface,
            border = SharkDesignTokens.cardBorder(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.hig_15_sn_hizli_deneme_0fde), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExamCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.hig_deneme_adi_or_ozdebir_78e5)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = correctInput,
                        onValueChange = { correctInput = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.hig_toplam_dogru_f4d2)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = wrongInput,
                        onValueChange = { wrongInput = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.hig_toplam_yanlis_7882)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = weakTopicsInput,
                    onValueChange = { weakTopicsInput = it },
                    label = { Text(stringResource(R.string.hig_yanlis_konular_virgulle_ayir_aa8f)) },
                    placeholder = { Text(stringResource(R.string.hig_orn_turev_paragraf_optik_f5a4)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.hig_vazgec_bf81)) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = sharkHapticClick({
                            val c = correctInput.toIntOrNull() ?: 0
                            val w = wrongInput.toIntOrNull() ?: 0
                            val totalQ = selectedCategory.defaultSubjects.sumOf { it.second }
                            val b = (totalQ - c - w).coerceAtLeast(0)
                            val net = selectedCategory.computeNet(c, w)
                            val weakList = weakTopicsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            val record = MockExamRecord(
                                title = title.trim().ifBlank { "${selectedCategory.displayName} Denemesi" },
                                publisher = "Ev Denemesi",
                                category = selectedCategory,
                                source = ExamSource.MANUAL_HOME,
                                subjects = listOf(
                                    ExamSubjectScore(
                                        subject = selectedCategory.displayName,
                                        questionCount = totalQ,
                                        correct = c,
                                        wrong = w,
                                        blank = b,
                                        net = net,
                                        weakTopics = weakList,
                                    )
                                ),
                                totalNet = net,
                            )
                            onSaved(record)
                        }),
                        shape = SharkDesignTokens.ButtonShape,
                    ) {
                        Text(stringResource(R.string.hig_kaydet_a927))
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimedExamCountdownDialog(
    onDismiss: () -> Unit,
    onFinishedProceedToEntry: () -> Unit,
) {
    val presets = listOf(
        "TYT (165 dk)" to 165,
        "AYT (180 dk)" to 180,
        "LGS Sözel (75 dk)" to 75,
        "LGS Sayısal (80 dk)" to 80,
        "KPSS (130 dk)" to 130,
    )
    var selectedMinutes by remember { mutableStateOf(165) }
    var isRunning by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableStateOf(165 * 60) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            kotlinx.coroutines.delay(1_000L)
            remainingSeconds -= 1
        }
    }

    val hh = remainingSeconds / 3600
    val mm = (remainingSeconds % 3600) / 60
    val ss = remainingSeconds % 60
    val clockText = String.format(Locale.US, "%02d:%02d:%02d", hh, mm, ss)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = SharkDesignTokens.CardShape,
            color = MaterialTheme.colorScheme.surface,
            border = SharkDesignTokens.cardBorder(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.hig_deneme_cozum_modu_79ce), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (!isRunning) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { (label, mins) ->
                            FilterChip(
                                selected = selectedMinutes == mins,
                                onClick = {
                                    selectedMinutes = mins
                                    remainingSeconds = mins * 60
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                }
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = SharkDesignTokens.OkulizyonTeal,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = sharkHapticClick({ isRunning = !isRunning }),
                        modifier = Modifier.weight(1f),
                        shape = SharkDesignTokens.ButtonShape,
                    ) {
                        Text(if (isRunning) "Duraklat" else "Başlat")
                    }
                    Button(
                        onClick = onFinishedProceedToEntry,
                        modifier = Modifier.weight(1f),
                        shape = SharkDesignTokens.ButtonShape,
                    ) {
                        Text("Bitir & Net Gir")
                    }
                }
            }
        }
    }
}
