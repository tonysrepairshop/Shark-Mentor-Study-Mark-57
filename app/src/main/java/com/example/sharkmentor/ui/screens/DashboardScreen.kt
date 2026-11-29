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
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharkmentor.core.ai.SharkTokenQuotaManager
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.audio.ZenAudioManager
import com.example.sharkmentor.core.audio.ZenSound
import com.example.sharkmentor.core.calendar.DeviceCalendarEvent
import com.example.sharkmentor.core.calendar.SharkCalendarManager
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.core.dashboard.HomeDashboardEngine
import com.example.sharkmentor.core.dashboard.HomeDashboardSnapshot
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.timer.TimerState
import com.example.sharkmentor.core.util.TimeUtils
import com.example.sharkmentor.data.dashboard.DashboardBoardSurface
import com.example.sharkmentor.data.dashboard.DashboardLayoutPreferences
import com.example.sharkmentor.data.dashboard.DashboardWidgetPlacement
import com.example.sharkmentor.data.dashboard.DashboardWidgetSize
import com.example.sharkmentor.data.dashboard.DashboardWidgetType
import com.example.sharkmentor.data.dashboard.GridBoardLayoutEngine
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.StudyTaskEntity
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.example.sharkmentor.data.repository.StreakRepository
import com.example.sharkmentor.data.weather.WeatherSettings
import com.example.sharkmentor.data.weather.WeatherUiState
import com.example.sharkmentor.domain.engine.DailyFocusEngine
import com.example.sharkmentor.ui.coaching.DailyGoalConfigDialog
import com.example.sharkmentor.ui.components.ThemedMusicPlayerPage
import com.example.sharkmentor.ui.components.TodayCalendarSheet
import com.example.sharkmentor.ui.components.weatherIconForCode
import com.example.sharkmentor.ui.navigation.Screen
import com.example.sharkmentor.ui.navigation.SmartNavigationResolver
import com.example.sharkmentor.ui.viewmodel.TimerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private data class DashboardCatalogItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val aiPrompt: String? = null
)

