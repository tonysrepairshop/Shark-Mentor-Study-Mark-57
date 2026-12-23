package com.example.sharkmentor.ui.screens.costudy

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkSemantic
import com.example.sharkmentor.ui.theme.SharkScale
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.audio.MusicPlayerHub
import com.example.sharkmentor.core.audio.ZenAudioManager
import com.example.sharkmentor.core.audio.ZenSound
import com.example.sharkmentor.core.costudy.CoStudyMusicInfo
import com.example.sharkmentor.core.costudy.CoStudyParticipant
import com.example.sharkmentor.core.costudy.CoStudyPomodoroPreset
import com.example.sharkmentor.core.costudy.CoStudyReaction
import com.example.sharkmentor.core.costudy.CoStudyRoomManager
import com.example.sharkmentor.core.costudy.CoStudyRoomState
import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.core.util.SessionManager
import com.example.sharkmentor.core.util.SharkAvatar
import com.example.sharkmentor.data.focus.FocusSessionManager
import com.example.sharkmentor.ui.viewmodel.LeagueEntry
import com.example.sharkmentor.ui.viewmodel.StudyGroupSummary
import kotlinx.coroutines.delay

private val QUICK_SUBJECTS = listOf(
    "Matematik",
    "Geometri",
    "Fizik",
    "Kimya",
    "Biyoloji",
    "Türkçe",
    "Edebiyat",
    "Tarih",
    "Coğrafya",
    "İngilizce",
    "Deneme Sınavı",
    "Paragraf"
)

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CoStudyRoomScreen(
    initialRoomCode: String? = null,
    initialRoomName: String? = null,
    joinedGroups: List<StudyGroupSummary> = emptyList(),
    invitableFriends: List<LeagueEntry> = emptyList(),
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val roomState by CoStudyRoomManager.roomState.collectAsStateWithLifecycle()
    val shareMyMusic by CoStudyRoomManager.shareMyMusicEnabled.collectAsStateWithLifecycle()
    val keepScreenOn by CoStudyRoomManager.keepScreenOnEnabled.collectAsStateWithLifecycle()
    val selectedSubject by CoStudyRoomManager.selectedSubject.collectAsStateWithLifecycle()

    val timerState by FocusTimerService.timerStateFlow.collectAsStateWithLifecycle()
    val musicPlayback by MusicPlayerHub.playbackState.collectAsStateWithLifecycle()
    val currentZenSound by ZenAudioManager.currentSound.collectAsStateWithLifecycle()
    val isZenPlaying by ZenAudioManager.isPlaying.collectAsStateWithLifecycle()
    val myUid = remember { GoogleServicesHelper.getCurrentUser(context = context)?.uid.orEmpty() }

    var showSubjectPicker by remember { mutableStateOf(false) }
    var startTimerAfterSubjectPick by remember { mutableStateOf(false) }
    var showZenSheet by remember { mutableStateOf(false) }
    var showInviteFriendSheet by remember { mutableStateOf(false) }

    // Ensure preferences + MusicPlayerHub are ready
    LaunchedEffect(Unit) {
        CoStudyRoomManager.ensurePrefsLoaded(context)
        MusicPlayerHub.ensureInitialized(context)
        MusicPlayerHub.refreshPermissionsAndSessions(context)
        if (!initialRoomCode.isNullOrBlank()) {
            CoStudyRoomManager.joinRoom(
                context = context,
                rawCode = initialRoomCode,
                roomNameHint = initialRoomName.orEmpty(),
                createIfMissing = true
            )
        }
    }

    // Keep screen on ONLY while inside an active room and toggle is enabled
    DisposableEffect(roomState.isJoined, keepScreenOn) {
        val window = context.findActivity()?.window
        val applyFlag = roomState.isJoined && keepScreenOn
        if (applyFlag) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Always detach room Firestore listeners when leaving screen (Mark 86 zero background read guarantee)
    DisposableEffect(Unit) {
        onDispose {
            CoStudyRoomManager.leaveRoom(context)
        }
    }

    // Toast feedback for room status/errors
    LaunchedEffect(roomState.statusMessage, roomState.errorMessage) {
        val msg = roomState.statusMessage ?: roomState.errorMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            CoStudyRoomManager.clearStatusMessage()
        }
    }

    // Sync desk presence immediately on focus phase / subject changes
    LaunchedEffect(
        roomState.isJoined,
        timerState.timerPhase,
        timerState.currentMode,
        timerState.activeSubject,
        selectedSubject,
        shareMyMusic
    ) {
        if (roomState.isJoined) {
            CoStudyRoomManager.syncMyDeskPresence(context, isUrgentStateChange = true)
        }
    }

    // Sync music updates with Mark 86 15-second debounce + trailing flush so rapid track skips settle on final song
    LaunchedEffect(
        roomState.isJoined,
        musicPlayback.isPlaying,
        musicPlayback.title,
        musicPlayback.artist,
        musicPlayback.sourceLabel,
        currentZenSound,
        isZenPlaying,
        shareMyMusic
    ) {
        if (roomState.isJoined) {
            val waitMs = CoStudyRoomManager.remainingMusicThrottleMs()
            if (waitMs > 0L) {
                delay(waitMs + 250L)
            }
            CoStudyRoomManager.syncMyDeskPresence(context, isUrgentStateChange = false)
        }
    }

    // 1-second purely local clock ticker (0 Firestore writes!)
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(roomState.isJoined) {
        while (roomState.isJoined) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    fun startLocalFocusTimer(chosenSubject: String) {
        val clean = chosenSubject.trim().ifBlank { "Genel" }
        CoStudyRoomManager.setSelectedSubject(context, clean)
        val roomPreset = roomState.pomodoroPreset
        val usePomodoro = roomPreset != CoStudyPomodoroPreset.FREE && roomPreset.focusMinutes > 0
        val mode = if (usePomodoro) TimerMode.POMODORO else TimerMode.STOPWATCH
        val pomoMin = if (usePomodoro) roomPreset.focusMinutes else timerState.customPomodoroDurationMinutes
        val breakMin = if (usePomodoro) roomPreset.breakMinutes else timerState.breakDurationMinutes

        val intent = Intent(context, FocusTimerService::class.java).apply {
            action = FocusTimerService.ACTION_START
            putExtra(FocusTimerService.EXTRA_MODE, mode.name)
            putExtra(FocusTimerService.EXTRA_POMODORO_MINUTES, pomoMin)
            putExtra(FocusTimerService.EXTRA_BREAK_MINUTES, breakMin)
            putExtra(FocusTimerService.EXTRA_SUBJECT, clean)
        }
        val ok = runCatching { context.startForegroundService(intent) }.isSuccess
        if (ok) {
            FocusSessionManager(context).startSession(
                durationMinutes = if (usePomodoro) pomoMin else 60,
                subject = clean
            )
            SessionManager.setTimerRunning(true)
            Toast.makeText(context, "$clean için odak başlatıldı", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendTimerAction(action: String) {
        runCatching {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
            if (action == FocusTimerService.ACTION_STOP) {
                FocusSessionManager(context).endSession()
                SessionManager.setTimerRunning(false)
            }
        }
    }

    val activeReaction = remember(roomState.lastReactionAtMillis, roomState.lastReactionId, nowMillis) {
        roomState.activeReaction(nowMillis)
    }

    Scaffold(
        containerColor = com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor(),
        topBar = {
            TopAppBar(
                expandedHeight = 56.dp,
                colors = com.example.sharkmentor.ui.theme.SharkDesignTokens.topBarColors(),
                title = {
                    if (roomState.isJoined) {
                        Column {
                            Text(
                                text = roomState.roomName.ifBlank { "Birlikte Çalış Odası" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val focusingCount = roomState.participants.count { it.isFocusing }
                            Text(
                                text = stringResource(R.string.hig_f_kod_masada_odakta_5f7b, roomState.roomCode, roomState.participants.size, focusingCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Column {
                            Text(
                                text = stringResource(R.string.hig_birlikte_calis_odasi_69a5),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Sessiz ortak odak masası • Ders & Müzik canlı",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = sharkHapticClick({
                        if (roomState.isJoined) {
                            CoStudyRoomManager.leaveRoom(context)
                        }
                        onBackClick()
                    })) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (roomState.isJoined) {
                        IconButton(onClick = sharkHapticClick({
                            clipboard.setText(AnnotatedString(roomState.roomCode))
                            Toast.makeText(context, "Oda kodu kopyalandı: ${roomState.roomCode}", Toast.LENGTH_SHORT).show()
                        })) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Kodu Kopyala")
                        }
                        IconButton(onClick = sharkHapticClick({
                            val shareText = "Shark Mentor Birlikte Çalış Odası'na katıl!\nOda: ${roomState.roomName}\nKod: ${roomState.roomCode}"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Oda Kodunu Paylaş"))
                        })) {
                            Icon(Icons.Default.Share, contentDescription = "Paylaş")
                        }
                        IconButton(onClick = sharkHapticClick({
                            val next = !keepScreenOn
                            CoStudyRoomManager.setKeepScreenOn(context, next)
                            Toast.makeText(
                                context,
                                if (next) "Ekran açık kalacak" else "Ekran otomatik kapanabilir",
                                Toast.LENGTH_SHORT
                            ).show()
                        })) {
                            Icon(
                                imageVector = Icons.Default.LightMode,
                                contentDescription = "Ekranı Açık Tut",
                                tint = if (keepScreenOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!roomState.isJoined) {
                CoStudyLobbyView(
                    joinedGroups = joinedGroups,
                    lastRoomHint = remember { CoStudyRoomManager.getLastRoomHint(context) },
                    onCreateRoom = { customName ->
                        val code = CoStudyRoomManager.generateRoomCode()
                        CoStudyRoomManager.joinRoom(
                            context = context,
                            rawCode = code,
                            roomNameHint = customName.ifBlank { "Odak Odası $code" },
                            createIfMissing = true
                        )
                    },
                    onJoinRoom = { code, name ->
                        CoStudyRoomManager.joinRoom(
                            context = context,
                            rawCode = code,
                            roomNameHint = name,
                            createIfMissing = true
                        )
                    }
                )
            } else {
                val myCurrentMusic = remember(musicPlayback, currentZenSound, isZenPlaying, shareMyMusic) {
                    CoStudyRoomManager.buildMusicInfoFromHub(
                        playback = musicPlayback,
                        zenSound = currentZenSound,
                        zenPlaying = isZenPlaying,
                        shareEnabled = shareMyMusic
                    )
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Shared Pomodoro Control Banner
                        item {
                            SharedPomodoroBanner(
                                roomState = roomState,
                                nowMillis = nowMillis,
                                onSelectPreset = { preset ->
                                    CoStudyRoomManager.applySharedPomodoroPreset(
                                        context = context,
                                        preset = preset,
                                        startImmediately = preset != CoStudyPomodoroPreset.FREE,
                                        isBreakPhase = false
                                    )
                                },
                                onStartBreak = {
                                    CoStudyRoomManager.applySharedPomodoroPreset(
                                        context = context,
                                        preset = roomState.pomodoroPreset,
                                        startImmediately = true,
                                        isBreakPhase = true
                                    )
                                },
                                onResetFree = {
                                    CoStudyRoomManager.applySharedPomodoroPreset(
                                        context = context,
                                        preset = CoStudyPomodoroPreset.FREE,
                                        startImmediately = false
                                    )
                                }
                            )
                        }

                        // 2. My Own Desk Controls (Subject + Timer + Music Share + Zen Audio)
                        item {
                            MyDeskControlCard(
                                selectedSubject = if (timerState.timerPhase != TimerPhase.IDLE &&
                                    timerState.activeSubject.isNotBlank() &&
                                    timerState.activeSubject != "Genel"
                                ) timerState.activeSubject else selectedSubject,
                                timerPhase = timerState.timerPhase,
                                elapsedMillis = timerState.timeElapsedMillis,
                                shareMyMusic = shareMyMusic,
                                myMusic = myCurrentMusic,
                                currentZenSound = currentZenSound,
                                isZenPlaying = isZenPlaying,
                                onEditSubject = {
                                    startTimerAfterSubjectPick = false
                                    showSubjectPicker = true
                                },
                                onStartTimer = {
                                    startTimerAfterSubjectPick = true
                                    showSubjectPicker = true
                                },
                                onPauseTimer = { sendTimerAction(FocusTimerService.ACTION_PAUSE) },
                                onResumeTimer = { sendTimerAction(FocusTimerService.ACTION_RESUME) },
                                onStopTimer = { sendTimerAction(FocusTimerService.ACTION_STOP) },
                                onToggleShareMusic = { CoStudyRoomManager.setShareMyMusic(context, !shareMyMusic) },
                                onOpenZenAudio = { showZenSheet = true },
                                onOpenInviteFriends = { showInviteFriendSheet = true }
                            )
                        }

                        // 3. Active Desks Header
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.hig_f_masadaki_arkadaslar_d7ac, roomState.participants.size),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (roomState.isConnecting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }

                        // 4. Participant Desk Cards (2-column pairs)
                        if (roomState.participants.isEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(SharkScale.RadiusLG),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hig_masaya_baglaniliyor_oda_kodunu_5954),
                                        modifier = Modifier.padding(16.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            val pairs = roomState.participants.chunked(2)
                            items(pairs, key = { row -> row.joinToString("_") { it.uid } }) { rowParticipants ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowParticipants.forEach { participant ->
                                        ParticipantDeskCard(
                                            participant = participant,
                                            isSelf = participant.uid == myUid,
                                            nowMillis = nowMillis,
                                            onMusicClick = { music ->
                                                val feedback = CoStudyRoomManager.openOrMatchFriendMusic(context, music)
                                                Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowParticipants.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        item { Spacer(Modifier.height(12.dp)) }
                    }

                    // 5. Silent Reactions Bottom Bar (Zero chat clutter)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.hig_sessiz_tepki_gonder_0bcc),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(CoStudyReaction.entries, key = { it.id }) { reaction ->
                                    SuggestionChip(
                                        onClick = { CoStudyRoomManager.sendReaction(context, reaction) },
                                        label = {
                                            Text(
                                                text = "${reaction.emoji} ${reaction.label}",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp
                                            )
                                        },
                                        shape = RoundedCornerShape(SharkScale.RadiusXL)
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Ephemeral Reaction Toast Pill
                AnimatedVisibility(
                    visible = activeReaction != null,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 }),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 92.dp)
                ) {
                    activeReaction?.let { (emoji, label, fromName) ->
                        Surface(
                            shape = RoundedCornerShape(SharkScale.RadiusXXL),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = emoji, fontSize = 18.sp)
                                Text(
                                    text = "$fromName: $label",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Subject Picker Dialog (used before starting focus OR when switching subjects mid-room)
    if (showSubjectPicker) {
        CoStudySubjectPickerDialog(
            initialSubject = selectedSubject,
            confirmLabel = if (startTimerAfterSubjectPick) "Odaklanmaya Başla" else "Dersi Kaydet",
            onDismiss = { showSubjectPicker = false },
            onConfirm = { picked ->
                showSubjectPicker = false
                if (startTimerAfterSubjectPick) {
                    startLocalFocusTimer(picked)
                } else {
                    CoStudyRoomManager.setSelectedSubject(context, picked)
                }
            }
        )
    }

    // Quick Zen Ambient Sound Picker
    if (showZenSheet) {
        ModalBottomSheet(onDismissRequest = { showZenSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.hig_oda_ortam_sesi_shark_4b29),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = stringResource(R.string.hig_sectigin_ortam_sesi_diger_c571),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZenSound.entries.forEach { sound ->
                        val active = (sound == ZenSound.NONE && !isZenPlaying) ||
                            (isZenPlaying && currentZenSound == sound)
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (sound == ZenSound.NONE) {
                                    ZenAudioManager.stopSound(context)
                                } else {
                                    ZenAudioManager.playSound(context, sound)
                                }
                                showZenSheet = false
                            },
                            label = { Text(sound.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Invite Friends Sheet
    if (showInviteFriendSheet) {
        ModalBottomSheet(onDismissRequest = { showInviteFriendSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.hig_arkadasini_odaya_cagir_e041),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = stringResource(R.string.hig_f_oda_kodu_314c, roomState.roomCode),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                val peers = remember(invitableFriends, myUid) {
                    invitableFriends.filter { it.studentId.isNotBlank() && it.studentId != myUid }
                }
                if (peers.isEmpty()) {
                    Text(
                        text = stringResource(R.string.hig_f_henuz_arkadas_listen_bos_b8b5, roomState.roomCode),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(peers, key = { it.studentId }) { peer ->
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SharkAvatar(
                                        avatarBase64 = peer.avatarBase64,
                                        avatarPresetId = peer.avatarPresetId,
                                        displayName = peer.displayName,
                                        size = 36.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = peer.displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (peer.isStudyingNow) "Şu an odakta" else "Davet bekliyor",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = sharkHapticClick({
                                            CoStudyRoomManager.inviteFriendToCurrentRoom(
                                                context = context,
                                                targetUid = peer.studentId,
                                                targetName = peer.displayName
                                            )
                                        }),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(stringResource(R.string.hig_cagir_a498), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CoStudyLobbyView(
    joinedGroups: List<StudyGroupSummary>,
    lastRoomHint: Pair<String, String>?,
    onCreateRoom: (String) -> Unit,
    onJoinRoom: (String, String) -> Unit
) {
    var joinCode by remember { mutableStateOf("") }
    var newRoomName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(SharkScale.RadiusXL),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF0A2540),
                                    Color(0xFF123B6D),
                                    Color(0xFF0F766E)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.hig_sessiz_birlikte_calis_odasi_0a88),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = stringResource(R.string.hig_kamerasiz_sade_ortak_masa_2b76),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // Quick Reconnect Last Room
        if (lastRoomHint != null) {
            item {
                OutlinedCard(
                    onClick = { onJoinRoom(lastRoomHint.first, lastRoomHint.second) },
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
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
                                text = stringResource(R.string.hig_son_girdigin_oda_3027),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${lastRoomHint.second} • ${lastRoomHint.first}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Text(
                            text = stringResource(R.string.hig_tekrar_gir_42e8),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Join Existing Room by Code
        item {
            Card(
                shape = RoundedCornerShape(SharkScale.RadiusLG),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hig_oda_koduyla_katil_5519),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = CoStudyRoomManager.normalizeRoomCode(it) },
                            placeholder = { Text(stringResource(R.string.hig_orn_shk482_f4cb)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = sharkHapticClick({ onJoinRoom(joinCode, "") }),
                            enabled = joinCode.length >= 4,
                            shape = RoundedCornerShape(SharkScale.RadiusMD)
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.hig_katil_020d), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Create New Private / Friend Room
        item {
            Card(
                shape = RoundedCornerShape(SharkScale.RadiusLG),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hig_yeni_ozel_oda_kur_e8ae),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    OutlinedTextField(
                        value = newRoomName,
                        onValueChange = { newRoomName = it.take(48) },
                        placeholder = { Text(stringResource(R.string.hig_oda_adi_orn_gece_6b81)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = sharkHapticClick({ onCreateRoom(newRoomName) }),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(SharkScale.RadiusMD)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.hig_6_haneli_kodla_oda_6471), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Study Groups Quick Rooms
        if (joinedGroups.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.hig_calisma_gruplarinin_odalari_b4d4),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            items(joinedGroups, key = { it.inviteCode }) { group ->
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJoinRoom(group.inviteCode, "${group.name} Masası") }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.hig_f_grup_kodu_uye_d7be, group.inviteCode, group.memberCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = sharkHapticClick({ onJoinRoom(group.inviteCode, "${group.name} Masası") }),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(stringResource(R.string.hig_masaya_gir_db8e), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedPomodoroBanner(
    roomState: CoStudyRoomState,
    nowMillis: Long,
    onSelectPreset: (CoStudyPomodoroPreset) -> Unit,
    onStartBreak: () -> Unit,
    onResetFree: () -> Unit
) {
    val remainingSec = roomState.remainingSharedPomodoroSec(nowMillis)
    val isSharedRunning = roomState.pomodoroPhase != "IDLE" && remainingSec > 0L
    val isBreak = roomState.pomodoroPhase == "BREAK"

    Card(
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        colors = CardDefaults.cardColors(
            containerColor = if (isBreak) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = when {
                                isSharedRunning && isBreak -> "Ortak Mola Zamanı"
                                isSharedRunning -> "Ortak Pomodoro (${roomState.pomodoroPreset.label})"
                                else -> "Ortak Oda Zamanlayıcısı"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (isSharedRunning) "Tüm oda aynı anda ilerliyor" else "Serbest çalışabilir veya ortak tempo başlatabilirsin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isSharedRunning) {
                    Surface(
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = CoStudyRoomManager.formatClockSeconds(remainingSec),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CoStudyPomodoroPreset.entries, key = { it.id }) { preset ->
                    FilterChip(
                        selected = roomState.pomodoroPreset == preset && (preset == CoStudyPomodoroPreset.FREE || isSharedRunning),
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    )
                }
                if (roomState.pomodoroPreset != CoStudyPomodoroPreset.FREE) {
                    item {
                        AssistChip(
                            onClick = if (isBreak) onResetFree else onStartBreak,
                            label = {
                                Text(
                                    text = if (isBreak) "Bitir" else "Mola Başlat",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyDeskControlCard(
    selectedSubject: String,
    timerPhase: TimerPhase,
    elapsedMillis: Long,
    shareMyMusic: Boolean,
    myMusic: CoStudyMusicInfo,
    currentZenSound: ZenSound,
    isZenPlaying: Boolean,
    onEditSubject: () -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onToggleShareMusic: () -> Unit,
    onOpenZenAudio: () -> Unit,
    onOpenInviteFriends: () -> Unit
) {
    val isRunning = timerPhase == TimerPhase.FOCUSING
    val isPaused = timerPhase == TimerPhase.PAUSED

    Card(
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(SharkScale.RadiusMD))
                        .clickable { onEditSubject() }
                        .padding(vertical = 4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "📘 $selectedSubject",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Ders Değiştir",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = CoStudyRoomManager.formatClockSeconds(elapsedMillis / 1000L),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isRunning) SharkSemantic.success else MaterialTheme.colorScheme.onSurface
                )
            }

            // Timer Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    isRunning -> {
                        OutlinedButton(
                            onClick = onPauseTimer,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(SharkScale.RadiusMD)
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.hig_duraklat_2616), fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onStopTimer,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bitir & Kaydet", fontWeight = FontWeight.Bold)
                        }
                    }
                    isPaused -> {
                        Button(
                            onClick = onResumeTimer,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(SharkScale.RadiusMD)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.hig_devam_et_a5fc), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onStopTimer,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(SharkScale.RadiusMD)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.hig_kaydet_a927), fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onStartTimer,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(SharkScale.RadiusMD)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ders Seç & Başlat", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Music Visibility + Zen Ambient + Invite Friends strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = shareMyMusic,
                        onClick = onToggleShareMusic,
                        leadingIcon = {
                            Icon(
                                imageVector = if (shareMyMusic) Icons.Default.MusicNote else Icons.Default.MusicOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (shareMyMusic) "Müziğimi Göster: Açık" else "Müziğimi Gizle",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenZenAudio,
                        leadingIcon = {
                            Icon(Icons.Default.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = if (isZenPlaying && currentZenSound != ZenSound.NONE) {
                                    "Ses: ${currentZenSound.displayName}"
                                } else {
                                    "Ortam Sesi"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenInviteFriends,
                        leadingIcon = {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(stringResource(R.string.hig_arkadas_cagir_69a3), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    )
                }
            }

            if (shareMyMusic && myMusic.isVisible) {
                Text(
                    text = stringResource(R.string.hig_f_masada_paylasilan_muzik_cee3, myMusic.displayLine(), myMusic.sourceLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ParticipantDeskCard(
    participant: CoStudyParticipant,
    isSelf: Boolean,
    nowMillis: Long,
    onMusicClick: (CoStudyMusicInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val liveSec = participant.liveElapsedSeconds(nowMillis)
    val accentGreen = SharkSemantic.success
    val cardBorder = if (participant.isFocusing) {
        accentGreen.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, cardBorder),
        tonalElevation = if (participant.isFocusing) 3.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Avatar + Name + Live Dot
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    SharkAvatar(
                        avatarBase64 = participant.avatarBase64,
                        avatarPresetId = participant.avatarPresetId,
                        displayName = participant.displayName,
                        size = 38.dp
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(if (participant.isFocusing) accentGreen else SharkSemantic.slate400)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSelf) "${participant.displayName} (Sen)" else participant.displayName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = participant.timerModeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (participant.isFocusing) accentGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Active Subject Badge + Live Clock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusSM),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "📘 ${participant.subject}",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (liveSec > 0L) CoStudyRoomManager.formatClockSeconds(liveSec) else "00:00",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (participant.isFocusing) accentGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Discord-style Live Music Pill (Tap to open / match friend's ambient sound!)
            if (participant.showMusic && participant.music.isVisible) {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = Color(0xFF1DB954).copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, Color(0xFF1DB954).copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMusicClick(participant.music) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color(0xFF1DB954),
                            modifier = Modifier.size(14.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = participant.music.displayLine(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${participant.music.sourceLabel.ifBlank { "Müzik" }} • Eşlik et",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = Color(0xFF1DB954),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoStudySubjectPickerDialog(
    initialSubject: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var customSubject by remember { mutableStateOf(initialSubject) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Ne Çalışıyorsun?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.hig_sectigin_ders_masadaki_arkadas_e61c),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = customSubject,
                    onValueChange = { customSubject = it.take(40) },
                    label = { Text(stringResource(R.string.hig_ders_konu_e84b)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_SUBJECTS.forEach { subj ->
                        FilterChip(
                            selected = customSubject.equals(subj, ignoreCase = true),
                            onClick = { customSubject = subj },
                            label = { Text(subj, fontSize = 12.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = sharkHapticClick({ onConfirm(customSubject.trim().ifBlank { "Genel" }) }),
                shape = RoundedCornerShape(SharkScale.RadiusMD)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.hig_vazgec_bf81))
            }
        }
    )
}
