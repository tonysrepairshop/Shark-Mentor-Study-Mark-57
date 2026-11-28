package com.example.sharkmentor.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharkmentor.core.ai.SharkTokenQuotaManager
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.core.dashboard.HomeDashboardEngine
import com.example.sharkmentor.core.dashboard.HomeDashboardSnapshot
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.timer.TimerState
import com.example.sharkmentor.core.util.TimeUtils
import com.example.sharkmentor.data.dashboard.DashboardLayoutPreferences
import com.example.sharkmentor.data.dashboard.DashboardWidgetPlacement
import com.example.sharkmentor.data.dashboard.DashboardWidgetSize
import com.example.sharkmentor.data.dashboard.DashboardWidgetType
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.example.sharkmentor.data.repository.StreakRepository
import com.example.sharkmentor.domain.engine.DailyFocusEngine
import com.example.sharkmentor.ui.coaching.DailyGoalConfigDialog
import com.example.sharkmentor.ui.components.ThemedMusicPlayerPage
import com.example.sharkmentor.ui.navigation.Screen
import com.example.sharkmentor.ui.viewmodel.TimerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class DashboardCatalogItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val aiPrompt: String? = null
)

/**
 * Mark 78 — 2026 Editorial Bento Study OS Dashboard (`Panel` tab).
 *
 * Crash-hardened architecture:
 * - ZERO SubcomposeLayouts (`LazyRow`, `BoxWithConstraints`, etc.) inside intrinsic-measured widget cards.
 * - Single-column rows render directly without `IntrinsicSize.Max`; multi-column small-tile rows
 *   match height cleanly with pure non-subcomposed children.
 * - Borderless tonal layering, generous whitespace, tabular numerals, inline Edit Mode (`K/O/B`),
 *   embedded live Kronometre/Pomodoro/90dk widget, and left split-pane Music Player.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    timerViewModel: TimerViewModel = viewModel(),
    onNavigateToRoute: (String) -> Unit = {},
    onLaunchSharkAiWithPrompt: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiScope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(context) {
        CoachingEngine.ensureInitialized(context)
        CoachingEngine.refreshTargetAndLedgerAsync(context)
        MusicPlayerHub.ensureInitialized(context)
        SharkTokenQuotaManager.ensureLoaded(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                MusicPlayerHub.refreshPermissionsAndSessions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val layoutPrefs = remember(context) { DashboardLayoutPreferences.getInstance(context) }
    val layoutState by layoutPrefs.layout.collectAsStateWithLifecycle()
    var isEditMode by remember { mutableStateOf(false) }
    var showAllToolsSheet by remember { mutableStateOf(false) }
    var showDailyGoalDialog by remember { mutableStateOf(false) }
    var showStreakGoalDialog by remember { mutableStateOf(false) }

    val timerState by timerViewModel.timerState.collectAsStateWithLifecycle()
    var selectedWidgetTimerMode by remember { mutableStateOf(TimerMode.STOPWATCH) }

    val musicPlayerEnabled by MusicPlayerHub.isEnabled.collectAsStateWithLifecycle()
    val musicSelectedSkin by MusicPlayerHub.selectedSkin.collectAsStateWithLifecycle()
    val musicPlaybackState by MusicPlayerHub.playbackState.collectAsStateWithLifecycle()
    val isHomeMusicPanelOpen by MusicPlayerHub.isHomePanelOpen.collectAsStateWithLifecycle()

    val targetContext by CoachingEngine.targetContext.collectAsStateWithLifecycle()
    val weekdayGoalMins by CoachingEngine.weekdayGoalMinutes.collectAsStateWithLifecycle()
    val weekendGoalMins by CoachingEngine.weekendGoalMinutes.collectAsStateWithLifecycle()
    val useAiGoal by CoachingEngine.useAiRecommendedGoal.collectAsStateWithLifecycle()

    val streakRepo = remember(context) { StreakRepository(context) }
    val streakState by streakRepo.streakState.collectAsStateWithLifecycle()

    val db = remember(context) { SharkMentorDatabase.getDatabase(context) }
    val todayBounds = remember { DailyFocusEngine.getTodayTimeBounds() }
    val todayDbMinutes by remember(db, todayBounds) {
        db.sessionDao().getTodayTotalFocusMinutes(todayBounds.first, todayBounds.second)
    }.collectAsStateWithLifecycle(initialValue = 0)
    val dueErrorCount by remember(db) { db.errorQuestionDao().getDueCountFlow() }
        .collectAsStateWithLifecycle(initialValue = 0)
    val allErrorQuestions by remember(db) { db.errorQuestionDao().getAllQuestions() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allNotes by remember(db) { db.noteDao().getAllNotesFlow() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allResources by remember(db) { db.goalsDao().getAllResourcesFlow() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allStudyTasks by remember(db) { db.studyPlanDao().observeAllTasks() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val latestNetProjection by remember(db) { db.netProjectionDao().getLatestProjection() }
        .collectAsStateWithLifecycle(initialValue = null)

    val userPrefs = remember(context) { UserPreferences.getInstance(context) }
    val syncedStudentName by userPrefs.studentNameFlow.collectAsStateWithLifecycle()
    val quotaSnapshot by SharkTokenQuotaManager.snapshot.collectAsStateWithLifecycle()

    val todayFormattedDate = remember {
        runCatching {
            val tr = Locale("tr", "TR")
            LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM • EEEE", tr))
                .replaceFirstChar { it.titlecase(tr) }
        }.getOrDefault("Bugün")
    }

    val isTimerActiveNow = timerState.timerPhase == TimerPhase.FOCUSING ||
        timerState.timerPhase == TimerPhase.PAUSED ||
        timerState.timerPhase == TimerPhase.MANDATORY_BREAK

    val activeRunningSeconds = if (
        (timerState.timerPhase == TimerPhase.FOCUSING || timerState.timerPhase == TimerPhase.PAUSED) &&
        timerState.currentMode != TimerMode.BREAK
    ) {
        (timerState.timeElapsedMillis / 1000L).coerceAtLeast(0L)
    } else 0L

    val todayTargetMinutes = remember(targetContext, weekdayGoalMins, weekendGoalMins, useAiGoal) {
        CoachingEngine.getTodayTargetMinutes(targetContext)
    }
    val dailyGoalStatus = remember(todayDbMinutes, activeRunningSeconds, todayTargetMinutes) {
        CoachingEngine.computeDailyGoalStatus(
            todayCompletedMinutes = todayDbMinutes ?: 0,
            activeRunningSeconds = activeRunningSeconds,
            targetMinutes = todayTargetMinutes
        )
    }

    val todayDayIndex = remember { LocalDate.now().dayOfWeek.value - 1 }
    val todayTasks = remember(allStudyTasks, todayDayIndex) {
        allStudyTasks.filter { it.dayIndex == todayDayIndex }
    }
    val currentHourNow = remember { LocalTime.now().hour }
    val snapshot = remember(
        currentHourNow,
        syncedStudentName,
        quotaSnapshot.isUnlimitedUnlocked,
        dailyGoalStatus.workedMinutes,
        dailyGoalStatus.targetMinutes,
        streakState.streakCount,
        streakState.streakGoalDays,
        dueErrorCount,
        allErrorQuestions.size,
        allNotes,
        allResources,
        todayTasks,
        latestNetProjection
    ) {
        HomeDashboardEngine.buildSnapshot(
            hour = currentHourNow,
            studentName = syncedStudentName,
            isJarvisActive = quotaSnapshot.isUnlimitedUnlocked,
            todayFocusMinutes = dailyGoalStatus.workedMinutes,
            todayTargetMinutes = dailyGoalStatus.targetMinutes,
            streakDays = streakState.streakCount,
            streakGoalDays = streakState.streakGoalDays,
            dueErrorCount = dueErrorCount,
            totalErrorCount = allErrorQuestions.size,
            notes = allNotes,
            resources = allResources,
            todayTasks = todayTasks,
            netProjection = latestNetProjection
        )
    }

    if (showDailyGoalDialog) {
        DailyGoalConfigDialog(
            weekdayMinutes = weekdayGoalMins,
            weekendMinutes = weekendGoalMins,
            useAiRecommendation = useAiGoal,
            targetContext = targetContext,
            onSave = { wd, we, ai ->
                CoachingEngine.setDailyGoals(context, wd, we, ai)
                showDailyGoalDialog = false
            },
            onDismiss = { showDailyGoalDialog = false }
        )
    }

    if (showStreakGoalDialog) {
        StreakGoalChallengeDialog(
            streakState = streakState,
            onSelectGoalDays = { targetDays ->
                val eval = streakRepo.setStreakGoalDays(targetDays)
                uiScope.launch(Dispatchers.IO) {
                    runCatching { com.example.sharkmentor.core.widget.WidgetUpdateManager.updateAllWidgets(context) }
                }
                if (eval.newlyUnlockedTiers.isEmpty()) {
                    Toast.makeText(context, "$targetDays günlük seri hedefin ayarlandı!", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showStreakGoalDialog = false }
        )
    }

    if (showAllToolsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val catalogItems = remember {
            listOf(
                DashboardCatalogItem("Grafikli Çöz", "Fonksiyon & geometri SVG çözücü", Icons.Rounded.AutoAwesome, Screen.Shark.route, "/detayli "),
                DashboardCatalogItem("Simülasyon Lab", "İnteraktif fizik, kimya, biyoloji", Icons.Rounded.Bolt, Screen.Shark.route, "/simulasyon "),
                DashboardCatalogItem("Akıllı Plan Kur", "AI ile haftalık etüt programı", Icons.Rounded.CalendarMonth, Screen.Shark.route, "/plan "),
                DashboardCatalogItem("Odak Masası", "Pomodoro, Kronometre & 90 dk", Icons.Rounded.Timer, Screen.Focus.route),
                DashboardCatalogItem("Hata Bankası", "FSRS 1-3-7 tekrar & ikiz soru", Icons.Rounded.FitnessCenter, Screen.ErrorBank.route),
                DashboardCatalogItem("Stüdyo & PDF", "Kalem, Kement AI & El Yazısı→Metin", Icons.Rounded.StickyNote2, Screen.Notes.route),
                DashboardCatalogItem("Kütüphane", "Kitap filtreleme & video kampları", Icons.Rounded.LibraryBooks, Screen.Resources.route),
                DashboardCatalogItem("Detaylı Analiz", "Net tahmin sihirbazı & grafikler", Icons.Rounded.BarChart, Screen.DetailedAnalytics.route),
                DashboardCatalogItem("Shark Lig", "Haftalık lig ve arkadaş yarışı", Icons.Rounded.Star, Screen.SharkLeague.route),
                DashboardCatalogItem("PACE / KEEP", "Soru başına süre & hız sayacı", Icons.Rounded.Speed, Screen.PaceKeep.route),
                DashboardCatalogItem("Zen Odası", "Nefes, ambiyans & zihin tazeleyici", Icons.Rounded.SelfImprovement, "zen_room"),
                DashboardCatalogItem("Ders Programı", "Haftalık sabit okul/kurs saatleri", Icons.Rounded.Event, Screen.Schedule.route)
            )
        }
        ModalBottomSheet(
            onDismissRequest = { showAllToolsSheet = false },
            sheetState = sheetState,
            containerColor = colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Tüm Araçlar",
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "SharkMentor modüllerine tek dokunuşla geç.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                catalogItems.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            Surface(
                                onClick = {
                                    showAllToolsSheet = false
                                    if (item.aiPrompt != null) {
                                        onLaunchSharkAiWithPrompt(item.aiPrompt)
                                    } else {
                                        onNavigateToRoute(item.route)
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = colorScheme.surfaceContainerLow,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colorScheme.primary.copy(alpha = 0.12f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = null,
                                                tint = colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.sp,
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Full-Page BoxWithConstraints with Split-Pane Left Music Player (shrinks & aligns Dashboard right on wide layouts!)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        val isWideLayout = maxWidth >= 600.dp
        val panelVisible = musicPlayerEnabled && isHomeMusicPanelOpen
        val panelWidth = if (isWideLayout) {
            (maxWidth * 0.30f).coerceIn(248.dp, 304.dp)
        } else {
            (maxWidth * 0.78f).coerceIn(256.dp, 312.dp)
        }

        val dashboardStartPadding by animateDpAsState(
            targetValue = if (isWideLayout && panelVisible) panelWidth + 18.dp else 0.dp,
            animationSpec = tween(durationMillis = 280),
            label = "dashboard_music_shift_start"
        )
        val dashboardEndPadding by animateDpAsState(
            targetValue = if (isWideLayout && panelVisible) 14.dp else 0.dp,
            animationSpec = tween(durationMillis = 280),
            label = "dashboard_music_shift_end"
        )

        val effectiveContentWidth = maxWidth - dashboardStartPadding - dashboardEndPadding
        val smallColumns = if (effectiveContentWidth >= 780.dp) 3 else 2
        val visualRows = remember(layoutState, smallColumns) {
            layoutState.buildVisualRows(maxSmallPerRow = smallColumns)
        }

        // Main Full-Page Scrollable Editorial Dashboard
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = dashboardStartPadding, end = dashboardEndPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Calm Editorial Header (Date eyebrow + Title + Soft tonal actions)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isEditMode) "YERLEŞİM DÜZENLEME" else todayFormattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isEditMode) "Paneli Özelleştir" else "Bugün",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isEditMode) {
                        TextButton(
                            onClick = {
                                layoutPrefs.resetToDefault()
                                Toast.makeText(context, "Panel düzeni sıfırlandı.", Toast.LENGTH_SHORT).show()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sıfırla", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (musicPlayerEnabled) {
                        Surface(
                            onClick = { MusicPlayerHub.toggleHomePanel() },
                            shape = RoundedCornerShape(999.dp),
                            color = if (panelVisible || musicPlaybackState.isPlaying) {
                                colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                colorScheme.surfaceContainerHigh.copy(alpha = 0.75f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = "Müzik Oynatıcı",
                                    tint = if (panelVisible || musicPlaybackState.isPlaying) colorScheme.primary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (panelVisible) "Gizle" else "Müzik",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (panelVisible || musicPlaybackState.isPlaying) colorScheme.primary else colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { isEditMode = !isEditMode },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isEditMode) colorScheme.primary else colorScheme.surfaceContainerHigh.copy(alpha = 0.75f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = if (isEditMode) "Bitti" else "Düzenle",
                                tint = if (isEditMode) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isEditMode) "Bitti" else "Düzenle",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isEditMode) colorScheme.onPrimary else colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (isEditMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.primary.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Kart boyutunu (K: Küçük • O: Orta • B: Büyük) seç, ↑↓ ile sırasını kaydır veya gizleyip alttan ekle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Render visible widget rows (crash-safe: IntrinsicSize.Max ONLY on multi-column rows, ZERO LazyRow inside!)
            if (visualRows.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Panelde aktif kart yok",
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Düzenle modundan istediğin kartları ekleyebilir veya varsayılan düzene dönebilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { layoutPrefs.resetToDefault() }, shape = RoundedCornerShape(14.dp)) {
                            Text("Varsayılan Paneli Yükle")
                        }
                    }
                }
            } else {
                val visibleOrder = layoutState.visiblePlacements
                visualRows.forEach { rowItems ->
                    if (rowItems.size == 1) {
                        val placement = rowItems.first()
                        val visIdx = visibleOrder.indexOfFirst { it.type == placement.type }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isEditMode) {
                                WidgetEditControlBar(
                                    placement = placement,
                                    canMoveUp = visIdx > 0,
                                    canMoveDown = visIdx >= 0 && visIdx < visibleOrder.lastIndex,
                                    onSelectSize = { layoutPrefs.setWidgetSize(placement.type, it) },
                                    onMoveUp = { layoutPrefs.moveWidgetUp(placement.type) },
                                    onMoveDown = { layoutPrefs.moveWidgetDown(placement.type) },
                                    onHide = { layoutPrefs.toggleWidget(placement.type) }
                                )
                            }
                            RenderDashboardWidget(
                                placement = placement,
                                fillCardHeight = false,
                                snapshot = snapshot,
                                timerState = timerState,
                                selectedTimerMode = selectedWidgetTimerMode,
                                onSelectTimerMode = { selectedWidgetTimerMode = it },
                                onStartTimer = { mode ->
                                    timerViewModel.startTimer(mode, timerState.activeSubject.ifBlank { "Genel" })
                                },
                                onPauseTimer = timerViewModel::pauseTimer,
                                onResumeTimer = timerViewModel::resumeTimer,
                                onResetTimer = timerViewModel::resetTimer,
                                isTimerActiveNow = isTimerActiveNow,
                                onEditDailyGoal = { showDailyGoalDialog = true },
                                onOpenStreakDialog = { showStreakGoalDialog = true },
                                onOpenAllTools = { showAllToolsSheet = true },
                                onNavigateToRoute = onNavigateToRoute,
                                onLaunchSharkAiWithPrompt = onLaunchSharkAiWithPrompt
                            )
                        }
                    } else {
                        // Multi-column SMALL tiles: guaranteed SubcomposeLayout-free for safe equal-height IntrinsicSize.Max
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { placement ->
                                val visIdx = visibleOrder.indexOfFirst { it.type == placement.type }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isEditMode) {
                                        WidgetEditControlBar(
                                            placement = placement,
                                            canMoveUp = visIdx > 0,
                                            canMoveDown = visIdx >= 0 && visIdx < visibleOrder.lastIndex,
                                            onSelectSize = { layoutPrefs.setWidgetSize(placement.type, it) },
                                            onMoveUp = { layoutPrefs.moveWidgetUp(placement.type) },
                                            onMoveDown = { layoutPrefs.moveWidgetDown(placement.type) },
                                            onHide = { layoutPrefs.toggleWidget(placement.type) }
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f, fill = true)
                                            .fillMaxWidth()
                                    ) {
                                        RenderDashboardWidget(
                                            placement = placement,
                                            fillCardHeight = true,
                                            snapshot = snapshot,
                                            timerState = timerState,
                                            selectedTimerMode = selectedWidgetTimerMode,
                                            onSelectTimerMode = { selectedWidgetTimerMode = it },
                                            onStartTimer = { mode ->
                                                timerViewModel.startTimer(mode, timerState.activeSubject.ifBlank { "Genel" })
                                            },
                                            onPauseTimer = timerViewModel::pauseTimer,
                                            onResumeTimer = timerViewModel::resumeTimer,
                                            onResetTimer = timerViewModel::resetTimer,
                                            isTimerActiveNow = isTimerActiveNow,
                                            onEditDailyGoal = { showDailyGoalDialog = true },
                                            onOpenStreakDialog = { showStreakGoalDialog = true },
                                            onOpenAllTools = { showAllToolsSheet = true },
                                            onNavigateToRoute = onNavigateToRoute,
                                            onLaunchSharkAiWithPrompt = onLaunchSharkAiWithPrompt
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hidden Widgets Add-Back Tray in Edit Mode
            if (isEditMode && layoutState.hiddenPlacements.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Eklenebilir Kartlar",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    layoutState.hiddenPlacements.forEach { hidden ->
                        Surface(
                            onClick = { layoutPrefs.toggleWidget(hidden.type) },
                            shape = RoundedCornerShape(18.dp),
                            color = colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hidden.type.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = hidden.type.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colorScheme.primary.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Ekle",
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Ekle",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }

        // Narrow phone scrim when left music drawer is open
        if (!isWideLayout) {
            AnimatedVisibility(
                visible = panelVisible,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(200))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.36f))
                        .clickable { MusicPlayerHub.setHomePanelOpen(false) }
                )
            }
        }

        // Compact Left Music Player Panel (slides in smoothly from the left without dominating screen!)
        AnimatedVisibility(
            visible = panelVisible,
            enter = slideInHorizontally(tween(280)) { -it } + fadeIn(tween(220)),
            exit = slideOutHorizontally(tween(240)) { -it } + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Box(
                modifier = Modifier
                    .width(panelWidth)
                    .fillMaxHeight()
                    .padding(start = 10.dp, top = 8.dp, bottom = 8.dp)
            ) {
                ThemedMusicPlayerPage(
                    playbackState = musicPlaybackState,
                    selectedSkin = musicSelectedSkin,
                    onSelectSkin = { chosenSkin -> MusicPlayerHub.setSkin(context, chosenSkin) },
                    compactMode = false,
                    showSlideToDeskHint = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun WidgetEditControlBar(
    placement: DashboardWidgetPlacement,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onSelectSize: (DashboardWidgetSize) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onHide: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                DashboardWidgetSize.entries.forEach { sz ->
                    val selected = placement.size == sz
                    Surface(
                        onClick = { onSelectSize(sz) },
                        shape = RoundedCornerShape(7.dp),
                        color = if (selected) colorScheme.primary else colorScheme.surface
                    ) {
                        Text(
                            text = sz.shortLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Yukarı",
                        tint = if (canMoveUp) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Aşağı",
                        tint = if (canMoveDown) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onHide, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Gizle",
                        tint = colorScheme.error,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RenderDashboardWidget(
    placement: DashboardWidgetPlacement,
    fillCardHeight: Boolean,
    snapshot: HomeDashboardSnapshot,
    timerState: TimerState,
    selectedTimerMode: TimerMode,
    onSelectTimerMode: (TimerMode) -> Unit,
    onStartTimer: (TimerMode) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onResetTimer: () -> Unit,
    isTimerActiveNow: Boolean,
    onEditDailyGoal: () -> Unit,
    onOpenStreakDialog: () -> Unit,
    onOpenAllTools: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onLaunchSharkAiWithPrompt: (String) -> Unit
) {
    val size = placement.size
    val cardModifier = if (fillCardHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()

    when (placement.type) {
        DashboardWidgetType.HERO_FOCUS -> HeroFocusWidgetCard(
            size = size,
            snapshot = snapshot,
            onEditDailyGoal = onEditDailyGoal,
            onOpenStreakDialog = onOpenStreakDialog,
            onOpenFocusDesk = { onNavigateToRoute(Screen.Focus.route) },
            modifier = cardModifier
        )

        DashboardWidgetType.LIVE_TIMER -> EmbeddedLiveTimerWidgetCard(
            size = size,
            timerState = timerState,
            selectedMode = selectedTimerMode,
            isTimerActiveNow = isTimerActiveNow,
            onSelectMode = onSelectTimerMode,
            onStart = { onStartTimer(selectedTimerMode) },
            onPause = onPauseTimer,
            onResume = onResumeTimer,
            onReset = onResetTimer,
            onOpenFullDesk = { onNavigateToRoute(Screen.Focus.route) },
            modifier = cardModifier
        )

        DashboardWidgetType.SHARK_AI -> SharkAiWidgetCard(
            size = size,
            onOpenShark = { onNavigateToRoute(Screen.Shark.route) },
            onLaunchPrompt = onLaunchSharkAiWithPrompt,
            modifier = cardModifier
        )

        DashboardWidgetType.ERROR_BANK -> ResizableBentoMetricCard(
            size = size,
            icon = Icons.Rounded.FitnessCenter,
            badge = snapshot.errorCardBadge,
            title = snapshot.errorCardTitle,
            subtitle = snapshot.errorCardSubtitle,
            accent = if (snapshot.errorCardHighlighted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
            highlighted = snapshot.errorCardHighlighted,
            onClick = { onNavigateToRoute(Screen.ErrorBank.route) },
            modifier = cardModifier
        )

        DashboardWidgetType.STUDIO_NOTES -> ResizableBentoMetricCard(
            size = size,
            icon = Icons.Rounded.StickyNote2,
            badge = snapshot.studioCardBadge,
            title = snapshot.studioCardTitle,
            subtitle = snapshot.studioCardSubtitle,
            accent = MaterialTheme.colorScheme.secondary,
            highlighted = false,
            onClick = { onNavigateToRoute(Screen.Notes.route) },
            modifier = cardModifier
        )

        DashboardWidgetType.LIBRARY_BOOKS -> ResizableBentoMetricCard(
            size = size,
            icon = Icons.Rounded.LibraryBooks,
            badge = snapshot.libraryCardBadge,
            title = snapshot.libraryCardTitle,
            subtitle = snapshot.libraryCardSubtitle,
            accent = MaterialTheme.colorScheme.primary,
            highlighted = false,
            progressFraction = snapshot.libraryProgressFraction,
            onClick = { onNavigateToRoute(Screen.Resources.route) },
            modifier = cardModifier
        )

        DashboardWidgetType.TODAY_PLAN -> ResizableBentoMetricCard(
            size = size,
            icon = Icons.Rounded.CalendarMonth,
            badge = snapshot.planCardBadge,
            title = snapshot.planCardTitle,
            subtitle = snapshot.planCardSubtitle,
            accent = MaterialTheme.colorScheme.tertiary,
            highlighted = false,
            onClick = { onNavigateToRoute(snapshot.planCardRoute) },
            modifier = cardModifier
        )

        DashboardWidgetType.QUICK_TOOLS -> QuickToolsWidgetCard(
            size = size,
            onNavigateToRoute = onNavigateToRoute,
            onOpenAllTools = onOpenAllTools,
            modifier = cardModifier
        )
    }
}

@Composable
private fun HeroFocusWidgetCard(
    size: DashboardWidgetSize,
    snapshot: HomeDashboardSnapshot,
    onEditDailyGoal: () -> Unit,
    onOpenStreakDialog: () -> Unit,
    onOpenFocusDesk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.focusProgressFraction,
        animationSpec = tween(600),
        label = "hero_widget_ring"
    )
    Surface(
        onClick = onOpenFocusDesk,
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            colorScheme.primaryContainer.copy(alpha = 0.34f),
                            colorScheme.surfaceContainer.copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(if (size == DashboardWidgetSize.SMALL) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (size == DashboardWidgetSize.SMALL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenStreakDialog,
                        shape = RoundedCornerShape(999.dp),
                        color = colorScheme.primary.copy(alpha = 0.13f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.WaterDrop, null, tint = colorScheme.primary, modifier = Modifier.size(11.dp))
                            Text("${snapshot.streakDays}g", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colorScheme.primary)
                        }
                    }
                    Text(
                        text = "%${snapshot.focusProgressPercent}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.primary
                    )
                }
                Text(
                    text = HomeDashboardEngine.formatDurationCompact(snapshot.todayFocusMinutes),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "Hedef ${HomeDashboardEngine.formatDurationCompact(snapshot.todayTargetMinutes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = colorScheme.primary,
                    trackColor = colorScheme.outlineVariant.copy(alpha = 0.28f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onOpenStreakDialog,
                            shape = RoundedCornerShape(999.dp),
                            color = colorScheme.primary.copy(alpha = 0.13f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.WaterDrop, null, tint = colorScheme.primary, modifier = Modifier.size(12.dp))
                                Text("${snapshot.streakDays} gün seri", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.primary)
                            }
                        }
                        Text(
                            text = snapshot.greetingTitle,
                            style = if (size == DashboardWidgetSize.LARGE) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = snapshot.greetingSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(if (size == DashboardWidgetSize.LARGE) 86.dp else 72.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEditDailyGoal),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = colorScheme.outlineVariant.copy(alpha = 0.30f)
                        val progressColor = colorScheme.primary
                        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = progressColor,
                                startAngle = -90f,
                                sweepAngle = (360f * animatedProgress).coerceAtLeast(if (snapshot.todayFocusMinutes > 0) 14f else 0f),
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = HomeDashboardEngine.formatDurationCompact(snapshot.todayFocusMinutes),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "/ ${HomeDashboardEngine.formatDurationCompact(snapshot.todayTargetMinutes)}",
                                fontSize = 9.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (size == DashboardWidgetSize.LARGE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenFocusDesk,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Timer, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Odak Masası", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onEditDailyGoal,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Hedefi Düzenle", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmbeddedLiveTimerWidgetCard(
    size: DashboardWidgetSize,
    timerState: TimerState,
    selectedMode: TimerMode,
    isTimerActiveNow: Boolean,
    onSelectMode: (TimerMode) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onOpenFullDesk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val displayMode = if (isTimerActiveNow) timerState.currentMode else selectedMode
    val displayMillis = if (isTimerActiveNow) timerState.displayMillis else selectedMode.initialMillis
    val formattedClock = TimeUtils.formatAdaptiveTime(displayMillis)
    val isFocusing = timerState.timerPhase == TimerPhase.FOCUSING
    val isPaused = timerState.timerPhase == TimerPhase.PAUSED
    val modeChoices = remember { listOf(TimerMode.STOPWATCH, TimerMode.POMODORO, TimerMode.BLOCK_90) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow,
        border = if (isFocusing) BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.42f)) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (size == DashboardWidgetSize.SMALL) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (size == DashboardWidgetSize.SMALL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Timer, null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = displayMode.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formattedClock,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.onSurface,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            when {
                                isFocusing -> onPause()
                                isPaused -> onResume()
                                else -> onStart()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isFocusing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = when {
                                isFocusing -> "Duraklat"
                                isPaused -> "Devam"
                                else -> "Başlat"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    if (isTimerActiveNow) {
                        Surface(
                            onClick = onReset,
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.errorContainer
                        ) {
                            Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Bitir", tint = colorScheme.onErrorContainer, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Timer, null, tint = colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = "Canlı Odak Sayacı",
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = onOpenFullDesk,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Tam Masa", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (!isTimerActiveNow) {
                    // Clean 2026 segmented pill track (zero harsh borders)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            modeChoices.forEach { m ->
                                val selected = selectedMode == m
                                Surface(
                                    onClick = { onSelectMode(m) },
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (selected) colorScheme.surface else Color.Transparent,
                                    shadowElevation = if (selected) 1.dp else 0.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = m.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = formattedClock,
                            fontSize = if (size == DashboardWidgetSize.LARGE) 38.sp else 30.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = colorScheme.onSurface
                        )
                        if (isTimerActiveNow && timerState.activeSubject.isNotBlank()) {
                            Text(
                                text = "${displayMode.displayName} • ${timerState.activeSubject}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.primary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                when {
                                    isFocusing -> onPause()
                                    isPaused -> onResume()
                                    else -> onStart()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (isFocusing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = when {
                                    isFocusing -> "Duraklat"
                                    isPaused -> "Devam"
                                    else -> "Başlat"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (isTimerActiveNow) {
                            Surface(
                                onClick = onReset,
                                shape = RoundedCornerShape(14.dp),
                                color = colorScheme.errorContainer
                            ) {
                                Box(modifier = Modifier.padding(11.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Bitir", tint = colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharkAiWidgetCard(
    size: DashboardWidgetSize,
    onOpenShark: () -> Unit,
    onLaunchPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onOpenShark,
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.primaryContainer.copy(alpha = 0.42f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (size == DashboardWidgetSize.SMALL) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = colorScheme.primary,
                    modifier = Modifier.size(if (size == DashboardWidgetSize.SMALL) 34.dp else 38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = colorScheme.onPrimary, modifier = Modifier.size(19.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (size == DashboardWidgetSize.SMALL) "Shark AI" else "Shark AI Stüdyosu",
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (size == DashboardWidgetSize.SMALL) "Grafikli çözüm & lab" else "Fonksiyon grafiği çizen çözücü, interaktif simülasyon ve plan koçu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (size != DashboardWidgetSize.SMALL) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }

            if (size == DashboardWidgetSize.SMALL) {
                Surface(
                    onClick = { onLaunchPrompt("/detayli ") },
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Grafikli Çöz",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("Grafikli Çöz", "/detayli", "/detayli "),
                        Triple("Simülasyon", "/simulasyon", "/simulasyon "),
                        Triple("Plan Kur", "/plan", "/plan ")
                    ).forEach { (label, badge, prompt) ->
                        Surface(
                            onClick = { onLaunchPrompt(prompt) },
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surface.copy(alpha = 0.90f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = if (size == DashboardWidgetSize.LARGE) 11.dp else 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface, maxLines = 1)
                                Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = colorScheme.primary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResizableBentoMetricCard(
    size: DashboardWidgetSize,
    icon: ImageVector,
    badge: String,
    title: String,
    subtitle: String,
    accent: Color,
    highlighted: Boolean,
    progressFraction: Float? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (highlighted) colorScheme.tertiaryContainer.copy(alpha = 0.36f) else colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        if (size == DashboardWidgetSize.MEDIUM) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = accent.copy(alpha = 0.13f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(shape = RoundedCornerShape(999.dp), color = accent.copy(alpha = 0.13f)) {
                            Text(
                                text = badge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (progressFraction != null) {
                        LinearProgressIndicator(
                            progress = { progressFraction.coerceIn(0f, 1f) },
                            color = accent,
                            trackColor = colorScheme.outlineVariant.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = accent.copy(alpha = 0.8f), modifier = Modifier.size(17.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (size == DashboardWidgetSize.LARGE) 18.dp else 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.13f),
                            modifier = Modifier.size(if (size == DashboardWidgetSize.LARGE) 40.dp else 34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = accent, modifier = Modifier.size(if (size == DashboardWidgetSize.LARGE) 20.dp else 18.dp))
                            }
                        }
                        Surface(shape = RoundedCornerShape(999.dp), color = accent.copy(alpha = 0.13f)) {
                            Text(
                                text = badge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = title,
                            style = if (size == DashboardWidgetSize.LARGE) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = if (size == DashboardWidgetSize.LARGE) 4 else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (progressFraction != null) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction.coerceIn(0f, 1f) },
                        color = accent,
                        trackColor = colorScheme.outlineVariant.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickToolsWidgetCard(
    size: DashboardWidgetSize,
    onNavigateToRoute: (String) -> Unit,
    onOpenAllTools: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val tools = remember {
        listOf(
            Triple("Detaylı Analiz", Icons.Rounded.BarChart, Screen.DetailedAnalytics.route),
            Triple("Shark Lig", Icons.Rounded.Star, Screen.SharkLeague.route),
            Triple("PACE / KEEP", Icons.Rounded.Speed, Screen.PaceKeep.route),
            Triple("Zen Odası", Icons.Rounded.SelfImprovement, "zen_room"),
            Triple("Ders Programı", Icons.Rounded.Event, Screen.Schedule.route),
            Triple("Geçmiş", Icons.Rounded.History, Screen.History.route)
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Bolt, null, tint = colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (size == DashboardWidgetSize.SMALL) "Araçlar" else "Hızlı Araçlar",
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface
                    )
                }
                Surface(
                    onClick = onOpenAllTools,
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Tümünü Gör",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (size == DashboardWidgetSize.LARGE) {
                tools.chunked(3).forEach { rowTools ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTools.forEach { (label, icon, route) ->
                            Surface(
                                onClick = { onNavigateToRoute(route) },
                                shape = RoundedCornerShape(14.dp),
                                color = colorScheme.surface,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(icon, null, tint = colorScheme.primary, modifier = Modifier.size(19.dp))
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            } else {
                // Uses horizontalScroll Row (NOT LazyRow / SubcomposeLayout) so intrinsic measurements are 100% crash-free!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tools.forEach { (label, icon, route) ->
                        Surface(
                            onClick = { onNavigateToRoute(route) },
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(icon, null, tint = colorScheme.primary, modifier = Modifier.size(15.dp))
                                Text(label, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