/**
 * Mark 79 — Tactile Study Board ("Çalışma Tahtası") Dashboard (`Panel` tab).
 *
 * - Subtle selectable study-board canvas texture (`Noktalı • Izgara • Düz`).
 * - Top Live Telemetry Strip (Focus %, Streak, Due FSRS Errors, Weather/Countdown).
 * - 5-step precision sizing (`1×1 • 1×2 • 2×1 • 2×2 • 2×3`), reorder `↑↓`, hide/add-back across 14 widgets.
 * - Includes Koçluk Yol Haritası shortcut, inline-editable Sticky Note, Exam Countdown, Weather & Ambience,
 *   Shark League, PACE/KEEP, embedded live Kronometre/Sayaç, and left split-pane Music Player.
 * - ZERO SubcomposeLayouts (`LazyRow`, `LazyColumn`, `TabRow`) inside intrinsic rows -> 100% crash-free.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    weatherState: WeatherUiState = WeatherUiState(),
    weatherSettings: WeatherSettings = WeatherSettings(),
    countdownText: String = "",
    onWeatherClick: () -> Unit = {},
    timerViewModel: TimerViewModel = viewModel(),
    onNavigateToRoute: (String) -> Unit = {},
    onLaunchSharkAiWithPrompt: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiScope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    var todayCalendarEvents by remember { mutableStateOf<List<DeviceCalendarEvent>>(emptyList()) }
    var hasCalendarReadPermission by remember { mutableStateOf(SharkCalendarManager.hasReadPermission(context)) }
    var calendarRefreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(context, calendarRefreshNonce) {
        CoachingEngine.ensureInitialized(context)
        CoachingEngine.refreshTargetAndLedgerAsync(context)
        com.example.sharkmentor.core.coaching.BookCampManager.ensureLoaded(context)
        MusicPlayerHub.ensureInitialized(context)
        SharkTokenQuotaManager.ensureLoaded(context)
        val canReadCal = SharkCalendarManager.hasReadPermission(context)
        hasCalendarReadPermission = canReadCal
        todayCalendarEvents = if (canReadCal) {
            withContext(Dispatchers.IO) { SharkCalendarManager.readTodayEvents(context) }
        } else {
            emptyList()
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                MusicPlayerHub.refreshPermissionsAndSessions(context)
                calendarRefreshNonce += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val layoutPrefs = remember(context) { DashboardLayoutPreferences.getInstance(context) }
    val layoutState by layoutPrefs.layout.collectAsStateWithLifecycle()
    var isEditMode by remember { mutableStateOf(false) }
    var showAllToolsSheet by remember { mutableStateOf(false) }
    var showAddWidgetSheet by remember { mutableStateOf(false) }
    var showTodayCalendarSheet by remember { mutableStateOf(false) }
    var showDailyGoalDialog by remember { mutableStateOf(false) }
    var showStreakGoalDialog by remember { mutableStateOf(false) }
    var showStickyNoteDialog by remember { mutableStateOf(false) }
    var stickyDraft by remember { mutableStateOf("") }
    var pendingFocusLaunchMode by remember { mutableStateOf<TimerMode?>(null) }

    val timerState by timerViewModel.timerState.collectAsStateWithLifecycle()
    var selectedWidgetTimerMode by remember { mutableStateOf(TimerMode.STOPWATCH) }

    val musicPlayerEnabled by MusicPlayerHub.isEnabled.collectAsStateWithLifecycle()
    val musicSelectedSkin by MusicPlayerHub.selectedSkin.collectAsStateWithLifecycle()
    val musicPlaybackState by MusicPlayerHub.playbackState.collectAsStateWithLifecycle()
    val isHomeMusicPanelOpen by MusicPlayerHub.isHomePanelOpen.collectAsStateWithLifecycle()
    val activeZenSound by ZenAudioManager.currentSound.collectAsStateWithLifecycle()

    val comprehensiveSupportEnabled by CoachingEngine.comprehensiveSupportEnabled.collectAsStateWithLifecycle()
    val targetContext by CoachingEngine.targetContext.collectAsStateWithLifecycle()
    val weekdayGoalMins by CoachingEngine.weekdayGoalMinutes.collectAsStateWithLifecycle()
    val weekendGoalMins by CoachingEngine.weekendGoalMinutes.collectAsStateWithLifecycle()
    val useAiGoal by CoachingEngine.useAiRecommendedGoal.collectAsStateWithLifecycle()
    val customFocusTitles by CoachingEngine.customFocusTitles.collectAsStateWithLifecycle()
    val selectedFocusTitle by CoachingEngine.selectedFocusTitle.collectAsStateWithLifecycle()
    val focusSubNote by CoachingEngine.focusSubNote.collectAsStateWithLifecycle()
    val availableFocusTitles = remember(targetContext.examType, customFocusTitles) {
        CoachingEngine.availableFocusTitles(targetContext.examType)
    }

    val bookCampBindings by com.example.sharkmentor.core.coaching.BookCampManager.bindingsByResourceId
        .collectAsStateWithLifecycle()
    val lastWatchedBookId by com.example.sharkmentor.core.coaching.BookCampManager.lastWatchedResourceId
        .collectAsStateWithLifecycle()

    val streakRepo = remember(context) { StreakRepository(context) }
    val streakState by streakRepo.streakState.collectAsStateWithLifecycle()

    val db = remember(context) { SharkMentorDatabase.getDatabase(context) }
    val todayBounds = remember { DailyFocusEngine.getTodayTimeBounds() }
    val todayDbMinutes by remember(db, todayBounds) {
        db.sessionDao().getTodayTotalFocusMinutes(todayBounds.first, todayBounds.second)
    }.collectAsStateWithLifecycle(initialValue = 0)
    val allErrorQuestions by remember(db) { db.errorQuestionDao().getAllQuestions() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var dueClockTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000L)
            dueClockTick = System.currentTimeMillis()
        }
    }
    val dueErrorCount = remember(allErrorQuestions, dueClockTick) {
        allErrorQuestions.count { q ->
            com.example.sharkmentor.core.fsrs.FsrsEngine.isDueNow(q, dueClockTick)
        }
    }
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
    val videoCampResourceIds = remember(bookCampBindings) {
        bookCampBindings.filterValues { binding ->
            binding.videoTrackingEnabled && (binding.episodes.isNotEmpty() || binding.playlistUrl.isNotBlank())
        }.keys
    }
    val episodeLabelsByResourceId = remember(bookCampBindings) {
        bookCampBindings.mapValues { (_, binding) ->
            val currentEp = binding.episodes.firstOrNull { it.dayNumber == binding.currentDay }
                ?: binding.episodes.firstOrNull { !it.isCompleted }
                ?: binding.episodes.firstOrNull()
            if (currentEp != null) {
                "${currentEp.dayNumber}. Gün • ${currentEp.topicTitle}"
            } else {
                "Gün ${binding.currentDay}/${binding.totalDays}"
            }
        }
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
        latestNetProjection,
        lastWatchedBookId,
        videoCampResourceIds,
        episodeLabelsByResourceId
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
            netProjection = latestNetProjection,
            lastWatchedResourceId = lastWatchedBookId,
            videoCampResourceIds = videoCampResourceIds,
            episodeLabelsByResourceId = episodeLabelsByResourceId
        )
    }

    val launchFeaturedBookVideo: (() -> Unit)? = remember(
        snapshot.featuredBookId,
        snapshot.featuredBookHasVideoCamp,
        allResources,
        bookCampBindings,
        context
    ) {
        val targetId = snapshot.featuredBookId
        if (!snapshot.featuredBookHasVideoCamp || targetId == null) {
            null
        } else {
            val resource = allResources.firstOrNull { it.id == targetId }
            val binding = bookCampBindings[targetId]
            if (resource != null && binding != null && binding.videoTrackingEnabled && binding.episodes.isNotEmpty()) {
                {
                    val activeEp = binding.episodes.firstOrNull { it.dayNumber == binding.currentDay }
                        ?: binding.episodes.firstOrNull { !it.isCompleted }
                        ?: binding.episodes.first()
                    com.example.sharkmentor.core.coaching.BookCampManager.recordBookVideoWatched(context, resource.id)
                    com.example.sharkmentor.ui.coaching.CampVideoPlayerBridge.launch(
                        context = context,
                        request = com.example.sharkmentor.ui.coaching.CampVideoPlayerBridge.LaunchRequest(
                            campTitle = binding.campTitle.ifBlank { resource.title },
                            subject = resource.subject.ifBlank { "Ders" },
                            initialEpisode = activeEp,
                            allEpisodes = binding.episodes,
                            resourceId = resource.id,
                            onEpisodeChanged = { ep ->
                                com.example.sharkmentor.core.coaching.BookCampManager.advanceCampDay(
                                    context = context,
                                    resource = resource,
                                    targetDay = ep.dayNumber
                                )
                            },
                            onMarkCompleted = { ep ->
                                com.example.sharkmentor.core.coaching.BookCampManager.advanceCampDay(
                                    context = context,
                                    resource = resource,
                                    targetDay = (ep.dayNumber + 1).coerceAtMost(binding.totalDays.coerceAtLeast(binding.episodes.size))
                                )
                            }
                        )
                    )
                }
            } else {
                null
            }
        }
    }

    val formattedTemp = remember(weatherState.currentTempCelsius, weatherSettings.useFahrenheit) {
        weatherState.currentTempCelsius?.let { c ->
            if (weatherSettings.useFahrenheit) "${((c * 9.0 / 5.0) + 32.0).roundToInt()}°F"
            else "${c.roundToInt()}°C"
        } ?: "--"
    }

    val coachingTargetTitle = remember(targetContext) {
        targetContext.compassHeadline().ifBlank { "Kişisel Koçluk Yol Haritası" }
    }

    pendingFocusLaunchMode?.let { modeToStart ->
        com.example.sharkmentor.ui.coaching.FocusTopicLaunchDialog(
            mode = modeToStart,
            availableTitles = availableFocusTitles,
            customTitles = customFocusTitles,
            selectedTitle = selectedFocusTitle,
            subNote = focusSubNote,
            allowModeSelection = true,
            onSelectMode = { chosen ->
                selectedWidgetTimerMode = chosen
                pendingFocusLaunchMode = chosen
            },
            onSelectTitle = { CoachingEngine.selectFocusTitle(context, it) },
            onSubNoteChange = { CoachingEngine.setFocusSubNote(context, it) },
            onAddCustomTitle = { CoachingEngine.addCustomFocusTitle(context, it) },
            onRemoveCustomTitle = { CoachingEngine.removeCustomFocusTitle(context, it) },
            onConfirmStart = {
                val activeSubj = CoachingEngine.buildFormattedFocusSubject(selectedFocusTitle, focusSubNote)
                val targetIdx = TimerMode.entries.indexOf(modeToStart)
                if (targetIdx >= 0) timerViewModel.onPageChanged(targetIdx)
                timerViewModel.startTimer(modeToStart, activeSubj)
                pendingFocusLaunchMode = null
            },
            onDismiss = { pendingFocusLaunchMode = null }
        )
    }

    if (showStickyNoteDialog) {
        AlertDialog(
            onDismissRequest = { showStickyNoteDialog = false },
            containerColor = colorScheme.surface,
            title = {
                Text(
                    text = "Yapışkan Tahta Notu",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = stickyDraft,
                    onValueChange = { if (it.length <= 280) stickyDraft = it },
                    placeholder = { Text("Günün hedefi, kritik formül veya hatırlatıcı...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        layoutPrefs.setStickyNoteText(stickyDraft.trim().ifBlank { "Tahtana not eklemek için dokun." })
                        showStickyNoteDialog = false
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStickyNoteDialog = false }) {
                    Text("Vazgeç")
                }
            }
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
                    Toast.makeText(context, "$targetDays günlük seri hedefin kilitlendi!", Toast.LENGTH_SHORT).show()
                }
            },
            onUseManualFreeze = {
                streakRepo.useManualFreezeForToday()
            },
            onDismiss = { showStreakGoalDialog = false }
        )
    }

    if (showAllToolsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val catalogItems = remember {
            listOf(
                DashboardCatalogItem("Koçluk Yolu", "Adım adım kişisel yol haritası", Icons.Rounded.Route, SmartNavigationResolver.ROUTE_COACHING_ROADMAP),
                DashboardCatalogItem("Grafikli Çöz", "Fonksiyon & geometri SVG çözücü", Icons.Rounded.AutoAwesome, Screen.Shark.route, "/detayli "),
                DashboardCatalogItem("Simülasyon Lab", "İnteraktif fizik, kimya, biyoloji", Icons.Rounded.Bolt, Screen.Shark.route, "/simulasyon "),
                DashboardCatalogItem("Akıllı Plan Kur", "AI ile haftalık etüt programı", Icons.Rounded.CalendarMonth, Screen.Shark.route, "/plan "),
                DashboardCatalogItem("Odak Masası", "Pomodoro, Kronometre & 90 dk", Icons.Rounded.Timer, Screen.Focus.route),
                DashboardCatalogItem("Hata Bankası", "FSRS 1-3-7 tekrar & ikiz soru", Icons.Rounded.FitnessCenter, Screen.ErrorBank.route),
                DashboardCatalogItem("Stüdyo & PDF", "Kalem, Kement AI & El Yazısı→Metin", Icons.Rounded.StickyNote2, Screen.Notes.route),
                DashboardCatalogItem("Kütüphane", "Kitap filtreleme & video kampları", Icons.Rounded.LibraryBooks, SmartNavigationResolver.ROUTE_PLANS_LIBRARY),
                DashboardCatalogItem("Detaylı Analiz", "Net tahmin sihirbazı & grafikler", Icons.Rounded.BarChart, Screen.DetailedAnalytics.route),
                DashboardCatalogItem("Shark Lig", "Haftalık lig ve arkadaş yarışı", Icons.Rounded.EmojiEvents, Screen.SharkLeague.route),
                DashboardCatalogItem("PACE / KEEP", "Soru başına süre & hız sayacı", Icons.Rounded.Speed, Screen.PaceKeep.route),
                DashboardCatalogItem("Zen Odası", "Nefes, ambiyans & zihin tazeleyici", Icons.Rounded.SelfImprovement, "zen_room"),
                DashboardCatalogItem("Ders Programı", "Haftalık sabit okul/kurs saatleri", Icons.Rounded.Event, Screen.Schedule.route),
                DashboardCatalogItem("Sınav Sayacı", "Hedef tarih geri sayım ayarları", Icons.Rounded.History, "countdown_settings")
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
                        text = "Tüm SharkMentor Araçları",
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "Çalışma tahtandan istediğin modüle tek dokunuşla geç.",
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

    val headlineCalendarEvent = remember(todayCalendarEvents) {
        SharkCalendarManager.pickHeadlineEvent(todayCalendarEvents)
    }
    val nextCoachingTask = remember(todayTasks, allStudyTasks) {
        todayTasks.firstOrNull { !it.isCompleted }
            ?: allStudyTasks.firstOrNull { !it.isCompleted }
    }
    val visibleBoardPlacements = remember(layoutState, comprehensiveSupportEnabled) {
        layoutState.visiblePlacementsFor(comprehensiveSupportEnabled)
    }
    val availableToAddPlacements = remember(layoutState, comprehensiveSupportEnabled) {
        layoutState.hiddenPlacementsFor(comprehensiveSupportEnabled)
    }

    if (showTodayCalendarSheet) {
        TodayCalendarSheet(
            todayEvents = todayCalendarEvents,
            hasCalendarReadPermission = hasCalendarReadPermission,
            todayStudyTasks = todayTasks,
            allWeeklyStudyTasks = allStudyTasks,
            onRefreshCalendar = { calendarRefreshNonce += 1 },
            onOpenPlansTab = { onNavigateToRoute(Screen.Dashboard.route) },
            onDismiss = { showTodayCalendarSheet = false }
        )
    }

    // Full-Page Tactile Study Board Canvas with Split-Pane Left Music Player
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        // Tactile Study Board Texture Layer (Noktalı / Izgara / Düz)
        BoardCanvasBackdrop(
            boardSurface = layoutState.boardSurface,
            dotColor = colorScheme.onBackground.copy(alpha = 0.085f),
            lineColor = colorScheme.onBackground.copy(alpha = 0.055f),
            modifier = Modifier.fillMaxSize()
        )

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
        val gridCols = if (effectiveContentWidth >= 780.dp) 6 else GridBoardLayoutEngine.DEFAULT_GRID_COLS

        if (showAddWidgetSheet) {
            val addSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showAddWidgetSheet = false },
                sheetState = addSheetState,
                containerColor = colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Tahtaya Kart Ekle",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "İstediğin araçları seç; düzenle modunda sürükleyip boyutlandır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (availableToAddPlacements.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Tüm uygun kartlar şu an çalışma tahtanda aktif.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        availableToAddPlacements.forEach { hidden ->
                            Surface(
                                onClick = {
                                    layoutPrefs.toggleWidget(hidden.type, gridCols)
                                    Toast.makeText(context, "${hidden.type.title} tahtaya eklendi", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = hidden.type.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = hidden.type.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colorScheme.primary.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, null, tint = colorScheme.primary, modifier = Modifier.size(14.dp))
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

                    if (visibleBoardPlacements.isEmpty()) {
                        OutlinedButton(
                            onClick = {
                                layoutPrefs.loadStarterTemplate()
                                showAddWidgetSheet = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Hazır Başlangıç Şablonunu Yükle")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        // Main Scrollable Study Board
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = dashboardStartPadding, end = dashboardEndPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header: "Bugün" + clickable First Calendar Event -> Detailed Today Calendar Sheet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (!isEditMode) {
                                showTodayCalendarSheet = true
                            }
                        }
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isEditMode) "Tahtayı Düzenle" else "Bugün",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isEditMode) {
                            Text(
                                text = todayFormattedDate.substringBefore(" •"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                    }

                    if (isEditMode) {
                        Text(
                            text = "Kartları sürükleyip taşı, sağ alt köşeden boyutlandır",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        val calendarSubtitle = remember(headlineCalendarEvent, todayCalendarEvents.size, hasCalendarReadPermission, nextCoachingTask) {
                            when {
                                headlineCalendarEvent != null -> {
                                    val tRange = SharkCalendarManager.formatEventTimeRange(headlineCalendarEvent)
                                    val extra = if (todayCalendarEvents.size > 1) " (+${todayCalendarEvents.size - 1})" else ""
                                    "$tRange • ${headlineCalendarEvent.title}$extra"
                                }
                                hasCalendarReadPermission && nextCoachingTask != null -> {
                                    val topicPart = nextCoachingTask.topic.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                                    "Sıradaki: ${nextCoachingTask.subject.ifBlank { "Etüt" }}$topicPart"
                                }
                                hasCalendarReadPermission -> "Bugün takvim boş • Günlük detayı gör"
                                else -> "Takvimini bağla • Bugünkü işlerini gör"
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Event,
                                contentDescription = "Bugünün Takvimi",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = calendarSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isEditMode) {
                        Surface(
                            onClick = { showAddWidgetSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = colorScheme.primaryContainer.copy(alpha = 0.85f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = colorScheme.primary, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Kart Ekle",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary
                                )
                            }
                        }
                        if (visibleBoardPlacements.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    layoutPrefs.clearBoard()
                                    Toast.makeText(context, "Tahta temizlendi.", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Tahtayı Temizle",
                                    tint = colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        if (musicPlayerEnabled) {
                            Surface(
                                onClick = { MusicPlayerHub.toggleHomePanel() },
                                shape = RoundedCornerShape(999.dp),
                                color = if (panelVisible || musicPlaybackState.isPlaying) {
                                    colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    colorScheme.surfaceContainerHigh.copy(alpha = 0.84f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                            onClick = { showAddWidgetSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = colorScheme.surfaceContainerHigh.copy(alpha = 0.84f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Kart Ekle",
                                tint = colorScheme.primary,
                                modifier = Modifier.padding(7.dp).size(17.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { isEditMode = !isEditMode },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isEditMode) colorScheme.primary else colorScheme.surfaceContainerHigh.copy(alpha = 0.84f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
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

            // Live Compact Telemetry Strip (Koçluk Yolu chip strictly hidden when comprehensiveSupportEnabled == false)
            if (!isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelemetryMiniChip(
                        icon = Icons.Rounded.Timer,
                        label = "Odak %${snapshot.focusProgressPercent}",
                        accent = colorScheme.primary,
                        onClick = { showDailyGoalDialog = true }
                    )
                    TelemetryMiniChip(
                        icon = Icons.Rounded.WaterDrop,
                        label = "${snapshot.streakDays} gün • ${streakState.streakFreezeAvailable}❄️",
                        accent = colorScheme.secondary,
                        onClick = { showStreakGoalDialog = true }
                    )
                    TelemetryMiniChip(
                        icon = Icons.Rounded.FitnessCenter,
                        label = if (dueErrorCount > 0) "$dueErrorCount hata bekliyor" else "Hata: Temiz",
                        accent = if (dueErrorCount > 0) colorScheme.tertiary else colorScheme.onSurfaceVariant,
                        onClick = { onNavigateToRoute(Screen.ErrorBank.route) }
                    )
                    if (comprehensiveSupportEnabled) {
                        TelemetryMiniChip(
                            icon = Icons.Rounded.Route,
                            label = "Koçluk Yolu",
                            accent = colorScheme.primary,
                            onClick = { onNavigateToRoute(SmartNavigationResolver.ROUTE_COACHING_ROADMAP) }
                        )
                    }
                    if (countdownText.isNotBlank()) {
                        TelemetryMiniChip(
                            icon = Icons.Rounded.Event,
                            label = countdownText,
                            accent = colorScheme.primary,
                            onClick = { onNavigateToRoute("countdown_settings") }
                        )
                    } else if (weatherState.currentTempCelsius != null) {
                        TelemetryMiniChip(
                            icon = weatherIconForCode(weatherState.currentWeatherCode),
                            label = formattedTemp,
                            accent = colorScheme.primary,
                            onClick = onWeatherClick
                        )
                    }
                }
            }

            // Edit Mode Board Texture & Drag/Resize Controls Bar
            if (isEditMode) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surfaceContainer.copy(alpha = 0.94f),
                    border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.GridView, null, tint = colorScheme.primary, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Tahta Zemini",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurface
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                DashboardBoardSurface.entries.forEach { surf ->
                                    val selected = layoutState.boardSurface == surf
                                    Surface(
                                        onClick = { layoutPrefs.setBoardSurface(surf) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (selected) colorScheme.primary else colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = surf.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Blynk / Arduino Cloud ızgarası: Kartı üstten tutup sürükle, sağ alt köşeden çekerek en/boy oranını anlık ayarla.",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Empty Board Canvas OR Interactive 2D Blynk / Arduino Cloud Grid Canvas
            if (visibleBoardPlacements.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Text(
                            text = "Çalışma Tahtan Hazır",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Tahtan boş başlar — sadece kullanmak istediğin kartları ekle, istediğin yere sürükle ve köşeden boyutlandır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { showAddWidgetSheet = true },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Kart Ekle", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { layoutPrefs.loadStarterTemplate() },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Hazır Şablon")
                            }
                        }
                    }
                }
            } else {
                BlynkInteractiveStudyBoard(
                    placements = visibleBoardPlacements,
                    gridCols = gridCols,
                    isEditMode = isEditMode,
                    onMoveWidget = { type, targetX, targetY ->
                        layoutPrefs.moveWidgetOnGrid(type, targetX, targetY, gridCols)
                    },
                    onResizeWidget = { type, colSpan, rowSpan ->
                        layoutPrefs.resizeWidgetOnGrid(type, colSpan, rowSpan, gridCols)
                    },
                    onRemoveWidget = { type ->
                        layoutPrefs.toggleWidget(type, gridCols)
                    },
                    widgetContent = { placement ->
                        RenderDashboardWidget(
                            placement = placement,
                            fillCardHeight = true,
                            snapshot = snapshot,
                            stickyNoteText = layoutState.stickyNoteText,
                            coachingTargetTitle = coachingTargetTitle,
                            nextCoachingTask = nextCoachingTask,
                            countdownText = countdownText,
                            weatherState = weatherState,
                            formattedTemp = formattedTemp,
                            activeZenSound = activeZenSound,
                            timerState = timerState,
                            selectedTimerMode = selectedWidgetTimerMode,
                            onSelectTimerMode = { selectedWidgetTimerMode = it },
                            onStartTimer = { mode ->
                                CoachingEngine.resetFocusLaunchDraft(context)
                                pendingFocusLaunchMode = mode
                            },
                            onLaunchNextCoachingTask = {
                                val t = nextCoachingTask
                                if (t != null) {
                                    CoachingEngine.selectFocusTitle(context, t.subject.ifBlank { "Genel" })
                                    CoachingEngine.setFocusSubNote(context, t.topic)
                                    pendingFocusLaunchMode = selectedWidgetTimerMode
                                } else {
                                    onNavigateToRoute(SmartNavigationResolver.ROUTE_COACHING_ROADMAP)
                                }
                            },
                            onPauseTimer = timerViewModel::pauseTimer,
                            onResumeTimer = timerViewModel::resumeTimer,
                            onResetTimer = timerViewModel::resetTimer,
                            isTimerActiveNow = isTimerActiveNow,
                            onEditDailyGoal = { showDailyGoalDialog = true },
                            onOpenStreakDialog = { showStreakGoalDialog = true },
                            onEditStickyNote = {
                                stickyDraft = layoutState.stickyNoteText
                                showStickyNoteDialog = true
                            },
                            onToggleZenSound = { sound ->
                                ZenAudioManager.toggleSound(context, sound)
                            },
                            onWeatherClick = onWeatherClick,
                            onOpenAllTools = { showAllToolsSheet = true },
                            onLaunchFeaturedBookVideo = launchFeaturedBookVideo,
                            onNavigateToRoute = onNavigateToRoute,
                            onLaunchSharkAiWithPrompt = onLaunchSharkAiWithPrompt
                        )
                    }
                )
            }

            Spacer(Modifier.height(14.dp))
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

        // Compact Left Music Player Panel (slides in smoothly from the left and shifts Board right on wide screens)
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
private fun BoardCanvasBackdrop(
    boardSurface: DashboardBoardSurface,
    dotColor: Color,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (boardSurface == DashboardBoardSurface.CLEAN) return
    Canvas(modifier = modifier) {
        when (boardSurface) {
            DashboardBoardSurface.DOT_GRID -> {
                val step = 22.dp.toPx()
                val radius = 1.15.dp.toPx()
                var y = step / 2f
                while (y < size.height) {
                    var x = step / 2f
                    while (x < size.width) {
                        drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
            DashboardBoardSurface.LINE_GRID -> {
                val step = 28.dp.toPx()
                val strokeW = 0.8.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = strokeW)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = strokeW)
                    y += step
                }
            }
            DashboardBoardSurface.CLEAN -> Unit
        }
    }
}

@Composable
private fun TelemetryMiniChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                maxLines = 1
            )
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
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 5-step precision grid size selector (horizontalScroll so even half-width tiles stay crisp!)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DashboardWidgetSize.entries.forEach { sz ->
                    val selected = placement.size == sz
                    Surface(
                        onClick = { onSelectSize(sz) },
                        shape = RoundedCornerShape(7.dp),
                        color = if (selected) colorScheme.primary else colorScheme.surface
                    ) {
                        Text(
                            text = sz.shortLabel,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Yukarı",
                        tint = if (canMoveUp) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Aşağı",
                        tint = if (canMoveDown) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(onClick = onHide, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Gizle",
                        tint = colorScheme.error,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

/**
 * Blynk / Arduino IoT Cloud style 2D Interactive Study Board Grid Canvas:
 * - Renders subtle grid slots in Edit Mode.
 * - Full-card drag-to-move with live floating offset & primary snap ghost preview.
 * - Bottom-right corner drag-to-resize handle across `2..gridCols` cols × `1..4` rows with live snap ghost preview.
 * - Zero `IntrinsicSize` / `SubcomposeLayout` nesting -> 100% crash-free.
 */
