package com.example.sharkmentor.ui.screens

import com.example.sharkmentor.ui.theme.SharkSemantic
import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.ui.theme.sharkInfiniteRepeatable
import com.example.sharkmentor.ui.theme.SharkScale
import com.example.sharkmentor.core.data.ThemePalette
import com.example.sharkmentor.ui.theme.SharkSignatureButton
import com.example.sharkmentor.ui.theme.tactileThemeBackground
import com.example.sharkmentor.ui.theme.tactileThemeCardSurface

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.sharkmentor.ui.coaching.FocusTopicSelectorCard
import com.example.sharkmentor.ui.theme.applePressableScale
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharkmentor.R
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.audio.shouldShowLeftMusicScreen
import com.example.sharkmentor.core.coaching.AppStudyMode
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.core.data.ThemePreferences
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.timer.TimerState
import com.example.sharkmentor.core.util.SessionManager
import com.example.sharkmentor.core.util.TimeUtils
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.domain.engine.DailyFocusEngine
import com.example.sharkmentor.ui.coaching.DailyGoalConfigDialog
import com.example.sharkmentor.ui.coaching.DuolingoCoachingPathView
import com.example.sharkmentor.ui.coaching.FocusTopicLaunchDialog
import com.example.sharkmentor.ui.coaching.StudyModeHeaderSwitcher
import com.example.sharkmentor.ui.components.ThemedMusicPlayerPage
import com.example.sharkmentor.ui.theme.SharkMentorTheme
import com.example.sharkmentor.ui.viewmodel.AnalyticsViewModel
import com.example.sharkmentor.ui.viewmodel.TimerViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private tailrec fun Context.findHomeActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHomeActivity()
    else -> null
}

