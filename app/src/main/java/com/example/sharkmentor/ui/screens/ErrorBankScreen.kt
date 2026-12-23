package com.example.sharkmentor.ui.screens

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import android.widget.Toast
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.sharkmentor.core.util.ImageStorageManager
import com.example.sharkmentor.data.local.entity.ErrorQuestionEntity
import com.example.sharkmentor.data.local.entity.TrainingFolderEntity
import com.example.sharkmentor.data.repository.SharkAiEngine
import com.example.sharkmentor.data.sync.VaultBackupDialog
import com.example.sharkmentor.ui.viewmodel.ErrorBankViewModel
import com.example.sharkmentor.ui.viewmodel.SharkAiHandoffManager
import com.example.sharkmentor.ui.viewmodel.SubjectFolderItem

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import com.example.sharkmentor.ui.theme.AppleGroupedCard
import com.example.sharkmentor.ui.theme.AppleHairlineDivider
import com.example.sharkmentor.ui.theme.AppleSectionHeader
import com.example.sharkmentor.ui.theme.AppleSettingsNavRow
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import com.example.sharkmentor.ui.screens.components.EditQuestionClassificationDialog
import com.example.sharkmentor.ui.screens.components.QuickQuestionPreviewDialog
import com.example.sharkmentor.ui.errorbank.components.QuestionImagePickerWithCrop
import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.util.TimeUtils.formatAdaptiveTime
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErrorBankScreen(
    viewModel: ErrorBankViewModel = viewModel(),
    onStartTraining: (String) -> Unit,
    onNavigateToSharkAi: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.bankUiState.collectAsStateWithLifecycle()
    val folders = uiState.folders
    val aiTrainingFolders = uiState.aiTrainingFolders
    val selectedSubject = uiState.selectedSubject
    val selectedTopic = uiState.selectedTopic
    val subjectQuestions = uiState.subjectQuestions
    val availableTopics = uiState.availableTopics
    val dueQuestionsCount = uiState.dueQuestionsCount
    val timerState by FocusTimerService.timerStateFlow.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var showVaultBackupDialog by remember { mutableStateOf(false) }
    var questionToReclassify by remember { mutableStateOf<ErrorQuestionEntity?>(null) }

    // System back press handling: Topic -> Subject -> Root
    BackHandler(enabled = selectedTopic != null || selectedSubject != null) {
        if (selectedTopic != null) {
            viewModel.selectTopic(null)
        } else if (selectedSubject != null) {
            viewModel.selectSubject(null)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(SharkScale.RadiusLG),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Hata Ekle")
            }
        },
        containerColor = com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor()
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Persistent Timer Banner
            if (timerState.timerPhase != TimerPhase.IDLE) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = SharkDesignTokens.CardShape,
                    border = SharkDesignTokens.cardBorder()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.CircleShape))
                            Text(stringResource(R.string.hig_odak_seansi_5776), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            text = formatAdaptiveTime(timerState.displayMillis),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Apple HIG Header Summary Card
            AppleGroupedCard(
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedTopic != null) {
                            IconButton(onClick = sharkHapticClick({ viewModel.selectTopic(null) })) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Konulara Dön")
                            }
                        } else if (selectedSubject != null) {
                            IconButton(onClick = sharkHapticClick({ viewModel.selectSubject(null) })) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Derslere Dön")
                            }
                        }

                        Text(
                            text = when {
                                selectedSubject != null && selectedTopic != null -> {
                                    val displayTopic = if (selectedTopic == "__ALL__") "Tüm Sorular" else selectedTopic
                                    "$selectedSubject • $displayTopic"
                                }
                                selectedSubject != null -> "$selectedSubject: ${folders.find { it.subjectName == selectedSubject }?.dueCount ?: 0} Tekrar"
                                else -> "Tekrar Bekleyen: $dueQuestionsCount"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).padding(start = if (selectedSubject != null) 8.dp else 0.dp)
                        )
                        
                        var isRefreshing by remember { mutableStateOf(false) }
                        val rotation by animateFloatAsState(
                            targetValue = if (isRefreshing) 360f else 0f,
                            animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                            finishedListener = { isRefreshing = false },
                            label = "refreshRotation"
                        )

                        IconButton(onClick = sharkHapticClick({ showVaultBackupDialog = true })) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = "Yedekle / Geri Yükle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(onClick = sharkHapticClick({
                            isRefreshing = true
                            viewModel.refreshDueQuestions()
                        })) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Yenile",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.rotate(rotation)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            selectedSubject != null && selectedTopic != null -> "${subjectQuestions.size} soru"
                            selectedSubject != null -> "${subjectQuestions.size} soru"
                            else -> "Toplam ${uiState.allQuestions.size} soru"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    val canLaunchTraining = if (selectedSubject != null) {
                        subjectQuestions.isNotEmpty()
                    } else {
                        uiState.allQuestions.isNotEmpty()
                    }
                    Button(
                        onClick = sharkHapticClick({
                            viewModel.loadQuestions(
                                subject = selectedSubject,
                                topic = if (selectedTopic == "__ALL__") null else selectedTopic
                            )
                            val route = buildString {
                                append(com.example.sharkmentor.ui.navigation.Screen.ErrorTraining.route)
                                val params = mutableListOf<String>()
                                if (!selectedSubject.isNullOrBlank()) {
                                    params.add("subject=${Uri.encode(selectedSubject)}")
                                }
                                if (!selectedTopic.isNullOrBlank() && selectedTopic != "__ALL__") {
                                    params.add("topic=${Uri.encode(selectedTopic)}")
                                }
                                if (params.isNotEmpty()) {
                                    append("?")
                                    append(params.joinToString("&"))
                                }
                            }
                            onStartTraining(route)
                        }),
                        enabled = canLaunchTraining,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(
                            text = when {
                                selectedSubject != null && selectedTopic != null -> {
                                    val displayTopic = if (selectedTopic == "__ALL__") "Tüm $selectedSubject" else selectedTopic
                                    "$displayTopic Başlat"
                                }
                                selectedSubject != null ->
                                    "$selectedSubject Başlat"
                                else ->
                                    "Testi Başlat"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ── SEVİYE 1: DERSLER ANA EKRANI (Kaydırınca küçülen büyük başlık + Apple boş durum) ──
            if (selectedSubject == null) {
                val folderGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
                val errTitleCollapse = remember(
                    folderGridState.firstVisibleItemIndex,
                    folderGridState.firstVisibleItemScrollOffset,
                ) {
                    if (folderGridState.firstVisibleItemIndex > 0) 1f
                    else (folderGridState.firstVisibleItemScrollOffset.toFloat() / 90f).coerceIn(0f, 1f)
                }
                com.example.sharkmentor.ui.theme.AppleCollapsibleLargeTitle(
                    title = "Hata Bankası",
                    collapseFraction = errTitleCollapse,
                    modifier = Modifier.padding(horizontal = 0.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (uiState.allQuestions.isEmpty() && folders.isEmpty()) {
                    com.example.sharkmentor.ui.theme.AppleEmptyState(
                        icon = Icons.Default.Add,
                        message = "Henüz kaydedilmiş soru bulunmuyor.",
                        actionLabel = "Soru Ekle",
                        onAction = { showAddDialog = true },
                    )
                } else {
                    LazyVerticalGrid(
                        state = folderGridState,
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = folders,
                            key = { it.subjectName },
                            contentType = { "folder_card" }
                        ) { folder ->
                            SubjectFolderCard(
                                folder = folder,
                                onClick = { viewModel.selectSubject(folder.subjectName) },
                                onStartFolderTraining = {
                                    viewModel.loadQuestions(subject = folder.subjectName)
                                    val route = "${com.example.sharkmentor.ui.navigation.Screen.ErrorTraining.route}?subject=${Uri.encode(folder.subjectName)}"
                                    onStartTraining(route)
                                }
                            )
                        }
                    }
                }
            }
            // ── SEVİYE 2: DERS İÇİ KONU KLASÖRLERİ EKRANI (Fotoğraflar yerine konu klasörleri) ──
            else if (selectedTopic == null) {
                // Ders altındaki Özel/AI Çalışma klasörleri (varsa)
                val relevantAiFolders = remember(aiTrainingFolders, selectedSubject) {
                    aiTrainingFolders.filter { 
                        it.title.contains(selectedSubject, ignoreCase = true) 
                    }
                }
                if (relevantAiFolders.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.hig_ozel_klasorler_c527),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(relevantAiFolders, key = { it.id }) { aiFolder ->
                            AiTrainingFolderCard(
                                folder = aiFolder,
                                onStartFolderTraining = {
                                    viewModel.loadQuestions(folderId = aiFolder.id)
                                    val route = "${com.example.sharkmentor.ui.navigation.Screen.ErrorTraining.route}?folderId=${Uri.encode(aiFolder.id)}"
                                    onStartTraining(route)
                                }
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.hig_f_konular_d9af, selectedSubject),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Build Topic Folders for this Subject
                val topicFolders = remember(subjectQuestions, availableTopics) {
                    val list = mutableListOf<TopicFolderItem>()
                    // 1. "Tüm Sorular" klasörü (İsterse hepsine tek tıkla ulaşsın)
                    val totalDue = subjectQuestions.count { it.state == 0 || it.dueDateMillis <= System.currentTimeMillis() }
                    list.add(TopicFolderItem(topicName = "Tüm Sorular", totalCount = subjectQuestions.size, dueCount = totalDue, isAllWildcard = true))

                    // 2. Her alt konu
                    availableTopics.forEach { topic ->
                        val count = subjectQuestions.count { q ->
                            q.aiTopic.equals(topic, ignoreCase = true) || q.topic.equals(topic, ignoreCase = true)
                        }
                        val due = subjectQuestions.count { q ->
                            (q.aiTopic.equals(topic, ignoreCase = true) || q.topic.equals(topic, ignoreCase = true)) &&
                            (q.state == 0 || q.dueDateMillis <= System.currentTimeMillis())
                        }
                        if (count > 0) {
                            list.add(TopicFolderItem(topicName = topic, totalCount = count, dueCount = due))
                        }
                    }

                    // 3. Genel veya henüz alt konu atanmamış sorular
                    val generalCount = subjectQuestions.count { q ->
                        val matches = availableTopics.any { t ->
                            q.aiTopic.equals(t, ignoreCase = true) || q.topic.equals(t, ignoreCase = true)
                        }
                        !matches
                    }
                    if (generalCount > 0 && !availableTopics.any { it.equals("Genel", ignoreCase = true) }) {
                        val generalDue = subjectQuestions.count { q ->
                            val matches = availableTopics.any { t ->
                                q.aiTopic.equals(t, ignoreCase = true) || q.topic.equals(t, ignoreCase = true)
                            }
                            !matches && (q.state == 0 || q.dueDateMillis <= System.currentTimeMillis())
                        }
                        list.add(TopicFolderItem(topicName = "Genel", totalCount = generalCount, dueCount = generalDue))
                    }
                    list
                }

                // Grid of Topic Folders
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = topicFolders,
                        key = { it.topicName }
                    ) { topicItem ->
                        TopicFolderCard(
                            folder = topicItem,
                            onClick = {
                                if (topicItem.isAllWildcard) {
                                    viewModel.selectTopic("__ALL__")
                                } else {
                                    viewModel.selectTopic(topicItem.topicName)
                                }
                            },
                            onStartPractice = {
                                val topicParam = if (topicItem.isAllWildcard) null else topicItem.topicName
                                viewModel.loadQuestions(subject = selectedSubject, topic = topicParam)
                                val route = buildString {
                                    append(com.example.sharkmentor.ui.navigation.Screen.ErrorTraining.route)
                                    append("?subject=${Uri.encode(selectedSubject)}")
                                    if (!topicParam.isNullOrBlank()) {
                                        append("&topic=${Uri.encode(topicParam)}")
                                    }
                                }
                                onStartTraining(route)
                            }
                        )
                    }
                }
            }
            // ── SEVİYE 3: SEÇİLEN KONUNUN SORU FOTOĞRAFLARI EKRANI ──
            else {
                val displayTopic = if (selectedTopic == "__ALL__") "Tüm Sorular" else selectedTopic

                // Konu Pratik Yap Çubuğu
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$selectedSubject → $displayTopic",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = stringResource(R.string.hig_f_soru_f062, subjectQuestions.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Button(
                            onClick = sharkHapticClick({
                                val topicParam = if (selectedTopic == "__ALL__") null else selectedTopic
                                viewModel.loadQuestions(subject = selectedSubject, topic = topicParam)
                                val route = buildString {
                                    append(com.example.sharkmentor.ui.navigation.Screen.ErrorTraining.route)
                                    append("?subject=${Uri.encode(selectedSubject)}")
                                    if (!topicParam.isNullOrBlank()) {
                                        append("&topic=${Uri.encode(topicParam)}")
                                    }
                                }
                                onStartTraining(route)
                            }),
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(stringResource(R.string.hig_pratik_yap_0395), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Soru Fotoğrafları Izgarası
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = subjectQuestions,
                        key = { it.id },
                        contentType = { "error_card" }
                    ) { question ->
                        ErrorQuestionCard(
                            question = question,
                            availableTopics = availableTopics,
                            onDelete = remember(question.id) { { viewModel.deleteQuestion(question) } },
                            onTopicChange = { newTopic -> viewModel.updateQuestionTopic(question.id, newTopic) },
                            onEditClassification = { questionToReclassify = question },
                            onClick = { viewModel.setPreviewQuestion(question) },
                            onSolveClick = {
                                SharkAiHandoffManager.enqueueFromErrorQuestion(
                                    imagePath = question.questionImageUri,
                                    subject = question.subject,
                                    topic = question.aiTopic ?: question.topic,
                                    targetEngine = SharkAiEngine.SOLVER_ENGINE
                                )
                                onNavigateToSharkAi()
                            },
                            onTwinClick = {
                                SharkAiHandoffManager.enqueueFromErrorQuestion(
                                    imagePath = question.questionImageUri,
                                    subject = question.subject,
                                    topic = question.aiTopic ?: question.topic,
                                    targetEngine = SharkAiEngine.TWIN_QUESTION_ENGINE
                                )
                                onNavigateToSharkAi()
                            }
                        )
                    }
                }
            }
        }
    }

    if (uiState.previewQuestion != null) {
        QuickQuestionPreviewDialog(
            question = uiState.previewQuestion!!,
            onDismiss = { viewModel.setPreviewQuestion(null) },
            onSolveWithSharkAi = { q ->
                SharkAiHandoffManager.enqueueFromErrorQuestion(
                    imagePath = q.questionImageUri,
                    subject = q.subject,
                    topic = q.aiTopic ?: q.topic,
                    targetEngine = SharkAiEngine.SOLVER_ENGINE
                )
                onNavigateToSharkAi()
            },
            onTwinWithSharkAi = { q ->
                SharkAiHandoffManager.enqueueFromErrorQuestion(
                    imagePath = q.questionImageUri,
                    subject = q.subject,
                    topic = q.aiTopic ?: q.topic,
                    targetEngine = SharkAiEngine.TWIN_QUESTION_ENGINE
                )
                onNavigateToSharkAi()
            },
            onEditClassification = { q ->
                questionToReclassify = q
            }
        )
    }

    questionToReclassify?.let { targetQuestion ->
        EditQuestionClassificationDialog(
            question = targetQuestion,
            availableTopics = availableTopics,
            onDismiss = { questionToReclassify = null },
            onSave = { newSubject, newTopic ->
                viewModel.reclassifyQuestion(
                    questionId = targetQuestion.id,
                    newSubject = newSubject,
                    newTopic = newTopic,
                    aiTopic = newTopic
                ) {
                    Toast.makeText(
                        context,
                        "Soru '$newSubject • $newTopic' klasörüne taşındı.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                questionToReclassify = null
            },
            onAiReclassify = { onComplete, onError ->
                viewModel.reclassifyQuestionWithAi(
                    question = targetQuestion,
                    onResult = { aiSubject, aiTopic ->
                        onComplete(aiSubject, aiTopic)
                    },
                    onError = { errMsg ->
                        onError(errMsg)
                    }
                )
            }
        )
    }

    if (showAddDialog) {
        AddErrorQuestionDialog(
            onDismiss = { showAddDialog = false },
            onSave = { qUri, sUri, subject ->
                viewModel.addQuestion(qUri, sUri, subject, "Genel")
                showAddDialog = false
            }
        )
    }

    if (showVaultBackupDialog) {
        VaultBackupDialog(
            onDismiss = { showVaultBackupDialog = false },
            onDataRestored = { viewModel.refreshDueQuestions() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErrorQuestionCard(
    question: ErrorQuestionEntity,
    availableTopics: List<String> = emptyList(),
    onDelete: () -> Unit,
    onTopicChange: (String) -> Unit = {},
    onEditClassification: () -> Unit = {},
    onClick: () -> Unit = {},
    onSolveClick: () -> Unit = {},
    onTwinClick: () -> Unit = {}
) {
    val isDue = com.example.sharkmentor.core.fsrs.FsrsEngine.isDueNow(question)
    val stageLabel = remember(question.state, question.stability, question.dueDateMillis) {
        com.example.sharkmentor.core.fsrs.FsrsEngine.stageLabelFor(question)
    }
    var showTopicMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().height(235.dp).clickable { onClick() },
        shape = SharkDesignTokens.CardShape,
        border = SharkDesignTokens.cardBorder(),
        colors = CardDefaults.cardColors(containerColor = SharkDesignTokens.groupedSurfaceColor())
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                val imageModel = remember(question.questionImageUri) {
                    val raw = question.questionImageUri.trim()
                    when {
                        raw.isBlank() -> null
                        raw.startsWith("http://", ignoreCase = true) ||
                            raw.startsWith("https://", ignoreCase = true) ||
                            raw.startsWith("content://", ignoreCase = true) -> raw
                        raw.startsWith("file://") -> java.io.File(raw.removePrefix("file://")).takeIf { it.exists() && it.length() > 0L }
                        else -> java.io.File(raw).takeIf { it.exists() && it.length() > 0L }
                    }
                }
                if (imageModel != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(imageModel)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Question Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrokenImage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.hig_gorsel_bulunamadi_e371),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Due badge (aligned TopStart)
                if (isDue) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(MaterialTheme.colorScheme.error, RoundedCornerShape(SharkScale.RadiusXS))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            stringResource(R.string.hig_tekrar_2902),
                            color = MaterialTheme.colorScheme.onError,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 1-3-7 SRS Stage badge (aligned TopEnd)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            RoundedCornerShape(SharkScale.RadiusXS)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stageLabel,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // AI Topic chip — clickable to reassign topic or edit subject/topic
                Box(modifier = Modifier.align(Alignment.BottomStart)) {
                    Row(
                        modifier = Modifier
                            .padding(8.dp)
                            .background(
                                if (question.aiTopic != null)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)
                                else
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                RoundedCornerShape(SharkScale.RadiusXS)
                            )
                            .clickable { showTopicMenu = true }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = question.aiTopic ?: question.topic,
                            color = if (question.aiTopic != null)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Dersi / Konuyu Düzenle",
                            tint = if (question.aiTopic != null)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp)
                        )
                    }

                    // Topic reassignment & Subject/Topic edit Apple ModalBottomSheet
                    if (showTopicMenu) {
                        val topicSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        ModalBottomSheet(
                            onDismissRequest = { showTopicMenu = false },
                            sheetState = topicSheetState,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.hig_ders_ve_konu_bc97),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    TextButton(onClick = sharkHapticClick({ showTopicMenu = false })) {
                                        Text(stringResource(R.string.hig_bitti_52b3), fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                AppleGroupedCard {
                                    AppleSettingsNavRow(
                                        icon = Icons.Default.Edit,
                                        title = "Dersi / Konuyu Düzenle",
                                        subtitle = question.subject,
                                        iconTint = MaterialTheme.colorScheme.primary,
                                        onClick = {
                                            showTopicMenu = false
                                            onEditClassification()
                                        }
                                    )
                                }

                                AppleSectionHeader("KONULAR (${question.subject})")
                                val allTopics = (availableTopics + listOfNotNull(question.aiTopic, question.topic)).distinct()
                                AppleGroupedCard {
                                    allTopics.forEachIndexed { idx, topic ->
                                        val isSelected = topic == (question.aiTopic ?: question.topic)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onTopicChange(topic)
                                                    showTopicMenu = false
                                                }
                                                .padding(horizontal = 16.dp, vertical = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = topic,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        if (idx < allTopics.lastIndex) {
                                            AppleHairlineDivider(startIndent = 16.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Delete button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                }
            }

            // Task 6.1: Direct Shark AI Specialist Engine Launch Buttons (Soru Çözümü & Benzer Soru)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Color.Transparent)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onSolveClick,
                    modifier = Modifier.weight(1f).height(28.dp),
                    shape = RoundedCornerShape(SharkScale.RadiusSM),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.hig_soru_cozumu_1f5c),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = onTwinClick,
                    modifier = Modifier.weight(1f).height(28.dp),
                    shape = RoundedCornerShape(SharkScale.RadiusSM),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.hig_benzer_soru_63b0),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddErrorQuestionDialog(
    onDismiss: () -> Unit,
    onSave: (questionUri: String, solutionUri: String?, topic: String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var questionUri by remember { mutableStateOf<Uri?>(null) }
    var solutionUri by remember { mutableStateOf<Uri?>(null) }
    var selectedTopic by remember { mutableStateOf("Matematik") }
    var isSaving by remember { mutableStateOf(false) }

    val topics = listOf(
        "Matematik", "Fizik", "Kimya", "Biyoloji", "Türkçe / Edebiyat",
        "Tarih", "Coğrafya", "Felsefe / Din",
        "İngilizce", "Fransızca", "Almanca", "İtalyanca",
        "Genel Yetenek / Diğer"
    )

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.hig_yeni_hata_ekle_c5f1),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(onClick = onDismiss, enabled = !isSaving) {
                    Text(stringResource(R.string.hig_i_ptal_2517), fontWeight = FontWeight.Medium)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppleSectionHeader("DERS SEÇİMİ")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    topics.forEach { topic ->
                        val isSelected = topic == selectedTopic
                        Surface(
                            onClick = { selectedTopic = topic },
                            shape = SharkDesignTokens.PillShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else SharkDesignTokens.groupedSurfaceColor(),
                            border = if (isSelected) null else SharkDesignTokens.cardBorder(),
                        ) {
                            Text(
                                text = topic,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppleSectionHeader("SORU FOTOĞRAFI *")
                AppleGroupedCard {
                    Box(modifier = Modifier.padding(12.dp)) {
                        QuestionImagePickerWithCrop(
                            selectedImageUri = questionUri,
                            onImageSelected = { questionUri = it }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppleSectionHeader("ÇÖZÜM FOTOĞRAFI (İSTEĞE BAĞLI)")
                AppleGroupedCard {
                    Box(modifier = Modifier.padding(12.dp)) {
                        QuestionImagePickerWithCrop(
                            selectedImageUri = solutionUri,
                            onImageSelected = { solutionUri = it }
                        )
                    }
                }
            }

            Button(
                enabled = questionUri != null && !isSaving,
                shape = SharkDesignTokens.ButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                onClick = {
                    isSaving = true
                    coroutineScope.launch {
                        val savedQuestion = ImageStorageManager.processAndSaveImage(context, questionUri!!, isQuestion = true)
                        val savedSolution = solutionUri?.let { ImageStorageManager.processAndSaveImage(context, it, isQuestion = false) }
                        onSave(savedQuestion, savedSolution, selectedTopic)
                    }
                }
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(R.string.hig_kaydet_a927), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FlowRow(
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement
    ) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiTrainingFolderCard(
    folder: TrainingFolderEntity,
    onStartFolderTraining: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(230.dp)
            .height(108.dp),
        onClick = onStartFolderTraining,
        shape = SharkDesignTokens.CardShape,
        border = SharkDesignTokens.cardBorder(),
        colors = CardDefaults.cardColors(containerColor = SharkDesignTokens.groupedSurfaceColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = folder.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Surface(
                shape = SharkDesignTokens.SubCardShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStartFolderTraining() }
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.hig_pratik_yap_0395),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectFolderCard(
    folder: SubjectFolderItem,
    onClick: () -> Unit,
    onStartFolderTraining: () -> Unit = onClick
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp),
        onClick = onClick,
        shape = SharkDesignTokens.CardShape,
        border = SharkDesignTokens.cardBorder(),
        colors = CardDefaults.cardColors(containerColor = SharkDesignTokens.groupedSurfaceColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = folder.subjectName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.hig_f_soru_4248, folder.totalCount),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (folder.dueCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.error, SharkDesignTokens.PillShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hig_f_tekrar_3f96, folder.dueCount),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onError,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Surface(
                shape = SharkDesignTokens.SubCardShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStartFolderTraining() }
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.hig_pratik_yap_0395),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

data class TopicFolderItem(
    val topicName: String,
    val totalCount: Int,
    val dueCount: Int,
    val isAllWildcard: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicFolderCard(
    folder: TopicFolderItem,
    onClick: () -> Unit,
    onStartPractice: () -> Unit = onClick
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(134.dp),
        onClick = onClick,
        shape = SharkDesignTokens.CardShape,
        border = SharkDesignTokens.cardBorder(),
        colors = CardDefaults.cardColors(
            containerColor = if (folder.isAllWildcard)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f)
            else
                SharkDesignTokens.groupedSurfaceColor()
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.topicName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (folder.isAllWildcard) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.hig_f_soru_4248, folder.totalCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (folder.dueCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.error, SharkDesignTokens.PillShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hig_f_tekrar_3f96, folder.dueCount),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onError,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                shape = SharkDesignTokens.SubCardShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStartPractice() }
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (folder.isAllWildcard) "Tümünü Çöz" else "Pratik Yap",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
