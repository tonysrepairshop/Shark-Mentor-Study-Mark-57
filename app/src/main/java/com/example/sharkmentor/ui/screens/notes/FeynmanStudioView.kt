package com.example.sharkmentor.ui.screens.notes

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharkmentor.core.feynman.FeynmanAudienceLevel
import com.example.sharkmentor.core.feynman.FeynmanMasteryBand
import com.example.sharkmentor.core.feynman.FeynmanReport
import com.example.sharkmentor.core.feynman.FeynmanSessionRecord
import com.example.sharkmentor.core.feynman.FeynmanStep
import com.example.sharkmentor.core.feynman.FeynmanStudioEngine
import com.example.sharkmentor.core.feynman.FeynmanTurn
import com.example.sharkmentor.core.util.ImportedPdfDocument
import com.example.sharkmentor.data.local.entity.NoteEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val QUICK_FEYNMAN_SUBJECTS = listOf(
    "Matematik",
    "Fizik",
    "Kimya",
    "Biyoloji",
    "Türkçe",
    "Tarih",
    "Coğrafya",
    "Felsefe",
    "İngilizce",
    "Genel"
)

@Composable
fun FeynmanStudioView(
    availableNotes: List<NoteEntity>,
    availablePdfs: List<ImportedPdfDocument>,
    onOpenFlashcardDeck: (String) -> Unit,
    onNoteSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        FeynmanStudioEngine.ensureLoaded(context)
    }

    val savedSessions by FeynmanStudioEngine.sessionsFlow.collectAsState()

    var activeSessionId by remember { mutableStateOf<String?>(null) }
    var currentStep by remember { mutableStateOf(FeynmanStep.SETUP) }
    var topicInput by remember { mutableStateOf("") }
    var subjectInput by remember { mutableStateOf("Matematik") }
    var audienceLevel by remember { mutableStateOf(FeynmanAudienceLevel.PEER_STUDENT) }

    var selectedNoteId by remember { mutableStateOf<String?>(null) }
    var selectedPdfId by remember { mutableStateOf<String?>(null) }
    var sourceLabel by remember { mutableStateOf("") }
    var sourceExcerpt by remember { mutableStateOf("") }

    var explanationInput by remember { mutableStateOf("") }
    var probeAnswerInput by remember { mutableStateOf("") }
    var turns by remember { mutableStateOf<List<FeynmanTurn>>(emptyList()) }
    var lastObservation by remember { mutableStateOf("") }
    var lastProbeOffline by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<FeynmanReport?>(null) }
    var savedNoteId by remember { mutableStateOf<String?>(null) }
    var savedDeckId by remember { mutableStateOf<String?>(null) }
    var durationSeconds by remember { mutableLongStateOf(0L) }

    var isBusy by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("") }
    var voiceTargetIsProbe by remember { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                if (voiceTargetIsProbe) {
                    probeAnswerInput = listOf(probeAnswerInput.trim(), spoken)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                } else {
                    explanationInput = listOf(explanationInput.trim(), spoken)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                }
            }
        }
    }

    fun launchSpeechInput(forProbe: Boolean) {
        voiceTargetIsProbe = forProbe
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Feynman anlatımın için konuş...")
        }
        runCatching {
            voiceLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(
                context,
                "Sesli dikte servisi bu cihazda bulunamadı; yazarak devam edebilirsin.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Local reflection timer (stays local to Feynman Studio; never inflates League hours)
    LaunchedEffect(currentStep, isBusy) {
        if ((currentStep == FeynmanStep.EXPLAIN || currentStep == FeynmanStep.PROBE) && !isBusy) {
            while (true) {
                delay(1_000L)
                durationSeconds += 1L
            }
        }
    }

    fun buildCurrentRecord(stepOverride: FeynmanStep = currentStep): FeynmanSessionRecord {
        return FeynmanSessionRecord(
            id = activeSessionId ?: "fyn_${java.util.UUID.randomUUID().toString().take(12)}",
            topic = topicInput.trim(),
            subject = subjectInput.trim(),
            audienceLevel = audienceLevel,
            step = stepOverride,
            sourceLabel = sourceLabel,
            sourceContextExcerpt = sourceExcerpt,
            initialExplanation = explanationInput.trim(),
            turns = turns,
            report = report,
            savedNoteId = savedNoteId,
            savedDeckId = savedDeckId,
            durationSeconds = durationSeconds
        )
    }

    fun persistDraft(stepOverride: FeynmanStep = currentStep): FeynmanSessionRecord {
        val saved = FeynmanStudioEngine.saveOrUpdateSession(context, buildCurrentRecord(stepOverride))
        activeSessionId = saved.id
        return saved
    }

    fun startFreshSession() {
        activeSessionId = null
        currentStep = FeynmanStep.SETUP
        topicInput = ""
        explanationInput = ""
        probeAnswerInput = ""
        turns = emptyList()
        lastObservation = ""
        lastProbeOffline = false
        report = null
        savedNoteId = null
        savedDeckId = null
        durationSeconds = 0L
        selectedNoteId = null
        selectedPdfId = null
        sourceLabel = ""
        sourceExcerpt = ""
    }

    fun loadExistingSession(record: FeynmanSessionRecord) {
        activeSessionId = record.id
        topicInput = record.topic
        subjectInput = record.subject.ifBlank { "Matematik" }
        audienceLevel = record.audienceLevel
        currentStep = record.step
        sourceLabel = record.sourceLabel
        sourceExcerpt = record.sourceContextExcerpt
        selectedNoteId = null
        selectedPdfId = null
        explanationInput = record.initialExplanation
        turns = record.turns
        report = record.report
        savedNoteId = record.savedNoteId
        savedDeckId = record.savedDeckId
        durationSeconds = record.durationSeconds
        probeAnswerInput = ""
        lastObservation = ""
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Beta Hero Card ──────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.6.dp, colorScheme.outlineVariant.copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Feynman Stüdyo",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = FeynmanStudioEngine.BETA_TAG_LABEL,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Kendi cümlelerinle anlat • AI boşlukları bulsun • Karneyi karta çevir",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }

                    if (activeSessionId != null || currentStep != FeynmanStep.SETUP) {
                        IconButton(
                            onClick = { startFreshSession() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Yeni Oturum",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 4-step capsule strip
                val stepItems = listOf(
                    FeynmanStep.SETUP to "1. Konu",
                    FeynmanStep.EXPLAIN to "2. Anlat",
                    FeynmanStep.PROBE to "3. Sorgula",
                    FeynmanStep.REPORT to "4. Karne"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stepItems.forEach { (step, label) ->
                        val isCurrent = currentStep == step
                        val isDone = step.ordinal < currentStep.ordinal || (step == FeynmanStep.REPORT && report != null)
                        val pillBg = when {
                            isCurrent -> colorScheme.primaryContainer
                            isDone -> colorScheme.surface
                            else -> colorScheme.surfaceContainerLow
                        }
                        val pillFg = when {
                            isCurrent -> colorScheme.onPrimaryContainer
                            isDone -> colorScheme.primary
                            else -> colorScheme.onSurfaceVariant
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(
                                    enabled = step == FeynmanStep.SETUP ||
                                        (step == FeynmanStep.EXPLAIN && topicInput.isNotBlank()) ||
                                        (step == FeynmanStep.PROBE && turns.isNotEmpty()) ||
                                        (step == FeynmanStep.REPORT && report != null)
                                ) { currentStep = step },
                            shape = RoundedCornerShape(10.dp),
                            color = pillBg,
                            border = BorderStroke(
                                0.6.dp,
                                if (isCurrent) colorScheme.primary.copy(alpha = 0.4f) else colorScheme.outlineVariant.copy(alpha = 0.25f)
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = pillFg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // ── Saved Previous Feynman Sessions Strip ───────────────────────
        if (savedSessions.isNotEmpty() && currentStep == FeynmanStep.SETUP) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Geçmiş Feynman Oturumların",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedSessions.take(8).forEach { rec ->
                        val selected = rec.id == activeSessionId
                        Surface(
                            onClick = { loadExistingSession(rec) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                0.6.dp,
                                if (selected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Column {
                                    Text(
                                        text = rec.topic,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = buildString {
                                        if (rec.subject.isNotBlank()) append(rec.subject).append(" • ")
                                        rec.report?.let { append("${it.overallScore}/100") }
                                            ?: append(rec.audienceLevel.label)
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Sil",
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            if (activeSessionId == rec.id) startFreshSession()
                                            FeynmanStudioEngine.deleteSession(context, rec.id)
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Busy Overlay Banner ─────────────────────────────────────────
        if (isBusy) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.primaryContainer.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.4.dp,
                        color = colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = busyLabel.ifBlank { "Feynman koçu değerlendiriyor..." },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        when (currentStep) {
            FeynmanStep.SETUP -> {
                // ── STEP 1: TOPIC, SUBJECT, AUDIENCE & OPTIONAL SOURCE ───
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1. Hangi Konuyu Öğretmeye Hazırsın?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )

                        // Subject chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QUICK_FEYNMAN_SUBJECTS.forEach { subj ->
                                val picked = subjectInput.equals(subj, ignoreCase = true)
                                Surface(
                                    onClick = { subjectInput = subj },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (picked) colorScheme.primaryContainer else colorScheme.surface,
                                    border = BorderStroke(
                                        0.6.dp,
                                        if (picked) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Text(
                                        text = subj,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                        color = if (picked) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            label = { Text("Konu Başlığı (ör. Türevin Geometrik Yorumu, Glikoliz)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colorScheme.primary,
                                unfocusedBorderColor = colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "2. Kime Anlatıyorsun?",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FeynmanAudienceLevel.entries.forEach { level ->
                                val selected = audienceLevel == level
                                Surface(
                                    onClick = { audienceLevel = level },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) colorScheme.primaryContainer.copy(alpha = 0.75f) else colorScheme.surface,
                                    border = BorderStroke(
                                        if (selected) 1.2.dp else 0.5.dp,
                                        if (selected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = level.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.onSurface
                                            )
                                            Text(
                                                text = level.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Optional Note / PDF Source Grounding
                        if (availableNotes.isNotEmpty() || availablePdfs.isNotEmpty()) {
                            Text(
                                text = "3. Opsiyonel Referans Kaynak (Bilimsel Doğruluk Kontrolü)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        selectedNoteId = null
                                        selectedPdfId = null
                                        sourceLabel = ""
                                        sourceExcerpt = ""
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selectedNoteId == null && selectedPdfId == null && sourceLabel.isBlank()) {
                                        colorScheme.primaryContainer
                                    } else colorScheme.surface,
                                    border = BorderStroke(0.6.dp, colorScheme.outlineVariant.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "Kaynaksız Saf Hafıza",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }

                                availableNotes.take(6).forEach { note ->
                                    val picked = selectedNoteId == note.id
                                    Surface(
                                        onClick = {
                                            selectedNoteId = note.id
                                            selectedPdfId = null
                                            if (topicInput.isBlank() && note.title.isNotBlank()) {
                                                topicInput = note.title.take(60)
                                            }
                                            scope.launch {
                                                val (lbl, text) = FeynmanStudioEngine.extractSourceContext(context, note = note)
                                                sourceLabel = lbl
                                                sourceExcerpt = text
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (picked) colorScheme.primaryContainer else colorScheme.surface,
                                        border = BorderStroke(0.6.dp, colorScheme.outlineVariant.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Description,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = colorScheme.primary
                                            )
                                            Text(
                                                text = note.title.ifBlank { "Not" }.take(20),
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                availablePdfs.take(4).forEach { pdf ->
                                    val picked = selectedPdfId == pdf.id
                                    Surface(
                                        onClick = {
                                            selectedPdfId = pdf.id
                                            selectedNoteId = null
                                            val name = pdf.displayName.ifBlank { pdf.title }.ifBlank { "PDF" }
                                            if (topicInput.isBlank()) {
                                                topicInput = name.removeSuffix(".pdf").take(60)
                                            }
                                            scope.launch {
                                                val (lbl, text) = FeynmanStudioEngine.extractSourceContext(context, pdf = pdf)
                                                sourceLabel = lbl
                                                sourceExcerpt = text
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (picked) colorScheme.primaryContainer else colorScheme.surface,
                                        border = BorderStroke(0.6.dp, colorScheme.outlineVariant.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PictureAsPdf,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = colorScheme.error
                                            )
                                            Text(
                                                text = pdf.displayName.ifBlank { pdf.title }.take(18),
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            if (sourceLabel.isNotBlank()) {
                                Text(
                                    text = "Bağlı kaynak: $sourceLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (topicInput.isBlank()) {
                                    Toast.makeText(context, "Önce bir konu başlığı yaz.", Toast.LENGTH_SHORT).show()
                                } else {
                                    persistDraft(FeynmanStep.EXPLAIN)
                                    currentStep = FeynmanStep.EXPLAIN
                                }
                            },
                            enabled = topicInput.isNotBlank() && !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Anlatım Sahnesine Geç", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            FeynmanStep.EXPLAIN -> {
                // ── STEP 2: EXPLAIN FREELY (WRITTEN + VOICE) ─────────────
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = topicInput,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "${subjectInput.ifBlank { "Genel" }} • Hedef: ${audienceLevel.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = formatElapsedMmSs(durationSeconds),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surface
                        ) {
                            Text(
                                text = "İpucu: Kitaba bakmadan, ezber tanım yerine \"bu mantık neden böyle işliyor?\" diyerek günlük bir örnekle anlat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        OutlinedTextField(
                            value = explanationInput,
                            onValueChange = { explanationInput = it },
                            placeholder = {
                                Text("Ör. Bu kavram aslında bir nehrin daraldıkça hızlanmasına benziyor çünkü...")
                            },
                            minLines = 6,
                            maxLines = 12,
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = {
                                IconButton(onClick = { launchSpeechInput(forProbe = false) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Sesli Anlat",
                                        tint = colorScheme.primary
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp)
                        )

                        val wordCount = explanationInput.trim()
                            .split(Regex("""\s+"""))
                            .count { it.isNotBlank() }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$wordCount kelime",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { launchSpeechInput(forProbe = false) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Sesli Dikte Ekle")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { currentStep = FeynmanStep.SETUP },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Konu")
                            }

                            Button(
                                onClick = {
                                    if (wordCount < 5) {
                                        Toast.makeText(context, "En az birkaç cümlelik açıklama yaz.", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    isBusy = true
                                    busyLabel = "Anlatımındaki mantık boşlukları aranıyor..."
                                    val draft = persistDraft(FeynmanStep.PROBE)
                                    scope.launch {
                                        val res = FeynmanStudioEngine.requestSocraticProbes(context, draft)
                                        lastObservation = res.openingObservation
                                        lastProbeOffline = res.isOfflineFallback
                                        val newTurns = res.questions.map { q ->
                                            FeynmanTurn(
                                                role = "AI_PROBE",
                                                text = q.question,
                                                targetGap = q.targetGap
                                            )
                                        }
                                        turns = turns + newTurns
                                        isBusy = false
                                        currentStep = FeynmanStep.PROBE
                                        persistDraft(FeynmanStep.PROBE)
                                    }
                                },
                                enabled = !isBusy && explanationInput.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Boşlukları Test Et", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            FeynmanStep.PROBE -> {
                // ── STEP 3: SOCRATIC GAP-HUNTING ROUNDS ─────────────────
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Sokratik Boşluk Avı • $topicInput",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (lastProbeOffline) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colorScheme.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = "Çevrimdışı Analiz",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (lastObservation.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surface
                            ) {
                                Text(
                                    text = lastObservation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        turns.forEach { turn ->
                            val isAi = turn.role == "AI_PROBE"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isAi) colorScheme.surface else colorScheme.primaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    0.6.dp,
                                    if (isAi) colorScheme.outlineVariant.copy(alpha = 0.35f) else colorScheme.primary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isAi) "Feynman Koçu" else "Senin Açıklaman",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isAi) colorScheme.primary else colorScheme.onPrimaryContainer
                                        )
                                        if (isAi && turn.targetGap.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = turn.targetGap,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = turn.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = probeAnswerInput,
                            onValueChange = { probeAnswerInput = it },
                            placeholder = { Text("Koçun sorduğu boşluğu kendi cümlelerinle netleştir...") },
                            minLines = 3,
                            maxLines = 7,
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = {
                                IconButton(onClick = { launchSpeechInput(forProbe = true) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Sesli Yanıtla",
                                        tint = colorScheme.primary
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val ans = probeAnswerInput.trim()
                                    if (ans.isNotBlank()) {
                                        turns = turns + FeynmanTurn(role = "USER_ANSWER", text = ans)
                                        probeAnswerInput = ""
                                    }
                                    if (turns.count { it.role == "USER_ANSWER" } == 0) {
                                        Toast.makeText(context, "Önce takip sorusuna kısa bir yanıt yaz.", Toast.LENGTH_SHORT).show()
                                        return@FilledTonalButton
                                    }
                                    isBusy = true
                                    busyLabel = "Yeni Sokratik takip turu hazırlanıyor..."
                                    val draft = persistDraft(FeynmanStep.PROBE)
                                    scope.launch {
                                        val res = FeynmanStudioEngine.requestSocraticProbes(context, draft)
                                        lastObservation = res.openingObservation
                                        lastProbeOffline = res.isOfflineFallback
                                        if (res.readyForReport) {
                                            busyLabel = "Ustalık karnen çıkarılıyor..."
                                            val eval = FeynmanStudioEngine.evaluateFeynmanMastery(context, draft)
                                            report = eval
                                            isBusy = false
                                            currentStep = FeynmanStep.REPORT
                                            persistDraft(FeynmanStep.REPORT)
                                        } else {
                                            val nextTurns = res.questions.map { q ->
                                                FeynmanTurn(role = "AI_PROBE", text = q.question, targetGap = q.targetGap)
                                            }
                                            turns = turns + nextTurns
                                            isBusy = false
                                            persistDraft(FeynmanStep.PROBE)
                                        }
                                    }
                                },
                                enabled = !isBusy && probeAnswerInput.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("Yanıtla")
                            }

                            Button(
                                onClick = {
                                    val ans = probeAnswerInput.trim()
                                    if (ans.isNotBlank()) {
                                        turns = turns + FeynmanTurn(role = "USER_ANSWER", text = ans)
                                        probeAnswerInput = ""
                                    }
                                    isBusy = true
                                    busyLabel = "Feynman Ustalık Karnen hesaplanıyor..."
                                    val draft = persistDraft(FeynmanStep.PROBE)
                                    scope.launch {
                                        val eval = FeynmanStudioEngine.evaluateFeynmanMastery(context, draft)
                                        report = eval
                                        isBusy = false
                                        currentStep = FeynmanStep.REPORT
                                        persistDraft(FeynmanStep.REPORT)
                                    }
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Karnemi Oluştur", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            FeynmanStep.REPORT -> {
                // ── STEP 4: MASTERY REPORT & 1-TAP STUDIO EXPORTS ───────
                val currentReport = report
                if (currentReport == null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Karne henüz oluşturulmadı.", style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { currentStep = FeynmanStep.EXPLAIN }) {
                                Text("Anlatıma Dön")
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.6.dp, colorScheme.outlineVariant.copy(alpha = 0.28f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = currentReport.band.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colorScheme.primary
                                        )
                                        if (currentReport.isOfflineFallback) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = colorScheme.surfaceContainerHighest
                                            ) {
                                                Text(
                                                    text = "Çevrimdışı",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = currentReport.band.summaryHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colorScheme.primaryContainer
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${currentReport.overallScore}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "/100",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            // 3 Sub-scores
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ScoreMetricBar("Netlik & Akış", currentReport.clarityScore)
                                ScoreMetricBar("Derinlik & Doğruluk", currentReport.depthScore)
                                ScoreMetricBar("Sadelik & Anoloji", currentReport.simplicityScore)
                            }

                            if (currentReport.simplifiedAnalogy.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.primaryContainer.copy(alpha = 0.4f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Kristal Benzetme / Tek Cümlelik Öz",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.primary
                                        )
                                        Text(
                                            text = currentReport.simplifiedAnalogy,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (currentReport.strongPoints.isNotEmpty()) {
                                ReportBulletCard(
                                    title = "Güçlü Yönlerin",
                                    bullets = currentReport.strongPoints,
                                    containerColor = colorScheme.surface
                                )
                            }

                            if (currentReport.gapsFound.isNotEmpty()) {
                                ReportBulletCard(
                                    title = "Kapatılması Gereken Boşluklar",
                                    bullets = currentReport.gapsFound,
                                    containerColor = colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                                )
                            }

                            if (currentReport.actionAdvice.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.surface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Sonraki Tekrar Adımı",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = currentReport.actionAdvice,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // 1-Tap Cross-Studio Exports (Notlar + Kartlar)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val record = persistDraft(FeynmanStep.REPORT)
                                            val res = FeynmanStudioEngine.saveReportToNotes(context, record)
                                            res.onSuccess { note ->
                                                savedNoteId = note.id
                                                onNoteSaved()
                                                Toast.makeText(
                                                    context,
                                                    "Özet 'Notlar' sekmesine kaydedildi.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message ?: "Not kaydedilemedi.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (savedNoteId != null) "Notlarda ✓" else "Notlara Kaydet",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = {
                                        val existingId = savedDeckId
                                        if (existingId != null) {
                                            onOpenFlashcardDeck(existingId)
                                            return@Button
                                        }
                                        scope.launch {
                                            val record = persistDraft(FeynmanStep.REPORT)
                                            val res = FeynmanStudioEngine.exportReportToFlashcardDeck(context, record)
                                            res.onSuccess { deck ->
                                                savedDeckId = deck.id
                                                Toast.makeText(
                                                    context,
                                                    "${deck.cards.size} kart 'Kartlar' stüdyosuna eklendi.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                onOpenFlashcardDeck(deck.id)
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message ?: "Kart serisi eklenemedi.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colorScheme.primary,
                                        contentColor = colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Style,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (savedDeckId != null) "Kartlarda Aç" else "Kartlara Ekle",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        report = null
                                        currentStep = FeynmanStep.EXPLAIN
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("Anlatımı Geliştir")
                                }

                                TextButton(
                                    onClick = { startFreshSession() },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Yeni Konu")
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ScoreMetricBar(label: String, score: Int) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant
            )
            Text(
                text = "$score/100",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface
            )
        }
        LinearProgressIndicator(
            progress = { (score.coerceIn(0, 100) / 100f) },
            color = colorScheme.primary,
            trackColor = colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun ReportBulletCard(
    title: String,
    bullets: List<String>,
    containerColor: androidx.compose.ui.graphics.Color
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface
            )
            bullets.forEach { bullet ->
                Text(
                    text = "• $bullet",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatElapsedMmSs(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0L)
    return "%02d:%02d".format(s / 60L, s % 60L)
}
