package com.example.sharkmentor.ui

import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkSemantic
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Brush

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import kotlinx.coroutines.flow.first
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.service.CampVideoPlaybackController
import com.example.sharkmentor.ui.coaching.CampVideoStudyStudioDialog
import com.example.sharkmentor.ui.components.DraggableMiniMusicPlayerWindow
import kotlinx.coroutines.delay
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.sharkmentor.core.data.ThemePalette
import com.example.sharkmentor.core.data.ThemePreferences
import com.example.sharkmentor.core.theme.ThemeManager
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.ui.components.ControlPanelContent
import com.example.sharkmentor.data.weather.WeatherRepository
import com.example.sharkmentor.data.weather.WeatherSettings
import com.example.sharkmentor.data.weather.WeatherUiState
import com.example.sharkmentor.data.topbar.FocusSessionState
import com.example.sharkmentor.data.topbar.TopBarPreferences
import com.example.sharkmentor.data.topbar.TopBarSettings
import com.example.sharkmentor.data.topbar.TopBarModule
import androidx.compose.ui.graphics.graphicsLayer
import com.example.sharkmentor.ui.components.PendingAiPromptBus
import com.example.sharkmentor.ui.components.SpecialMemberConfig
import com.example.sharkmentor.ui.components.TopBarAiShortcutBox
import com.example.sharkmentor.ui.components.TopBarWeatherPill
import com.example.sharkmentor.ui.components.WeatherHourlyDialog
import com.example.sharkmentor.ui.navigation.Screen
import com.example.sharkmentor.ui.theme.tactileThemeBackground
import com.example.sharkmentor.ui.onboarding.OnboardingScreen
import com.example.sharkmentor.ui.reflection.DailyReflectionDialog
import com.example.sharkmentor.ui.screens.AiSettingsScreen
import com.example.sharkmentor.ui.screens.CountdownSettingsScreen
import com.example.sharkmentor.ui.screens.SharkScreen
import com.example.sharkmentor.ui.screens.DetailedAnalyticsScreen
import com.example.sharkmentor.ui.screens.ErrorBankScreen
import com.example.sharkmentor.ui.screens.ErrorTrainingScreen
import com.example.sharkmentor.ui.screens.HistoryScreen
import com.example.sharkmentor.ui.screens.HomeScreen
import com.example.sharkmentor.ui.screens.LoginScreen
import com.example.sharkmentor.ui.screens.NoteSettingsScreen
import com.example.sharkmentor.ui.screens.PlansScreen
import com.example.sharkmentor.ui.screens.ProfileScreen
import com.example.sharkmentor.ui.screens.SharkLeagueScreen
import com.example.sharkmentor.ui.screens.StudentCoachChatScreen
import com.example.sharkmentor.ui.screens.notes.NotesScreen
import com.example.sharkmentor.ui.screens.pacekeep.PaceKeepScreen
import com.example.sharkmentor.ui.theme.SharkMentorTheme
import com.example.sharkmentor.ui.viewmodel.ErrorBankViewModel
import com.example.sharkmentor.ui.zen.AiZenCoachScreen
import com.example.sharkmentor.ui.zen.ZenRoomScreen
import kotlinx.coroutines.launch