// ─────────────────────────────────────────────────────────────────────────────
// Top App Bar Branding
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SharkMentorBrandTitle(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.width(IntrinsicSize.Max),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.hig_sharkmentor_0dde),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.hig_s_t_u_d_806c),
            fontSize = 12.sp,
            letterSpacing = 3.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Root screen
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    modifier           : Modifier           = Modifier,
    viewModel          : TimerViewModel     = viewModel(),
    analyticsViewModel : AnalyticsViewModel = viewModel(),
    isFocusTopBarVisible     : Boolean    = true,
    onNavigateToSharkAi      : () -> Unit = {},
    onNavigateToPlans        : () -> Unit = {},
    onNavigateToExamAnalytics: () -> Unit = {},
    onSwitchToProMode        : () -> Unit = {},
    onOpenSharkWrapped       : () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(context) {
        CoachingEngine.ensureInitialized(context)
        CoachingEngine.refreshTargetAndLedgerAsync(context)
        MusicPlayerHub.ensureInitialized(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                MusicPlayerHub.refreshPermissionsAndSessions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val timerState: TimerState by viewModel.timerState.collectAsStateWithLifecycle()
    val currentPage: Int by viewModel.currentPage.collectAsStateWithLifecycle()
    val analyticsState by analyticsViewModel.uiState.collectAsStateWithLifecycle()
    val dailyScore = analyticsState.dailyScore

    val themePrefs = remember(context) { ThemePreferences.initialize(context.applicationContext) }
    val keepScreenOnStopwatch by themePrefs.keepScreenOnInStopwatch.collectAsStateWithLifecycle()
    val shouldKeepStopwatchScreenAwake = keepScreenOnStopwatch &&
        timerState.currentMode == TimerMode.STOPWATCH &&
        timerState.timerPhase == TimerPhase.FOCUSING

    DisposableEffect(shouldKeepStopwatchScreenAwake, context) {
        val window = context.findHomeActivity()?.window
        if (shouldKeepStopwatchScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val musicPlayerEnabled by MusicPlayerHub.isEnabled.collectAsStateWithLifecycle()
    val musicSelectedSkin by MusicPlayerHub.selectedSkin.collectAsStateWithLifecycle()
    val musicPlaybackState by MusicPlayerHub.playbackState.collectAsStateWithLifecycle()
    val isHomeMusicPanelOpen by MusicPlayerHub.isHomePanelOpen.collectAsStateWithLifecycle()

    val streakRepository = remember(context) { com.example.sharkmentor.data.repository.StreakRepository(context) }
    val streakState by streakRepository.streakState.collectAsStateWithLifecycle()
    var showStreakGoalDialog by remember { mutableStateOf(false) }

    val comprehensiveSupportEnabled by CoachingEngine.comprehensiveSupportEnabled.collectAsStateWithLifecycle()
    val studyMode by CoachingEngine.studyMode.collectAsStateWithLifecycle()
    val targetContext by CoachingEngine.targetContext.collectAsStateWithLifecycle()
    val weekdayGoalMins by CoachingEngine.weekdayGoalMinutes.collectAsStateWithLifecycle()
    val weekendGoalMins by CoachingEngine.weekendGoalMinutes.collectAsStateWithLifecycle()
    val useAiGoal by CoachingEngine.useAiRecommendedGoal.collectAsStateWithLifecycle()
    val customFocusTitles by CoachingEngine.customFocusTitles.collectAsStateWithLifecycle()
    val selectedFocusTitle by CoachingEngine.selectedFocusTitle.collectAsStateWithLifecycle()
    val focusSubNote by CoachingEngine.focusSubNote.collectAsStateWithLifecycle()
    val recentLedger by CoachingEngine.recentLedger.collectAsStateWithLifecycle()
    val weeklyAdvice by CoachingEngine.weeklyVarianceAdvice.collectAsStateWithLifecycle()

    val todayBounds = remember { DailyFocusEngine.getTodayTimeBounds() }
    val todayDbMinutesFlow = remember(context, todayBounds) {
        SharkMentorDatabase.getDatabase(context)
            .sessionDao()
            .getTodayTotalFocusMinutes(todayBounds.first, todayBounds.second)
    }
    val todayDbMinutes by todayDbMinutesFlow.collectAsStateWithLifecycle(initialValue = 0)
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

    val availableFocusTitles = remember(targetContext.examType, customFocusTitles) {
        CoachingEngine.availableFocusTitles(targetContext.examType)
    }

    var showDailyGoalDialog by remember { mutableStateOf(false) }
    if (showDailyGoalDialog) {
        DailyGoalConfigDialog(
            weekdayMinutes = weekdayGoalMins,
            weekendMinutes = weekendGoalMins,
            useAiRecommendation = useAiGoal,
            targetContext = targetContext,
            onSave = { wd, we, ai ->
                CoachingEngine.setDailyGoals(context, wd, we, ai)
                com.example.sharkmentor.data.local.preferences.UserPreferences.getInstance(context).dailyGoalMinutes =
                    CoachingEngine.getTodayTargetMinutes(targetContext)
                showDailyGoalDialog = false
            },
            onDismiss = { showDailyGoalDialog = false }
        )
    }

    if (showStreakGoalDialog) {
        StreakGoalChallengeDialog(
            streakState = streakState,
            onSelectGoalDays = { targetDays ->
                val eval = streakRepository.setStreakGoalDays(targetDays)
                uiScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { com.example.sharkmentor.core.widget.WidgetUpdateManager.updateAllWidgets(context) }
                }
                if (eval.newlyUnlockedTiers.isEmpty()) {
                    android.widget.Toast.makeText(
                        context,
                        "$targetDays günlük seri hedefin kilitlendi!",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onUseManualFreeze = {
                streakRepository.useManualFreezeForToday()
            },
            onDismiss = { showStreakGoalDialog = false }
        )
    }

    if (streakState.lastRewardedGoalDays > 0) {
        val unlockedTier = com.example.sharkmentor.data.repository.StreakGoalTier.fromTargetDays(
            streakState.lastRewardedGoalDays
        )
        StreakGoalRewardCelebrationDialog(
            unlockedTier = unlockedTier,
            nextGoalDays = streakState.streakGoalDays,
            onDismiss = {
                streakRepository.acknowledgeGoalReward()
                uiScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { com.example.sharkmentor.core.widget.WidgetUpdateManager.updateAllWidgets(context) }
                }
            }
        )
    }

    val homeThemePalette by remember(context) {
        ThemePreferences.initialize(context.applicationContext).palette
    }.collectAsStateWithLifecycle()

    val appDb = remember(context) { SharkMentorDatabase.getDatabase(context.applicationContext) }
    val studyPlanDao = remember(appDb) { appDb.studyPlanDao() }
    val planDao = remember(appDb) { appDb.planDao() }

    val todayLocalDate = remember { java.time.LocalDate.now() }
    val todayPlanDayOfWeek = remember(todayLocalDate) { todayLocalDate.dayOfWeek.value } // 1=Mon..7=Sun

    val allStudyPlanTasks by remember(studyPlanDao) {
        studyPlanDao.observeAllTasks()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val todayPlanEntities by remember(planDao, todayPlanDayOfWeek) {
        planDao.observeIncompleteTasksForDay(todayPlanDayOfWeek)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var todayCalendarEvents by remember {
        mutableStateOf<List<com.example.sharkmentor.core.calendar.DeviceCalendarEvent>>(emptyList())
    }
    var hasCalendarReadPermission by remember {
        mutableStateOf(com.example.sharkmentor.core.calendar.SharkCalendarManager.hasReadPermission(context))
    }
    var calendarReloadNonce by remember { mutableStateOf(0) }
    var showMasaCalendarSheet by remember { mutableStateOf(false) }
    var completedCalendarKeys by remember {
        mutableStateOf(com.example.sharkmentor.core.agenda.DailyCalendarCompletionStore.getCompletedKeysForDate(context))
    }
    var agendaNowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    val calendarPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        val canRead = granted || com.example.sharkmentor.core.calendar.SharkCalendarManager.hasReadPermission(context)
        hasCalendarReadPermission = canRead
        if (canRead) {
            calendarReloadNonce += 1
        }
    }

    // Politely prompt READ_CALENDAR once on Masa so device calendar events show automatically
    LaunchedEffect(context) {
        if (!com.example.sharkmentor.core.calendar.SharkCalendarManager.hasReadPermission(context)) {
            val calPromptPrefs = context.getSharedPreferences("shark_calendar_prompt_prefs", Context.MODE_PRIVATE)
            if (!calPromptPrefs.getBoolean("masa_prompted_v1", false)) {
                calPromptPrefs.edit().putBoolean("masa_prompted_v1", true).apply()
                runCatching { calendarPermissionLauncher.launch(android.Manifest.permission.READ_CALENDAR) }
            }
        }
    }

    // Live ContentObserver on CalendarContract.Events so adding/editing phone calendar events updates Masa immediately
    DisposableEffect(context, hasCalendarReadPermission) {
        if (!hasCalendarReadPermission) {
            onDispose { }
        } else {
            val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    calendarReloadNonce += 1
                }
            }
            runCatching {
                context.contentResolver.registerContentObserver(
                    android.provider.CalendarContract.Events.CONTENT_URI,
                    true,
                    observer,
                )
            }
            onDispose {
                runCatching { context.contentResolver.unregisterContentObserver(observer) }
            }
        }
    }

    LaunchedEffect(context, calendarReloadNonce) {
        while (true) {
            val canRead = com.example.sharkmentor.core.calendar.SharkCalendarManager.hasReadPermission(context)
            hasCalendarReadPermission = canRead
            val freshEvents = if (canRead) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        com.example.sharkmentor.core.calendar.SharkCalendarManager.readTodayEvents(context)
                    }.getOrDefault(emptyList())
                }
            } else emptyList()
            todayCalendarEvents = freshEvents
            completedCalendarKeys = com.example.sharkmentor.core.agenda.DailyCalendarCompletionStore
                .getCompletedKeysForDate(context)
            agendaNowMillis = System.currentTimeMillis()
            kotlinx.coroutines.delay(30_000L)
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val agendaResumeObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val canRead = com.example.sharkmentor.core.calendar.SharkCalendarManager.hasReadPermission(context)
                hasCalendarReadPermission = canRead
                uiScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    val freshEvents = if (canRead) {
                        runCatching {
                            com.example.sharkmentor.core.calendar.SharkCalendarManager.readTodayEvents(context)
                        }.getOrDefault(emptyList())
                    } else emptyList()
                    val freshKeys = com.example.sharkmentor.core.agenda.DailyCalendarCompletionStore
                        .getCompletedKeysForDate(context)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        todayCalendarEvents = freshEvents
                        completedCalendarKeys = freshKeys
                        agendaNowMillis = System.currentTimeMillis()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(agendaResumeObserver)
        onDispose { lifecycleOwner.lifecycle.removeObserver(agendaResumeObserver) }
    }

    if (showMasaCalendarSheet) {
        val todayStudyTasksForSheet = remember(allStudyPlanTasks, todayPlanDayOfWeek) {
            allStudyPlanTasks.filter { it.dayIndex == (todayPlanDayOfWeek - 1) }
        }
        com.example.sharkmentor.ui.components.TodayCalendarSheet(
            todayEvents = todayCalendarEvents,
            hasCalendarReadPermission = hasCalendarReadPermission,
            todayStudyTasks = todayStudyTasksForSheet,
            allWeeklyStudyTasks = allStudyPlanTasks,
            onRefreshCalendar = {
                hasCalendarReadPermission = com.example.sharkmentor.core.calendar.SharkCalendarManager.hasReadPermission(context)
                calendarReloadNonce += 1
            },
            onOpenPlansTab = {
                showMasaCalendarSheet = false
                onNavigateToPlans()
            },
            onDismiss = { showMasaCalendarSheet = false },
        )
    }

    // Recent 7-day focus history & exam countdown for Phase 2.5 Smart Daily Goal
    var recent7DayMinutes by remember { mutableStateOf<List<Int>>(emptyList()) }
    LaunchedEffect(context, todayDbMinutes) {
        recent7DayMinutes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val sevenDaysAgoMs = System.currentTimeMillis() - 7L * 24L * 3600_000L
                val sessions = appDb.sessionDao().getSessionsSince(sevenDaysAgoMs)
                val zone = java.time.ZoneId.systemDefault()
                sessions
                    .groupBy { java.time.Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate() }
                    .values
                    .map { list -> (list.sumOf { it.durationSeconds } / 60L).toInt() }
            }.getOrDefault(emptyList())
        }
    }
    val countdownDaysUntilExam = remember(context) {
        runCatching {
            val targetEpoch = com.example.sharkmentor.data.repository.CountdownRepository
                .getInstance(context).stateFlow.value.targetDateMillis.takeIf { it > 0L }
            if (targetEpoch != null && targetEpoch > System.currentTimeMillis()) {
                ((targetEpoch - System.currentTimeMillis()) / 86_400_000L).toInt()
            } else null
        }.getOrNull()
    }
    val isTodayWeekend = remember(todayPlanDayOfWeek) { todayPlanDayOfWeek >= 6 }
    val smartGoalRec = remember(countdownDaysUntilExam, recent7DayMinutes, isTodayWeekend) {
        com.example.sharkmentor.core.coaching.SmartDailyGoalEngine.recommendDailyGoal(
            daysUntilExam = countdownDaysUntilExam,
            recentDailyMinutes = recent7DayMinutes,
            isWeekend = isTodayWeekend,
        )
    }

    val dynamicAgenda = remember(
        todayCalendarEvents,
        completedCalendarKeys,
        todayPlanEntities,
        allStudyPlanTasks,
        agendaNowMillis,
    ) {
        com.example.sharkmentor.core.agenda.TodayDynamicAgendaEngine.resolveTodayAgenda(
            calendarEvents = todayCalendarEvents,
            completedCalendarKeys = completedCalendarKeys,
            planEntities = todayPlanEntities,
            studyTasks = allStudyPlanTasks,
            nowMillis = agendaNowMillis,
        )
    }

    val pagerState = rememberPagerState(
        initialPage = currentPage.coerceIn(0, TimerMode.entries.lastIndex),
        pageCount = { TimerMode.entries.size },
    )

    // Mark 92: Observe settledPage only so intermediate swipe/animation frames never ping-pong back to ViewModel
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settled ->
            if (settled != currentPage) {
                viewModel.onPageChanged(settled)
            }
        }
    }
    LaunchedEffect(currentPage) {
        if (!pagerState.isScrollInProgress && pagerState.settledPage != currentPage) {
            runCatching { pagerState.animateScrollToPage(currentPage) }
        }
    }

    val isMandatoryBreak = timerState.timerPhase == TimerPhase.MANDATORY_BREAK

    // ── Pre-launch Focus Topic Selection popup, Bottom Picker, Widget Launch Picker & Switch Guard ─────
    var showBreakConfirmDialog by remember { mutableStateOf(false) }
    var pendingMode by remember { mutableStateOf<TimerMode?>(null) }
    var pendingFocusLaunchMode by remember { mutableStateOf<TimerMode?>(null) }
    var pendingLaunchAllowsModeChoice by remember { mutableStateOf(false) }
    var pendingSwitchActiveTimerMode by remember { mutableStateOf<TimerMode?>(null) }
    var showBottomSubjectSheet by remember { mutableStateOf(false) }

    fun openFocusLaunchPrompt(
        targetMode: TimerMode,
        allowModeChoice: Boolean = false,
        preselectedSubject: String? = null,
        resetDraft: Boolean = false,
    ) {
        if (targetMode == TimerMode.BREAK) {
            val activeSubj = CoachingEngine.buildFormattedFocusSubject(selectedFocusTitle, focusSubNote)
            viewModel.startTimer(targetMode, activeSubj)
            return
        }
        if (resetDraft) {
            CoachingEngine.resetFocusLaunchDraft(context)
        }
        if (!preselectedSubject.isNullOrBlank()) {
            CoachingEngine.setFocusTitle(context, preselectedSubject)
        }
        pendingLaunchAllowsModeChoice = allowModeChoice
        pendingFocusLaunchMode = targetMode
    }

    fun openFreshFocusLaunchDialog(targetMode: TimerMode, allowModeChoice: Boolean) {
        openFocusLaunchPrompt(
            targetMode = targetMode,
            allowModeChoice = allowModeChoice,
            resetDraft = selectedFocusTitle.isBlank(),
        )
    }

    // Listen for Dashboard "Koçluk Yol Haritası" shortcut
    val coachingPathRequested by com.example.sharkmentor.ui.navigation.PendingFocusModeBus
        .openCoachingPathRequested.collectAsStateWithLifecycle()
    LaunchedEffect(coachingPathRequested) {
        if (coachingPathRequested) {
            com.example.sharkmentor.ui.navigation.PendingFocusModeBus.consumeCoachingPath()
            if (!comprehensiveSupportEnabled) {
                CoachingEngine.setComprehensiveSupportEnabled(context, true)
            }
            CoachingEngine.setStudyMode(context, AppStudyMode.REAL_COACHING)
        }
    }

    // Listen for Duolingo Streak Widget / Focus Widget launch requests
    val widgetFocusLaunchRequested by com.example.sharkmentor.core.timer.FocusLaunchNavBus
        .openFocusLaunchPickerRequested.collectAsStateWithLifecycle()
    LaunchedEffect(widgetFocusLaunchRequested) {
        if (widgetFocusLaunchRequested) {
            com.example.sharkmentor.core.timer.FocusLaunchNavBus.consumeOpenFocusLaunchPicker()
            if (comprehensiveSupportEnabled && studyMode == AppStudyMode.REAL_COACHING) {
                CoachingEngine.setStudyMode(context, AppStudyMode.FREE_TRACKING)
            }
            if (timerState.timerPhase != TimerPhase.IDLE) {
                val activeIdx = TimerMode.entries.indexOf(timerState.currentMode)
                if (activeIdx >= 0) {
                    viewModel.onPageChanged(activeIdx)
                    runCatching { pagerState.animateScrollToPage(activeIdx) }
                }
            } else {
                val defaultMode = TimerMode.entries.getOrNull(pagerState.currentPage)
                    ?.takeIf { it != TimerMode.BREAK }
                    ?: TimerMode.STOPWATCH
                openFocusLaunchPrompt(defaultMode, allowModeChoice = true)
            }
        }
    }

    val formattedActiveSubject = remember(selectedFocusTitle, focusSubNote) {
        CoachingEngine.buildFormattedFocusSubject(selectedFocusTitle, focusSubNote)
    }

    if (showBottomSubjectSheet) {
        val bottomTopicSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val currentChosenMode = TimerMode.entries.getOrNull(pagerState.currentPage)
            ?.takeIf { it != TimerMode.BREAK }
            ?: TimerMode.STOPWATCH
        ModalBottomSheet(
            onDismissRequest = { showBottomSubjectSheet = false },
            sheetState = bottomTopicSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.hig_calisma_dersi_sec_406d),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.hig_alttan_dersini_simdiden_secebi_7bc8),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = sharkHapticClick({ showBottomSubjectSheet = false })) {
                        Text(
                            text = stringResource(R.string.hig_sec_66e5),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                FocusTopicSelectorCard(
                    availableTitles = availableFocusTitles,
                    customTitles = customFocusTitles,
                    selectedTitle = selectedFocusTitle,
                    subNote = focusSubNote,
                    onSelectTitle = { CoachingEngine.selectFocusTitle(context, it) },
                    onSubNoteChange = { CoachingEngine.setFocusSubNote(context, it) },
                    onAddCustomTitle = { CoachingEngine.addCustomFocusTitle(context, it) },
                    onRemoveCustomTitle = { CoachingEngine.removeCustomFocusTitle(context, it) },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = sharkHapticClick({ showBottomSubjectSheet = false }),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                    ) {
                        Text(stringResource(R.string.hig_dersi_sec_db5a), fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = sharkHapticClick({
                            val activeSubj = CoachingEngine.buildFormattedFocusSubject(selectedFocusTitle, focusSubNote)
                            val targetIdx = TimerMode.entries.indexOf(currentChosenMode)
                            if (targetIdx >= 0) viewModel.onPageChanged(targetIdx)
                            showBottomSubjectSheet = false
                            viewModel.startTimer(currentChosenMode, activeSubj)
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.hig_baslat_8b9b), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    pendingFocusLaunchMode?.let { modeToStart ->
        FocusTopicLaunchDialog(
            mode = modeToStart,
            availableTitles = availableFocusTitles,
            customTitles = customFocusTitles,
            selectedTitle = selectedFocusTitle,
            subNote = focusSubNote,
            allowModeSelection = pendingLaunchAllowsModeChoice,
            onSelectMode = { chosen ->
                pendingFocusLaunchMode = chosen
                val idx = TimerMode.entries.indexOf(chosen)
                if (idx >= 0) viewModel.onPageChanged(idx)
            },
            onSelectTitle = { CoachingEngine.selectFocusTitle(context, it) },
            onSubNoteChange = { CoachingEngine.setFocusSubNote(context, it) },
            onAddCustomTitle = { CoachingEngine.addCustomFocusTitle(context, it) },
            onRemoveCustomTitle = { CoachingEngine.removeCustomFocusTitle(context, it) },
            onConfirmStart = {
                val activeSubj = CoachingEngine.buildFormattedFocusSubject(selectedFocusTitle, focusSubNote)
                val targetIdx = TimerMode.entries.indexOf(modeToStart)
                if (targetIdx >= 0) viewModel.onPageChanged(targetIdx)
                viewModel.startTimer(modeToStart, activeSubj)
                pendingFocusLaunchMode = null
                pendingLaunchAllowsModeChoice = false
            },
            onDismiss = {
                pendingFocusLaunchMode = null
                pendingLaunchAllowsModeChoice = false
            }
        )
    }

    pendingSwitchActiveTimerMode?.let { nextMode ->
        AlertDialog(
            onDismissRequest = { pendingSwitchActiveTimerMode = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Aktif Sayaç Değiştirilsin mi?",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.hig_f_su_anda_sayaci_calisiyor_fc44, timerState.currentMode.displayName, nextMode.displayName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = sharkHapticClick({
                        pendingSwitchActiveTimerMode = null
                        if (nextMode == TimerMode.BREAK) {
                            viewModel.startTimer(nextMode, formattedActiveSubject)
                        } else {
                            openFreshFocusLaunchDialog(nextMode, allowModeChoice = false)
                        }
                    }),
                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                ) {
                    Text(stringResource(R.string.hig_gecis_yap_1d02), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = sharkHapticClick({ pendingSwitchActiveTimerMode = null })) {
                    Text(stringResource(R.string.hig_vazgec_bf81))
                }
            }
        )
    }

    if (showBreakConfirmDialog && pendingMode != null) {
        BreakConfirmDialog(
            onConfirm = {
                val chosenMode = pendingMode
                showBreakConfirmDialog = false
                pendingMode = null
                if (chosenMode != null) {
                    if (chosenMode == TimerMode.BREAK) {
                        viewModel.startTimer(chosenMode, formattedActiveSubject)
                    } else {
                        openFreshFocusLaunchDialog(chosenMode, allowModeChoice = false)
                    }
                }
            },
            onDismiss = {
                showBreakConfirmDialog = false
                pendingMode = null
            },
        )
    }

    @Composable
    fun RenderDeskContent() {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (comprehensiveSupportEnabled && studyMode == AppStudyMode.REAL_COACHING) {
                DuolingoCoachingPathView(
                    timerState = timerState,
                    goalStatus = dailyGoalStatus,
                    useAiGoal = useAiGoal,
                    targetContext = targetContext,
                    weeklyAdvice = weeklyAdvice,
                    recentLedger = recentLedger,
                    onSwitchMode = { CoachingEngine.setStudyMode(context, it) },
                    onEditDailyGoal = { showDailyGoalDialog = true },
                    onStartFocusWithSubject = { mode, subject ->
                        viewModel.startTimer(mode, subject)
                    },
                    onPauseFocus = viewModel::pauseTimer,
                    onResumeFocus = viewModel::resumeTimer,
                    onStopFocus = viewModel::resetTimer,
                    onNavigateToSharkAi = onNavigateToSharkAi,
                    onNavigateToPlans = onNavigateToPlans
                )
            } else {
                val homePrefs = remember(context) { com.example.sharkmentor.data.local.preferences.UserPreferences.getInstance(context) }
                val isProMode by homePrefs.isProDashboardModeFlow.collectAsStateWithLifecycle()
                val prefsDailyGoalMins by homePrefs.dailyGoalMinutesFlow.collectAsStateWithLifecycle()
                val dailyGoalMins = remember(todayTargetMinutes, prefsDailyGoalMins) {
                    todayTargetMinutes.takeIf { it > 0 } ?: prefsDailyGoalMins
                }
                val showHourlyNextActivity by homePrefs.showHourlyNextActivityFlow.collectAsStateWithLifecycle()
                val showLiveClock by homePrefs.showLiveClockFlow.collectAsStateWithLifecycle()
                val showFocusQuarterNudges by homePrefs.showFocusQuarterNudgesFlow.collectAsStateWithLifecycle()
                val showBreakInterestSuggestions by homePrefs.showBreakInterestSuggestionsFlow.collectAsStateWithLifecycle()
                var showBreakSuggestionSheet by remember { mutableStateOf(false) }
                var showQuickErrorCapture by remember { mutableStateOf(false) }
                var showQuickSetup by remember { mutableStateOf(!homePrefs.hasCompletedQuickSetup) }

                val todayRealMinutes = ((todayDbMinutes ?: 0) + (activeRunningSeconds / 60L).toInt()).coerceAtLeast(0)
                val isFocusingNow = timerState.timerPhase == TimerPhase.FOCUSING ||
                    timerState.timerPhase == TimerPhase.PAUSED ||
                    timerState.timerPhase == TimerPhase.MANDATORY_BREAK
                val isBreakActive by SessionManager.isBreakActive.collectAsStateWithLifecycle()
                val selectedMode = TimerMode.entries[pagerState.currentPage]
                val anotherModeIsRunning = timerState.timerPhase != TimerPhase.IDLE &&
                    timerState.timerPhase != TimerPhase.MANDATORY_BREAK &&
                    timerState.currentMode != selectedMode
                val wrappedWindow = remember { com.example.sharkmentor.core.wrapped.SharkWrappedEngine.getVisibilityWindow() }
                val effectiveSubjectLabel = remember(formattedActiveSubject, homePrefs.primaryFocusSubject, timerState.activeSubject, timerState.timerPhase) {
                    if (timerState.timerPhase != TimerPhase.IDLE && timerState.activeSubject.isNotBlank()) {
                        timerState.activeSubject
                    } else {
                        formattedActiveSubject.takeIf { it.isNotBlank() && !it.equals("Genel", ignoreCase = true) && !it.equals("Odak", ignoreCase = true) }
                            ?: homePrefs.primaryFocusSubject.ifBlank { "Genel Odak" }
                    }
                }

                // Ensure pager stays locked onto the active timer mode whenever a focus session is active
                LaunchedEffect(isFocusingNow, timerState.currentMode) {
                    if (isFocusingNow) {
                        val activeIdx = TimerMode.entries.indexOf(timerState.currentMode)
                        if (activeIdx >= 0 && pagerState.currentPage != activeIdx) {
                            viewModel.onPageChanged(activeIdx)
                            runCatching { pagerState.scrollToPage(activeIdx) }
                        }
                    }
                }

                val localView = androidx.compose.ui.platform.LocalView.current
                var focusEndSummaryLine by remember { mutableStateOf<String?>(null) }
                var previousPhaseForSummary by remember { mutableStateOf(timerState.timerPhase) }
                var lastActiveElapsedSeconds by remember { mutableStateOf(0L) }

                LaunchedEffect(timerState.timerPhase, timerState.timeElapsedMillis) {
                    val activeNonBreak = (timerState.timerPhase == TimerPhase.FOCUSING || timerState.timerPhase == TimerPhase.PAUSED) &&
                        timerState.currentMode != TimerMode.BREAK
                    if (activeNonBreak && timerState.timeElapsedMillis >= 60_000L) {
                        lastActiveElapsedSeconds = timerState.timeElapsedMillis / 1000L
                    }
                    val wasWorking = previousPhaseForSummary == TimerPhase.FOCUSING || previousPhaseForSummary == TimerPhase.PAUSED
                    val endedNow = timerState.timerPhase == TimerPhase.IDLE || timerState.timerPhase == TimerPhase.MANDATORY_BREAK
                    if (wasWorking && endedNow && lastActiveElapsedSeconds >= 60L) {
                        val sessionMins = (lastActiveElapsedSeconds / 60L).toInt().coerceAtLeast(1)
                        val updatedToday = ((todayDbMinutes ?: 0) + sessionMins).coerceAtLeast(sessionMins)
                        focusEndSummaryLine = com.example.sharkmentor.core.coaching.SmartDailyGoalEngine.formatFocusEndSummary(
                            sessionMinutes = sessionMins,
                            streakDays = streakState.streakCount.coerceAtLeast(if (updatedToday >= 20) 1 else 0),
                            todayTotalMinutes = updatedToday,
                            dailyGoalMinutes = dailyGoalMins,
                        )
                        lastActiveElapsedSeconds = 0L
                    }
                    previousPhaseForSummary = timerState.timerPhase
                }

                LaunchedEffect(focusEndSummaryLine) {
                    if (focusEndSummaryLine != null) {
                        kotlinx.coroutines.delay(16_000L)
                        focusEndSummaryLine = null
                    }
                }

                var showWeeklyRecapSheet by remember { mutableStateOf(false) }
                var weeklyRecapData by remember { mutableStateOf<com.example.sharkmentor.core.wrapped.WeeklyFocusRecap?>(null) }
                LaunchedEffect(showWeeklyRecapSheet, todayDbMinutes, streakState.streakCount) {
                    if (showWeeklyRecapSheet || todayPlanDayOfWeek == 7) {
                        weeklyRecapData = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                val fourteenDaysAgo = System.currentTimeMillis() - 15L * 86_400_000L
                                val sessions = appDb.sessionDao().getSessionsSince(fourteenDaysAgo)
                                com.example.sharkmentor.core.wrapped.WeeklyWrappedSummaryEngine.buildWeeklyRecap(
                                    sessions = sessions,
                                    streakDays = streakState.streakCount,
                                    fallbackSubject = effectiveSubjectLabel,
                                )
                            }.getOrNull()
                        }
                    }
                }

                if (showWeeklyRecapSheet) {
                    weeklyRecapData?.let { recap ->
                        com.example.sharkmentor.core.wrapped.WeeklySummarySheet(
                            recap = recap,
                            onDismiss = { showWeeklyRecapSheet = false },
                        )
                    }
                }

                val onOneTapStartAgendaItem: (com.example.sharkmentor.core.agenda.DynamicAgendaItem) -> Unit = { item ->
                    com.example.sharkmentor.ui.theme.SharkHaptics.focusAction(localView)
                    val subj = item.focusSubject.ifBlank { item.title.take(28) }.ifBlank { "Genel Odak" }
                    val recMins = com.example.sharkmentor.core.agenda.TodayDynamicAgendaEngine.recommendedFocusMinutes(item)
                    val launchMode = when {
                        selectedMode == TimerMode.BREAK -> {
                            if (item.startMinutes != null && item.endMinutes != null) TimerMode.POMODORO else TimerMode.STOPWATCH
                        }
                        selectedMode == TimerMode.POMODORO -> TimerMode.POMODORO
                        item.startMinutes != null && item.endMinutes != null && selectedMode == TimerMode.STOPWATCH -> TimerMode.STOPWATCH
                        else -> selectedMode
                    }
                    if (launchMode == TimerMode.POMODORO && item.startMinutes != null && item.endMinutes != null) {
                        viewModel.setCustomPomodoroDuration(recMins)
                    }
                    val targetIdx = TimerMode.entries.indexOf(launchMode)
                    if (targetIdx >= 0) viewModel.onPageChanged(targetIdx)
                    if (timerState.timerPhase != TimerPhase.IDLE && timerState.timerPhase != TimerPhase.MANDATORY_BREAK) {
                        CoachingEngine.setFocusTitle(context, subj)
                        pendingSwitchActiveTimerMode = launchMode
                    } else {
                        openFocusLaunchPrompt(
                            targetMode = launchMode,
                            allowModeChoice = false,
                            preselectedSubject = subj,
                        )
                    }
                }

                @Composable
                fun RenderRightAgendaAndMetricsColumn() {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DynamicAgendaCard(
                            agenda = dynamicAgenda,
                            palette = homeThemePalette,
                            hasCalendarPermission = hasCalendarReadPermission,
                            onRequestCalendarPermission = {
                                com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                calendarPermissionLauncher.launch(android.Manifest.permission.READ_CALENDAR)
                            },
                            onOpenCalendarSheet = { showMasaCalendarSheet = true },
                            onCompleteItem = { item ->
                                com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                when (item.origin) {
                                    com.example.sharkmentor.core.agenda.AgendaTaskOrigin.DEVICE_CALENDAR -> {
                                        item.calendarCompletionKey?.let { key ->
                                            completedCalendarKeys = com.example.sharkmentor.core.agenda.DailyCalendarCompletionStore
                                                .markCompleted(context, key)
                                            agendaNowMillis = System.currentTimeMillis()
                                        }
                                    }
                                    com.example.sharkmentor.core.agenda.AgendaTaskOrigin.PLAN_ENTITY -> {
                                        item.planEntityId?.let { id ->
                                            uiScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                                runCatching { planDao.updateTaskCompletion(id, true) }
                                            }
                                        }
                                    }
                                    com.example.sharkmentor.core.agenda.AgendaTaskOrigin.STUDY_TASK_ENTITY -> {
                                        item.studyTaskLocalId?.let { id ->
                                            uiScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                                runCatching { studyPlanDao.updateTaskStatus(id, true) }
                                            }
                                        }
                                    }
                                }
                            },
                            onSelectForFocus = { item ->
                                if (timerState.timerPhase == TimerPhase.IDLE && item.focusSubject.isNotBlank()) {
                                    CoachingEngine.setFocusTitle(context, item.focusSubject)
                                }
                            },
                            onStartFocusNow = onOneTapStartAgendaItem,
                            onOpenPlans = onNavigateToPlans,
                        )

                        // Phase 2.2, 2.5 & 7.6: Unified Apple Grouped Daily Progress Card (replaces verbose multi-card clutter)
                        com.example.sharkmentor.ui.theme.AppleGroupedCard(palette = homeThemePalette) {
                            com.example.sharkmentor.ui.theme.AppleSettingsNavRow(
                                icon = Icons.Outlined.Timer,
                                title = "Günlük Hedef",
                                subtitle = if (kotlin.math.abs(smartGoalRec.recommendedMinutes - dailyGoalMins) >= 30) {
                                    "Akıllı öneri: ${formatCompactFocusDuration(smartGoalRec.recommendedMinutes)}"
                                } else null,
                                valueText = "${formatCompactFocusDuration(todayRealMinutes)} / ${formatCompactFocusDuration(dailyGoalMins)}",
                                onClick = { showDailyGoalDialog = true },
                            )
                            if (kotlin.math.abs(smartGoalRec.recommendedMinutes - dailyGoalMins) >= 30) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 56.dp, end = 14.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = smartGoalRec.reasonText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        onClick = {
                                            com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                            CoachingEngine.setDailyGoals(
                                                context = context,
                                                weekdayMinutes = smartGoalRec.recommendedMinutes,
                                                weekendMinutes = smartGoalRec.recommendedMinutes,
                                                useAiRecommendation = false,
                                            )
                                            homePrefs.dailyGoalMinutes = smartGoalRec.recommendedMinutes
                                        },
                                        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.PillShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.hig_uygula_f8c2),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            com.example.sharkmentor.ui.theme.AppleHairlineDivider(startIndent = 56.dp)
                            com.example.sharkmentor.ui.theme.AppleSettingsNavRow(
                                icon = Icons.Rounded.WaterDrop,
                                title = "Çalışma Serisi",
                                subtitle = if (streakState.streakFreezeAvailable > 0) "${streakState.streakFreezeAvailable} dondurma hazır" else null,
                                valueText = "${streakState.streakCount} gün",
                                onClick = { showStreakGoalDialog = true },
                            )
                            com.example.sharkmentor.ui.theme.AppleHairlineDivider(startIndent = 56.dp)
                            com.example.sharkmentor.ui.theme.AppleSettingsNavRow(
                                icon = Icons.Filled.Refresh,
                                title = "Odak Puanı",
                                valueText = String.format(java.util.Locale.US, "%.1f / 10", dailyScore),
                                onClick = { analyticsViewModel.refreshDailyScore() },
                                showChevron = false,
                            )
                            com.example.sharkmentor.ui.theme.AppleHairlineDivider(startIndent = 56.dp)
                            com.example.sharkmentor.ui.theme.AppleSettingsNavRow(
                                icon = Icons.Filled.CheckCircle,
                                title = if (todayPlanDayOfWeek == 7) "Pazar Haftalık Özeti" else "Haftalık Özet",
                                valueText = weeklyRecapData?.let { formatCompactFocusDuration(it.thisWeekMinutes) },
                                onClick = { showWeeklyRecapSheet = true },
                            )
                            if (comprehensiveSupportEnabled) {
                                com.example.sharkmentor.ui.theme.AppleHairlineDivider(startIndent = 56.dp)
                                com.example.sharkmentor.ui.theme.AppleSettingsNavRow(
                                    icon = Icons.Filled.Route,
                                    title = "Koçluk Yolu",
                                    onClick = {
                                        com.example.sharkmentor.ui.theme.SharkHaptics.tabSwitch(localView)
                                        CoachingEngine.setStudyMode(context, AppStudyMode.REAL_COACHING)
                                    },
                                )
                            }
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val deskOrientation = LocalConfiguration.current.orientation
                    // Strict orientation split: Portrait (even on tablets) -> bottom; Landscape -> right side
                    val isTwoColumnDesk = (deskOrientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && maxWidth > maxHeight) && !isFocusingNow
                    val stopwatchLaps by viewModel.stopwatchLaps.collectAsStateWithLifecycle()

                    @Composable
                    fun RenderPrimaryTimerColumn(pagerHeight: Dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {

                            // Phase 2.4: Single-line calm post-session summary (no borders/confetti)
                            AnimatedVisibility(
                                visible = focusEndSummaryLine != null && !isFocusingNow,
                                enter = fadeIn(tween(220)) + slideInVertically { -it / 2 },
                                exit = fadeOut(tween(180)),
                            ) {
                                focusEndSummaryLine?.let { summaryText ->
                                    Surface(
                                        onClick = { focusEndSummaryLine = null },
                                        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.PillShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f),
                                    ) {
                                        Text(
                                            text = summaryText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }

                            // 1. Ultra-compact Single-Line Status Strip (fades out cleanly while focusing)
                            AnimatedVisibility(
                                visible = !isFocusingNow,
                                enter = fadeIn(tween(220)) + slideInVertically { -it / 2 },
                                exit = fadeOut(tween(180)) + slideOutVertically { -it / 2 },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Surface(
                                            onClick = { showDailyGoalDialog = true },
                                            shape = RoundedCornerShape(SharkScale.RadiusPill),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                                            border = com.example.sharkmentor.ui.theme.SharkProThemeAccess.cardBorder(
                                                homeThemePalette,
                                                MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.hig_f_bugun_83ff, formatCompactFocusDuration(todayRealMinutes), formatCompactFocusDuration(dailyGoalMins)),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }

                                        Surface(
                                            onClick = { showStreakGoalDialog = true },
                                            shape = RoundedCornerShape(SharkScale.RadiusPill),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WaterDrop,
                                                    contentDescription = "Su Serisi",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = stringResource(R.string.hig_f_g_5f3e, streakState.streakCount),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (wrappedWindow == com.example.sharkmentor.core.wrapped.WrappedVisibilityWindow.HOME_BANNER_DECEMBER) {
                                            Surface(
                                                onClick = onOpenSharkWrapped,
                                                shape = RoundedCornerShape(SharkScale.RadiusPill),
                                                color = Color(0xFF0B253A),
                                                border = BorderStroke(0.5.dp, SharkSemantic.accentTeal.copy(alpha = 0.45f)),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.hig_f_ozet_1a13, com.example.sharkmentor.core.wrapped.SharkWrappedEngine.resolveWrappedYear()),
                                                    color = SharkSemantic.accentTeal,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                )
                                            }
                                        }
                                        if (!isProMode) {
                                            Surface(
                                                onClick = {
                                                    homePrefs.isProDashboardMode = true
                                                    onSwitchToProMode()
                                                },
                                                shape = RoundedCornerShape(SharkScale.RadiusPill),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.hig_pro_abd9),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Slim Apple-Style Segmented Mode Picker
                            AnimatedVisibility(
                                visible = !isFocusingNow,
                                enter = fadeIn(tween(220)),
                                exit = fadeOut(tween(180)),
                            ) {
                                FocusModeSegmentedBar(
                                    currentPage = pagerState.currentPage,
                                    activePalette = homeThemePalette,
                                    onSelectPage = { idx ->
                                        com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                        uiScope.launch {
                                            runCatching { pagerState.animateScrollToPage(idx) }
                                        }
                                        if (TimerMode.entries.getOrNull(idx) == TimerMode.BREAK && showBreakInterestSuggestions) {
                                            showBreakSuggestionSheet = true
                                        }
                                    },
                                )
                            }

                            AnimatedVisibility(
                                visible = isBreakActive,
                                enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                                exit = fadeOut() + slideOutVertically(targetOffsetY = { -it })
                            ) {
                                Card(
                                    onClick = {
                                        if (showBreakInterestSuggestions) {
                                            showBreakSuggestionSheet = true
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Timer,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = stringResource(R.string.hig_mola_modu_a731),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = stringResource(R.string.hig_dinlenme_suresi_devam_ediyor_b003),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = isMandatoryBreak,
                                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                            ) {
                                MolaActiveBanner(remainingMillis = timerState.displayMillis, modifier = Modifier.fillMaxWidth())
                            }

                            AnimatedVisibility(
                                visible = anotherModeIsRunning,
                                enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                                exit = fadeOut() + slideOutVertically(targetOffsetY = { -it })
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.hig_f_aktif_9d99, timerState.currentMode.displayName),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${TimeUtils.formatAdaptiveTime(timerState.displayMillis)} • ${timerState.activeSubject.ifBlank { "Odak" }}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                val activeIdx = TimerMode.entries.indexOf(timerState.currentMode)
                                                if (activeIdx >= 0) viewModel.onPageChanged(activeIdx)
                                            }
                                        ) {
                                            Text(stringResource(R.string.hig_sayaca_git_16bb), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            val handleCenterDialTap: (TimerMode) -> Unit = { mode ->
                                val phase = timerState.timerPhase
                                val isThisActive = timerState.currentMode == mode
                                when {
                                    phase == TimerPhase.MANDATORY_BREAK && mode != TimerMode.BREAK -> {
                                        com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                        pendingMode = mode
                                        showBreakConfirmDialog = true
                                    }
                                    isThisActive && phase == TimerPhase.FOCUSING -> {
                                        com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                        viewModel.pauseTimer()
                                    }
                                    isThisActive && phase == TimerPhase.PAUSED -> {
                                        com.example.sharkmentor.ui.theme.SharkHaptics.focusAction(localView)
                                        viewModel.resumeTimer()
                                    }
                                    phase != TimerPhase.IDLE && phase != TimerPhase.MANDATORY_BREAK && !isThisActive -> {
                                        com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                        pendingSwitchActiveTimerMode = mode
                                    }
                                    else -> {
                                        com.example.sharkmentor.ui.theme.SharkHaptics.focusAction(localView)
                                        openFocusLaunchPrompt(mode, allowModeChoice = false)
                                    }
                                }
                            }

                            val handleCenterDialLongPress: () -> Unit = {
                                if (timerState.timerPhase != TimerPhase.IDLE) {
                                    com.example.sharkmentor.ui.theme.SharkHaptics.focusAction(localView)
                                    viewModel.resetTimer()
                                }
                            }

                            // 3. HERO FOCUS TIMER — Larger, serene centerpiece
                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = !isFocusingNow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(pagerHeight),
                                key = { page -> TimerMode.entries[page].name },
                            ) { page ->
                                val mode = TimerMode.entries[page]
                                if (mode == TimerMode.BREAK) {
                                    BreakTimerPage(
                                        timerState = timerState,
                                        isFocusCentered = isFocusingNow,
                                        showBreakInterestSuggestions = showBreakInterestSuggestions,
                                        onOpenBreakSuggestion = { showBreakSuggestionSheet = true },
                                        onCenterTap = { handleCenterDialTap(mode) },
                                        onCenterLongPress = handleCenterDialLongPress,
                                        onSetBreakDuration = viewModel::setBreakDuration,
                                        onExtendMinutes = { viewModel.extendActiveTimer(it) },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    TimerPage(
                                        mode = mode,
                                        timerState = timerState,
                                        stopwatchLaps = stopwatchLaps,
                                        isFocusCentered = isFocusingNow,
                                        showFocusQuarterNudges = showFocusQuarterNudges,
                                        onCenterTap = { handleCenterDialTap(mode) },
                                        onCenterLongPress = handleCenterDialLongPress,
                                        onConfirmPresence = viewModel::confirmPresence,
                                        onSetPomodoroDuration = viewModel::setCustomPomodoroDuration,
                                        onExtendMinutes = { viewModel.extendActiveTimer(it) },
                                        onRecordLap = viewModel::recordStopwatchLap,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            // 4. Bottom Subject Pill (tappable when IDLE to pick subject from bottom sheet; calm badge during focus)
                            if (selectedMode != TimerMode.BREAK) {
                                val canChangeTopic = timerState.timerPhase == TimerPhase.IDLE
                                Surface(
                                    onClick = {
                                        if (canChangeTopic) {
                                            com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                            showBottomSubjectSheet = true
                                        }
                                    },
                                    enabled = canChangeTopic,
                                    shape = RoundedCornerShape(SharkScale.RadiusPill),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isFocusingNow) 0.58f else 0.80f),
                                    border = com.example.sharkmentor.ui.theme.SharkProThemeAccess.cardBorder(
                                        homeThemePalette,
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (isFocusingNow) 0.22f else 0.30f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                        )
                                        Text(
                                            text = effectiveSubjectLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (canChangeTopic) {
                                            Text(
                                                text = "▾",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }

                            // Whisper-quiet gesture hint in centered Focus Mode
                            AnimatedVisibility(
                                visible = isFocusingNow,
                                enter = fadeIn(tween(240)),
                                exit = fadeOut(tween(160)),
                            ) {
                                val hintText = when (timerState.timerPhase) {
                                    TimerPhase.PAUSED -> "Ortasına dokun: Başlat · Uzun bas: Sıfırla ve bitir"
                                    TimerPhase.MANDATORY_BREAK -> "Uzun bas: Molayı bitir"
                                    else -> "Ortasına dokun: Duraklat · Uzun bas: Sıfırla ve bitir"
                                }
                                Text(
                                    text = hintText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }

                            // 5. Primary Focus Controls (Visible when IDLE; hidden in active Focus Mode so only centered timer stays on screen)
                            AnimatedVisibility(
                                visible = !isFocusingNow,
                                enter = fadeIn(tween(220)),
                                exit = fadeOut(tween(160)),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    TimerControls(
                                        mode = selectedMode,
                                        timerState = timerState,
                                        activePalette = homeThemePalette,
                                        onStart = {
                                            com.example.sharkmentor.ui.theme.SharkHaptics.focusAction(localView)
                                            if (anotherModeIsRunning) {
                                                pendingSwitchActiveTimerMode = selectedMode
                                            } else if (selectedMode == TimerMode.BREAK) {
                                                viewModel.startTimer(selectedMode, formattedActiveSubject)
                                            } else {
                                                openFocusLaunchPrompt(selectedMode, allowModeChoice = false)
                                            }
                                        },
                                        onPause = {
                                            com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                            viewModel::pauseTimer.invoke()
                                        },
                                        onResume = {
                                            com.example.sharkmentor.ui.theme.SharkHaptics.focusAction(localView)
                                            viewModel::resumeTimer.invoke()
                                        },
                                        onReset = {
                                            com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(localView)
                                            viewModel::resetTimer.invoke()
                                        },
                                        onStartDuringBreak = {
                                            pendingMode = selectedMode
                                            showBreakConfirmDialog = true
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp),
                                    )

                                    if (selectedMode == TimerMode.BLOCK_90 || selectedMode == TimerMode.POMODORO) {
                                        ConsecutiveSessionsBadge(count = timerState.completedConsecutiveSessions)
                                    } else if (selectedMode == TimerMode.BREAK && timerState.isMandatoryBreakRequired) {
                                        TextButton(
                                            onClick = viewModel::resetConsecutiveSessions,
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                                        ) {
                                            Text(stringResource(R.string.btn_skip_session), fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            // 6. Compact 2-Pill Quick Study Actions (hidden on Break tab)
                            AnimatedVisibility(
                                visible = !isFocusingNow && selectedMode != TimerMode.BREAK,
                                enter = fadeIn(tween(240)),
                                exit = fadeOut(tween(180)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = sharkHapticClick({ showQuickErrorCapture = true }),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.ButtonShape,
                                        border = com.example.sharkmentor.ui.theme.SharkProThemeAccess.cardBorder(
                                            homeThemePalette,
                                            MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                    ) {
                                        Text(stringResource(R.string.hig_hata_ekle_4fe2), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = onNavigateToExamAnalytics,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.ButtonShape,
                                        border = com.example.sharkmentor.ui.theme.SharkProThemeAccess.cardBorder(
                                            homeThemePalette,
                                            MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                    ) {
                                        Text(stringResource(R.string.hig_deneme_a9d2), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    if (isFocusingNow) {
                        val focusPagerHeight = if (maxHeight < 480.dp) 280.dp else 388.dp
                        val isNonBreakFocus = timerState.currentMode != TimerMode.BREAK &&
                            timerState.timerPhase != TimerPhase.MANDATORY_BREAK
                        val nextActivityItem = if (showHourlyNextActivity) dynamicAgenda.items.firstOrNull() else null
                        var liveClockText by remember {
                            mutableStateOf(
                                java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                            )
                        }
                        var liveDateText by remember {
                            mutableStateOf(
                                java.time.LocalDate.now().format(
                                    java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale("tr", "TR"))
                                )
                            )
                        }
                        LaunchedEffect(isNonBreakFocus, showLiveClock) {
                            if (isNonBreakFocus && showLiveClock) {
                                val timeFmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                                val dateFmt = java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale("tr", "TR"))
                                while (true) {
                                    liveClockText = java.time.LocalTime.now().format(timeFmt)
                                    liveDateText = java.time.LocalDate.now().format(dateFmt)
                                    kotlinx.coroutines.delay(15_000L)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Mark 92: Sade, kutusuz üst bilgi (TopBar açılınca anında gizlenir, sıfır çakışma)
                            AnimatedVisibility(
                                visible = isNonBreakFocus && !isFocusTopBarVisible && (showLiveClock || nextActivityItem != null),
                                enter = fadeIn(tween(110)),
                                exit = fadeOut(tween(80)),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    if (showLiveClock) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = liveClockText,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFeatureSettings = "tnum",
                                                    letterSpacing = 0.4.sp,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f),
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = liveDateText,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFeatureSettings = "tnum",
                                                    letterSpacing = 0.2.sp,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    if (nextActivityItem != null) {
                                        val timePrefix = nextActivityItem.timeLabel.takeIf { it.isNotBlank() }?.let { "$it · " } ?: ""
                                        Text(
                                            text = "$timePrefix${nextActivityItem.title}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Normal,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.66f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier.widthIn(max = 560.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                RenderPrimaryTimerColumn(pagerHeight = focusPagerHeight)
                            }
                        }
                    } else if (isTwoColumnDesk) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                RenderPrimaryTimerColumn(pagerHeight = 292.dp)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                RenderRightAgendaAndMetricsColumn()
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            RenderPrimaryTimerColumn(pagerHeight = 324.dp)

                            Column(modifier = Modifier.fillMaxWidth()) {
                                RenderRightAgendaAndMetricsColumn()
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }

                    if (showBreakSuggestionSheet && showBreakInterestSuggestions) {
                        com.example.sharkmentor.ui.components.BreakInterestSuggestionSheet(
                            breakMinutes = timerState.breakDurationMinutes,
                            lastSubject = effectiveSubjectLabel,
                            onDismiss = { showBreakSuggestionSheet = false },
                            onOpenSharkAiForInterests = {
                                showBreakSuggestionSheet = false
                                onNavigateToSharkAi()
                            },
                        )
                    }

                    if (showQuickErrorCapture) {
                        com.example.sharkmentor.ui.components.QuickErrorCaptureDialog(
                            defaultSubject = effectiveSubjectLabel,
                            onDismiss = { showQuickErrorCapture = false },
                            onSaved = { subj, topic ->
                                showQuickErrorCapture = false
                                android.widget.Toast.makeText(
                                    context,
                                    "$subj · $topic kaydedildi",
                                    android.widget.Toast.LENGTH_SHORT,
                                ).show()
                            },
                        )
                    }

                    if (showQuickSetup) {
                        com.example.sharkmentor.ui.components.QuickSixtySecondSetupDialog(
                            initialExam = homePrefs.studentTargetExam,
                            initialGoalMinutes = dailyGoalMins,
                            initialSubject = homePrefs.primaryFocusSubject,
                            onDismiss = {
                                homePrefs.hasCompletedQuickSetup = true
                                showQuickSetup = false
                            },
                            onCompleteAndStart = { exam, goalMins, subj ->
                                homePrefs.studentTargetExam = exam
                                homePrefs.dailyGoalMinutes = goalMins
                                homePrefs.primaryFocusSubject = subj
                                CoachingEngine.selectFocusTitle(context, subj)
                                homePrefs.hasCompletedQuickSetup = true
                                showQuickSetup = false
                                viewModel.startTimer(
                                    TimerMode.entries.getOrNull(pagerState.currentPage)
                                        ?.takeIf { it != TimerMode.BREAK }
                                        ?: TimerMode.STOPWATCH,
                                    subj,
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    val isProSignatureBg = com.example.sharkmentor.ui.theme.SharkProThemeAccess.isProTheme(homeThemePalette)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (isProSignatureBg) Color.Transparent else MaterialTheme.colorScheme.background)
    ) {
        val isWideLayout = maxWidth >= 600.dp
        val panelVisible = musicPlayerEnabled && isHomeMusicPanelOpen
        // Phone-slim left panel width on tablets/landscape, sleek drawer width on narrow phones
        val panelWidth = if (isWideLayout) {
            (maxWidth * 0.32f).coerceIn(256.dp, 316.dp)
        } else {
            (maxWidth * 0.80f).coerceIn(256.dp, 316.dp)
        }

        // Shift the entire study desk (Coaching Path switch, Water Streak, Timers, Focus Score)
        // smoothly to the right with balanced breathing room — never glued flush to the right edge.
        val deskStartPadding by animateDpAsState(
            targetValue = if (isWideLayout && panelVisible) panelWidth + 22.dp else 0.dp,
            animationSpec = tween(durationMillis = 280),
            label = "desk_shift_start"
        )
        val deskEndPadding by animateDpAsState(
            targetValue = if (isWideLayout && panelVisible) 20.dp else 0.dp,
            animationSpec = tween(durationMillis = 280),
            label = "desk_shift_end"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = deskStartPadding, end = deskEndPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            RenderDeskContent()
        }

        // Narrow portrait phone scrim so tapping outside closes the left music drawer without stopping music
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

        // Left Phone-Slim Music Player Panel (positioned cleanly beneath the fixed top-left music note icon)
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
                    onSelectSkin = { chosenSkin ->
                        MusicPlayerHub.setSkin(context, chosenSkin)
                    },
                    compactMode = false,
                    showSlideToDeskHint = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun WaterStreakGoalStrip(
    streakState: com.example.sharkmentor.data.repository.StreakState,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val activeTier = com.example.sharkmentor.data.repository.StreakGoalTier.fromTargetDays(streakState.streakGoalDays)
    val clamped = streakState.streakCount.coerceAtMost(activeTier.targetDays)
    val progress = (clamped.toFloat() / activeTier.targetDays.toFloat()).coerceIn(0f, 1f)

    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        color = colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = "Su Serisi",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.hig_f_gun_seri_254a, streakState.streakCount),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface
                        )
                    }
                    if (streakState.streakFreezeAvailable > 0) {
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(SharkScale.RadiusSM),
                            color = colorScheme.secondaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = "Seri Dondurma",
                                    tint = colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${streakState.streakFreezeAvailable}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusSM),
                    color = colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = stringResource(R.string.hig_f_hedef_g_p_5dfe, clamped, activeTier.targetDays, activeTier.leaguePointsReward),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp),
                color = colorScheme.primary,
                trackColor = colorScheme.surface
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Break confirmation dialog
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BreakConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onBackground,
        title = {
            Text(stringResource(R.string.dialog_break_title), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Text(
                stringResource(R.string.dialog_break_msg),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
            ) {
                Text(stringResource(R.string.dialog_break_start_session), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
            ) {
                Text(
                    stringResource(R.string.dialog_break_continue),
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Active break banner
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MolaActiveBanner(remainingMillis: Long, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "break_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.00f,
        animationSpec = sharkInfiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "break_pulse_alpha",
    )
    Card(
        modifier = modifier,
        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)),
        border = BorderStroke(com.example.sharkmentor.ui.theme.SharkDesignTokens.HairlineWidth, MaterialTheme.colorScheme.secondary.copy(alpha = 0.40f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .alpha(pulseAlpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        stringResource(R.string.home_break_active),
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        stringResource(R.string.home_break_need_confirm),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f),
                        fontSize = 12.sp
                    )
                }
            }
            Text(
                text = TimeUtils.formatAdaptiveTime(remainingMillis),
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Mode indicator dots
// ─────────────────────────────────────────────────────────────────────────────

internal fun formatCompactFocusDuration(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}s ${m}dk"
        h > 0 -> "${h}s"
        else -> "${m}dk"
    }
}

@Composable
private fun FocusModeSegmentedBar(
    currentPage: Int,
    activePalette: com.example.sharkmentor.core.data.ThemePalette,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val labels = remember {
        listOf(
            TimerMode.STOPWATCH to "Kronometre",
            TimerMode.BLOCK_90 to "90 Dk",
            TimerMode.POMODORO to "Pomodoro",
            TimerMode.BREAK to "Mola",
        )
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
        border = com.example.sharkmentor.ui.theme.SharkProThemeAccess.cardBorder(
            activePalette,
            colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { idx, (_, shortLabel) ->
                val selected = idx == currentPage
                val bgColor by animateColorAsState(
                    targetValue = if (selected) colorScheme.primary else Color.Transparent,
                    animationSpec = tween(200),
                    label = "seg_bg_$idx",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "seg_fg_$idx",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(SharkScale.RadiusMD))
                        .background(bgColor)
                        .clickable { onSelectPage(idx) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun DynamicAgendaCard(
    agenda: com.example.sharkmentor.core.agenda.DynamicAgendaResult,
    palette: com.example.sharkmentor.core.data.ThemePalette,
    hasCalendarPermission: Boolean = true,
    onRequestCalendarPermission: () -> Unit = {},
    onOpenCalendarSheet: () -> Unit = {},
    onCompleteItem: (com.example.sharkmentor.core.agenda.DynamicAgendaItem) -> Unit,
    onSelectForFocus: (com.example.sharkmentor.core.agenda.DynamicAgendaItem) -> Unit,
    onStartFocusNow: (com.example.sharkmentor.core.agenda.DynamicAgendaItem) -> Unit = onSelectForFocus,
    onOpenPlans: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val headingFont = com.example.sharkmentor.ui.theme.SharkProThemeAccess.headingFontFamily(palette)
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme

    val sourceBadge = when (agenda.source) {
        com.example.sharkmentor.core.agenda.AgendaSource.CALENDAR -> "Takvim"
        com.example.sharkmentor.core.agenda.AgendaSource.PLANS -> "Plan"
        com.example.sharkmentor.core.agenda.AgendaSource.EMPTY -> null
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.CardShape,
        border = com.example.sharkmentor.ui.theme.SharkProThemeAccess.cardBorder(
            palette,
            colorScheme.outlineVariant.copy(alpha = 0.34f),
        ),
        colors = com.example.sharkmentor.ui.theme.SharkDesignTokens.elevatedCardColors(
            com.example.sharkmentor.ui.theme.SharkDesignTokens.groupedSurfaceColor(palette)
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .tactileThemeCardSurface(palette)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.hig_siradaki_e80f),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = headingFont,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    if (!hasCalendarPermission) {
                        Surface(
                            onClick = onRequestCalendarPermission,
                            shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.PillShape,
                            color = colorScheme.primary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = stringResource(R.string.hig_takvimi_bagla_a465),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    } else if (sourceBadge != null) {
                        Surface(
                            onClick = onOpenCalendarSheet,
                            shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.PillShape,
                            color = colorScheme.primary.copy(alpha = 0.11f),
                        ) {
                            Text(
                                text = sourceBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (hasCalendarPermission) {
                        TextButton(
                            onClick = onOpenCalendarSheet,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.hig_takvim_5e8f),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(
                        onClick = onOpenPlans,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.hig_planlar_b6d3),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary,
                        )
                    }
                }
            }

            if (agenda.items.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (!hasCalendarPermission) {
                            "Cihaz takvimini bağla veya yeni plan ekle"
                        } else {
                            "Sırada bekleyen görev yok"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = if (!hasCalendarPermission) onRequestCalendarPermission else onOpenPlans,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (!hasCalendarPermission) "İzin Ver" else "Plan Ekle",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                agenda.items.forEachIndexed { index, item ->
                    val isNow = item.status == com.example.sharkmentor.core.agenda.AgendaItemStatus.ACTIVE_NOW
                    val isSoon = item.status == com.example.sharkmentor.core.agenda.AgendaItemStatus.STARTING_SOON

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(SharkScale.RadiusMD))
                            .background(
                                if (isNow) colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent
                            )
                            .clickable {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onSelectForFocus(item)
                            }
                            .padding(horizontal = 6.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(SharkScale.MinTouchTarget)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    onCompleteItem(item)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = "Tamamla",
                                tint = if (isNow) colorScheme.primary else colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isNow) FontWeight.SemiBold else FontWeight.Medium,
                                color = colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.subtitle.isNotBlank()) {
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            when {
                                isNow -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(colorScheme.primary, CircleShape)
                                        )
                                        Text(
                                            text = stringResource(R.string.hig_simdi_facb),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.primary,
                                        )
                                    }
                                }
                                isSoon && item.startsInMinutes != null -> {
                                    Surface(
                                        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.PillShape,
                                        color = com.example.sharkmentor.ui.theme.SharkDesignTokens.WarningAmber.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.hig_f_dk_9e80, item.startsInMinutes),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.SemiBold,
                                            color = com.example.sharkmentor.ui.theme.SharkDesignTokens.WarningAmber,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = item.timeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = if (isNow) FontWeight.SemiBold else FontWeight.Normal,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }

                        // Phase 2.3: 1-Tap Focus Start Button (44dp accessible hit box, crisp 30dp visual circle)
                        Box(
                            modifier = Modifier
                                .size(SharkScale.MinTouchTarget)
                                .clip(CircleShape)
                                .clickable { onStartFocusNow(item) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primary.copy(alpha = if (isNow) 0.20f else 0.11f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Odak Başlat",
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    if (index < agenda.items.lastIndex) {
                        com.example.sharkmentor.ui.theme.AppleHairlineDivider(startIndent = 50.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeIndicatorDots(count: Int, currentPage: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val isSelected = index == currentPage
            val dotColor by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                tween(250),
                label = "dot_$index"
            )
            val dotSize by animateFloatAsState(if (isSelected) 10f else 6f, tween(250), label = "dot_size_$index")
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(dotSize.dp)
                    .background(dotColor, CircleShape)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Standard timer page — STOPWATCH uses StopwatchChronometer; others use ring
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimerPage(
    mode                  : TimerMode,
    timerState            : TimerState,
    stopwatchLaps         : List<Long> = emptyList(),
    isFocusCentered       : Boolean = false,
    showFocusQuarterNudges: Boolean = true,
    onCenterTap           : () -> Unit = {},
    onCenterLongPress     : () -> Unit = {},
    onConfirmPresence     : () -> Unit,
    onSetPomodoroDuration : (Int) -> Unit,
    onExtendMinutes       : (Int) -> Unit = {},
    onRecordLap           : () -> Unit = {},
    modifier              : Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val maxTimerSize = when {
        isLandscape && isFocusCentered -> (configuration.screenHeightDp.dp * 0.64f).coerceIn(220.dp, 276.dp)
        isLandscape -> (configuration.screenHeightDp.dp * 0.52f).coerceIn(192.dp, 236.dp)
        isFocusCentered -> (configuration.screenWidthDp.dp * 0.74f).coerceIn(264.dp, 318.dp)
        else -> (configuration.screenWidthDp.dp * 0.62f).coerceIn(220.dp, 264.dp)
    }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    val isThisModeActive = timerState.currentMode == mode
    val isThisModeTicking = isThisModeActive && (timerState.timerPhase == TimerPhase.FOCUSING || timerState.isTicking)
    val isThisModePaused = isThisModeActive && timerState.timerPhase == TimerPhase.PAUSED

    var showDurationPicker by rememberSaveable { mutableStateOf(false) }

    val dialInteractionModifier = Modifier
        .size(maxTimerSize)
        .applePressableScale()
        .clip(CircleShape)
        .combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onCenterTap,
            onLongClick = onCenterLongPress,
        )

    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        if (mode == TimerMode.STOPWATCH) {
            val displayMillis = if (isThisModeActive) timerState.displayMillis else 0L
            StopwatchChronometer(
                displayMillis = displayMillis,
                isRunning = isThisModeTicking,
                modifier = dialInteractionModifier,
            )
        } else {
            val displayMillis = if (isThisModeActive) timerState.displayMillis
            else if (mode == TimerMode.POMODORO) timerState.customPomodoroDurationMinutes * 60_000L
            else mode.initialMillis
            // Mark 92: Hold ring progress cleanly on pause + tight linear sync with digits
            val displayProgress = if (isThisModeActive) timerState.progress else 0f
            val animatedProgress by animateFloatAsState(
                targetValue = displayProgress,
                animationSpec = tween(durationMillis = 220, easing = LinearEasing),
                label = "ring_${mode.name}",
            )
            val ringColor = when {
                isThisModeTicking -> MaterialTheme.colorScheme.primary
                isThisModePaused -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            }

            Box(contentAlignment = Alignment.Center, modifier = dialInteractionModifier) {
                CircularTimerRing(
                    progress = animatedProgress,
                    ringColor = ringColor,
                    secondaryColor = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeWidth = 9.dp,
                    isTicking = isThisModeTicking,
                    mode = mode,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.height(52.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TimerText(
                            displayMillis = displayMillis,
                            color = MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.displaySmall,
                            fontSize = if (TimeUtils.formatAdaptiveTime(displayMillis).length > 5) 32.sp else 42.sp
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = when {
                            isThisModeTicking -> if (mode == TimerMode.BREAK) "MOLA" else "ODAK"
                            isThisModePaused -> "DURAKLATILDI"
                            else -> "HAZIR"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = when {
                            isThisModeTicking -> ringColor
                            isThisModePaused -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        }
                    )

                    if (mode == TimerMode.POMODORO || mode == TimerMode.BLOCK_90) {
                        val quarterState = if (showFocusQuarterNudges) {
                            com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.computeQuarterState(
                                mode = mode,
                                progress = if (isThisModeActive) animatedProgress else 0f,
                                sessionSeed = timerState.completedConsecutiveSessions,
                            )
                        } else null

                        if (quarterState != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(8.dp),
                            ) {
                                quarterState.dotFillFractions.forEachIndexed { idx, fill ->
                                    val isCurrentQuarter = idx == quarterState.quarterIndex && (isThisModeTicking || isThisModePaused)
                                    val dotColor = if (fill > 0.01f) {
                                        ringColor.copy(alpha = (0.26f + 0.74f * fill).coerceIn(0.26f, 1f))
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(if (isCurrentQuarter) 6.5.dp else 5.dp)
                                            .background(color = dotColor, shape = CircleShape)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier.height(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isThisModeTicking || isThisModePaused) {
                                    Text(
                                        text = quarterState.phrase,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.2.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.56f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 20.dp),
                                    )
                                }
                            }
                        } else if (mode == TimerMode.POMODORO) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val completedSessions = timerState.completedConsecutiveSessions % 4
                                for (i in 0 until 4) {
                                    val isCompleted = i < completedSessions
                                    val isCurrent = i == completedSessions && isThisModeTicking
                                    Box(
                                        modifier = Modifier
                                            .size(if (isCurrent) 6.dp else 5.dp)
                                            .background(
                                                color = when {
                                                    isCompleted -> MaterialTheme.colorScheme.primary
                                                    isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                                },
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mode-specific zero-friction utility row right beneath the dial
        when (mode) {
            TimerMode.STOPWATCH -> {
                if (isThisModeActive && timerState.isPresenceCheckActive) {
                    PresenceCheckBanner(
                        remainingMillis = timerState.presenceCheckRemainingMillis,
                        onConfirm = onConfirmPresence
                    )
                } else if (isThisModeTicking || isThisModePaused) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TimerPresetChip(
                            label = "Tur",
                            selected = false,
                            onClick = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onRecordLap()
                            },
                        )
                        stopwatchLaps.lastOrNull()?.let { latestLapMs ->
                            Text(
                                text = stringResource(R.string.hig_f_tur_89b5, stopwatchLaps.size, TimeUtils.formatAdaptiveTime(latestLapMs)),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            TimerMode.BLOCK_90 -> {
                if (isThisModeTicking || isThisModePaused) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AfkSensorBadge(isStationary = timerState.isAfkStationary, isActive = isThisModeTicking)
                        TimerPresetChip(
                            label = "+5 dk",
                            selected = false,
                            onClick = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onExtendMinutes(5)
                            },
                        )
                    }
                }
            }
            TimerMode.POMODORO -> {
                if (isThisModeTicking || isThisModePaused) {
                    TimerPresetChip(
                        label = "+5 dk",
                        selected = false,
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onExtendMinutes(5)
                        },
                    )
                } else {
                    val presets = listOf(25, 45, 50, 60)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        presets.forEach { mins ->
                            TimerPresetChip(
                                label = "${mins}dk",
                                selected = timerState.customPomodoroDurationMinutes == mins,
                                onClick = {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    onSetPomodoroDuration(mins)
                                },
                            )
                        }
                        val isCustom = timerState.customPomodoroDurationMinutes !in presets
                        TimerPresetChip(
                            label = if (isCustom) "${timerState.customPomodoroDurationMinutes}dk" else "Özel",
                            selected = isCustom,
                            onClick = { showDurationPicker = true },
                        )
                    }
                }
            }
            TimerMode.BREAK -> Unit
        }
    }

    if (showDurationPicker) {
        DurationPickerDialog(
            currentMinutes = timerState.customPomodoroDurationMinutes,
            label = stringResource(R.string.home_pomodoro_duration),
            range = 10..180,
            onDismiss = { showDurationPicker = false },
            onConfirm = { minutes ->
                onSetPomodoroDuration(minutes)
                showDurationPicker = false
            },
        )
    }
}

@Composable
private fun TimerPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.PillShape,
        color = if (selected) accentColor else colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
        border = if (selected) null else BorderStroke(
            com.example.sharkmentor.ui.theme.SharkDesignTokens.HairlineWidth,
            colorScheme.outlineVariant.copy(alpha = 0.42f),
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Stopwatch digital chronometer
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun StopwatchChronometer(
    displayMillis: Long,
    isRunning    : Boolean,
    modifier     : Modifier = Modifier,
) {
    // Mark 92: Continuous 60fps elapsedRealtime-anchored sweep with shortest-arc phase lock (zero 59->0 jump)
    val sweepAngleState = remember {
        mutableFloatStateOf(
            com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.computeStopwatchSweepDegrees(displayMillis)
        )
    }
    val latestDisplayMillis by androidx.compose.runtime.rememberUpdatedState(displayMillis)

    LaunchedEffect(displayMillis, isRunning) {
        if (!isRunning) {
            sweepAngleState.floatValue =
                com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.computeStopwatchSweepDegrees(displayMillis)
        }
    }

    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        var anchorDisplayMs = latestDisplayMillis
        var anchorWallMs = android.os.SystemClock.elapsedRealtime()
        sweepAngleState.floatValue =
            com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.computeStopwatchSweepDegrees(anchorDisplayMs)

        var lastFrameMs = withFrameMillis { it }
        while (true) {
            val frameMs = withFrameMillis { it }
            val dtMs = (frameMs - lastFrameMs).coerceIn(0L, 120L)
            lastFrameMs = frameMs

            val currentReportedMs = latestDisplayMillis
            if (currentReportedMs != anchorDisplayMs) {
                anchorDisplayMs = currentReportedMs
                anchorWallMs = android.os.SystemClock.elapsedRealtime()
            }
            val estimatedMs = anchorDisplayMs + (android.os.SystemClock.elapsedRealtime() - anchorWallMs).coerceIn(0L, 1250L)
            val targetAngle = com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.computeStopwatchSweepDegrees(estimatedMs)

            val advanced = (sweepAngleState.floatValue + dtMs * 0.006f) % 360f
            val shortestDelta = com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.shortestAngleDeltaDegrees(advanced, targetAngle)
            val corrected = if (kotlin.math.abs(shortestDelta) > 18f) {
                targetAngle
            } else {
                (advanced + shortestDelta * 0.18f + 360f) % 360f
            }
            sweepAngleState.floatValue = corrected
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val onBgColor = MaterialTheme.colorScheme.onBackground

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .drawBehind {
                val strokePx = 10.dp.toPx()
                val radius = (size.minDimension - strokePx) / 2f
                val arcTopLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)

                // 1. Base minimalist track
                drawCircle(
                    color = trackColor.copy(alpha = 0.55f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokePx)
                )

                // 2. 12 Minimalist tick markers around the dial (every 5 seconds)
                for (i in 0 until 12) {
                    val tickAngleDeg = i * 30f - 90f
                    val tickAngleRad = Math.toRadians(tickAngleDeg.toDouble())
                    val isCardinal = i % 3 == 0 // 12, 3, 6, 9 o'clock
                    val innerTickRadius = radius - if (isCardinal) strokePx * 0.7f else strokePx * 0.35f
                    val outerTickRadius = radius + if (isCardinal) strokePx * 0.7f else strokePx * 0.35f

                    val startX = center.x + innerTickRadius * Math.cos(tickAngleRad).toFloat()
                    val startY = center.y + innerTickRadius * Math.sin(tickAngleRad).toFloat()
                    val endX = center.x + outerTickRadius * Math.cos(tickAngleRad).toFloat()
                    val endY = center.y + outerTickRadius * Math.sin(tickAngleRad).toFloat()

                    val tickColor = if (i == 0) {
                        primaryColor.copy(alpha = 0.85f)
                    } else if (isCardinal) {
                        onBgColor.copy(alpha = 0.25f)
                    } else {
                        onBgColor.copy(alpha = 0.12f)
                    }

                    drawLine(
                        color = tickColor,
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = if (isCardinal) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // 3. Active elapsed second arc
                val currentSweep = if (displayMillis > 0L || isRunning) {
                    sweepAngleState.floatValue.coerceAtLeast(0.5f)
                } else 0f

                val activeColor = if (isRunning) primaryColor else secondaryColor

                if (currentSweep > 0.5f) {
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = currentSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // 4. Precision indicator bead at the tip of the sweep arc
                    val headAngleRad = Math.toRadians((currentSweep - 90f).toDouble())
                    val headX = center.x + radius * Math.cos(headAngleRad).toFloat()
                    val headY = center.y + radius * Math.sin(headAngleRad).toFloat()
                    val dotRadius = strokePx * 0.65f

                    drawCircle(
                        color = activeColor,
                        radius = dotRadius,
                        center = Offset(headX, headY)
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = dotRadius * 0.45f,
                        center = Offset(headX, headY)
                    )
                }
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            TimerText(
                displayMillis = displayMillis,
                color = onBgColor,
                style = MaterialTheme.typography.displaySmall,
                fontSize = if (TimeUtils.formatAdaptiveTime(displayMillis).length > 5) 30.sp else 38.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isRunning) "KRONOMETRE" else if (displayMillis > 0L) "DURAKLATILDI" else "HAZIR",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isRunning) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun TimerText(
    displayMillis: Long,
    color: Color,
    style: TextStyle,
    fontSize: TextUnit = TextUnit.Unspecified
) {
    val formatted = remember(displayMillis) {
        TimeUtils.formatAdaptiveTime(displayMillis)
    }

    Text(
        text = formatted,
        color = color,
        style = style.copy(fontFeatureSettings = "tnum"),
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        textAlign = TextAlign.Center,
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Break timer page
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BreakTimerPage(
    timerState                  : TimerState,
    isFocusCentered             : Boolean = false,
    showBreakInterestSuggestions: Boolean = true,
    onOpenBreakSuggestion       : () -> Unit = {},
    onCenterTap                 : () -> Unit = {},
    onCenterLongPress  : () -> Unit = {},
    onSetBreakDuration : (Int) -> Unit,
    onExtendMinutes    : (Int) -> Unit = {},
    modifier           : Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val maxTimerSize = when {
        isLandscape && isFocusCentered -> (configuration.screenHeightDp.dp * 0.62f).coerceIn(212.dp, 268.dp)
        isLandscape -> (configuration.screenHeightDp.dp * 0.50f).coerceIn(184.dp, 224.dp)
        isFocusCentered -> (configuration.screenWidthDp.dp * 0.70f).coerceIn(252.dp, 304.dp)
        else -> (configuration.screenWidthDp.dp * 0.58f).coerceAtMost(248.dp)
    }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    val isBreakPhase = timerState.timerPhase == TimerPhase.MANDATORY_BREAK || timerState.currentMode == TimerMode.BREAK
    var breakExtendCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(isBreakPhase) {
        if (!isBreakPhase) breakExtendCount = 0
    }
    val isBreakActive = isBreakPhase && timerState.isTicking
    val isBreakPaused = timerState.currentMode == TimerMode.BREAK && timerState.timerPhase == TimerPhase.PAUSED

    val displayMillis = if (isBreakPhase) timerState.displayMillis else timerState.breakDurationMinutes * 60_000L
    val displayProgress = if (isBreakPhase) timerState.progress else 0f
    val animatedProgress by animateFloatAsState(displayProgress, tween(220, easing = LinearEasing), label = "break_ring")
    val ringColor = when {
        isBreakActive -> MaterialTheme.colorScheme.secondary
        isBreakPaused -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
    }

    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        if (timerState.isMandatoryBreakRequired) {
            Surface(
                shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.PillShape,
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
            ) {
                Text(
                    text = stringResource(R.string.hig_2_seans_tamamlandi_kisa_665e),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(maxTimerSize)
                .applePressableScale()
                .clip(CircleShape)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCenterTap,
                    onLongClick = onCenterLongPress,
                ),
        ) {
            CircularTimerRing(
                progress = animatedProgress,
                ringColor = ringColor,
                secondaryColor = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeWidth = 9.dp,
                isTicking = isBreakActive,
                mode = TimerMode.BREAK,
                modifier = Modifier.fillMaxSize()
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TimerText(
                    displayMillis = displayMillis,
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.displaySmall,
                    fontSize = 40.sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = when {
                        isBreakActive -> "MOLA"
                        isBreakPaused -> "DURAKLATILDI"
                        else -> "DİNLEN"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (isBreakActive) ringColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                )
            }
        }
        if (isBreakActive || isBreakPaused) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (breakExtendCount < 2) {
                    TimerPresetChip(
                        label = "+5 dk",
                        selected = false,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            breakExtendCount += 1
                            onExtendMinutes(5)
                        },
                    )
                }
                if (showBreakInterestSuggestions) {
                    TimerPresetChip(
                        label = "Mola Önerisi",
                        selected = true,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onOpenBreakSuggestion()
                        },
                    )
                }
            }
        } else {
            val breakPresets = listOf(5, 10, 15, 20, 60)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                breakPresets.forEach { mins ->
                    TimerPresetChip(
                        label = if (mins == 60) "1 sa" else "${mins}dk",
                        selected = timerState.breakDurationMinutes == mins,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onSetBreakDuration(mins)
                        },
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Presence check banner (STOPWATCH)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PresenceCheckBanner(remainingMillis: Long, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(18.dp)
                )
                Text(stringResource(R.string.home_presence_title), color = MaterialTheme.colorScheme.onError, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                stringResource(R.string.home_presence_msg, TimeUtils.formatAdaptiveTime(remainingMillis)),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.btn_here_iam), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Consecutive sessions badge
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ConsecutiveSessionsBadge(count: Int, max: Int = 2, modifier: Modifier = Modifier) {
    val filled = count.coerceIn(0, max)
    Row(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(SharkScale.RadiusXL))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(max) { i ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(
                        if (i < filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        CircleShape
                    )
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            stringResource(R.string.home_session_count, filled, max),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// AFK sensor badge
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AfkSensorBadge(isStationary: Boolean, isActive: Boolean, modifier: Modifier = Modifier) {
    val dotColor by animateColorAsState(
        targetValue = when {
            !isActive -> MaterialTheme.colorScheme.onSurfaceVariant
            isStationary -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.secondary
        },
        animationSpec = tween(400),
        label = "afk_dot",
    )
    Row(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(SharkScale.RadiusXL))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).background(dotColor, CircleShape))
        Text(
            "AFK: ${when { !isActive -> "Duraklatıldı"; isStationary -> "Hareketsiz"; else -> "Hareket" }}",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Timer controls
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TimerControls(
    mode               : TimerMode,
    timerState         : TimerState,
    activePalette      : ThemePalette = ThemePalette.OCEAN,
    onStart            : () -> Unit,
    onPause            : () -> Unit,
    onResume           : () -> Unit,
    onReset            : () -> Unit,
    onStartDuringBreak : () -> Unit,
    modifier           : Modifier = Modifier,
) {
    val phase = timerState.timerPhase
    val isThisModeActive = timerState.currentMode == mode
    val isMandatoryBreak = phase == TimerPhase.MANDATORY_BREAK
    val isBreakInterrupt = isMandatoryBreak && mode != TimerMode.BREAK

    Row(modifier = modifier.height(52.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            isBreakInterrupt -> {
                SharkSignatureButton(
                    palette = activePalette,
                    onClick = onStartDuringBreak,
                    height = 52.dp,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_start), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            !isThisModeActive || phase == TimerPhase.IDLE -> {
                if (mode == TimerMode.BREAK) {
                    Button(
                        onClick = onStart,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.btn_start_break),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    SharkSignatureButton(
                        palette = activePalette,
                        onClick = onStart,
                        height = 52.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.btn_start),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            isMandatoryBreak && mode == TimerMode.BREAK -> {
                Button(
                    onClick = onReset,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                ) {
                    Text(stringResource(R.string.home_break_active_btn), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            phase == TimerPhase.PAUSED -> {
                if (mode == TimerMode.BREAK) {
                    Button(
                        onClick = onResume,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                    ) {
                        Icon(Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_resume), fontWeight = FontWeight.Bold)
                    }
                } else {
                    SharkSignatureButton(
                        palette = activePalette,
                        onClick = onResume,
                        height = 52.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        Icon(Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_resume), fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant),
                ) {
                    Icon(Icons.Default.Replay, null, tint = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_reset), color = MaterialTheme.colorScheme.onBackground)
                }
            }

            phase == TimerPhase.FOCUSING -> {
                SharkSignatureButton(
                    palette = activePalette,
                    onClick = onPause,
                    height = 52.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Icon(Icons.Default.Pause, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_pause), fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                ) {
                    Icon(Icons.Default.Stop, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_stop), fontWeight = FontWeight.SemiBold)
                }
            }

            else -> {
                SharkSignatureButton(
                    palette = activePalette,
                    onClick = onStart,
                    height = 52.dp,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Text(stringResource(R.string.hig_baslat_9d3e), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Canvas ring (countdown modes)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CircularTimerRing(
    progress: Float,
    ringColor: Color,
    secondaryColor: Color = ringColor,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeWidth: Dp = 10.dp,
    isTicking: Boolean = false,
    mode: TimerMode? = null,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_halo")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.04f,
        targetValue = 0.16f,
        animationSpec = sharkInfiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    Box(modifier = modifier.drawBehind {
        val strokePx = strokeWidth.toPx()
        val radius = (size.minDimension - strokePx) / 2f
        val centerPt = Offset(size.width / 2f, size.height / 2f)

        // 1. Subtle Outer Celestial Hairline Orbit (Swiss Horological Minimalist Depth)
        drawCircle(
            color = trackColor.copy(alpha = 0.35f),
            radius = radius + strokePx * 0.75f,
            center = centerPt,
            style = Stroke(width = 1.dp.toPx())
        )

        // 2. Base Minimalist Track
        drawCircle(
            color = trackColor.copy(alpha = 0.45f),
            radius = radius,
            center = centerPt,
            style = Stroke(width = strokePx)
        )

        // 3. Precision Radial Micro-Ticks
        // 12 ticks around dial (every 30 deg), cardinal ones (12, 3, 6, 9) slightly more prominent
        val numTicks = 12
        for (i in 0 until numTicks) {
            val tickAngleDeg = i * (360f / numTicks) - 90f
            val tickAngleRad = Math.toRadians(tickAngleDeg.toDouble())
            val isCardinal = i % 3 == 0

            val tickInnerR = radius - (if (isCardinal) strokePx * 0.65f else strokePx * 0.35f)
            val tickOuterR = radius + (if (isCardinal) strokePx * 0.65f else strokePx * 0.35f)

            val startX = centerPt.x + tickInnerR * Math.cos(tickAngleRad).toFloat()
            val startY = centerPt.y + tickInnerR * Math.sin(tickAngleRad).toFloat()
            val endX = centerPt.x + tickOuterR * Math.cos(tickAngleRad).toFloat()
            val endY = centerPt.y + tickOuterR * Math.sin(tickAngleRad).toFloat()

            val tickColor = if (isCardinal) {
                trackColor.copy(alpha = 0.9f)
            } else {
                trackColor.copy(alpha = 0.45f)
            }

            drawLine(
                color = tickColor,
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = if (isCardinal) 1.75.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 4. Subtle Inner Ambient Halo (pulsing when actively ticking)
        if (isTicking) {
            drawCircle(
                color = ringColor.copy(alpha = pulseAlpha),
                radius = radius - strokePx * 0.85f,
                center = centerPt,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // 5. Active Animated Progress Arc with Sweep Gradient
        if (progress > 0.001f) {
            val clampedProgress = progress.coerceIn(0f, 1f)
            val sweepAngle = clampedProgress * 360f
            val topLeft = Offset(centerPt.x - radius, centerPt.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // Mark 92: Rotate sweepGradient canvas by -90° around centerPt so gradient 0.0 starts at 12 o'clock (fixes 3 o'clock seam in Pro themes)
            rotate(degrees = -90f, pivot = centerPt) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to secondaryColor,
                        clampedProgress.coerceAtLeast(0.01f) to ringColor,
                        center = centerPt,
                    ),
                    startAngle = 0f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }

            // 6. Glowing Precision Indicator Bead at the Tip
            val headAngleRad = Math.toRadians((sweepAngle - 90f).toDouble())
            val headX = centerPt.x + radius * Math.cos(headAngleRad).toFloat()
            val headY = centerPt.y + radius * Math.sin(headAngleRad).toFloat()

            // Outer soft glow
            drawCircle(
                color = ringColor.copy(alpha = 0.35f),
                radius = strokePx * 0.85f,
                center = Offset(headX, headY)
            )
            // Crisp luminous core bead
            drawCircle(
                color = Color.White,
                radius = strokePx * 0.35f,
                center = Offset(headX, headY)
            )
        }
    })
}

// ─────────────────────────────────────────────────────────────────────────────
// Duration picker dialog
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DurationPickerDialog(
    currentMinutes: Int,
    label: String,
    range: IntRange,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var inputText by remember(currentMinutes) { mutableStateOf(currentMinutes.toString()) }
    val parsedValue = inputText.toIntOrNull()
    val isError = parsedValue == null || parsedValue !in range

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onBackground,
        title = { Text(stringResource(R.string.hig_f_ayarla_29ff, label), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.hig_f_dakika_arasinda_girin_f55e, range.first, range.last), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it.filter { c -> c.isDigit() }.take(3) },
                    isError = isError,
                    singleLine = true,
                    label = { Text(stringResource(R.string.hig_dakika_7969)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = if (isError) {
                        { Text(stringResource(R.string.hig_f_dk_arasi_olmali_8633, range.first, range.last), color = MaterialTheme.colorScheme.error) }
                    } else null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        cursorColor = MaterialTheme.colorScheme.onBackground,
                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = sharkHapticClick({ parsedValue?.let { onConfirm(it.coerceIn(range.first, range.last)) } }),
                enabled = !isError
            ) {
                Text(stringResource(R.string.btn_apply), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Daily score card
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DailyFocusScoreCard(dailyScore: Float, onRefreshScore: () -> Unit = {}) {
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(
        targetValue = rotationAngle,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "homeRefreshRotation"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(R.string.score_daily_title),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(String.format("%.1f", dailyScore), color = MaterialTheme.colorScheme.primary, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp))
                        Text("/ 10", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 18.sp, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Text(
                        if (dailyScore >= 7f) "Günlük odak hedefiyle uyumlu ilerliyorsun." else "Daha fazla odaklanarak puanını artırabilirsin.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${(dailyScore * 10).toInt()}%", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(
                onClick = sharkHapticClick({
                    rotationAngle += 360f
                    onRefreshScore()
                }),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Puanı Yenile",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.rotate(animatedRotation)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Preview
// ─────────────────────────────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF0A192F, heightDp = 820)
@Composable
private fun HomeScreenPreview() {
    SharkMentorTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.home_status_today),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth()
            )
            DailyFocusScoreCard(8.5f)
            ModeIndicatorDots(4, 0)
            StopwatchChronometer(displayMillis = 91 * 60 * 1000L, isRunning = true, modifier = Modifier.size(200.dp))
        }
    }
}

@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "Shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = sharkInfiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShimmerTranslate"
    )
    return Brush.linearGradient(
        colors = listOf(
            SharkSemantic.slate800,
            Color(0xFF334155),
            SharkSemantic.slate800
        ),
        start = Offset.Zero,
        end = Offset(x = translateAnim, y = translateAnim)
    )
}