@Composable
private fun BlynkInteractiveStudyBoard(
    placements: List<DashboardWidgetPlacement>,
    gridCols: Int,
    isEditMode: Boolean,
    onMoveWidget: (DashboardWidgetType, Int, Int) -> Unit,
    onResizeWidget: (DashboardWidgetType, Int, Int) -> Unit,
    onRemoveWidget: (DashboardWidgetType) -> Unit,
    widgetContent: @Composable (DashboardWidgetPlacement) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val gapDp = 10.dp
    val cellHeightDp = 86.dp

    var activeDragType by remember { mutableStateOf<DashboardWidgetType?>(null) }
    var dragPixelDeltaX by remember { mutableFloatStateOf(0f) }
    var dragPixelDeltaY by remember { mutableFloatStateOf(0f) }
    var previewGridX by remember { mutableIntStateOf(0) }
    var previewGridY by remember { mutableIntStateOf(0) }

    var activeResizeType by remember { mutableStateOf<DashboardWidgetType?>(null) }
    var resizePixelDeltaX by remember { mutableFloatStateOf(0f) }
    var resizePixelDeltaY by remember { mutableFloatStateOf(0f) }
    var previewColSpan by remember { mutableIntStateOf(2) }
    var previewRowSpan by remember { mutableIntStateOf(2) }

    LaunchedEffect(isEditMode) {
        if (!isEditMode) {
            activeDragType = null
            activeResizeType = null
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val totalWidthDp = maxWidth
        val cellWidthDp = (totalWidthDp - gapDp * (gridCols - 1)) / gridCols
        val cellWidthPx = with(density) { cellWidthDp.toPx() }.coerceAtLeast(1f)
        val cellHeightPx = with(density) { cellHeightDp.toPx() }.coerceAtLeast(1f)
        val gapPx = with(density) { gapDp.toPx() }
        val stepXPx = cellWidthPx + gapPx
        val stepYPx = cellHeightPx + gapPx

        val baseRows = GridBoardLayoutEngine.computeTotalGridRows(placements)
        val dynamicRows = maxOf(
            baseRows,
            if (activeDragType != null) previewGridY + (placements.firstOrNull { it.type == activeDragType }?.rowSpan ?: 2) else 0,
            if (activeResizeType != null) (placements.firstOrNull { it.type == activeResizeType }?.gridY ?: 0) + previewRowSpan else 0,
            if (isEditMode) 4 else 1
        ) + (if (isEditMode) 2 else 0)

        val boardHeightDp = cellHeightDp * dynamicRows + gapDp * (dynamicRows - 1).coerceAtLeast(0)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(boardHeightDp)
        ) {
            // 1. Blynk-style Grid Cell Guides in Edit Mode
            if (isEditMode) {
                val cellStroke = colorScheme.primary.copy(alpha = 0.16f)
                val cellFill = colorScheme.surfaceContainerLow.copy(alpha = 0.35f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    for (r in 0 until dynamicRows) {
                        for (c in 0 until gridCols) {
                            val left = c * stepXPx
                            val top = r * stepYPx
                            drawRoundRect(
                                color = cellFill,
                                topLeft = Offset(left, top),
                                size = Size(cellWidthPx, cellHeightPx),
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                color = cellStroke,
                                topLeft = Offset(left, top),
                                size = Size(cellWidthPx, cellHeightPx),
                                cornerRadius = corner,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }
                }
            }

            // 2. Live Ghost Snap Preview while Moving or Resizing
            val ghostTarget: Tuple4<Int, Int, Int, Int>? = when {
                activeDragType != null -> {
                    val item = placements.firstOrNull { it.type == activeDragType }
                    if (item != null) Tuple4(previewGridX, previewGridY, item.colSpan.coerceAtMost(gridCols), item.rowSpan) else null
                }
                activeResizeType != null -> {
                    val item = placements.firstOrNull { it.type == activeResizeType }
                    if (item != null) {
                        val safeX = item.gridX.coerceIn(0, (gridCols - previewColSpan).coerceAtLeast(0))
                        Tuple4(safeX, item.gridY, previewColSpan, previewRowSpan)
                    } else null
                }
                else -> null
            }

            if (ghostTarget != null) {
                val gLeft = cellWidthDp * ghostTarget.a + gapDp * ghostTarget.a
                val gTop = cellHeightDp * ghostTarget.b + gapDp * ghostTarget.b
                val gWidth = cellWidthDp * ghostTarget.c + gapDp * (ghostTarget.c - 1)
                val gHeight = cellHeightDp * ghostTarget.d + gapDp * (ghostTarget.d - 1)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colorScheme.primary.copy(alpha = 0.16f),
                    border = BorderStroke(2.dp, colorScheme.primary),
                    modifier = Modifier
                        .offset(x = gLeft, y = gTop)
                        .width(gWidth)
                        .height(gHeight)
                        .zIndex(2f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colorScheme.primary
                        ) {
                            Text(
                                text = "${ghostTarget.c}×${ghostTarget.d}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 3. Positioned Widgets
            placements.forEach { placement ->
                key(placement.type) {
                    val isDraggingThis = activeDragType == placement.type
                    val isResizingThis = activeResizeType == placement.type
                    val effectiveColSpan = placement.colSpan.coerceIn(GridBoardLayoutEngine.MIN_COL_SPAN, gridCols)
                    val effectiveRowSpan = placement.rowSpan.coerceIn(GridBoardLayoutEngine.MIN_ROW_SPAN, GridBoardLayoutEngine.MAX_ROW_SPAN)
                    val safeGridX = placement.gridX.coerceIn(0, (gridCols - effectiveColSpan).coerceAtLeast(0))

                    val baseLeftPx = safeGridX * stepXPx
                    val baseTopPx = placement.gridY * stepYPx
                    val baseWidthPx = effectiveColSpan * cellWidthPx + (effectiveColSpan - 1) * gapPx
                    val baseHeightPx = effectiveRowSpan * cellHeightPx + (effectiveRowSpan - 1) * gapPx

                    val renderOffsetX = if (isDraggingThis) (baseLeftPx + dragPixelDeltaX).roundToInt() else baseLeftPx.roundToInt()
                    val renderOffsetY = if (isDraggingThis) (baseTopPx + dragPixelDeltaY).coerceAtLeast(0f).roundToInt() else baseTopPx.roundToInt()
                    val renderWidthDp = with(density) {
                        val px = if (isResizingThis) {
                            (baseWidthPx + resizePixelDeltaX).coerceIn(
                                GridBoardLayoutEngine.MIN_COL_SPAN * cellWidthPx + gapPx,
                                gridCols * cellWidthPx + (gridCols - 1) * gapPx
                            )
                        } else baseWidthPx
                        px.toDp()
                    }
                    val renderHeightDp = with(density) {
                        val px = if (isResizingThis) {
                            (baseHeightPx + resizePixelDeltaY).coerceIn(
                                cellHeightPx,
                                GridBoardLayoutEngine.MAX_ROW_SPAN * cellHeightPx + (GridBoardLayoutEngine.MAX_ROW_SPAN - 1) * gapPx
                            )
                        } else baseHeightPx
                        px.toDp()
                    }

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(renderOffsetX, renderOffsetY) }
                            .width(renderWidthDp)
                            .height(renderHeightDp)
                            .zIndex(if (isDraggingThis || isResizingThis) 10f else 1f)
                            .then(
                                if (isEditMode) {
                                    Modifier.pointerInput(
                                        placement.type,
                                        safeGridX,
                                        placement.gridY,
                                        effectiveColSpan,
                                        stepXPx,
                                        stepYPx,
                                        gridCols
                                    ) {
                                        detectDragGestures(
                                            onDragStart = {
                                                activeResizeType = null
                                                activeDragType = placement.type
                                                dragPixelDeltaX = 0f
                                                dragPixelDeltaY = 0f
                                                previewGridX = safeGridX
                                                previewGridY = placement.gridY
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragPixelDeltaX += dragAmount.x
                                                dragPixelDeltaY += dragAmount.y
                                                previewGridX = ((baseLeftPx + dragPixelDeltaX) / stepXPx)
                                                    .roundToInt()
                                                    .coerceIn(0, (gridCols - effectiveColSpan).coerceAtLeast(0))
                                                previewGridY = ((baseTopPx + dragPixelDeltaY) / stepYPx)
                                                    .roundToInt()
                                                    .coerceAtLeast(0)
                                            },
                                            onDragEnd = {
                                                val destX = previewGridX
                                                val destY = previewGridY
                                                activeDragType = null
                                                dragPixelDeltaX = 0f
                                                dragPixelDeltaY = 0f
                                                onMoveWidget(placement.type, destX, destY)
                                            },
                                            onDragCancel = {
                                                activeDragType = null
                                                dragPixelDeltaX = 0f
                                                dragPixelDeltaY = 0f
                                            }
                                        )
                                    }
                                } else Modifier
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                        ) {
                            widgetContent(placement)
                        }

                        // Edit Mode Overlay: Border, Drag Grip + Span Badge, Remove ×, Bottom-Right Corner Resize Handle
                        if (isEditMode) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color.Transparent,
                                border = BorderStroke(
                                    width = if (isDraggingThis || isResizingThis) 2.dp else 1.2.dp,
                                    color = if (isDraggingThis || isResizingThis) colorScheme.primary else colorScheme.primary.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxSize()
                            ) {}

                            // Top-left drag badge
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colorScheme.surface.copy(alpha = 0.94f),
                                border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.4f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragIndicator,
                                        contentDescription = "Sürükle",
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${effectiveColSpan}×${effectiveRowSpan}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    )
                                }
                            }

                            // Top-right remove button
                            Surface(
                                onClick = { onRemoveWidget(placement.type) },
                                shape = CircleShape,
                                color = colorScheme.errorContainer.copy(alpha = 0.96f),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Kaldır",
                                        tint = colorScheme.onErrorContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            // Bottom-right Blynk/Arduino Cloud Corner Drag-to-Resize Handle
                            Surface(
                                shape = RoundedCornerShape(topStart = 12.dp, bottomEnd = 20.dp),
                                color = colorScheme.primary,
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(32.dp)
                                    .pointerInput(
                                        placement.type,
                                        effectiveColSpan,
                                        effectiveRowSpan,
                                        stepXPx,
                                        stepYPx,
                                        gridCols
                                    ) {
                                        detectDragGestures(
                                            onDragStart = {
                                                activeDragType = null
                                                activeResizeType = placement.type
                                                resizePixelDeltaX = 0f
                                                resizePixelDeltaY = 0f
                                                previewColSpan = effectiveColSpan
                                                previewRowSpan = effectiveRowSpan
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                resizePixelDeltaX += dragAmount.x
                                                resizePixelDeltaY += dragAmount.y
                                                previewColSpan = ((baseWidthPx + resizePixelDeltaX + gapPx) / stepXPx)
                                                    .roundToInt()
                                                    .coerceIn(GridBoardLayoutEngine.MIN_COL_SPAN, gridCols)
                                                previewRowSpan = ((baseHeightPx + resizePixelDeltaY + gapPx) / stepYPx)
                                                    .roundToInt()
                                                    .coerceIn(GridBoardLayoutEngine.MIN_ROW_SPAN, GridBoardLayoutEngine.MAX_ROW_SPAN)
                                            },
                                            onDragEnd = {
                                                val newW = previewColSpan
                                                val newH = previewRowSpan
                                                activeResizeType = null
                                                resizePixelDeltaX = 0f
                                                resizePixelDeltaY = 0f
                                                onResizeWidget(placement.type, newW, newH)
                                            },
                                            onDragCancel = {
                                                activeResizeType = null
                                                resizePixelDeltaX = 0f
                                                resizePixelDeltaY = 0f
                                            }
                                        )
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInFull,
                                        contentDescription = "Boyutlandır",
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun RenderDashboardWidget(
    placement: DashboardWidgetPlacement,
    fillCardHeight: Boolean,
    snapshot: HomeDashboardSnapshot,
    stickyNoteText: String,
    coachingTargetTitle: String,
    nextCoachingTask: StudyTaskEntity?,
    countdownText: String,
    weatherState: WeatherUiState,
    formattedTemp: String,
    activeZenSound: ZenSound,
    timerState: TimerState,
    selectedTimerMode: TimerMode,
    onSelectTimerMode: (TimerMode) -> Unit,
    onStartTimer: (TimerMode) -> Unit,
    onLaunchNextCoachingTask: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onResetTimer: () -> Unit,
    isTimerActiveNow: Boolean,
    onEditDailyGoal: () -> Unit,
    onOpenStreakDialog: () -> Unit,
    onEditStickyNote: () -> Unit,
    onToggleZenSound: (ZenSound) -> Unit,
    onWeatherClick: () -> Unit,
    onOpenAllTools: () -> Unit,
    onLaunchFeaturedBookVideo: (() -> Unit)?,
    onNavigateToRoute: (String) -> Unit,
    onLaunchSharkAiWithPrompt: (String) -> Unit
) {
    val size = placement.size
    val cardModifier = if (fillCardHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth().heightIn(min = size.minHeightDp.dp)

    when (placement.type) {
        DashboardWidgetType.HERO_FOCUS -> HeroFocusWidgetCard(
            size = size,
            snapshot = snapshot,
            onEditDailyGoal = onEditDailyGoal,
            onOpenStreakDialog = onOpenStreakDialog,
            onOpenFocusDesk = { onNavigateToRoute(Screen.Focus.route) },
            modifier = cardModifier
        )

        DashboardWidgetType.COACHING_ROADMAP -> CoachingRoadmapWidgetCard(
            size = size,
            targetTitle = coachingTargetTitle,
            focusProgressPercent = snapshot.focusProgressPercent,
            onOpenCoachingRoadmap = { onNavigateToRoute(SmartNavigationResolver.ROUTE_COACHING_ROADMAP) },
            onOpenTargets = { onNavigateToRoute(SmartNavigationResolver.ROUTE_PLANS_TARGETS) },
            modifier = cardModifier
        )

        DashboardWidgetType.NEXT_COACHING_TASK -> NextCoachingTaskWidgetCard(
            size = size,
            nextTask = nextCoachingTask,
            targetTitle = coachingTargetTitle,
            onStartTask = onLaunchNextCoachingTask,
            onOpenRoadmap = { onNavigateToRoute(SmartNavigationResolver.ROUTE_COACHING_ROADMAP) },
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
            actionLabel = if (size != DashboardWidgetSize.MINI_1X1) "Hızlı Antrenman" else null,
            onActionClick = { onNavigateToRoute(Screen.ErrorTraining.route) },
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
            actionLabel = if (size == DashboardWidgetSize.TALL_1X2 || size == DashboardWidgetSize.WIDE_2X3) "Stüdyoyu Aç" else null,
            onActionClick = { onNavigateToRoute(Screen.Notes.route) },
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
            highlighted = snapshot.featuredBookHasVideoCamp,
            progressFraction = snapshot.libraryProgressFraction,
            actionLabel = if (onLaunchFeaturedBookVideo != null) "Videoyu Başlat ▶" else null,
            onActionClick = { onLaunchFeaturedBookVideo?.invoke() },
            onClick = { onNavigateToRoute(SmartNavigationResolver.ROUTE_PLANS_LIBRARY) },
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

        DashboardWidgetType.STICKY_NOTE -> StickyNoteBoardCard(
            size = size,
            noteText = stickyNoteText,
            onEdit = onEditStickyNote,
            modifier = cardModifier
        )

        DashboardWidgetType.QUICK_TOOLS -> QuickToolsWidgetCard(
            size = size,
            onNavigateToRoute = onNavigateToRoute,
            onOpenAllTools = onOpenAllTools,
            modifier = cardModifier
        )

        DashboardWidgetType.EXAM_COUNTDOWN -> ResizableBentoMetricCard(
            size = size,
            icon = Icons.Rounded.Event,
            badge = if (countdownText.isNotBlank()) "Aktif" else "Ayarla",
            title = if (countdownText.isNotBlank()) countdownText else "Sınav Sayacı",
            subtitle = if (countdownText.isNotBlank()) "Hedef sınav gününe geri sayım sürüyor." else "Hedef sınav tarihini ekle ve tahtada takip et.",
            accent = MaterialTheme.colorScheme.primary,
            highlighted = false,
            onClick = { onNavigateToRoute("countdown_settings") },
            modifier = cardModifier
        )

        DashboardWidgetType.WEATHER_AMBIENCE -> WeatherAmbienceBoardCard(
            size = size,
            weatherState = weatherState,
            formattedTemp = formattedTemp,
            activeZenSound = activeZenSound,
            onWeatherClick = onWeatherClick,
            onToggleSound = onToggleZenSound,
            modifier = cardModifier
        )

        DashboardWidgetType.SHARK_LEAGUE -> ResizableBentoMetricCard(
            size = size,
            icon = Icons.Rounded.EmojiEvents,
            badge = "Lig",
            title = "Shark Ligi",
            subtitle = "Haftalık odak sıralaması, çalışma grupları ve arkadaş yarışı.",
            accent = MaterialTheme.colorScheme.secondary,
            highlighted = false,
            onClick = { onNavigateToRoute(Screen.SharkLeague.route) },
            modifier = cardModifier
        )

        DashboardWidgetType.PACE_KEEP -> ResizableBentoMetricCard(
            size = size,
            icon = Icons.Rounded.Speed,
            badge = "Hız",
            title = "PACE / KEEP",
            subtitle = "Soru başına süre takibi ile deneme hızını ölç.",
            accent = MaterialTheme.colorScheme.tertiary,
            highlighted = false,
            onClick = { onNavigateToRoute(Screen.PaceKeep.route) },
            modifier = cardModifier
        )

        DashboardWidgetType.COMMUNITY_DISCOVER -> ResizableBentoMetricCard(
            size = size,
            icon = Icons.Rounded.Star,
            badge = "Keşfet",
            title = "Keşfet: Not & Sim",
            subtitle = "Not & simülasyon paylaş, yıldızla puan, bonus token ve ❄️ hak kazan.",
            accent = MaterialTheme.colorScheme.primary,
            highlighted = true,
            actionLabel = if (size != DashboardWidgetSize.MINI_1X1) "Keşfet'i Aç" else null,
            onActionClick = { onNavigateToRoute(SmartNavigationResolver.ROUTE_STUDIO_DISCOVER) },
            onClick = { onNavigateToRoute(SmartNavigationResolver.ROUTE_STUDIO_DISCOVER) },
            modifier = cardModifier
        )
    }
}

@Composable
private fun NextCoachingTaskWidgetCard(
    size: DashboardWidgetSize,
    nextTask: StudyTaskEntity?,
    targetTitle: String,
    onStartTask: () -> Unit,
    onOpenRoadmap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val titleText = if (nextTask != null) {
        buildString {
            append(nextTask.subject.trim().ifBlank { "Etüt Görevi" })
            if (nextTask.topic.isNotBlank()) append(" • ${nextTask.topic.trim()}")
        }
    } else {
        "Koçluk Görevleri Tamam!"
    }
    val subtitleText = if (nextTask != null) {
        buildString {
            if (nextTask.time.isNotBlank()) append(nextTask.time.trim()) else append("Sıradaki Görev")
            if (nextTask.goal.isNotBlank()) append(" • ${nextTask.goal.trim()}")
        }
    } else {
        targetTitle.ifBlank { "Yeni koçluk adımını görmek için yol haritasını aç." }
    }

    Surface(
        onClick = onStartTask,
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.primaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(0.8.dp, colorScheme.primary.copy(alpha = 0.34f)),
        modifier = modifier
    ) {
        if (size == DashboardWidgetSize.STRIP_2X1) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Göreve Başla",
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "SIRADAKİ GÖREV",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary
                    )
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = onStartTask,
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.primary
                ) {
                    Text(
                        text = "Başla",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        } else {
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
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Flag, null, tint = colorScheme.primary, modifier = Modifier.size(12.dp))
                            Text(
                                text = "Sıradaki Görev",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenRoadmap,
                        shape = RoundedCornerShape(999.dp),
                        color = colorScheme.surface.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = "Yol Haritası",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onStartTask,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (nextTask != null) "Bu Göreve Başla" else "Koçluk Yolunu Aç",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CoachingRoadmapWidgetCard(
    size: DashboardWidgetSize,
    targetTitle: String,
    focusProgressPercent: Int,
    onOpenCoachingRoadmap: () -> Unit,
    onOpenTargets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onOpenCoachingRoadmap,
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surfaceContainer.copy(alpha = 0.95f),
        border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        if (size == DashboardWidgetSize.STRIP_2X1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Route, null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Koçluk Yol Haritası",
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$targetTitle • Günlük odak %$focusProgressPercent",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Aç",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (size.isHalfWidth) 14.dp else 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Route, null, tint = colorScheme.primary, modifier = Modifier.size(19.dp))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "Yol Haritası",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Koçluk Yolu",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$targetTitle için günlük adımlarını, odak ritmini ve koçluk görevlerini takip et.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = if (size == DashboardWidgetSize.MINI_1X1) 2 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!size.isHalfWidth || size == DashboardWidgetSize.TALL_1X2) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenCoachingRoadmap,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Yol Haritası", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        if (size == DashboardWidgetSize.WIDE_2X3) {
                            OutlinedButton(
                                onClick = onOpenTargets,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text("Hedefler", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickyNoteBoardCard(
    size: DashboardWidgetSize,
    noteText: String,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.secondaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(0.5.dp, colorScheme.secondary.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        if (size == DashboardWidgetSize.STRIP_2X1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Düzenle",
                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(15.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.PushPin, null, tint = colorScheme.secondary, modifier = Modifier.size(15.dp))
                        Text(
                            text = "Tahta Notu",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.secondary
                        )
                    }
                    Icon(Icons.Rounded.Edit, null, tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                }
                Text(
                    text = noteText,
                    style = if (size == DashboardWidgetSize.WIDE_2X3) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface,
                    maxLines = when (size) {
                        DashboardWidgetSize.MINI_1X1 -> 3
                        DashboardWidgetSize.TALL_1X2 -> 6
                        DashboardWidgetSize.WIDE_2X3 -> 8
                        else -> 4
                    },
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WeatherAmbienceBoardCard(
    size: DashboardWidgetSize,
    weatherState: WeatherUiState,
    formattedTemp: String,
    activeZenSound: ZenSound,
    onWeatherClick: () -> Unit,
    onToggleSound: (ZenSound) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val quickSounds = remember { listOf(ZenSound.RAIN, ZenSound.CAFE, ZenSound.FIRE) }

    Surface(
        onClick = onWeatherClick,
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (size == DashboardWidgetSize.STRIP_2X1) 13.dp else 15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = weatherIconForCode(weatherState.currentWeatherCode),
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = formattedTemp,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                        if (weatherState.city.isNotBlank()) {
                            Text(
                                text = weatherState.city,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (activeZenSound != ZenSound.NONE) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = activeZenSound.displayName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickSounds.forEach { sound ->
                    val isPlaying = activeZenSound == sound
                    Surface(
                        onClick = { onToggleSound(sound) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPlaying) colorScheme.primary else colorScheme.surface
                    ) {
                        Text(
                            text = sound.displayName.substringBefore(" "),
                            fontSize = 11.sp,
                            fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
                            color = if (isPlaying) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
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
        color = colorScheme.surfaceContainer.copy(alpha = 0.96f),
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        if (size == DashboardWidgetSize.STRIP_2X1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                colorScheme.primaryContainer.copy(alpha = 0.32f),
                                colorScheme.surfaceContainer.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = snapshot.greetingTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${HomeDashboardEngine.formatDurationCompact(snapshot.todayFocusMinutes)} / ${HomeDashboardEngine.formatDurationCompact(snapshot.todayTargetMinutes)} • ${snapshot.streakDays} gün seri",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Surface(
                    onClick = onEditDailyGoal,
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "%${snapshot.focusProgressPercent}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        } else {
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
                    .padding(if (size.isHalfWidth) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (size.isHalfWidth) {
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
                    if (size == DashboardWidgetSize.TALL_1X2) {
                        OutlinedButton(
                            onClick = onEditDailyGoal,
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Hedefi Düzenle", fontSize = 11.sp)
                        }
                    }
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
                                style = if (size == DashboardWidgetSize.WIDE_2X3) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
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
                                .size(if (size == DashboardWidgetSize.WIDE_2X3) 86.dp else 72.dp)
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
                    if (size == DashboardWidgetSize.WIDE_2X3) {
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
        color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(
            width = if (isFocusing) 1.dp else 0.5.dp,
            color = if (isFocusing) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant.copy(alpha = 0.28f)
        ),
        modifier = modifier
    ) {
        if (size == DashboardWidgetSize.STRIP_2X1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Timer, null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = formattedClock,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = displayMode.displayName,
                            fontSize = 10.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = {
                            when {
                                isFocusing -> onPause()
                                isPaused -> onResume()
                                else -> onStart()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = if (isFocusing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = when {
                                isFocusing -> "Duraklat"
                                isPaused -> "Devam"
                                else -> "Başlat"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isTimerActiveNow) {
                        Surface(
                            onClick = onReset,
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.errorContainer
                        ) {
                            Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Bitir", tint = colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (size.isHalfWidth) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (size.isHalfWidth) {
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
                        fontSize = if (size == DashboardWidgetSize.TALL_1X2) 25.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (size == DashboardWidgetSize.TALL_1X2 && !isTimerActiveNow) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            modeChoices.forEach { m ->
                                val selected = selectedMode == m
                                Surface(
                                    onClick = { onSelectMode(m) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) colorScheme.primary.copy(alpha = 0.14f) else colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = m.displayName.take(4),
                                        fontSize = 9.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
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
                                fontSize = if (size == DashboardWidgetSize.WIDE_2X3) 38.sp else 30.sp,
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
        color = colorScheme.primaryContainer.copy(alpha = 0.44f),
        border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        if (size == DashboardWidgetSize.STRIP_2X1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = "Shark AI",
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("/detayli" to "/detayli ", "/sim" to "/simulasyon ").forEach { (lbl, prm) ->
                        Surface(
                            onClick = { onLaunchPrompt(prm) },
                            shape = RoundedCornerShape(9.dp),
                            color = colorScheme.surface.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (size.isHalfWidth) 14.dp else 18.dp),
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
                        modifier = Modifier.size(if (size.isHalfWidth) 34.dp else 38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = colorScheme.onPrimary, modifier = Modifier.size(19.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (size.isHalfWidth) "Shark AI" else "Shark AI Stüdyosu",
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (size.isHalfWidth) "Grafikli çözüm & lab" else "Fonksiyon grafiği çizen çözücü, interaktif simülasyon ve plan koçu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!size.isHalfWidth) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }

                if (size.isHalfWidth) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        if (size == DashboardWidgetSize.TALL_1X2) {
                            Surface(
                                onClick = { onLaunchPrompt("/simulasyon ") },
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Simülasyon Lab",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                                )
                            }
                        }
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
                                        .padding(horizontal = 6.dp, vertical = if (size == DashboardWidgetSize.WIDE_2X3) 12.dp else 9.dp),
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
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (highlighted) colorScheme.tertiaryContainer.copy(alpha = 0.40f) else colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(
            width = 0.5.dp,
            color = if (highlighted) accent.copy(alpha = 0.36f) else colorScheme.outlineVariant.copy(alpha = 0.28f)
        ),
        modifier = modifier
    ) {
        if (size == DashboardWidgetSize.STRIP_2X1 || size == DashboardWidgetSize.CARD_2X2) {
            val isCompactStrip = size == DashboardWidgetSize.STRIP_2X1
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = if (isCompactStrip) 11.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.13f),
                    modifier = Modifier.size(if (isCompactStrip) 36.dp else 42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = accent, modifier = Modifier.size(if (isCompactStrip) 18.dp else 21.dp))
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
                        maxLines = if (isCompactStrip) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (progressFraction != null && !isCompactStrip) {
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
                if (actionLabel != null && onActionClick != null && !isCompactStrip) {
                    Surface(
                        onClick = onActionClick,
                        shape = RoundedCornerShape(11.dp),
                        color = accent
                    ) {
                        Text(
                            text = actionLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                } else {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = accent.copy(alpha = 0.8f), modifier = Modifier.size(17.dp))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (size == DashboardWidgetSize.WIDE_2X3) 18.dp else 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.13f),
                            modifier = Modifier.size(if (size == DashboardWidgetSize.WIDE_2X3) 40.dp else 34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = accent, modifier = Modifier.size(if (size == DashboardWidgetSize.WIDE_2X3) 20.dp else 18.dp))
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
                            style = if (size == DashboardWidgetSize.WIDE_2X3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = when (size) {
                                DashboardWidgetSize.MINI_1X1 -> 2
                                DashboardWidgetSize.TALL_1X2 -> 3
                                else -> 4
                            },
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (progressFraction != null) {
                        Spacer(Modifier.height(4.dp))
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
                    if (actionLabel != null && onActionClick != null) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            onClick = onActionClick,
                            shape = RoundedCornerShape(11.dp),
                            color = accent.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp)
                            )
                        }
                    }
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
            Triple("Koçluk Yolu", Icons.Rounded.Route, SmartNavigationResolver.ROUTE_COACHING_ROADMAP),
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
        color = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (size == DashboardWidgetSize.STRIP_2X1) 13.dp else 16.dp),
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
                        text = if (size.isHalfWidth) "Araçlar" else "Hızlı Araçlar",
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

            if (size == DashboardWidgetSize.WIDE_2X3) {
                tools.take(6).chunked(3).forEach { rowTools ->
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