/**
 * Root composable. Collects [ThemePreferences] flows so the theme and palette
 * respond instantly without restarting the Activity.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun MainScreen(
    openReflectionDialog: Boolean = false,
    importedNote: com.example.sharkmentor.ImportedNotePayload? = null,
    onImportedNoteConsumed: () -> Unit = {},
    targetRoute: String? = null,
    onTargetRouteConsumed: () -> Unit = {},
    viewModel: com.example.sharkmentor.ui.viewmodel.MainViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    // ── Live theme state from ThemePreferences (SharedPreferences-backed) ──
    val themePrefs = ThemePreferences.instance
    val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle()
    val currentPalette by themePrefs.palette.collectAsStateWithLifecycle()

    val navController       = rememberNavController()
    var showSplash by rememberSaveable { mutableStateOf(false) }
    var showReflectionDialog by rememberSaveable { mutableStateOf(openReflectionDialog) }
    var pendingImportedNote by remember { mutableStateOf(importedNote) }
    var pendingTargetRoute by remember { mutableStateOf(targetRoute) }
    var isNoteEditorOpen by rememberSaveable { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(importedNote) {
        if (importedNote != null) {
            pendingImportedNote = importedNote
            showSplash = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(targetRoute) {
        if (!targetRoute.isNullOrBlank()) {
            pendingTargetRoute = targetRoute
            showSplash = false
        }
    }

    val bottomBarRouteSet = remember { Screen.bottomBarItems.map { it.route }.toSet() }
    val navigateSmart: (String) -> Unit = remember(navController, bottomBarRouteSet) {
        { rawRoute ->
            val resolved = com.example.sharkmentor.ui.navigation.SmartNavigationResolver.resolve(rawRoute)
            resolved.plansModuleName?.let {
                com.example.sharkmentor.ui.navigation.PendingPlansModuleBus.request(it)
            }
            resolved.studioTabName?.let {
                com.example.sharkmentor.ui.navigation.PendingStudioTabBus.request(it)
            }
            if (resolved.openCoachingPath) {
                com.example.sharkmentor.ui.navigation.PendingFocusModeBus.requestCoachingPath()
            }
            if (resolved.openCoStudyRoom) {
                com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.openCoStudyRoomDirectly.value = true
            }

            val activeRoute = navController.currentDestination?.route
            val isOnPrimaryTab = activeRoute in bottomBarRouteSet

            runCatching {
                if (resolved.isPrimaryTab) {
                    if (resolved.route == Screen.DashboardHome.route) {
                        // Always return cleanly to the root Panel without restoring any stale pushed screen on top
                        val popped = navController.popBackStack(Screen.DashboardHome.route, inclusive = false)
                        if (!popped) {
                            navController.navigate(Screen.DashboardHome.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = isOnPrimaryTab
                                }
                                launchSingleTop = true
                                restoreState = false
                            }
                        }
                    } else if (activeRoute != resolved.route) {
                        navController.navigate(resolved.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = isOnPrimaryTab
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                } else if (activeRoute != resolved.route) {
                    navController.navigate(resolved.route) {
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(pendingImportedNote, showSplash) {
        if (pendingImportedNote != null && !showSplash) {
            kotlinx.coroutines.yield()
            navigateSmart(Screen.Notes.route)
        }
    }

    androidx.compose.runtime.LaunchedEffect(pendingTargetRoute, showSplash) {
        val route = pendingTargetRoute
        if (!route.isNullOrBlank() && !showSplash) {
            kotlinx.coroutines.yield()
            navigateSmart(route)
            pendingTargetRoute = null
            onTargetRouteConsumed()
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val countdownText = uiState.targetCountdownText

    val weatherRepository = remember(context) { WeatherRepository.getInstance(context) }
    val weatherState by weatherRepository.weatherState.collectAsStateWithLifecycle()
    val weatherSettings by weatherRepository.settings.collectAsStateWithLifecycle()
    var showWeatherDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        weatherRepository.refreshWeather()
    }
    val topBarPreferences = remember(context) { TopBarPreferences.getInstance(context) }
    val topBarSettings by topBarPreferences.settings.collectAsStateWithLifecycle()
    val isAnyFocusRunning by FocusSessionState.isAnyFocusRunning.collectAsStateWithLifecycle()
    val liveTimerState by com.example.sharkmentor.core.service.FocusTimerService.timerStateFlow.collectAsStateWithLifecycle()
    val elapsedFocusMinutes = remember(liveTimerState.timeElapsedMillis / 60_000L, isAnyFocusRunning) {
        if (isAnyFocusRunning) (liveTimerState.timeElapsedMillis / 60_000L).toInt() else 0
    }
    val hasUnreadDm by com.example.sharkmentor.core.notification.SocialNotificationMonitor.hasUnreadDmFlow.collectAsStateWithLifecycle()
    var showFirstTimeTutorial by remember {
        mutableStateOf(com.example.sharkmentor.ui.components.FirstTimeTutorialPrefs.shouldShowTutorial(context))
    }
    val tutorialReplayCount by com.example.sharkmentor.ui.components.FirstTimeTutorialPrefs.replayTrigger.collectAsStateWithLifecycle()
    LaunchedEffect(tutorialReplayCount) {
        if (tutorialReplayCount > 0) {
            showFirstTimeTutorial = true
        }
    }
    val errorBankViewModel: ErrorBankViewModel = viewModel()
    val dueQuestionsCount by errorBankViewModel.dueQuestionsCount.collectAsStateWithLifecycle(initialValue = 0)
    val sundayCheckInRequested by com.example.sharkmentor.core.coaching.PlanReadinessNavBus.openSundayCheckInRequested.collectAsStateWithLifecycle()
    var showSundayCheckInDialog by remember { mutableStateOf(false) }
    LaunchedEffect(sundayCheckInRequested, showSplash) {
        if (sundayCheckInRequested && !showSplash) {
            com.example.sharkmentor.core.coaching.PlanReadinessNavBus.consumeOpenSundayCheckIn()
            showSundayCheckInDialog = true
        }
    }
    val primaryTabRoutes = remember {
        setOf(
            Screen.DashboardHome.route,
            Screen.Focus.route,
            Screen.Dashboard.route,
            Screen.Notes.route,
            Screen.Resources.route,
            Screen.Shark.route,
            Screen.ErrorBank.route
        )
    }

    val performCleanLogout: () -> Unit = remember(context, navController) {
        {
            com.example.sharkmentor.core.coaching.CoachingEngine.updateLivePresenceOfflineFirst(
                context = context,
                isStudying = false
            )
            GoogleServicesHelper.signOut()
            com.example.sharkmentor.core.util.AvatarHelper.clearLocalAvatar(context)
            com.example.sharkmentor.data.local.preferences.UserPreferences.getInstance(context).clearSessionProfile()
            com.example.sharkmentor.data.repository.StreakRepository(context).clearLocalForLogout()
            com.example.sharkmentor.data.repository.CountdownRepository.getInstance(context).clearLocalForLogout()
            com.example.sharkmentor.core.coaching.BookCoachingRoleManager.clearInMemoryForLogout()
            com.example.sharkmentor.core.coaching.AiCoachLedgerManager.clearInMemoryForLogout()
            com.example.sharkmentor.core.util.SessionManager.setLinkedToInstitution(context, false)
            com.example.sharkmentor.core.util.SessionManager.setUserMode(context, "study")
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // Root SharkMentorTheme is applied once in MainActivity to avoid double theming & redundant SideEffects
    if (showSplash) {
        com.example.sharkmentor.ui.splash.SplashScreen(onTimeout = { showSplash = false })
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
        // Deterministic Boolean-controlled Right Drawer (replaces RTL ModalNavigationDrawer which
        // snapped open on window resizes, notification intents, and returning from Video Activity!)
        var isRightDrawerOpen by remember { mutableStateOf(false) }
        val scope = androidx.compose.runtime.rememberCoroutineScope()

        val pendingSharedExam by com.example.sharkmentor.core.exam.PendingSharedExamBus.pendingAttachment.collectAsStateWithLifecycle()
        LaunchedEffect(pendingSharedExam) {
            if (pendingSharedExam != null) {
                navigateSmart(Screen.ExamAnalytics.route)
            }
        }

        LaunchedEffect(currentDestination?.route) {
            isRightDrawerOpen = false
        }

        val isNotesRoute = currentDestination?.route == Screen.Notes.route
        val activeNoteEditor = isNoteEditorOpen && isNotesRoute
        val isNotesContext = isNotesRoute || activeNoteEditor
        Box(modifier = Modifier.fillMaxSize()) {
                    val isPaceKeep = currentDestination?.route == Screen.PaceKeep.route
                    // Mark 84: Panel (DashboardHome) is full-canvas with only floating App Logo + Hamburger Menu;
                    // all other tabs retain the full global TopAppBar completely untouched.
                    val topBarRoutes = remember {
                        setOf(
                            Screen.Focus.route,
                            Screen.Dashboard.route,
                            Screen.Notes.route,
                            Screen.Resources.route,
                            Screen.Shark.route,
                            Screen.SharkLeague.route,
                            Screen.ErrorBank.route,
                            "ai_zen_coach"
                        )
                    }
                    val currentRoute = currentDestination?.route
                    val isImeOpen = WindowInsets.isImeVisible

                    // Auto-hide bottom bar after inactivity when enabled in Settings
                    val mainThemePrefs = remember(context) { ThemePreferences.initialize(context.applicationContext) }
                    val autoHideBottomBar by mainThemePrefs.autoHideBottomBar.collectAsStateWithLifecycle()
                    val activeThemePalette by mainThemePrefs.palette.collectAsStateWithLifecycle()
                    val mainUserPrefs = remember(context) { com.example.sharkmentor.data.local.preferences.UserPreferences.getInstance(context) }
                    val isProDashboardMode by mainUserPrefs.isProDashboardModeFlow.collectAsStateWithLifecycle()
                    val autoFullscreenOnFocus by mainUserPrefs.autoFullscreenOnFocusFlow.collectAsStateWithLifecycle()
                    val showDailyBulletinPref by mainUserPrefs.showDailyBulletinFlow.collectAsStateWithLifecycle()
                    val showBreakSuggestionsPref by mainUserPrefs.showBreakInterestSuggestionsFlow.collectAsStateWithLifecycle()
                    val isOnlineForBreakQueue by com.example.sharkmentor.core.network.NetworkConnectivityMonitor.isOnline.collectAsStateWithLifecycle()

                    // Mark 92: Silently keep the 30-item AI break suggestion queue topped up when online
                    LaunchedEffect(isOnlineForBreakQueue, showBreakSuggestionsPref) {
                        if (isOnlineForBreakQueue && showBreakSuggestionsPref) {
                            com.example.sharkmentor.core.focus.BreakSuggestionQueueManager.ensureBackgroundRefill(context)
                        }
                    }

                    // Mark 92: Focus Fullscreen Mode — hides system bars + Dynamic Island bottom bar & top bar;
                    // first tap on screen reveals Dynamic Island cleanly and auto-rehides after 4.5s.
                    val isFocusFullscreenActive = autoFullscreenOnFocus &&
                        liveTimerState.timerPhase == com.example.sharkmentor.core.timer.TimerPhase.FOCUSING &&
                        liveTimerState.currentMode != com.example.sharkmentor.core.timer.TimerMode.BREAK &&
                        currentRoute == Screen.Focus.route
                    var focusChromeRevealed by remember { mutableStateOf(false) }
                    var focusRevealNonce by remember { mutableIntStateOf(0) }

                    LaunchedEffect(isFocusFullscreenActive) {
                        if (!isFocusFullscreenActive) {
                            focusChromeRevealed = false
                        }
                    }
                    LaunchedEffect(isFocusFullscreenActive, focusChromeRevealed, focusRevealNonce) {
                        if (isFocusFullscreenActive && focusChromeRevealed) {
                            delay(4500L)
                            focusChromeRevealed = false
                        }
                    }

                    val hideChromeForFocus = isFocusFullscreenActive && !focusChromeRevealed

                    androidx.compose.runtime.DisposableEffect(context, hideChromeForFocus) {
                        var ctx: android.content.Context? = context
                        var activity: android.app.Activity? = null
                        while (ctx is android.content.ContextWrapper) {
                            if (ctx is android.app.Activity) {
                                activity = ctx
                                break
                            }
                            ctx = ctx.baseContext
                        }
                        val window = activity?.window
                        if (window != null) {
                            val controller = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                            controller.systemBarsBehavior =
                                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                            if (hideChromeForFocus) {
                                controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                            } else {
                                controller.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                            }
                        }
                        onDispose {
                            val w = activity?.window
                            if (w != null) {
                                androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                                    .show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                            }
                        }
                    }

                    // Mark 92: Cold-start Daily Bulletin Card (guaranteed once per fresh launch; immune to route recomposition)
                    var showDailyBulletinDialog by remember { mutableStateOf(false) }
                    var dailyBulletinTasks by remember {
                        mutableStateOf<List<com.example.sharkmentor.core.agenda.DynamicAgendaItem>>(emptyList())
                    }
                    var dailyBulletinTotalCount by remember { mutableIntStateOf(0) }
                    val isLoginScreen = currentRoute == Screen.Login.route
                    LaunchedEffect(showSplash, showDailyBulletinPref, showFirstTimeTutorial, isLoginScreen) {
                        if (!showSplash &&
                            !showFirstTimeTutorial &&
                            !isLoginScreen &&
                            com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.shouldShowDailyBulletinOnLaunch(
                                enabled = showDailyBulletinPref,
                            )
                        ) {
                            val agendaResult = kotlinx.coroutines.withTimeoutOrNull(1800L) {
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching {
                                        val db = com.example.sharkmentor.data.local.SharkMentorDatabase.getDatabase(context.applicationContext)
                                        val todayDow = java.time.LocalDate.now().dayOfWeek.value
                                        val planEntities = db.planDao().observeIncompleteTasksForDay(todayDow).first()
                                        val studyTasks = db.studyPlanDao().observeAllTasks().first()
                                        val calEvents = if (com.example.sharkmentor.core.calendar.SharkCalendarManager.hasReadPermission(context)) {
                                            runCatching {
                                                com.example.sharkmentor.core.calendar.SharkCalendarManager.readTodayEvents(context)
                                            }.getOrDefault(emptyList())
                                        } else emptyList()
                                        val completedKeys = com.example.sharkmentor.core.agenda.DailyCalendarCompletionStore
                                            .getCompletedKeysForDate(context)
                                        com.example.sharkmentor.core.agenda.TodayDynamicAgendaEngine.resolveTodayAgenda(
                                            calendarEvents = calEvents,
                                            completedCalendarKeys = completedKeys,
                                            planEntities = planEntities,
                                            studyTasks = studyTasks,
                                        )
                                    }.getOrNull()
                                }
                            }
                            dailyBulletinTasks = agendaResult?.items ?: emptyList()
                            dailyBulletinTotalCount = agendaResult?.totalRemainingCount ?: dailyBulletinTasks.size
                            com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.hasShownBulletinThisLaunch = true
                            showDailyBulletinDialog = true
                        }
                    }

                    val shouldShowTopBar = (currentRoute in topBarRoutes) && !isPaceKeep && !activeNoteEditor && !hideChromeForFocus
                    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    var isBottomBarAutoHidden by remember { mutableStateOf(false) }

                    LaunchedEffect(autoHideBottomBar, lastInteractionMs, currentRoute) {
                        if (!autoHideBottomBar) {
                            isBottomBarAutoHidden = false
                        } else {
                            isBottomBarAutoHidden = false
                            delay(5500L)
                            isBottomBarAutoHidden = true
                        }
                    }

                    // Global Music Player Hub state (note icon visible on all tabs except Settings)
                    LaunchedEffect(context) {
                        MusicPlayerHub.ensureInitialized(context)
                    }
                    val musicPlayerEnabled by MusicPlayerHub.isEnabled.collectAsStateWithLifecycle()
                    val musicSelectedSkin by MusicPlayerHub.selectedSkin.collectAsStateWithLifecycle()
                    val musicPlaybackState by MusicPlayerHub.playbackState.collectAsStateWithLifecycle()
                    val isHomeMusicPanelOpen by MusicPlayerHub.isHomePanelOpen.collectAsStateWithLifecycle()
                    val isFloatingMiniOpen by MusicPlayerHub.isFloatingMiniOpen.collectAsStateWithLifecycle()

                    val excludedMusicRoutes = remember {
                        setOf(
                            "settings",
                            "ai_settings",
                            "note_settings",
                            "countdown_settings",
                            Screen.Login.route,
                            Screen.PaceKeep.route
                        )
                    }
                    val isMusicTopBarVisible = musicPlayerEnabled &&
                        topBarSettings.isModuleVisible(TopBarModule.MUSIC) &&
                        currentRoute != null &&
                        currentRoute !in excludedMusicRoutes
                    val isOnHomeTab = currentRoute == Screen.DashboardHome.route || currentRoute == Screen.Focus.route
                    val isMusicButtonActive = if (isOnHomeTab) isHomeMusicPanelOpen else isFloatingMiniOpen
                    val onToggleMusicUi: () -> Unit = {
                        if (isOnHomeTab) {
                            MusicPlayerHub.toggleHomePanel()
                        } else {
                            MusicPlayerHub.toggleFloatingMini()
                        }
                    }

                    // Restorable background video studio (when tapping the lock-screen/shade notification)
                    val videoRestoreRequested by CampVideoPlaybackController.restoreRequested.collectAsStateWithLifecycle()
                    val activePreviewSimulation by com.example.sharkmentor.core.simulation.SimulationLabEngine.activePreviewSimulation.collectAsStateWithLifecycle()

                    val shouldShowBottomBar = (currentRoute in primaryTabRoutes) &&
                        !isImeOpen &&
                        !activeNoteEditor &&
                        !isBottomBarAutoHidden &&
                        !hideChromeForFocus

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(autoHideBottomBar, isFocusFullscreenActive) {
                                if (!autoHideBottomBar && !isFocusFullscreenActive) return@pointerInput
                                awaitEachGesture {
                                    awaitPointerEvent(pass = PointerEventPass.Initial)
                                    if (autoHideBottomBar) {
                                        lastInteractionMs = System.currentTimeMillis()
                                        if (isBottomBarAutoHidden) {
                                            isBottomBarAutoHidden = false
                                        }
                                    }
                                    if (isFocusFullscreenActive) {
                                        focusChromeRevealed = true
                                        focusRevealNonce += 1
                                    }
                                }
                            }
                            .background(
                                if (isPaceKeep) androidx.compose.ui.graphics.Color(0xFF071426)
                                else MaterialTheme.colorScheme.background
                            )
                            .then(
                                if (!isPaceKeep) Modifier.tactileThemeBackground(activeThemePalette)
                                else Modifier
                            ),
                    ) {
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            containerColor = if (isPaceKeep) androidx.compose.ui.graphics.Color(0xFF071426) else Color.Transparent,
                            topBar = {
                                if (shouldShowTopBar) {
                                    SharkMentorTopBar(
                                        currentRoute = currentDestination?.route,
                                        countdown = countdownText,
                                        isCampus = uiState.isCampus,
                                        topBarSettings = topBarSettings,
                                        isAnyFocusRunning = isAnyFocusRunning,
                                        elapsedFocusMinutes = elapsedFocusMinutes,
                                        isPaceKeep = isPaceKeep,
                                        weatherState = weatherState,
                                        weatherSettings = weatherSettings,
                                        hasUnreadDm = hasUnreadDm,
                                        activePalette = activeThemePalette,
                                        onWeatherClick = { showWeatherDialog = true },
                                        onOpenSharkAi = { navigateSmart(Screen.Shark.route) },
                                        onStartZenSound = { sound, msg ->
                                            com.example.sharkmentor.core.audio.ZenAudioManager.playSound(context, sound)
                                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                        },
                                        onNavigateRoute = { route -> navigateSmart(route) },
                                        onWellnessAck = { msg ->
                                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                        },
                                        onOpenDmInbox = {
                                            com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.openDmInboxDirectly.value = true
                                            com.example.sharkmentor.core.notification.SocialNotificationMonitor.clearUnreadDmIndicator()
                                            navigateSmart(Screen.SharkLeague.route)
                                        },
                                        showMusicButton = isMusicTopBarVisible,
                                        isMusicActive = isMusicButtonActive,
                                        isMusicPlaying = musicPlaybackState.isPlaying,
                                        onMusicClick = onToggleMusicUi,
                                        onCountdownClick = { navigateSmart("countdown_settings") },
                                        onMenuClick = { isRightDrawerOpen = true }
                                    )
                                }
                            },
                            bottomBar = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    com.example.sharkmentor.ui.components.OfflineSyncPill(
                                        applyNavBarInset = !shouldShowBottomBar && !isImeOpen,
                                    )
                                    AnimatedVisibility(
                                        visible = shouldShowBottomBar,
                                        enter = slideInVertically(initialOffsetY = { it }),
                                        exit = slideOutVertically(targetOffsetY = { it })
                                    ) {
                                        SharkMentorBottomBar(
                                            currentDestination = currentDestination,
                                            onTabSelected = { screen ->
                                                val targetRoute = if (screen == Screen.Focus && isProDashboardMode) {
                                                    Screen.DashboardHome.route
                                                } else {
                                                    screen.route
                                                }
                                                navigateSmart(targetRoute)
                                            },
                                            dueQuestionsCount = dueQuestionsCount,
                                            activePalette = activeThemePalette
                                        )
                                    }
                                }
                            },
                        ) { innerPadding ->
                            val isDeviceOnlineForPad by com.example.sharkmentor.core.network.NetworkConnectivityMonitor.isOnline.collectAsStateWithLifecycle()
                            // Mark 92: During active fullscreen focus, overlay revealed TopBar/Dynamic Island without shifting timer position
                            val effectiveTopPadding = if (shouldShowTopBar && !isFocusFullscreenActive) innerPadding.calculateTopPadding() else 0.dp
                            val effectiveBottomPadding = if ((shouldShowBottomBar || !isDeviceOnlineForPad) && !isFocusFullscreenActive) innerPadding.calculateBottomPadding() else 0.dp
                            val appliedInsetPadding = PaddingValues(
                                top = effectiveTopPadding,
                                bottom = effectiveBottomPadding
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(appliedInsetPadding)
                                    .consumeWindowInsets(appliedInsetPadding)
                            ) {
                            NavHost(
                                navController    = navController,
                                startDestination = if (com.example.sharkmentor.data.local.preferences.UserPreferences.getInstance(context).isProDashboardMode) Screen.DashboardHome.route else Screen.Focus.route,
                                modifier         = Modifier.fillMaxSize(),
                                    enterTransition  = { fadeIn() },
                                    exitTransition   = { fadeOut() },
                                ) {
                        composable(Screen.DashboardHome.route) {
                            com.example.sharkmentor.ui.screens.DashboardScreen(
                                weatherState = weatherState,
                                weatherSettings = weatherSettings,
                                countdownText = countdownText,
                                isCampus = uiState.isCampus,
                                onOpenDrawer = { isRightDrawerOpen = true },
                                onWeatherClick = { showWeatherDialog = true },
                                onNavigateToRoute = { targetRoute -> navigateSmart(targetRoute) },
                                onLaunchSharkAiWithPrompt = { prompt ->
                                    PendingAiPromptBus.pendingPrompt.value = prompt
                                    navigateSmart(Screen.Shark.route)
                                }
                            )
                        }
                        composable(Screen.Focus.route) {
                            HomeScreen(
                                isFocusTopBarVisible = shouldShowTopBar,
                                onNavigateToSharkAi = { navigateSmart(Screen.Shark.route) },
                                onNavigateToPlans = { navigateSmart(Screen.Dashboard.route) },
                                onNavigateToExamAnalytics = { navigateSmart(Screen.ExamAnalytics.route) },
                                onSwitchToProMode = {
                                    mainUserPrefs.isProDashboardMode = true
                                    navController.navigate(Screen.DashboardHome.route) {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenSharkWrapped = { navigateSmart(Screen.SharkWrapped.route) }
                            )
                        }
                        composable(Screen.Dashboard.route)     { PlansScreen(onNavigateToSchedule = { navigateSmart(Screen.Schedule.route) }) }
                        composable(Screen.Resources.route) {
                            var isTopicOpen by androidx.compose.runtime.remember { mutableStateOf(false) }
                            var isResOpen by androidx.compose.runtime.remember { mutableStateOf(false) }
                            com.example.sharkmentor.ui.screens.GoalsScreen(
                                currentModule = com.example.sharkmentor.ui.screens.NavModule.LIBRARY,
                                isAddTopicDialogOpen = isTopicOpen,
                                onCloseTopicDialog = { isTopicOpen = false },
                                isAddResourceDialogOpen = isResOpen,
                                onCloseResourceDialog = { isResOpen = false }
                            )
                        }
                        composable(Screen.Shark.route)     { 
                            SharkScreen(
                                onNavigateToDetailed = { navigateSmart(Screen.DetailedAnalytics.route) },
                                onNavigateToLeague   = { navigateSmart(Screen.SharkLeague.route) },
                                onNavigateToPlans    = { target ->
                                    when (target) {
                                        "targets" -> navigateSmart(com.example.sharkmentor.ui.navigation.SmartNavigationResolver.ROUTE_PLANS_TARGETS)
                                        "study_desk" -> navigateSmart(Screen.Focus.route)
                                        "plans" -> navigateSmart(Screen.Dashboard.route)
                                        else -> navigateSmart(Screen.Dashboard.route)
                                    }
                                }
                            ) 
                        }
                        composable(Screen.DetailedAnalytics.route) { DetailedAnalyticsScreen(onBackClick = { navController.popBackStack() }) }
                        composable(Screen.History.route)   { HistoryScreen(onBackClick = { navController.popBackStack() }) }
                        composable(Screen.CoachNotes.route) { com.example.sharkmentor.ui.screens.CoachNotesScreen(onBackClick = { navController.popBackStack() }) }
                        composable(Screen.CoachChat.route)  { StudentCoachChatScreen(onBackClick = { navController.popBackStack() }) }
                        composable(Screen.SharkLeague.route) { SharkLeagueScreen(onBackClick = { navController.popBackStack() }) }
                        composable(Screen.ExamAnalytics.route) {
                            com.example.sharkmentor.ui.screens.exam.ExamAnalyticsScreen(
                                onBackClick = { navController.popBackStack() },
                                onOpenErrorBank = { navigateSmart(Screen.ErrorBank.route) },
                            )
                        }
                        composable(Screen.SharkWrapped.route) {
                            com.example.sharkmentor.ui.screens.wrapped.SharkWrappedScreen(
                                onClose = { navController.popBackStack() },
                            )
                        }
                        composable(Screen.InstitutionInfo.route) {
                            com.example.sharkmentor.ui.screens.InstitutionInfoScreen(
                                onBackClick      = { navController.popBackStack() },
                                onNavigateToChat = { navigateSmart(Screen.CoachChat.route) },
                                onNavigateToSchedule = { navigateSmart(Screen.Schedule.route) }
                            )
                        }
                        composable(Screen.Schedule.route) {
                            com.example.sharkmentor.ui.screens.ScheduleScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.Notes.route) {
                            NotesScreen(
                                showTopBar = false,
                                onBackClick = { navController.popBackStack() },
                                onOpenDrawer = { isRightDrawerOpen = true },
                                importedNote = pendingImportedNote,
                                onImportedNoteConsumed = {
                                    pendingImportedNote = null
                                    onImportedNoteConsumed()
                                },
                                onEditorStateChanged = { isNoteEditorOpen = it },
                                dueQuestionsCount = dueQuestionsCount,
                                onStartErrorTraining = { route -> navigateSmart(route) },
                                onNavigateToSharkAi = { navigateSmart(Screen.Shark.route) }
                            )
                        }
                        composable(Screen.ErrorBank.route) { 
                            ErrorBankScreen(
                                onStartTraining = { route -> navigateSmart(route) },
                                onNavigateToSharkAi = { navigateSmart(Screen.Shark.route) }
                            ) 
                        }
                        composable(
                            route = "${Screen.ErrorTraining.route}?subject={subject}&topic={topic}&folderId={folderId}",
                            arguments = listOf(
                                androidx.navigation.navArgument("subject") {
                                    type = androidx.navigation.NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                                androidx.navigation.navArgument("topic") {
                                    type = androidx.navigation.NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                                androidx.navigation.navArgument("folderId") {
                                    type = androidx.navigation.NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) {
                            ErrorTrainingScreen(onNavigateBack = { navController.popBackStack() })
                        }
                        composable("settings") {
                            com.example.sharkmentor.ui.screens.SettingsScreen(
                                onBackClick = { navController.popBackStack() },
                                onOpenAiSettings = {
                                    navController.navigate("ai_settings") {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenNoteSettings = {
                                    navController.navigate("note_settings") {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenAppBlocker = { navController.navigate("app_blocker") },
                                onOpenAnalysis = { navController.navigate("analysis") },
                                onOpenHistory = { navController.navigate("history") },
                                onOpenZenRoom = { navController.navigate("zen_room") },
                                onOpenCountdownSettings = { navController.navigate("countdown_settings") },
                                onAccountDeleted = {
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("ai_settings") {
                            AiSettingsScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("note_settings") {
                            NoteSettingsScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("zen_room") {
                            ZenRoomScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.PaceKeep.route) {
                            PaceKeepScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("ai_zen_coach") {
                            AiZenCoachScreen()
                        }
                        composable("countdown_settings") {
                            CountdownSettingsScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("statistics") {
                            DetailedAnalyticsScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("app_blocker") {
                            com.example.sharkmentor.ui.screens.AppBlockerScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("history") {
                            HistoryScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("analysis") {
                            DetailedAnalyticsScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.Profile.route) {
                            ProfileScreen(
                                onBackClick = { navController.popBackStack() },
                                onLogoutClick = performCleanLogout,
                                onLoginClick = {
                                    navController.navigate(Screen.Login.route)
                                },
                                onOpenSharkWrapped = {
                                    navigateSmart(Screen.SharkWrapped.route)
                                }
                            )
                        }
                        composable(Screen.Login.route) {
                            LoginScreen(
                                onLoginSuccess = {
                                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                        runCatching {
                                            com.example.sharkmentor.data.repository.StreakRepository(context)
                                                .pullAndMergeFromCloud()
                                        }
                                        runCatching {
                                            com.example.sharkmentor.data.repository.CountdownRepository.getInstance(context)
                                                .pullAndMergeFromCloud()
                                        }
                                        runCatching {
                                            com.example.sharkmentor.data.sync.TopicCloudSyncManager
                                                .pullAndMergeFromCloud(context, forceServer = true)
                                        }
                                        runCatching {
                                            com.example.sharkmentor.core.coaching.BookCoachingRoleManager.pullFromCloudIfNewer(context)
                                            com.example.sharkmentor.core.coaching.AiCoachLedgerManager.pullFromCloudIfNewer(context)
                                        }
                                        runCatching {
                                            com.example.sharkmentor.core.widget.WidgetUpdateManager.updateAllWidgets(context)
                                        }
                                        runCatching {
                                            com.example.sharkmentor.service.sync.SyncWorker.enqueueForceFullSync(context)
                                        }
                                    }
                                    navController.navigate(Screen.DashboardHome.route) {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    }

                            // Draggable Compact Mini Music Window on all tabs outside HomeScreen — stays visible in Notes & PDFs!
                            if (isMusicTopBarVisible && !isOnHomeTab && isFloatingMiniOpen) {
                                DraggableMiniMusicPlayerWindow(
                                    playbackState = musicPlaybackState,
                                    selectedSkin = musicSelectedSkin,
                                    onSelectSkin = { chosenSkin ->
                                        MusicPlayerHub.setSkin(context, chosenSkin)
                                    },
                                    onMinimize = {
                                        MusicPlayerHub.setFloatingMiniOpen(false)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            }
                }

                activePreviewSimulation?.let { previewSim ->
                    com.example.sharkmentor.ui.screens.simulation.SimulationViewerDialog(
                        simulation = previewSim,
                        onDismiss = {
                            com.example.sharkmentor.core.simulation.SimulationLabEngine.closeSimulationPreview()
                        }
                    )
                }

                if (videoRestoreRequested) {
                    val payload = remember(videoRestoreRequested) {
                        CampVideoPlaybackController.peekRestorablePayload()
                    }
                    if (payload != null) {
                        CampVideoStudyStudioDialog(
                            campTitle = payload.campTitle,
                            subject = payload.subject,
                            initialEpisode = payload.activeEpisode,
                            allEpisodes = payload.allEpisodes,
                            resourceId = payload.resourceId,
                            onDismiss = {
                                CampVideoPlaybackController.consumeRestoreRequest()
                            }
                        )
                    } else {
                        LaunchedEffect(Unit) {
                            CampVideoPlaybackController.consumeRestoreRequest()
                        }
                    }
                }

                if (showReflectionDialog) {
                    DailyReflectionDialog(
                        onDismiss = { showReflectionDialog = false },
                        onSubmit = { score, note, monthlyNet ->
                            viewModel.saveDailyReflection(score, note, monthlyNet)
                            showReflectionDialog = false
                        }
                    )
                }
                if (showDailyBulletinDialog) {
                    com.example.sharkmentor.ui.components.DailyBulletinDialog(
                        studentName = mainUserPrefs.studentName?.takeIf { it.isNotBlank() },
                        todayTasks = dailyBulletinTasks,
                        totalTaskCount = dailyBulletinTotalCount,
                        weatherState = weatherState,
                        motivationLine = remember {
                            com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.pickDailyBulletinMotivation()
                        },
                        onDismiss = {
                            mainUserPrefs.lastDailyBulletinDate =
                                com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine.todayDateKey()
                            showDailyBulletinDialog = false
                        },
                    )
                }

                if (showWeatherDialog) {
                    WeatherHourlyDialog(
                        weatherState = weatherState,
                        settings = weatherSettings,
                        onRefresh = { scope.launch { weatherRepository.refreshWeather(force = true) } },
                        onDismiss = { showWeatherDialog = false }
                    )
                }

                if (showSundayCheckInDialog) {
                    com.example.sharkmentor.ui.coaching.PlanReadinessCheckInDialog(
                        title = "Pazar Günü Haftalık Kontrol",
                        subtitle = "Yeni haftanın planı esnek ve eksiksiz kurgulansın diye bu haftaki konu hakimiyetini ve kitap ilerlemeni güncelle.",
                        confirmButtonLabel = "Güncelle ve Yeni Haftayı Kurgula",
                        secondarySaveOnlyLabel = "Sadece Kaydet",
                        onOpenGoalsOrLibrary = {
                            showSundayCheckInDialog = false
                            navController.navigate(Screen.Resources.route) { launchSingleTop = true }
                        },
                        onSaveOnly = {
                            showSundayCheckInDialog = false
                            android.widget.Toast.makeText(
                                context,
                                "Konu hakimiyeti ve kitap durumun yeni haftaya kaydedildi.",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },
                        onConfirmProceed = {
                            showSundayCheckInDialog = false
                            scope.launch {
                                val count = runCatching {
                                    com.example.sharkmentor.ui.coaching.rebalanceWeeklyPlanWithAiCoach(context)
                                }.getOrDefault(0)
                                val msg = if (count > 0) {
                                    "Yeni haftanın planı eksiklerini devrederek $count blok halinde kurgulandı."
                                } else {
                                    "Güncel durumun kaydedildi."
                                }
                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                if (count > 0) {
                                    navigateSmart(Screen.Dashboard.route)
                                }
                            }
                        },
                        onDismiss = { showSundayCheckInDialog = false }
                    )
                }

                if (showFirstTimeTutorial) {
                    com.example.sharkmentor.ui.components.FirstTimeTutorialOverlay(
                        onDismiss = { showFirstTimeTutorial = false },
                        onNavigate = { targetRoute -> navigateSmart(targetRoute) },
                        onLaunchAiPrompt = { prompt ->
                            PendingAiPromptBus.pendingPrompt.value = prompt
                        }
                    )
                }

                com.example.sharkmentor.ui.components.WellnessReminderSmartwatchOverlay()
            }

            // Deterministic Right-Side Slide-Over Control Panel (NEVER opens spontaneously on resume/resize!)
            if (isRightDrawerOpen) {
                androidx.activity.compose.BackHandler { isRightDrawerOpen = false }
            }
            AnimatedVisibility(
                visible = isRightDrawerOpen,
                enter = fadeIn(androidx.compose.animation.core.tween(180)),
                exit = fadeOut(androidx.compose.animation.core.tween(160))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.44f))
                        .clickable { isRightDrawerOpen = false }
                )
            }
            AnimatedVisibility(
                visible = isRightDrawerOpen,
                enter = slideInHorizontally(androidx.compose.animation.core.tween(220)) { it },
                exit = slideOutHorizontally(androidx.compose.animation.core.tween(190)) { it },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(0.84f)
                        .fillMaxHeight(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                    shadowElevation = 12.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        val drawerMusicEnabled by MusicPlayerHub.isEnabled.collectAsStateWithLifecycle()
                        ControlPanelContent(
                            themeMode           = themeMode,
                            onThemeToggle       = { themePrefs.setThemeMode(it) },
                            currentPalette      = currentPalette,
                            onPaletteChange     = { themePrefs.setPalette(it) },
                            onDismiss           = { isRightDrawerOpen = false },
                            currentRoute        = currentDestination?.route,
                            dueQuestionsCount   = dueQuestionsCount,
                            onToggleMusicPlayer = if (drawerMusicEnabled) {
                                {
                                    val r = currentDestination?.route
                                    if (r == Screen.DashboardHome.route || r == Screen.Focus.route) {
                                        MusicPlayerHub.toggleHomePanel()
                                    } else {
                                        MusicPlayerHub.toggleFloatingMini()
                                    }
                                }
                            } else null,
                            onEditStudyBoard = if (isProDashboardMode) {
                                {
                                    isRightDrawerOpen = false
                                    com.example.sharkmentor.ui.navigation.PendingDashboardEditBus.request(
                                        com.example.sharkmentor.ui.navigation.DashboardEditBusAction.ENTER_EDIT
                                    )
                                    if (currentDestination?.route != Screen.DashboardHome.route) {
                                        navigateSmart(Screen.DashboardHome.route)
                                    }
                                }
                            } else null,
                            onAddStudyBoardWidget = if (isProDashboardMode) {
                                {
                                    isRightDrawerOpen = false
                                    com.example.sharkmentor.ui.navigation.PendingDashboardEditBus.request(
                                        com.example.sharkmentor.ui.navigation.DashboardEditBusAction.OPEN_ADD_WIDGET
                                    )
                                    if (currentDestination?.route != Screen.DashboardHome.route) {
                                        navigateSmart(Screen.DashboardHome.route)
                                    }
                                }
                            } else null,
                            onToggleProDashboardMode = { next ->
                                isRightDrawerOpen = false
                                mainUserPrefs.isProDashboardMode = next
                                val dest = if (next) Screen.DashboardHome.route else Screen.Focus.route
                                navController.navigate(dest) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onNavigate          = { route ->
                                isRightDrawerOpen = false
                                navigateSmart(route)
                            },
                            onLogout            = {
                                isRightDrawerOpen = false
                                performCleanLogout()
                            }
                        )
                    }
                }
            }
        }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Top App Bar
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SharkMentorTopBar(
    currentRoute: String? = null,
    countdown: String,
    topBarSettings: TopBarSettings,
    isAnyFocusRunning: Boolean = false,
    elapsedFocusMinutes: Int = 0,
    isPaceKeep: Boolean = false,
    isCampus: Boolean,
    weatherState: WeatherUiState,
    weatherSettings: WeatherSettings,
    hasUnreadDm: Boolean = false,
    activePalette: ThemePalette = ThemePalette.OCEAN,
    showMusicButton: Boolean = true,
    isMusicActive: Boolean = false,
    isMusicPlaying: Boolean = false,
    onMusicClick: () -> Unit = {},
    onWeatherClick: () -> Unit,
    onOpenSharkAi: () -> Unit,
    onStartZenSound: (com.example.sharkmentor.core.audio.ZenSound, String) -> Unit = { _, _ -> },
    onNavigateRoute: (String) -> Unit = {},
    onWellnessAck: (String) -> Unit = {},
    onOpenDmInbox: () -> Unit = {},
    onCountdownClick: () -> Unit = {},
    onMenuClick: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isPortraitFocusHome = !isLandscape && currentRoute == Screen.Focus.route
    val hideForFocus = (topBarSettings.hideDuringFocus || isPortraitFocusHome) && (isAnyFocusRunning || isPaceKeep)
    val showTopBarWidgets = !topBarSettings.hideTopBarMenu && !hideForFocus
    val showBubbleFrame = !topBarSettings.hideBubbles

    val colorScheme = MaterialTheme.colorScheme
    TopAppBar(
        expandedHeight = 54.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp)
            ) {
                // App Logo + Bespoke Theme Crest is always fixed on the left
                SharkMentorBranding(
                    currentRoute = currentRoute,
                    countdown = countdown,
                    isCampus = isCampus,
                    activePalette = activePalette,
                )
                if (!isLandscape) {
                    Spacer(modifier = Modifier.weight(1f))
                }
                topBarSettings.moduleOrder.forEach { module ->
                    if (module == TopBarModule.BRANDING || !topBarSettings.isModuleVisible(module)) return@forEach
                    when (module) {
                        TopBarModule.BRANDING -> Unit
                        TopBarModule.MUSIC -> {
                            if (showMusicButton) {
                                Surface(
                                    onClick = onMusicClick,
                                    shape = CircleShape,
                                    color = if (isMusicActive || isMusicPlaying) {
                                        colorScheme.primary.copy(alpha = 0.16f)
                                    } else {
                                        colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                                    },
                                    contentColor = if (isMusicActive || isMusicPlaying) {
                                        colorScheme.primary
                                    } else {
                                        colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = "SharkMusic",
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                        TopBarModule.WEATHER -> {
                            if (showTopBarWidgets && !isPortraitFocusHome && (isLandscape || !topBarSettings.isModuleVisible(TopBarModule.AI_BAR))) {
                                TopBarWeatherPill(
                                    weatherState = weatherState,
                                    settings = weatherSettings,
                                    showBubble = showBubbleFrame,
                                    onClick = onWeatherClick
                                )
                            }
                        }
                        TopBarModule.AI_BAR -> {
                            if (showTopBarWidgets && isLandscape) {
                                TopBarAiShortcutBox(
                                    onClick = { prompt ->
                                        PendingAiPromptBus.pendingPrompt.value = prompt
                                        onOpenSharkAi()
                                    },
                                    modifier = Modifier.weight(1f),
                                    topBarSettings = topBarSettings,
                                    showBubble = showBubbleFrame,
                                    weatherState = weatherState,
                                    isAnyFocusRunning = isAnyFocusRunning,
                                    elapsedFocusMinutes = elapsedFocusMinutes,
                                    onStartZenSound = onStartZenSound,
                                    onNavigateRoute = onNavigateRoute,
                                    onWellnessAck = onWellnessAck
                                )
                            }
                        }
                        TopBarModule.DM -> {
                            if (showTopBarWidgets && (!isPortraitFocusHome || hasUnreadDm)) {
                                com.example.sharkmentor.ui.components.TopBarDmShortcutButton(
                                    hasUnread = hasUnreadDm,
                                    showBubble = showBubbleFrame,
                                    onClick = onOpenDmInbox
                                )
                            }
                        }
                        TopBarModule.COUNTDOWN -> {
                            if (showTopBarWidgets && countdown.isNotBlank()) {
                                Surface(
                                    onClick = onCountdownClick,
                                    shape = RoundedCornerShape(SharkScale.RadiusPill),
                                    color = colorScheme.primary.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Event,
                                            contentDescription = "Hedef Sınav Geri Sayım",
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = countdown,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.primary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        actions = {
            Surface(
                onClick = onMenuClick,
                shape = CircleShape,
                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Menü",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = colorScheme.onSurface,
            actionIconContentColor = colorScheme.onSurface
        ),
    )
}

@Composable
internal fun SharkMentorBranding(
    currentRoute: String? = null,
    countdown: String,
    isCampus: Boolean,
    activePalette: ThemePalette? = null,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val livePalette by remember(ctx) {
        ThemePreferences.initialize(ctx.applicationContext).palette
    }.collectAsStateWithLifecycle()
    val resolvedPalette = activePalette ?: livePalette
    val headingFont = com.example.sharkmentor.ui.theme.SharkProThemeAccess.headingFontFamily(resolvedPalette)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val studioRed = if (isLightSurface) SharkSemantic.dangerStrong else SharkSemantic.dangerSoft

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        com.example.sharkmentor.ui.theme.SharkThemeLogoEmblem(
            palette = resolvedPalette,
            size = 28.dp,
            cornerRadius = 8.dp,
        )

        when (currentRoute) {
            Screen.Shark.route -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = stringResource(R.string.hig_shark_8b9d),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = headingFont,
                            lineHeight = 19.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = onSurface,
                        maxLines = 1,
                    )
                    Surface(
                        shape = RoundedCornerShape(SharkScale.RadiusXS),
                        color = primaryColor.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = stringResource(R.string.hig_ai_0a40),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = primaryColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Screen.Notes.route -> {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = onSurface, fontWeight = FontWeight.Bold, fontFamily = headingFont)) {
                            append("Shark")
                        }
                        withStyle(
                            SpanStyle(
                                color = studioRed,
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                            )
                        ) {
                            append("Studio")
                        }
                    },
                    style = MaterialTheme.typography.titleMedium.copy(lineHeight = 20.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            else -> {
                Column(
                    modifier = Modifier.width(IntrinsicSize.Max),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.hig_sharkmentor_0dde),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = headingFont,
                            lineHeight = 17.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (SpecialMemberConfig.isEmreBey()) "Emrw" else if (isCampus) "C A M P U S" else "S T U D Y",
                        fontSize = 8.5.sp,
                        letterSpacing = 2.6.sp,
                        lineHeight = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Bottom Navigation Bar
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SharkMentorBottomBar(
    currentDestination: androidx.navigation.NavDestination?,
    onTabSelected: (Screen) -> Unit,
    dueQuestionsCount: Int = 0,
    activePalette: ThemePalette = ThemePalette.OCEAN
) {
    val colorScheme = MaterialTheme.colorScheme
    val localView = androidx.compose.ui.platform.LocalView.current
    val proBorder = com.example.sharkmentor.ui.theme.SharkProThemeAccess.bottomBarBorderColor(
        activePalette,
        colorScheme.outlineVariant
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = colorScheme.surfaceContainer.copy(alpha = 0.94f),
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(
                if (com.example.sharkmentor.ui.theme.SharkProThemeAccess.isProTheme(activePalette)) 1.2.dp else 0.5.dp,
                proBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Screen.bottomBarItems.forEach { screen ->
                    @Suppress("SENSELESS_COMPARISON")
                    if (screen != null && screen.icon != null) {
                        val isCenterShark = screen == Screen.Shark
                        val isSelected = currentDestination?.hierarchy?.any {
                            it.route == screen.route ||
                                (screen == Screen.Focus && it.route == Screen.DashboardHome.route) ||
                                (screen == Screen.Notes && it.route == Screen.ErrorBank.route) ||
                                (screen == Screen.Dashboard && it.route == Screen.Resources.route)
                        } == true
                        val pillBg by animateColorAsState(
                            targetValue = when {
                                isCenterShark && isSelected -> colorScheme.primary
                                isCenterShark -> colorScheme.primary.copy(alpha = 0.10f)
                                isSelected -> colorScheme.primary.copy(alpha = 0.14f)
                                else -> Color.Transparent
                            },
                            animationSpec = tween(200),
                            label = "dock_pill_bg"
                        )
                        val contentTint by animateColorAsState(
                            targetValue = when {
                                isCenterShark && isSelected -> colorScheme.onPrimary
                                isCenterShark -> colorScheme.primary
                                isSelected -> colorScheme.primary
                                else -> colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                            },
                            animationSpec = tween(200),
                            label = "dock_pill_fg"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(SharkScale.RadiusXL))
                                .background(pillBg)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        if (!isSelected) {
                                            com.example.sharkmentor.ui.theme.SharkHaptics.tabSwitch(localView)
                                        }
                                        onTabSelected(screen)
                                    }
                                )
                                .padding(vertical = 7.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = screen.icon,
                                    contentDescription = screen.label,
                                    tint = contentTint,
                                    modifier = Modifier.size(if (isCenterShark) 21.dp else 20.dp)
                                )
                                if (screen == Screen.Notes && dueQuestionsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 3.dp, y = (-2).dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(colorScheme.primary)
                                    )
                                }
                            }
                            Text(
                                text = screen.label,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (isSelected || isCenterShark) FontWeight.Bold else FontWeight.Medium,
                                color = contentTint,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Preview
// ─────────────────────────────────────────────────────────────────────────────

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun MainScreenPreview() {
    SharkMentorTheme(palette = ThemePalette.SOOTY) {
        // Preview uses theme defaults; ThemePreferences is not available in preview
    }
}

