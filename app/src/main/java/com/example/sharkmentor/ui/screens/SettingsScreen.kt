package com.example.sharkmentor.ui.screens

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import com.example.sharkmentor.ui.theme.tactileThemeBackground

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.WbSunny
import android.app.AlertDialog
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.sharkmentor.data.topbar.TopBarPreferences
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.TimePickerDialog
import androidx.compose.material.icons.filled.Album
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import com.example.sharkmentor.data.topbar.TopBarModule
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.audio.MusicPlayerSkin
import com.example.sharkmentor.core.badges.SharkBadgeCatalog
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.core.data.AppThemeMode
import com.example.sharkmentor.core.data.BlueLightFilterMode
import com.example.sharkmentor.core.data.CircadianScheduleMode
import com.example.sharkmentor.core.data.ThemePalette
import com.example.sharkmentor.core.data.ThemePreferences
import com.example.sharkmentor.core.theme.formatMinuteOfDay
import com.example.sharkmentor.core.util.AppIconManager
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.core.util.SharkAppIcon
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.service.sync.SyncWorker
import com.example.sharkmentor.ui.components.ReflectionTimeDialog
import kotlinx.coroutines.CoroutineScope
import com.example.sharkmentor.ui.components.SpecialMemberConfig
import com.example.sharkmentor.data.weather.WeatherRepository
import com.example.sharkmentor.data.weather.GeocodingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onOpenAiSettings: () -> Unit = {},
    onOpenNoteSettings: () -> Unit = {},
    onOpenAppBlocker: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenZenRoom: () -> Unit = {},
    onOpenCountdownSettings: () -> Unit = {},
    onAccountDeleted: () -> Unit = {}
) {
    var activeSubPage by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = activeSubPage != null) {
        activeSubPage = when (activeSubPage) {
            "topbar_weather", "topbar_texts" -> "topbar_hub"
            else -> null
        }
    }
    val context = LocalContext.current
    val topBarPrefs = remember(context) { TopBarPreferences.getInstance(context) }
    val topBarSettings by topBarPrefs.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showTimeDialog by remember { mutableStateOf(false) }
    var showBlockedUsersDialog by remember { mutableStateOf(false) }
    var blockedUsersMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var isLoadingBlockedUsers by remember { mutableStateOf(false) }

    LaunchedEffect(showBlockedUsersDialog) {
        if (!showBlockedUsersDialog) return@LaunchedEffect
        blockedUsersMap = SharkBadgeCatalog.getBlockedUsersMap(context)
        isLoadingBlockedUsers = true
        withContext(Dispatchers.IO) {
            val auth = GoogleServicesHelper.getFirebaseAuth(context)
            val uid = GoogleServicesHelper.getCurrentUser(auth, context)?.uid
            val db = GoogleServicesHelper.getFirebaseFirestore(context)
            if (!uid.isNullOrBlank() && uid != "local_student" && uid != "student_default" && db != null) {
                runCatching {
                    val studentDoc = db.collection("students").document(uid).get().await()
                    val remoteBlocked = (studentDoc.get("blockedUserIds") as? List<*>)
                        ?.mapNotNull { it?.toString()?.trim() }
                        ?.filter { it.isNotBlank() }
                        .orEmpty()
                    if (remoteBlocked.isNotEmpty()) {
                        SharkBadgeCatalog.mergeBlockedUserIds(context, remoteBlocked)
                    }
                }
                runCatching {
                    val blocksSnap = db.collection("user_blocks").document(uid).collection("blocked").limit(50).get().await()
                    val remoteIds = blocksSnap.documents.map { it.id.trim() }.filter { it.isNotBlank() }
                    if (remoteIds.isNotEmpty()) {
                        SharkBadgeCatalog.mergeBlockedUserIds(context, remoteIds)
                    }
                    blocksSnap.documents.forEach { doc ->
                        val blockedName = doc.getString("blockedName").orEmpty().trim()
                        if (blockedName.isNotBlank()) {
                            SharkBadgeCatalog.saveBlockedUserName(context, doc.id, blockedName)
                        }
                    }
                }
                val currentMap = SharkBadgeCatalog.getBlockedUsersMap(context)
                currentMap.entries.filter { it.value.isBlank() }.take(10).forEach { (blockedUid, _) ->
                    val resolved = runCatching {
                        val st = db.collection("students").document(blockedUid).get().await()
                        (st.getString("name")
                            ?: st.getString("displayName")
                            ?: st.getString("fullName")
                            ?: "").trim()
                    }.getOrDefault("").ifBlank {
                        runCatching {
                            val lg = db.collection("institutions").document("GLOBAL_INDIVIDUAL")
                                .collection("weeklyLeague").document(blockedUid).get().await()
                            (lg.getString("displayName") ?: "").trim()
                        }.getOrDefault("")
                    }
                    if (resolved.isNotBlank()) {
                        SharkBadgeCatalog.saveBlockedUserName(context, blockedUid, resolved)
                    }
                }
            }
        }
        blockedUsersMap = SharkBadgeCatalog.getBlockedUsersMap(context)
        isLoadingBlockedUsers = false
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val themePrefs = remember { ThemePreferences.instance }
    val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle()
    val currentPalette by themePrefs.palette.collectAsStateWithLifecycle()
    val circadianMode by themePrefs.circadianScheduleMode.collectAsStateWithLifecycle()
    val circadianStartMin by themePrefs.circadianStartMinute.collectAsStateWithLifecycle()
    val circadianEndMin by themePrefs.circadianEndMinute.collectAsStateWithLifecycle()
    val blueLightMode by themePrefs.blueLightMode.collectAsStateWithLifecycle()
    val blueLightIntensity by themePrefs.blueLightIntensity.collectAsStateWithLifecycle()
    val blueLightStartMin by themePrefs.blueLightStartMinute.collectAsStateWithLifecycle()
    val blueLightEndMin by themePrefs.blueLightEndMinute.collectAsStateWithLifecycle()
    val keepScreenOnStopwatch by themePrefs.keepScreenOnInStopwatch.collectAsStateWithLifecycle()
    val autoHideBottomBar by themePrefs.autoHideBottomBar.collectAsStateWithLifecycle()

    LaunchedEffect(context) {
        MusicPlayerHub.ensureInitialized(context)
    }
    DisposableEffect(lifecycleOwner, context) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                MusicPlayerHub.refreshPermissionsAndSessions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val musicPlayerEnabled by MusicPlayerHub.isEnabled.collectAsStateWithLifecycle()
    val musicSelectedSkin by MusicPlayerHub.selectedSkin.collectAsStateWithLifecycle()
    val mediaAccessGranted by MusicPlayerHub.mediaAccessGranted.collectAsStateWithLifecycle()

    val solarTimes = remember(themeMode, circadianMode, blueLightMode) {
        themePrefs.resolveTodaySolarTimes()
    }

    fun pickMinuteOfDay(initialMinute: Int, onPicked: (Int) -> Unit) {
        val h = ((initialMinute / 60) % 24 + 24) % 24
        val m = ((initialMinute % 60) + 60) % 60
        TimePickerDialog(
            context,
            { _, pickedHour, pickedMinute ->
                onPicked(pickedHour * 60 + pickedMinute)
            },
            h,
            m,
            true
        ).show()
    }

    var showBreakSuggestionsInfoDialog by remember { mutableStateOf(false) }
    if (showBreakSuggestionsInfoDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showBreakSuggestionsInfoDialog = false },
            title = { Text(stringResource(R.string.hig_mola_onerileri_c2f6), fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = stringResource(R.string.hig_i_nternete_bagliyken_oneriler_2c9a),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = sharkHapticClick({ showBreakSuggestionsInfoDialog = false })) {
                    Text(stringResource(R.string.hig_tamam_4dfd))
                }
            },
        )
    }

    if (showTimeDialog) {
        ReflectionTimeDialog(
            onDismiss = { showTimeDialog = false },
            onTimeSaved = { _, _ -> }
        )
    }

    if (showBlockedUsersDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showBlockedUsersDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.hig_engellenen_kullanicilar_4f9e),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                when {
                    isLoadingBlockedUsers && blockedUsersMap.isEmpty() -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text(stringResource(R.string.hig_yukleniyor_4deb), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    blockedUsersMap.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.hig_engellediginiz_kullanici_bulun_db5a),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            blockedUsersMap.entries.forEach { (blockedUid, storedName) ->
                                val displayName = storedName.ifBlank { "Kullanıcı (${blockedUid.take(6)})" }
                                Surface(
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        )
                                        OutlinedButton(
                                            onClick = sharkHapticClick({
                                                coroutineScope.launch {
                                                    val myUid = GoogleServicesHelper.getCurrentUser(
                                                        GoogleServicesHelper.getFirebaseAuth(context),
                                                        context
                                                    )?.uid ?: "local_student"
                                                    SharkBadgeCatalog.setUserBlocked(
                                                        context = context,
                                                        myUid = myUid,
                                                        targetUid = blockedUid,
                                                        blocked = false
                                                    )
                                                    blockedUsersMap = SharkBadgeCatalog.getBlockedUsersMap(context)
                                                    snackbarHostState.showSnackbar("$displayName engeli kaldırıldı.")
                                                }
                                            }),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp),
                                            shape = RoundedCornerShape(SharkScale.RadiusSM)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.hig_kaldir_b9e9),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = sharkHapticClick({ showBlockedUsersDialog = false })) {
                    Text(stringResource(R.string.hig_kapat_4336))
                }
            }
        )
    }

    var isSyncingNow by remember { mutableStateOf(false) }
    var showAppIconPicker by remember { mutableStateOf(false) }
    val isPureBlackOled by themePrefs.isPureBlackOled.collectAsStateWithLifecycle()
    val hapticsEnabled by themePrefs.hapticsEnabled.collectAsStateWithLifecycle()
    val autoDndInFocus by themePrefs.autoDndInFocus.collectAsStateWithLifecycle()
    val mark92UserPrefs = remember(context) { com.example.sharkmentor.data.local.preferences.UserPreferences.getInstance(context) }
    val showHourlyNextActivity by mark92UserPrefs.showHourlyNextActivityFlow.collectAsStateWithLifecycle()
    val showLiveClock by mark92UserPrefs.showLiveClockFlow.collectAsStateWithLifecycle()
    val showFocusQuarterNudges by mark92UserPrefs.showFocusQuarterNudgesFlow.collectAsStateWithLifecycle()
    val showBreakInterestSuggestions by mark92UserPrefs.showBreakInterestSuggestionsFlow.collectAsStateWithLifecycle()
    val showDailyBulletin by mark92UserPrefs.showDailyBulletinFlow.collectAsStateWithLifecycle()
    val autoFullscreenOnFocus by mark92UserPrefs.autoFullscreenOnFocusFlow.collectAsStateWithLifecycle()
    val settingsScrollState = rememberScrollState()
    val largeTitleCollapse = (settingsScrollState.value.toFloat() / 120f).coerceIn(0f, 1f)

    Scaffold(
        containerColor = com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor(currentPalette),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                expandedHeight = 50.dp,
                colors = com.example.sharkmentor.ui.theme.SharkDesignTokens.topBarColors(currentPalette),
                title = {
                    val topTitle = when (activeSubPage) {
                        "coaching_support" -> "Koçluk"
                        "focus_experience" -> "Odak & Bülten"
                        "focus_wellness" -> "Hatırlatmalar"
                        "topbar_hub" -> "Üst Çubuk"
                        "topbar_weather" -> "Hava Durumu"
                        "topbar_texts" -> "Üst Çubuk Yazıları"
                        else -> if (largeTitleCollapse > 0.65f) "Ayarlar" else ""
                    }
                    if (topTitle.isNotEmpty()) {
                        Text(topTitle, fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = sharkHapticClick({
                            when (activeSubPage) {
                                "topbar_weather", "topbar_texts" -> activeSubPage = "topbar_hub"
                                "topbar_hub", "coaching_support", "focus_experience", "focus_wellness" -> activeSubPage = null
                                else -> onBackClick()
                            }
                        })
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        when (activeSubPage) {
            null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(settingsScrollState)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    com.example.sharkmentor.ui.theme.AppleCollapsibleLargeTitle(
                        title = "Ayarlar",
                        collapseFraction = largeTitleCollapse,
                        modifier = Modifier.padding(horizontal = 0.dp),
                    )
                    var settingsSearchQuery by rememberSaveable { mutableStateOf("") }
                    val normalizedQuery = remember(settingsSearchQuery) {
                        settingsSearchQuery.trim().lowercase(java.util.Locale("tr", "TR"))
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                        border = com.example.sharkmentor.ui.theme.SharkProThemeAccess.cardBorder(
                            currentPalette,
                            MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                            androidx.compose.foundation.text.BasicTextField(
                                value = settingsSearchQuery,
                                onValueChange = { settingsSearchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (settingsSearchQuery.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.hig_ayarlarda_ara_e70d),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                            if (settingsSearchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Temizle",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { settingsSearchQuery = "" },
                                )
                            }
                        }
                    }

                    if (normalizedQuery.isNotEmpty()) {
                        data class SearchableSettingEntry(
                            val keywords: String,
                            val content: @Composable () -> Unit,
                        )
                        val allSearchEntries = listOf(
                            // ── Çalışma & SharkAI › SharkStudio Ayarları (derin alt ayarlar) ──
                            SearchableSettingEntry("not pdf asistanı çizim sharkstudio") {
                                SettingRow(icon = Icons.Default.EditNote, label = "Not & PDF Asistanı", subtitle = "Çalışma & SharkAI › SharkStudio Ayarları", onClick = onOpenNoteSettings)
                            },
                            SearchableSettingEntry("kement çözümü soru seçme not çizim sharkstudio") {
                                SettingRow(icon = Icons.Default.EditNote, label = "Kement Çözümü", subtitle = "Çalışma & SharkAI › SharkStudio Ayarları", onClick = onOpenNoteSettings)
                            },
                            SearchableSettingEntry("kalem basınç hassasiyeti çizim not sharkstudio") {
                                SettingRow(icon = Icons.Default.EditNote, label = "Basınç Hassasiyeti", subtitle = "Çalışma & SharkAI › SharkStudio Ayarları", onClick = onOpenNoteSettings)
                            },
                            SearchableSettingEntry("yalnızca kalem avuç içi reddi palm rejection çizim not sharkstudio") {
                                SettingRow(icon = Icons.Default.EditNote, label = "Yalnızca Kalem", subtitle = "Çalışma & SharkAI › SharkStudio Ayarları", onClick = onOpenNoteSettings)
                            },
                            SearchableSettingEntry("karalayarak sil kalem çizim not sharkstudio") {
                                SettingRow(icon = Icons.Default.EditNote, label = "Karalayarak Sil", subtitle = "Çalışma & SharkAI › SharkStudio Ayarları", onClick = onOpenNoteSettings)
                            },
                            SearchableSettingEntry("otomatik şekil çizim kalem not sharkstudio") {
                                SettingRow(icon = Icons.Default.EditNote, label = "Otomatik Şekil", subtitle = "Çalışma & SharkAI › SharkStudio Ayarları", onClick = onOpenNoteSettings)
                            },
                            SearchableSettingEntry("kalem yan tuş kısayolları kalibrasyon el yazısı not sharkstudio") {
                                SettingRow(icon = Icons.Default.EditNote, label = "Kalem Tuşları & Kalibrasyon", subtitle = "Çalışma & SharkAI › SharkStudio Ayarları", onClick = onOpenNoteSettings)
                            },
                            SearchableSettingEntry("yüzen odak sayacı not pdf çalışma ekranı sharkstudio") {
                                SettingRow(icon = Icons.Default.Timer, label = "Yüzen Odak Sayacı", subtitle = "Çalışma & SharkAI › SharkStudio Ayarları", onClick = onOpenNoteSettings)
                            },
                            // ── Çalışma & SharkAI › SharkAI & SharkPlayer (derin alt ayarlar) ──
                            SearchableSettingEntry("sharkplayer içi sharkai video soru sorma yapay zeka") {
                                SettingRow(icon = Icons.Default.AutoAwesome, label = "SharkPlayer İçi SharkAI", subtitle = "Çalışma & SharkAI › SharkAI & SharkPlayer", onClick = onOpenAiSettings)
                            },
                            SearchableSettingEntry("reklam engelleyici adblock sharkplayer video") {
                                SettingRow(icon = Icons.Default.AutoAwesome, label = "Reklam Engelleyici", subtitle = "Çalışma & SharkAI › SharkAI & SharkPlayer", onClick = onOpenAiSettings)
                            },
                            SearchableSettingEntry("yüzen video penceresi pip arka plan sharkplayer") {
                                SettingRow(icon = Icons.Default.AutoAwesome, label = "Yüzen Video Penceresi (PiP)", subtitle = "Çalışma & SharkAI › SharkAI & SharkPlayer", onClick = onOpenAiSettings)
                            },
                            SearchableSettingEntry("yapay zeka model gemini claude gpt deepseek kimi grok api anahtar") {
                                SettingRow(icon = Icons.Default.AutoAwesome, label = "Yapay Zeka Modelleri & API", subtitle = "Çalışma & SharkAI › SharkAI & SharkPlayer", onClick = onOpenAiSettings)
                            },
                            // ── Çalışma & SharkAI › Koçluk & Çalışma Saatleri ──
                            SearchableSettingEntry("koçluk yolu kapsamlı destek çalışma saatleri günlük hedef başlık") {
                                SettingRow(icon = Icons.Default.Route, label = "Koçluk & Çalışma Saatleri", subtitle = "Çalışma & SharkAI", onClick = { activeSubPage = "coaching_support" })
                            },
                            // ── Çalışma & SharkAI › Odak & Günlük Bülten ──
                            SearchableSettingEntry("odakta sıradaki görev takvim ajanda odak bülten") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.Event,
                                    title = "Odakta Sıradaki Görev",
                                    subtitle = "Çalışma & SharkAI › Odak & Günlük Bülten",
                                    checked = showHourlyNextActivity,
                                    onCheckedChange = { mark92UserPrefs.showHourlyNextActivity = it },
                                )
                            },
                            SearchableSettingEntry("odak çeyrek teşvik nokta motivasyon pomodoro derin") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.AutoAwesome,
                                    title = "Odak Çeyrek Teşvikleri",
                                    subtitle = "Çalışma & SharkAI › Odak & Günlük Bülten",
                                    checked = showFocusQuarterNudges,
                                    onCheckedChange = { mark92UserPrefs.showFocusQuarterNudges = it },
                                )
                            },
                            SearchableSettingEntry("günlük bülten kart hava durumu açılış") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.WbSunny,
                                    title = "Günlük Bülten",
                                    subtitle = "Çalışma & SharkAI › Odak & Günlük Bülten",
                                    checked = showDailyBulletin,
                                    onCheckedChange = { mark92UserPrefs.showDailyBulletin = it },
                                )
                            },
                            // ── Görünüm ──
                            SearchableSettingEntry("odakta tam ekran dinamik ada alt bar görünüm") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.Fullscreen,
                                    title = "Odakta Tam Ekran",
                                    subtitle = "Görünüm",
                                    checked = autoFullscreenOnFocus,
                                    onCheckedChange = { mark92UserPrefs.autoFullscreenOnFocus = it },
                                )
                            },
                            SearchableSettingEntry("odakta canlı saat tarih anlık görünüm") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.Schedule,
                                    title = "Odakta Canlı Saat",
                                    subtitle = "Görünüm",
                                    checked = showLiveClock,
                                    onCheckedChange = { mark92UserPrefs.showLiveClock = it },
                                )
                            },
                            SearchableSettingEntry("tema renk paleti paper ocean yılbaşı obsidian sirkadiyen simge görünüm") {
                                SettingRow(icon = Icons.Default.AutoAwesome, label = "Tema & Renk Paleti", subtitle = "Görünüm", onClick = { settingsSearchQuery = "" })
                            },
                            SearchableSettingEntry("saf siyah oled koyu tema görünüm") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.NightlightRound,
                                    title = "Saf Siyah (OLED)",
                                    subtitle = "Görünüm",
                                    checked = isPureBlackOled,
                                    onCheckedChange = { themePrefs.setPureBlackOled(it) },
                                )
                            },
                            SearchableSettingEntry("dokunsal geri bildirim titreşim haptic görünüm") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.AutoAwesome,
                                    title = "Dokunsal Geri Bildirim",
                                    subtitle = "Görünüm",
                                    checked = hapticsEnabled,
                                    onCheckedChange = { themePrefs.setHapticsEnabled(it) },
                                )
                            },
                            SearchableSettingEntry("odakta rahatsız etme dnd bildirim sessiz görünüm") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.Timer,
                                    title = "Odakta Rahatsız Etme",
                                    subtitle = "Görünüm",
                                    checked = autoDndInFocus,
                                    onCheckedChange = { enabled ->
                                        if (enabled) {
                                            val dnd = com.example.sharkmentor.core.timer.DndManager(context)
                                            if (!dnd.isDndPermissionGranted()) dnd.requestDndPermission()
                                        }
                                        themePrefs.setAutoDndInFocus(enabled)
                                    },
                                )
                            },
                            SearchableSettingEntry("alt bar otomatik gizle görünüm") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.Fullscreen,
                                    title = "Alt Barı Otomatik Gizle",
                                    subtitle = "Görünüm",
                                    checked = autoHideBottomBar,
                                    onCheckedChange = { themePrefs.setAutoHideBottomBar(it) },
                                )
                            },
                            SearchableSettingEntry("kronometre ekran açık kalsın uyanık görünüm") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.Timer,
                                    title = "Kronometrede Ekran Açık Kalsın",
                                    subtitle = "Görünüm",
                                    checked = keepScreenOnStopwatch,
                                    onCheckedChange = { themePrefs.setKeepScreenOnInStopwatch(it) },
                                )
                            },
                            // ── Sağlık & Ergonomi ──
                            SearchableSettingEntry("mola önerileri ilgi alanı ai video kitap sağlık ergonomi") {
                                com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                                    icon = Icons.Default.SelfImprovement,
                                    title = "Mola Önerileri",
                                    subtitle = "Sağlık & Ergonomi",
                                    checked = showBreakInterestSuggestions,
                                    onCheckedChange = { mark92UserPrefs.showBreakInterestSuggestions = it },
                                )
                            },
                            SearchableSettingEntry("su içme duruş hatırlatıcı gün değerlendirmesi sağlık ergonomi") {
                                SettingRow(icon = Icons.Default.WaterDrop, label = "Su & Duruş Hatırlatıcıları", subtitle = "Sağlık & Ergonomi › Hatırlatmalar", onClick = { activeSubPage = "focus_wellness" })
                            },
                            SearchableSettingEntry("mavi ışık filtresi göz koruma sağlık ergonomi") {
                                SettingRow(icon = Icons.Default.WbSunny, label = "Mavi Işık Filtresi", subtitle = "Sağlık & Ergonomi", onClick = { settingsSearchQuery = "" })
                            },
                            // ── Üst Bar & Müzik ──
                            SearchableSettingEntry("üst bar modüller hava durumu şehir özel sözler") {
                                SettingRow(icon = Icons.Default.Tune, label = "Üst Çubuk & Hava Durumu", subtitle = "Üst Bar & Müzik › Üst Çubuk", onClick = { activeSubPage = "topbar_hub" })
                            },
                            SearchableSettingEntry("sınav sayacı geri sayım yks kpss lgs") {
                                SettingRow(icon = Icons.Default.Event, label = "Sınav Sayacı", subtitle = "Üst Bar & Müzik › Üst Çubuk", onClick = onOpenCountdownSettings)
                            },
                            // ── Bulut & Hesap ──
                            SearchableSettingEntry("uygulama turu tanıtım çalışma") {
                                SettingRow(icon = Icons.Default.PlayCircleOutline, label = "Uygulama Turunu Tekrar İzle", subtitle = "Çalışma & SharkAI", onClick = {
                                    com.example.sharkmentor.ui.components.FirstTimeTutorialPrefs.resetForReplay(context)
                                    onBackClick()
                                })
                            },
                            SearchableSettingEntry("engellenen kullanıcılar hesap bulut") {
                                SettingRow(icon = Icons.Default.PersonOff, label = "Engellenen Kullanıcılar", subtitle = "Bulut & Hesap", onClick = { showBlockedUsersDialog = true })
                            },
                            SearchableSettingEntry("hesabı kalıcı sil bulut hesap") {
                                SettingRow(icon = Icons.Default.DeleteForever, label = "Hesabı Kalıcı Sil", subtitle = "Bulut & Hesap", onClick = { executePermanentAccountDeletion(context, onAccountDeleted) })
                            },
                        )
                        val matched = allSearchEntries.filter { it.keywords.contains(normalizedQuery) }
                        if (matched.isEmpty()) {
                            Text(
                                text = stringResource(R.string.hig_sonuc_bulunamadi_0e10),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                            )
                        } else {
                            com.example.sharkmentor.ui.theme.AppleGroupedCard(palette = currentPalette) {
                                matched.forEachIndexed { i, entry ->
                                    if (i > 0) SettingsCardDivider()
                                    entry.content()
                                }
                            }
                        }
                    } else {
                    // 1. Çalışma & Yapay Zeka
                    SettingsGroupCard(title = "Çalışma & SharkAI") {
                        SettingRow(
                            icon = Icons.Default.Route,
                            label = "Koçluk & Çalışma Saatleri",
                            subtitle = "Günlük hedef ve çalışma başlıkları",
                            onClick = { activeSubPage = "coaching_support" }
                        )
                        SettingsCardDivider()
                        SettingRow(
                            icon = Icons.Default.AutoAwesome,
                            label = "SharkAI & SharkPlayer",
                            subtitle = "Model seçimi ve reklam engelleyici",
                            onClick = onOpenAiSettings
                        )
                        SettingsCardDivider()
                        SettingRow(
                            icon = Icons.Default.EditNote,
                            label = "SharkStudio Ayarları",
                            subtitle = "Kalem davranışı ve not içi AI",
                            onClick = onOpenNoteSettings
                        )
                        SettingsCardDivider()
                        SettingRow(
                            icon = Icons.Default.Timer,
                            label = "Odak & Günlük Bülten",
                            subtitle = "Sıradaki görev, çeyrek teşvikleri ve bülten",
                            onClick = { activeSubPage = "focus_experience" }
                        )
                        SettingsCardDivider()
                        SettingRow(
                            icon = Icons.Default.PlayCircleOutline,
                            label = "Uygulama Turunu Tekrar İzle",
                            subtitle = "Süper Güç Turu tanıtımını tekrar aç",
                            onClick = {
                                com.example.sharkmentor.ui.components.FirstTimeTutorialPrefs.resetForReplay(context)
                                onBackClick()
                            }
                        )
                    }

                    // 2. Görünüm & Göz Koruma (Collapsed by default so Settings stays calm & scannable)
                    ExpandableSettingsGroupCard(
                        title = "Görünüm",
                        subtitle = "Tema, renk paleti, sirkadiyen saat ve uygulama simgesi",
                        initiallyExpanded = false
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ThemeSelectorSection(
                                themeMode = themeMode,
                                onThemeModeToggle = { mode ->
                                    if (com.example.sharkmentor.core.theme.ThemeManager.isZenMode.value) {
                                        com.example.sharkmentor.core.theme.ThemeManager.setZenMode(context, false)
                                    }
                                    themePrefs.setThemeMode(mode)
                                },
                                currentPalette = currentPalette,
                                onSelectPalette = { palette ->
                                    if (com.example.sharkmentor.core.theme.ThemeManager.isZenMode.value) {
                                        com.example.sharkmentor.core.theme.ThemeManager.setZenMode(context, false)
                                    }
                                    themePrefs.setPalette(palette)
                                }
                            )

                            // Configurable Circadian ("Döngü") Schedule Controls
                            if (themeMode == AppThemeMode.CIRCADIAN) {
                                Surface(
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                CircadianScheduleMode.LOCATION_SUNSET to "Konuma Göre",
                                                CircadianScheduleMode.CUSTOM_TIME to "Özel Saat"
                                            ).forEach { (modeOpt, label) ->
                                                val chosen = circadianMode == modeOpt
                                                Surface(
                                                    onClick = { themePrefs.setCircadianScheduleMode(modeOpt) },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(SharkScale.RadiusSM),
                                                    color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (circadianMode == CircadianScheduleMode.LOCATION_SUNSET) {
                                            Text(
                                                text = stringResource(R.string.hig_f_gun_batimi_gun_dogumu_f122, solarTimes.formatSunset(), solarTimes.formatSunrise()),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = sharkHapticClick({
                                                        pickMinuteOfDay(circadianStartMin) { newStart ->
                                                            themePrefs.setCircadianCustomWindow(newStart, circadianEndMin)
                                                        }
                                                    }),
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(SharkScale.RadiusSM),
                                                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
                                                ) {
                                                    Text(stringResource(R.string.hig_f_gece_de0c, formatMinuteOfDay(circadianStartMin)), fontSize = 12.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = sharkHapticClick({
                                                        pickMinuteOfDay(circadianEndMin) { newEnd ->
                                                            themePrefs.setCircadianCustomWindow(circadianStartMin, newEnd)
                                                        }
                                                    }),
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(SharkScale.RadiusSM),
                                                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
                                                ) {
                                                    Text(stringResource(R.string.hig_f_gunduz_ac9e, formatMinuteOfDay(circadianEndMin)), fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsCardDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAppIconPicker = !showAppIconPicker }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.hig_uygulama_simgesi_3bd1),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = if (showAppIconPicker) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (showAppIconPicker) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                            ) {
                                AppIconSelectorSection(snackbarHostState = snackbarHostState)
                            }
                        }

                        SettingsCardDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { themePrefs.setKeepScreenOnInStopwatch(!keepScreenOnStopwatch) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.hig_kronometrede_ekran_acik_kalsin_6fb3),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.hig_yalnizca_kronometre_calisirken_b4a8),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = keepScreenOnStopwatch,
                                onCheckedChange = { themePrefs.setKeepScreenOnInStopwatch(it) }
                            )
                        }
                        SettingsCardDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { themePrefs.setAutoHideBottomBar(!autoHideBottomBar) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.hig_alt_bari_otomatik_gizle_2ed2),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.hig_ekrana_dokunulmadiginda_alt_cu_0dac),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = autoHideBottomBar,
                                onCheckedChange = { themePrefs.setAutoHideBottomBar(it) }
                            )
                        }
                        SettingsCardDivider()
                        com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                            icon = Icons.Default.NightlightRound,
                            title = "Saf Siyah (OLED)",
                            subtitle = "Koyu modda tam siyah arka plan ve kademeli yüzeyler",
                            checked = isPureBlackOled,
                            onCheckedChange = { themePrefs.setPureBlackOled(it) }
                        )
                        SettingsCardDivider()
                        com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                            icon = Icons.Default.AutoAwesome,
                            title = "Dokunsal Geri Bildirim",
                            subtitle = "Sayaç ve sekme geçişlerinde hafif titreşim",
                            checked = hapticsEnabled,
                            onCheckedChange = { themePrefs.setHapticsEnabled(it) }
                        )
                        SettingsCardDivider()
                        com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                            icon = Icons.Default.Timer,
                            title = "Odakta Rahatsız Etme",
                            subtitle = "Sayaç çalışırken bildirimleri sessize alır",
                            checked = autoDndInFocus,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val dnd = com.example.sharkmentor.core.timer.DndManager(context)
                                    if (!dnd.isDndPermissionGranted()) {
                                        dnd.requestDndPermission()
                                    }
                                }
                                themePrefs.setAutoDndInFocus(enabled)
                            }
                        )
                        SettingsCardDivider()
                        com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                            icon = Icons.Default.Fullscreen,
                            title = "Odakta Tam Ekran",
                            checked = autoFullscreenOnFocus,
                            onCheckedChange = { mark92UserPrefs.autoFullscreenOnFocus = it }
                        )
                        SettingsCardDivider()
                        com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                            icon = Icons.Default.Schedule,
                            title = "Odakta Canlı Saat",
                            checked = showLiveClock,
                            onCheckedChange = { mark92UserPrefs.showLiveClock = it }
                        )

                    }

                    // 2.5 Sağlık & Ergonomi Klasörü (Göz Koruma + Su + Duruş Hatırlatıcıları)
                    ExpandableSettingsGroupCard(
                        title = "Sağlık & Ergonomi",
                        subtitle = "Göz koruma (mavi ışık filtresi), su ve duruş hatırlatıcıları",
                        initiallyExpanded = false
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NightlightRound,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.hig_goz_koruma_mavi_isik_143f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    BlueLightFilterMode.OFF to "Kapalı",
                                    BlueLightFilterMode.MANUAL_ON to "Açık",
                                    BlueLightFilterMode.LOCATION_SUNSET to "Konum",
                                    BlueLightFilterMode.CUSTOM_TIME to "Saat"
                                ).forEachIndexed { idx, (modeItem, title) ->
                                    SegmentedButton(
                                        selected = blueLightMode == modeItem,
                                        onClick = { themePrefs.setBlueLightMode(modeItem) },
                                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 4)
                                    ) {
                                        Text(title, fontSize = 12.sp, maxLines = 1)
                                    }
                                }
                            }

                            if (blueLightMode != BlueLightFilterMode.OFF) {
                                if (blueLightMode == BlueLightFilterMode.LOCATION_SUNSET) {
                                    Text(
                                        text = stringResource(R.string.hig_f_aktif_aralik_d65a, solarTimes.formatSunset(), solarTimes.formatSunrise()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else if (blueLightMode == BlueLightFilterMode.CUSTOM_TIME) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = sharkHapticClick({
                                                pickMinuteOfDay(blueLightStartMin) { newStart ->
                                                    themePrefs.setBlueLightCustomWindow(newStart, blueLightEndMin)
                                                }
                                            }),
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(SharkScale.RadiusSM),
                                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
                                        ) {
                                            Text(stringResource(R.string.hig_f_baslangic_7ffa, formatMinuteOfDay(blueLightStartMin)), fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = sharkHapticClick({
                                                pickMinuteOfDay(blueLightEndMin) { newEnd ->
                                                    themePrefs.setBlueLightCustomWindow(blueLightStartMin, newEnd)
                                                }
                                            }),
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(SharkScale.RadiusSM),
                                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
                                        ) {
                                            Text(stringResource(R.string.hig_f_bitis_eacb, formatMinuteOfDay(blueLightEndMin)), fontSize = 12.sp)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hig_sicaklik_c964),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = blueLightIntensity,
                                        onValueChange = { themePrefs.setBlueLightIntensity(it) },
                                        valueRange = 0.08f..0.48f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        SettingsCardDivider()
                        SettingRow(
                            icon = Icons.Default.WaterDrop,
                            label = "Su & Duruş Hatırlatıcıları",
                            subtitle = "Su içme, oturma duruşu ve gün değerlendirmesi",
                            onClick = { activeSubPage = "focus_wellness" }
                        )
                        SettingsCardDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelfImprovement,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp),
                            )
                            Text(
                                text = stringResource(R.string.hig_mola_onerileri_c2f6),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = sharkHapticClick({ showBreakSuggestionsInfoDialog = true }),
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Bilgi",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Switch(
                                checked = showBreakInterestSuggestions,
                                onCheckedChange = { mark92UserPrefs.showBreakInterestSuggestions = it },
                            )
                        }
                    }

                    // 3. Üst Bar & Müzik Stüdyosu (Customizable TopBar + Music Player unified!)
                    ExpandableSettingsGroupCard(
                        title = "Üst Bar & Müzik",
                        subtitle = "Üst bar modüllerini sırala, hava durumu/yazılar ve müzik teması",
                        initiallyExpanded = false
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.hig_ust_bar_duzeni_dcce),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(
                                    onClick = sharkHapticClick({
                                        topBarPrefs.resetTopBarLayout()
                                        MusicPlayerHub.setEnabled(context, true)
                                    }),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(stringResource(R.string.hig_varsayilan_605a), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            // Live Top Bar Order Preview Strip
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LazyRow(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    item(key = "preview_fixed_logo") {
                                        Surface(
                                            shape = RoundedCornerShape(SharkScale.RadiusSM),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                        ) {
                                            Text(
                                                text = stringResource(R.string.hig_logo_sabit_a756),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    val visibleOrdered = topBarSettings.moduleOrder.filter { it != TopBarModule.BRANDING && topBarSettings.isModuleVisible(it) }
                                    items(visibleOrdered, key = { "preview_${it.name}" }) { mod ->
                                        Surface(
                                            shape = RoundedCornerShape(SharkScale.RadiusSM),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = mod.label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Per-module visibility & left/right reorder controls (App Logo is permanently fixed)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val editableModules = topBarSettings.moduleOrder.filter { it != TopBarModule.BRANDING }
                                editableModules.forEachIndexed { index, mod ->
                                    val isVisible = topBarSettings.isModuleVisible(mod)
                                    Surface(
                                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = mod.label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                IconButton(
                                                    onClick = sharkHapticClick({ topBarPrefs.moveModule(mod, -1) }),
                                                    enabled = index > 0,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.ArrowBack, contentDescription = "Sola Taşı", modifier = Modifier.size(15.dp))
                                                }
                                                IconButton(
                                                    onClick = sharkHapticClick({ topBarPrefs.moveModule(mod, 1) }),
                                                    enabled = index < editableModules.lastIndex,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.ArrowForward, contentDescription = "Sağa Taşı", modifier = Modifier.size(15.dp))
                                                }
                                                Switch(
                                                    checked = isVisible,
                                                    onCheckedChange = { checked ->
                                                        topBarPrefs.setModuleVisible(mod, checked)
                                                        if (mod == TopBarModule.MUSIC) {
                                                            MusicPlayerHub.setEnabled(context, checked)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            SettingRow(
                                icon = Icons.Default.Tune,
                                label = "Üst Bar Yazıları & Hava Durumu",
                                subtitle = "Şehir, animasyon, özel sözler ve sınav sayacı",
                                onClick = { activeSubPage = "topbar_hub" }
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                            // Media Access + Open Spotify / Open YouTube Music (clear wording!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.hig_medya_kontrol_i_zni_db9f),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (mediaAccessGranted) "Aktif • Çalan şarkı otomatik algılanır" else "Spotify ve YouTube Music kontrolü için gerekli",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (mediaAccessGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!mediaAccessGranted) {
                                    OutlinedButton(
                                        onClick = sharkHapticClick({ MusicPlayerHub.openMediaAccessSettings(context) }),
                                        shape = RoundedCornerShape(SharkScale.RadiusSM),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text(stringResource(R.string.hig_i_zin_ver_b08a), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Aktif",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = sharkHapticClick({
                                        MusicPlayerHub.connectMusicProvider(context, MusicPlayerHub.PKG_SPOTIFY)
                                    }),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                                ) {
                                    Text(stringResource(R.string.hig_spotify_i_ac_2c1f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = sharkHapticClick({
                                        MusicPlayerHub.connectMusicProvider(context, MusicPlayerHub.PKG_YOUTUBE_MUSIC)
                                    }),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                                ) {
                                    Text(stringResource(R.string.hig_youtube_music_i_ac_d4b9), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Text(
                                text = stringResource(R.string.hig_sharkmusic_temasi_6c3d),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(MusicPlayerSkin.entries, key = { it.id }) { skin ->
                                    val isChosen = musicSelectedSkin == skin
                                    Surface(
                                        onClick = { MusicPlayerHub.setSkin(context, skin) },
                                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                                        color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Text(
                                            text = skin.displayTitle,
                                            fontSize = 12.sp,
                                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isChosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Odak Araçları & Kayıtlar (Compact 2x2 Grid)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Odak Araçları & Kayıtlar",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SettingsQuickTile(
                                icon = Icons.Default.SelfImprovement,
                                label = "Zen Odası",
                                onClick = onOpenZenRoom,
                                modifier = Modifier.weight(1f)
                            )
                            SettingsQuickTile(
                                icon = Icons.Default.Block,
                                label = "Uygulama Engelleyici",
                                onClick = onOpenAppBlocker,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SettingsQuickTile(
                                icon = Icons.Default.Analytics,
                                label = "Detaylı Analiz",
                                onClick = onOpenAnalysis,
                                modifier = Modifier.weight(1f)
                            )
                            SettingsQuickTile(
                                icon = Icons.Default.History,
                                label = "Çalışma Geçmişi",
                                onClick = onOpenHistory,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 5. Bulut & Hesap
                    SettingsGroupCard(title = "Bulut & Hesap") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isSyncingNow) {
                                    isSyncingNow = true
                                    coroutineScope.launch {
                                        val restoredTopics = withContext(Dispatchers.IO) {
                                            runCatching { CoachingEngine.flushPendingPresenceIfConnected(context) }
                                            runCatching { com.example.sharkmentor.data.sync.CloudSyncRepository(context).syncAll() }
                                            val topicCount = runCatching {
                                                com.example.sharkmentor.data.sync.TopicCloudSyncManager
                                                    .pullAndMergeFromCloud(context, forceServer = true)
                                            }.getOrDefault(-1)
                                            runCatching {
                                                com.example.sharkmentor.core.coaching.BookCoachingRoleManager.pullFromCloudIfNewer(context)
                                                com.example.sharkmentor.core.coaching.BookCoachingRoleManager.pushToCloudIfSignedIn(context)
                                                com.example.sharkmentor.core.coaching.AiCoachLedgerManager.pullFromCloudIfNewer(context)
                                                com.example.sharkmentor.core.coaching.AiCoachLedgerManager.pushToCloudIfSignedIn(context)
                                            }
                                            runCatching { SyncWorker.enqueueForceFullSync(context) }
                                            topicCount
                                        }
                                        isSyncingNow = false
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val msg = if (restoredTopics >= 0) {
                                            "Senkronizasyon tamamlandı ($restoredTopics konu güncel)."
                                        } else {
                                            "Senkronizasyon başlatıldı."
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (isSyncingNow) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSyncingNow) "Senkronize Ediliyor..." else "Verileri Şimdi Senkronize Et",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.hig_konu_hakimiyeti_ve_hedefleri_7d03),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        SettingsCardDivider()
                        SettingRow(
                            icon = Icons.Default.PersonOff,
                            label = "Engellenen Kullanıcılar",
                            onClick = { showBlockedUsersDialog = true }
                        )
                        SettingsCardDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { executePermanentAccountDeletion(context, onAccountDeleted) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteForever,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = stringResource(R.string.hig_hesabi_kalici_sil_60bc),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            "coaching_support" -> {
                com.example.sharkmentor.ui.coaching.ComprehensiveSupportSettingsScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }

            "focus_experience" -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    com.example.sharkmentor.ui.theme.AppleGroupedCard(palette = currentPalette) {
                        com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                            icon = Icons.Default.Event,
                            title = "Odakta Sıradaki Görev",
                            checked = showHourlyNextActivity,
                            onCheckedChange = { mark92UserPrefs.showHourlyNextActivity = it },
                        )
                        SettingsCardDivider()
                        com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                            icon = Icons.Default.AutoAwesome,
                            title = "Odak Çeyrek Teşvikleri",
                            checked = showFocusQuarterNudges,
                            onCheckedChange = { mark92UserPrefs.showFocusQuarterNudges = it },
                        )
                        SettingsCardDivider()
                        com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow(
                            icon = Icons.Default.WbSunny,
                            title = "Günlük Bülten",
                            checked = showDailyBulletin,
                            onCheckedChange = { mark92UserPrefs.showDailyBulletin = it },
                        )
                    }
                }
            }

            "focus_wellness" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    FocusWellnessSettingsContent(
                        prefs = topBarPrefs,
                        onOpenReflectionTime = { showTimeDialog = true }
                    )
                }
            }

            "topbar_hub" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    TopBarControlHubContent(
                        settings = topBarSettings,
                        onToggleHideBubbles = topBarPrefs::setHideBubbles,
                        onToggleHideTopBarMenu = topBarPrefs::setHideTopBarMenu,
                        onToggleHideDuringFocus = topBarPrefs::setHideDuringFocus,
                        onOpenWeatherSettings = { activeSubPage = "topbar_weather" },
                        onOpenTextSettings = { activeSubPage = "topbar_texts" },
                        onOpenCountdownSettings = { onOpenCountdownSettings() },
                        onToggleInAppSuggestions = topBarPrefs::setInAppSuggestionsEnabled
                    )
                }
            }

            "topbar_weather" -> {
                WeatherSettingsTab(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }

            "topbar_texts" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    TopBarTextSettingsContent(prefs = topBarPrefs)
                }
            }
        }
    }
}


@Composable
private fun ExpandableSettingsGroupCard(
    title: String,
    subtitle: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Surface(
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Daralt" else "Genişlet",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        com.example.sharkmentor.ui.theme.AppleSectionHeader(title = title)
        com.example.sharkmentor.ui.theme.AppleGroupedCard(content = content)
    }
}

@Composable
private fun SettingsCardDivider() {
    com.example.sharkmentor.ui.theme.AppleHairlineDivider(startIndent = 56.dp)
}

@Composable
private fun SettingsQuickTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = com.example.sharkmentor.ui.theme.SharkDesignTokens.activePalette()
    Surface(
        onClick = onClick,
        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.SubCardShape,
        color = com.example.sharkmentor.ui.theme.SharkDesignTokens.groupedSurfaceColor(palette),
        border = com.example.sharkmentor.ui.theme.SharkProThemeAccess.cardBorder(
            palette = palette,
            fallback = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ThemeSelectorSection(
    themeMode: AppThemeMode,
    onThemeModeToggle: (AppThemeMode) -> Unit,
    currentPalette: ThemePalette,
    onSelectPalette: (ThemePalette) -> Unit
) {
    Text(
        stringResource(R.string.hig_tema_modu_669d),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = themeMode == AppThemeMode.SYSTEM,
            onClick = { onThemeModeToggle(AppThemeMode.SYSTEM) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4)
        ) {
            Text(stringResource(R.string.hig_sistem_4aaa), fontSize = 12.sp, maxLines = 1)
        }
        SegmentedButton(
            selected = themeMode == AppThemeMode.DARK,
            onClick = { onThemeModeToggle(AppThemeMode.DARK) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4)
        ) {
            Text(stringResource(R.string.hig_koyu_8cd7), fontSize = 12.sp, maxLines = 1)
        }
        SegmentedButton(
            selected = themeMode == AppThemeMode.LIGHT,
            onClick = { onThemeModeToggle(AppThemeMode.LIGHT) },
            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4)
        ) {
            Text(stringResource(R.string.hig_acik_365f), fontSize = 12.sp, maxLines = 1)
        }
        SegmentedButton(
            selected = themeMode == AppThemeMode.CIRCADIAN,
            onClick = { onThemeModeToggle(AppThemeMode.CIRCADIAN) },
            shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4)
        ) {
            Text(stringResource(R.string.hig_dongu_9dad), fontSize = 12.sp, maxLines = 1)
        }
    }

    val proCtx = LocalContext.current
    val unlimitedCodeActive = remember(proCtx) {
        com.example.sharkmentor.ui.theme.SharkProThemeAccess.isUnlimitedCodeActive(proCtx)
    }
    val signaturePalettes = com.example.sharkmentor.ui.theme.SharkProThemeAccess.signaturePalettes
    val flatAccentVariants = remember {
        ThemePalette.entries.filter {
            it !in signaturePalettes && (it != ThemePalette.GALATASARAY || SpecialMemberConfig.isEmreBey())
        }
    }

    Text(
        stringResource(R.string.hig_i_mza_temalar_47b9),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        signaturePalettes.chunked(2).forEach { rowPalettes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowPalettes.forEach { palette ->
                    val isSelected = currentPalette == palette
                    val isPaper = palette == ThemePalette.PAPER
                    val titleFg = if (isPaper) Color(0xFF231F1A) else Color(0xFFF6F8FA)
                    val subtitleFg = if (isPaper) Color(0xFF5A5246) else Color.White.copy(alpha = 0.72f)
                    val bgRes = com.example.sharkmentor.ui.theme.ThemeSurfaceTexture.backgroundTextureRes(palette)
                    val btnRes = com.example.sharkmentor.ui.theme.ThemeSurfaceTexture.buttonTextureRes(palette)
                    val accentBorder = if (isSelected) {
                        Color(palette.primaryHex)
                    } else {
                        com.example.sharkmentor.ui.theme.SharkProThemeAccess
                            .bottomBarBorderColor(palette, MaterialTheme.colorScheme.outlineVariant)
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(132.dp)
                            .clickable { onSelectPalette(palette) },
                        shape = RoundedCornerShape(SharkScale.RadiusLG),
                        colors = CardDefaults.cardColors(containerColor = Color(palette.bgHex)),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, accentBorder),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (bgRes != null) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(id = bgRes),
                                    contentDescription = null,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    com.example.sharkmentor.ui.theme.SharkThemeLogoEmblem(
                                        palette = palette,
                                        size = 34.dp,
                                        cornerRadius = 10.dp,
                                    )
                                    com.example.sharkmentor.ui.theme.ProThemeBadge(
                                        isUnlockedViaCode = unlimitedCodeActive,
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = com.example.sharkmentor.ui.theme.SharkProThemeAccess.displayTitle(palette),
                                        color = titleFg,
                                        fontFamily = com.example.sharkmentor.ui.theme.SharkProThemeAccess.headingFontFamily(palette),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = com.example.sharkmentor.ui.theme.SharkProThemeAccess.subtitleTag(palette),
                                        color = subtitleFg,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                // Miniature preview of the theme's bespoke button surface
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(palette.bgHex)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (btnRes != null) {
                                        androidx.compose.foundation.Image(
                                            painter = androidx.compose.ui.res.painterResource(id = btnRes),
                                            contentDescription = null,
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    Text(
                                        text = if (isSelected) "Aktif Tema" else "Önizle & Seç",
                                        color = com.example.sharkmentor.ui.theme.SharkProThemeAccess
                                            .signatureButtonContentColor(palette, Color.White),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Text(
        stringResource(R.string.hig_duz_renk_tonlari_0958),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        flatAccentVariants.forEach { variant ->
            val active = currentPalette == variant
            Surface(
                onClick = { onSelectPalette(variant) },
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                color = Color(variant.bgHex),
                border = BorderStroke(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) Color(variant.primaryHex) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(Color(variant.primaryHex), CircleShape)
                    )
                    Text(
                        text = variant.title,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherSettingsTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val weatherRepository = remember { WeatherRepository.getInstance(context) }
    val weatherSettings by weatherRepository.settings.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<GeocodingResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        coroutineScope.launch { weatherRepository.refreshWeather(force = true) }
    }
    Column(
        modifier = modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.hig_otomatik_konum_55a5), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Switch(
                    checked = weatherSettings.autoLocation,
                    onCheckedChange = { enabled ->
                        weatherRepository.setAutoLocation(enabled)
                        if (enabled &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
                        ) {
                            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                        } else {
                            coroutineScope.launch { weatherRepository.refreshWeather(force = true) }
                        }
                    }
                )
            }
        }
        if (!weatherSettings.autoLocation) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(stringResource(R.string.hig_manuel_yerlesim_secimi_c921), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.hig_f_secili_08f5, weatherSettings.manualCity, weatherSettings.manualCountry), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text(stringResource(R.string.hig_sehir_ara_0144)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = sharkHapticClick({
                                if (searchQuery.isNotBlank()) {
                                    coroutineScope.launch {
                                        isSearching = true
                                        searchResults = weatherRepository.searchLocations(searchQuery.trim())
                                        isSearching = false
                                    }
                                }
                            }),
                            enabled = !isSearching
                        ) {
                            Text(stringResource(R.string.hig_ara_43d4))
                        }
                    }
                    searchResults.forEach { res ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    weatherRepository.setManualLocation(res.name, res.country, res.latitude, res.longitude)
                                    coroutineScope.launch { weatherRepository.refreshWeather(force = true) }
                                    searchResults = emptyList()
                                },
                            shape = RoundedCornerShape(SharkScale.RadiusSM),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            val label = if (res.admin1.isNotBlank()) "${res.name}, ${res.admin1}, ${res.country}" else "${res.name}, ${res.country}"
                            Text(text = label, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.hig_sicaklik_birimi_28c5), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !weatherSettings.useFahrenheit,
                        onClick = { weatherRepository.setUseFahrenheit(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) { Text(stringResource(R.string.hig_santigrat_c_a613), fontSize = 12.sp) }
                    SegmentedButton(
                        selected = weatherSettings.useFahrenheit,
                        onClick = { weatherRepository.setUseFahrenheit(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) { Text(stringResource(R.string.hig_fahrenhayt_f_4769), fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    com.example.sharkmentor.ui.theme.AppleSettingsNavRow(
        icon = icon,
        title = label,
        subtitle = subtitle,
        onClick = onClick,
    )
}

fun executePermanentAccountDeletion(context: Context, onComplete: () -> Unit) {
    val auth = GoogleServicesHelper.getFirebaseAuth(context)
    val user = GoogleServicesHelper.getCurrentUser(auth, context) ?: return
    val uid = user.uid
    val db = GoogleServicesHelper.getFirebaseFirestore(context)

    AlertDialog.Builder(context)
        .setTitle("Hesabı Kalıcı Sil")
        .setMessage("Tüm verileriniz kalıcı olarak silinecektir.")
        .setPositiveButton("Kalıcı Sil") { _, _ ->
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    SharkMentorDatabase.getDatabase(context).clearAllTables()
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                try {
                    db?.collection("students")?.document(uid)?.delete()?.await()
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                withContext(Dispatchers.Main) {
                    user.delete()
                        .addOnSuccessListener {
                            auth?.signOut()
                            com.example.sharkmentor.core.util.AvatarHelper.clearLocalAvatar(context)
                            com.example.sharkmentor.data.local.preferences.UserPreferences.getInstance(context).clearSessionProfile()
                            com.example.sharkmentor.data.repository.StreakRepository(context).clearLocalForLogout()
                            com.example.sharkmentor.data.repository.CountdownRepository.getInstance(context).clearLocalForLogout()
                            com.example.sharkmentor.core.util.SessionManager.setLinkedToInstitution(context, false)
                            com.example.sharkmentor.core.util.SessionManager.setUserMode(context, "study")
                            Toast.makeText(context, "Hesap silindi", Toast.LENGTH_SHORT).show()
                            onComplete()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(
                                context,
                                "Tekrar giriş yapın: ${e.localizedMessage}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }
        }
        .setNegativeButton("İptal", null)
        .show()
}

@Composable
fun AppIconItem(
    previewRes: Int,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f))
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = previewRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(SharkScale.RadiusMD))
            )
        }
    }
}

@Composable
fun AppIconSelectorSection(snackbarHostState: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedIcon by AppIconManager.activeIconFlow.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { AppIconManager.getActiveIcon(context) }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(SharkAppIcon.entries, key = { it.name }) { item ->
            val isSelected = selectedIcon == item

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppIconItem(
                    previewRes = item.previewDrawableRes,
                    contentDescription = item.title,
                    isSelected = isSelected,
                    onClick = {
                        if (selectedIcon != item) {
                            AppIconManager.setActiveIcon(context, item)
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("Simge ve açılış ekranı güncellendi. Ana ekran simgesi çıkışta uygulanacak.")
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

