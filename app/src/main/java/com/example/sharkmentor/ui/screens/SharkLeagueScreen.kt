package com.example.sharkmentor.ui.screens

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import android.content.Intent
import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.material3.IconButton
import com.example.sharkmentor.ui.theme.AppleHairlineDivider
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import com.example.sharkmentor.ui.theme.SharkProThemeAccess
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharkmentor.core.badges.BadgeTier
import com.example.sharkmentor.core.badges.SharkBadgeCatalog
import com.example.sharkmentor.core.badges.SharkBadgeChip
import com.example.sharkmentor.core.badges.SharkBadgeDef
import com.example.sharkmentor.core.badges.SharkBadgeShowcaseRow
import com.example.sharkmentor.core.league.LeagueBellCurveStats
import com.example.sharkmentor.core.league.LeagueRankZone
import com.example.sharkmentor.core.league.SharkLeagueRules
import com.example.sharkmentor.core.util.SharkAvatar
import com.example.sharkmentor.core.util.SharkVisualKit
import com.example.sharkmentor.ui.screens.costudy.CoStudyRoomScreen
import com.example.sharkmentor.ui.screens.leaguechat.BadgeShowcaseSelectorSheet
import com.example.sharkmentor.ui.screens.leaguechat.BadgeTierDetailDialog
import com.example.sharkmentor.ui.screens.leaguechat.LeagueChatDestination
import com.example.sharkmentor.ui.screens.leaguechat.LeagueChatScreen
import com.example.sharkmentor.ui.screens.leaguechat.LeagueMemberProfileSheet
import com.example.sharkmentor.ui.screens.sharecard.WeeklySharkCardSheet
import com.example.sharkmentor.ui.viewmodel.IncomingStudyInvite
import com.example.sharkmentor.ui.viewmodel.LeagueEntry
import com.example.sharkmentor.ui.viewmodel.LeagueTab
import com.example.sharkmentor.ui.viewmodel.QuestionCardUi
import com.example.sharkmentor.ui.viewmodel.SharkLeagueUiState
import com.example.sharkmentor.ui.viewmodel.SharkLeagueViewModel
import com.example.sharkmentor.ui.viewmodel.SharkTier
import com.example.sharkmentor.ui.viewmodel.StudyGroupSummary
import com.example.sharkmentor.ui.viewmodel.nextThreshold
import com.example.sharkmentor.ui.viewmodel.previousThreshold
import com.google.firebase.auth.FirebaseAuth

private val PODIUM_GOLD_COLOR = Color(0xFFD97706)
private val PODIUM_SILVER_COLOR = Color(0xFF64748B)
private val PODIUM_BRONZE_COLOR = Color(0xFFB45309)

@Composable
private fun SharkTier.themeAwareAccentColor(): Color {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    return when (this) {
        SharkTier.CAMGOZ -> MaterialTheme.colorScheme.onSurfaceVariant
        SharkTier.MAKO -> primary
        SharkTier.CEKICBAS -> secondary
        SharkTier.KAPLAN -> tertiary
        SharkTier.BUYUK_BEYAZ -> primary
        SharkTier.MEGALODON -> MaterialTheme.colorScheme.error
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharkLeagueScreen(
    onBackClick: () -> Unit,
    viewModel: SharkLeagueViewModel = viewModel(),
    onOpenQuestionSolve: ((QuestionCardUi) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hapticView = androidx.compose.ui.platform.LocalView.current
     var managingGroup by remember { mutableStateOf<StudyGroupSummary?>(null) }
    val clipboardManager = LocalClipboardManager.current

    var showCreateGroupDialog by rememberSaveable { mutableStateOf(false) }
    var showJoinByCodeDialog by rememberSaveable { mutableStateOf(false) }
    var showBadgeShowcaseSheet by rememberSaveable { mutableStateOf(false) }
    var showNameEditDialog by rememberSaveable { mutableStateOf(false) }
    var showLeagueTiersSheet by rememberSaveable { mutableStateOf(false) }
    var sheetSelectedTierName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMemberForProfile by remember { mutableStateOf<LeagueEntry?>(null) }
    var inspectedMyShowcaseBadge by remember { mutableStateOf<SharkBadgeDef?>(null) }
    var activeChatDestination by remember { mutableStateOf<LeagueChatDestination?>(null) }
    var showCoStudyRoom by rememberSaveable { mutableStateOf(false) }
    var coStudyInitialCode by rememberSaveable { mutableStateOf<String?>(null) }
    var coStudyInitialName by rememberSaveable { mutableStateOf<String?>(null) }
    var openedDirectlyToCoStudy by remember { mutableStateOf(false) }
    var showWeeklyCardSheet by rememberSaveable { mutableStateOf(false) }

    fun openCoStudyRoom(roomCode: String? = null, roomName: String? = null) {
        coStudyInitialCode = roomCode
        coStudyInitialName = roomName
        showCoStudyRoom = true
    }

    fun openLeagueTiersExplorer(initialTier: SharkTier? = null) {
        val targetTier = initialTier ?: uiState.selectedTierFilter ?: uiState.myEntry?.tier ?: SharkTier.CAMGOZ
        sheetSelectedTierName = targetTier.name
        showLeagueTiersSheet = true
    }

    BackHandler(enabled = showCoStudyRoom) {
        if (openedDirectlyToCoStudy) {
            openedDirectlyToCoStudy = false
            showCoStudyRoom = false
            onBackClick()
        } else {
            showCoStudyRoom = false
            coStudyInitialCode = null
            coStudyInitialName = null
            viewModel.loadLeague(preserveTab = true, force = false)
        }
    }

    BackHandler(enabled = activeChatDestination != null && !showCoStudyRoom) {
        activeChatDestination = null
        viewModel.loadLeague(preserveTab = true, force = false)
    }

    var openedDirectlyToDm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.openCoStudyRoomDirectly.value) {
            com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.openCoStudyRoomDirectly.value = false
            val code = com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.pendingCoStudyRoomCode.value
            val name = com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.pendingCoStudyRoomName.value
            com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.pendingCoStudyRoomCode.value = null
            com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.pendingCoStudyRoomName.value = null
            openedDirectlyToCoStudy = true
            openCoStudyRoom(code, name)
        } else if (com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.openDmInboxDirectly.value) {
            com.example.sharkmentor.ui.components.PendingLeagueNavigationBus.openDmInboxDirectly.value = false
            com.example.sharkmentor.core.notification.SocialNotificationMonitor.clearUnreadDmIndicator()
            openedDirectlyToDm = true
            activeChatDestination = LeagueChatDestination.DmInbox
        }
    }

    if (showCoStudyRoom) {
        CoStudyRoomScreen(
            initialRoomCode = coStudyInitialCode,
            initialRoomName = coStudyInitialName,
            joinedGroups = uiState.joinedGroups,
            invitableFriends = uiState.friendsAndGroupMembers.ifEmpty { uiState.leaderboard },
            onBackClick = {
                if (openedDirectlyToCoStudy) {
                    openedDirectlyToCoStudy = false
                    showCoStudyRoom = false
                    onBackClick()
                } else {
                    showCoStudyRoom = false
                    coStudyInitialCode = null
                    coStudyInitialName = null
                    viewModel.loadLeague(preserveTab = true, force = false)
                }
            }
        )
        return
    }

    if (activeChatDestination != null) {
        if (activeChatDestination is LeagueChatDestination.DmInbox || activeChatDestination is LeagueChatDestination.PeerDm) {
            LaunchedEffect(activeChatDestination) {
                com.example.sharkmentor.core.notification.SocialNotificationMonitor.clearUnreadDmIndicator()
            }
        }
        LeagueChatScreen(
            destination = activeChatDestination!!,
            myDisplayNameHint = uiState.myEntry?.rawName.orEmpty(),
            onBackClick = {
                if (openedDirectlyToDm && activeChatDestination is LeagueChatDestination.DmInbox) {
                    openedDirectlyToDm = false
                    activeChatDestination = null
                    onBackClick()
                } else {
                    activeChatDestination = null
                    viewModel.loadLeague(preserveTab = true, force = false)
                }
            },
            onOpenQuestionSolveScreen = onOpenQuestionSolve
        )
        return
    }

    LaunchedEffect(Unit) {
        viewModel.loadLeague(preserveTab = true, force = false)
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusMessage()
        }
    }

    fun copyToClipboard(label: String, code: String) {
        clipboardManager.setText(AnnotatedString(code))
        Toast.makeText(context, "Kopyalandı: $code", Toast.LENGTH_SHORT).show()
    }

    fun shareInviteText(text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Paylaş"))
    }

    fun openActiveGroupChat() {
        val targetGroup = uiState.joinedGroups.firstOrNull { it.inviteCode == uiState.selectedGroupCode }
            ?: uiState.joinedGroups.firstOrNull()
        if (targetGroup != null) {
            activeChatDestination = LeagueChatDestination.GroupChat(
                groupCode = targetGroup.inviteCode,
                groupName = targetGroup.name
            )
        } else {
            Toast.makeText(
                context,
                "Sohbet için önce bir çalışma grubu oluştur veya grup koduyla katıl.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val leaguePalette = com.example.sharkmentor.ui.theme.SharkDesignTokens.activePalette()
    val leagueBg = com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor(leaguePalette)
    Scaffold(
        containerColor = leagueBg,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (com.example.sharkmentor.ui.theme.SharkProThemeAccess.isProTheme(leaguePalette)) Color.Transparent
                        else MaterialTheme.colorScheme.surface
                    )
            ) {
                TopAppBar(
                    expandedHeight = 52.dp,
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.hig_shark_ligi_111b),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    uiState.activeTab == LeagueTab.GROUPS_AND_FRIENDS && !uiState.groupName.isNullOrBlank() ->
                                        uiState.groupName.orEmpty()
                                    uiState.activeTab == LeagueTab.GROUPS_AND_FRIENDS ->
                                        "Gruplar & Arkadaşlar"
                                    uiState.useInstitutionFilter && uiState.institutionCode.isNotBlank() ->
                                        "Kurum Ligi (${uiState.institutionCode})"
                                    else ->
                                        "Genel Lig"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Geri",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = sharkHapticClick({ openCoStudyRoom(null, null) })) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = "Birlikte Çalış Odası",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = sharkHapticClick({ showWeeklyCardSheet = true })) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Haftalık Shark Kartım",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = sharkHapticClick({ activeChatDestination = LeagueChatDestination.DmInbox })) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = "Mesaj İstekleri",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                if (uiState.pendingDmRequestCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = uiState.pendingDmRequestCount.coerceAtMost(9).toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        IconButton(onClick = sharkHapticClick({ viewModel.loadLeague(preserveTab = true) })) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Yenile",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = SharkDesignTokens.topBarColors(leaguePalette)
                )

                // Apple HIG Segmented Control: Genel / Arkadaşlar
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        SharkDesignTokens.HairlineWidth,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        LeagueTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            Surface(
                                onClick = { viewModel.selectTab(tab) },
                                shape = RoundedCornerShape(SharkScale.RadiusSM),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                } else {
                                    Color.Transparent
                                },
                                shadowElevation = if (selected) 1.dp else 0.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                AppleHairlineDivider()
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            uiState.incomingStudyInvite?.let { invite ->
                IncomingStudyInviteBanner(
                    invite = invite,
                    onAcceptAndStartFocus = {
                        val rawGroup = invite.groupId.orEmpty()
                        if (rawGroup.startsWith("COSTUDY:")) {
                            viewModel.dismissIncomingInvite(invite.id)
                            val payload = rawGroup.removePrefix("COSTUDY:")
                            val code = payload.substringBefore("|").trim()
                            val name = payload.substringAfter("|", "").trim()
                            openCoStudyRoom(code, name)
                        } else {
                            viewModel.acceptIncomingInviteAndStartFocus(invite.id)
                        }
                    },
                    onDismiss = { viewModel.dismissIncomingInvite(invite.id) }
                )
            }

            val isSundayWrapUp = remember {
                runCatching { java.time.LocalDate.now().dayOfWeek == java.time.DayOfWeek.SUNDAY }.getOrDefault(false)
            }
            var dismissSundayBanner by rememberSaveable { mutableStateOf(false) }
            if (isSundayWrapUp && !dismissSundayBanner && !uiState.isLoading) {
                Surface(
                    shape = SharkDesignTokens.SubCardShape,
                    color = SharkDesignTokens.groupedSurfaceColor(leaguePalette),
                    border = BorderStroke(SharkDesignTokens.HairlineWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { showWeeklyCardSheet = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.hig_haftalik_shark_kartin_hazir_5c7b),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.hig_haftalik_ozetini_tek_dokunusla_1576),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = sharkHapticClick({ showWeeklyCardSheet = true }),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(stringResource(R.string.hig_ac_87ed), fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(
                            onClick = sharkHapticClick({ dismissSundayBanner = true }),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Kapat",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (uiState.needsNameSetup && !uiState.isLoading) {
                InlineNameSetupCard(
                    isSaving = uiState.isActionInProgress,
                    onSaveName = { viewModel.updateStudentDisplayName(it) }
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when {
                    uiState.isLoading -> LoadingIndicator(Modifier.fillMaxSize())
                    uiState.error != null -> ErrorCard(
                        message = uiState.error!!,
                        onRetry = { viewModel.loadLeague(preserveTab = true) },
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> LeagueContent(
                        uiState = uiState,
                        onCopyCode = { label, code ->
                            com.example.sharkmentor.ui.theme.SharkHaptics.success(hapticView)
                            copyToClipboard(label, code)
                        },
                        onShareText = ::shareInviteText,
                        onOpenCreateGroup = { showCreateGroupDialog = true },
                        onOpenJoinByCode = { showJoinByCodeDialog = true },
                        onOpenGroupChat = ::openActiveGroupChat,
                        onOpenCoStudyRoom = { code, name -> openCoStudyRoom(code, name) },
                        onOpenWeeklyCard = { showWeeklyCardSheet = true },
                        onManageGroup = { managingGroup = it },
                        onOpenDmInbox = { activeChatDestination = LeagueChatDestination.DmInbox },
                        onOpenBadgeShowcase = { showBadgeShowcaseSheet = true },
                        onShowcaseBadgeClick = { inspectedMyShowcaseBadge = it },
                        onOpenEditName = { showNameEditDialog = true },
                        onOpenLeagueTiers = { tier -> openLeagueTiersExplorer(tier) },
                        onSelectTierFilter = { viewModel.selectTierFilter(it) },
                        onSelectGroupFilter = { viewModel.selectGroupFilter(it) },
                        onToggleInstitutionFilter = { viewModel.toggleInstitutionLeague(it) },
                        onNudgeMember = {
                            com.example.sharkmentor.ui.theme.SharkHaptics.selectionTick(hapticView)
                            viewModel.nudgeLeagueMember(it)
                        },
                        onMemberClick = { selectedMemberForProfile = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (showWeeklyCardSheet) {
        WeeklySharkCardSheet(
            displayNameOverride = uiState.myEntry?.displayName,
            tierOverride = uiState.myEntry?.tier,
            leagueRank = uiState.myTierRank.takeIf { it > 0 },
            leagueTotalInTier = uiState.myTierTotal.takeIf { it > 0 },
            weeklyFocusSecondsHint = uiState.myEntry?.weeklyFocusSeconds ?: 0L,
            onDismiss = { showWeeklyCardSheet = false }
        )
    }

    if (showLeagueTiersSheet) {
        val currentSheetTier = SharkLeagueRules.parseTierOrNull(sheetSelectedTierName)
            ?: uiState.myEntry?.tier
            ?: SharkTier.CAMGOZ
        SharkLeagueTiersSheet(
            selectedTier = currentSheetTier,
            myTier = uiState.myEntry?.tier,
            entriesByTier = uiState.entriesByTier,
            tierCounts = uiState.tierCounts,
            bellCurveByTier = uiState.bellCurveByTier,
            onSelectTier = { sheetSelectedTierName = it.name },
            onApplyTierFilter = { tier ->
                viewModel.selectTierFilter(tier)
                showLeagueTiersSheet = false
            },
            onMemberClick = { member ->
                showLeagueTiersSheet = false
                selectedMemberForProfile = member
            },
            onDismiss = { showLeagueTiersSheet = false }
        )
    }

    if (showCreateGroupDialog) {
        CreateStudyGroupDialog(
            onDismiss = { showCreateGroupDialog = false },
            onCreateGroup = { groupName ->
                showCreateGroupDialog = false
                viewModel.createStudyGroup(groupName)
            }
        )
    }

    if (showJoinByCodeDialog) {
        JoinByCodeDialog(
            myFriendCode = uiState.myFriendCode,
            onDismiss = { showJoinByCodeDialog = false },
            onJoinCode = { code ->
                showJoinByCodeDialog = false
                viewModel.joinByCode(code)
            }
        )
    }

    if (showNameEditDialog) {
        EditStudentNameDialog(
            currentName = uiState.myEntry?.rawName.orEmpty(),
            onDismiss = { showNameEditDialog = false },
            onSaveName = { updated ->
                showNameEditDialog = false
                viewModel.updateStudentDisplayName(updated)
            }
        )
    }

    if (showBadgeShowcaseSheet) {
        BadgeShowcaseSelectorSheet(
            unlockedBadgeIds = uiState.myUnlockedBadges,
            initialSelectedIds = uiState.myShowcaseBadges,
            badgeProgress = uiState.myBadgeProgress,
            mentorPoints = uiState.myMentorPoints,
            onDismiss = { showBadgeShowcaseSheet = false },
            onSaveShowcase = { selected ->
                viewModel.updateMyShowcaseBadges(selected)
            }
        )
    }
    managingGroup?.let { group -> ManageStudyGroupDialog(groupCode = group.inviteCode, currentName = group.name, creatorId = group.creatorId, currentUserId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty(), members = group.memberIds.map { id -> id to (group.memberNames[id]?.takeIf { it.isNotBlank() } ?: id.take(8)) }, onDismiss = { managingGroup = null }, onSaveChanges = { newName, removedMemberIds -> viewModel.updateStudyGroup(group.inviteCode, newName, removedMemberIds); managingGroup = null }, onDeleteGroup = { viewModel.deleteStudyGroup(group.inviteCode); managingGroup = null }, onLeaveGroup = { viewModel.leaveStudyGroup(group.inviteCode); managingGroup = null }) }
    
    selectedMemberForProfile?.let { member ->
        LeagueMemberProfileSheet(
            entry = member,
            existingDmStatus = uiState.dmStatusByPeerId[member.studentId],
            isBlocked = uiState.blockedUserIds.contains(member.studentId),
            onDismiss = { selectedMemberForProfile = null }, isIncomingDmRequest = uiState.incomingPendingDmThreadByPeerId.containsKey(member.studentId), onAcceptDmRequest = { viewModel.respondToDmRequest(member.studentId, accept = true) }, onRejectDmRequest = { viewModel.respondToDmRequest(member.studentId, accept = false) },
            onSendDmRequest = { entry, note -> viewModel.sendDmRequest(entry, note) },
            onOpenAcceptedDm = { entry ->
                selectedMemberForProfile = null
                val peerRealName = entry.rawName.ifBlank {
                    entry.displayName.removePrefix("Sen (").removeSuffix(")")
                }
                activeChatDestination = LeagueChatDestination.PeerDm(
                    peerUid = entry.studentId,
                    peerName = peerRealName,
                    peerAvatarBase64 = entry.avatarBase64,
                    peerAvatarPresetId = entry.avatarPresetId
                )
            },
            onBlockUser = { entry, block -> viewModel.blockUser(entry, block) },
            onReportUser = { entry, reason, details -> viewModel.reportUser(entry, reason, details) }
        )
    }

    inspectedMyShowcaseBadge?.let { badge ->
        val rawProgressCount = uiState.myBadgeProgress[badge.id]
            ?: uiState.myEntry?.badgeProgress?.get(badge.id)
            ?: 0
        BadgeTierDetailDialog(
            badge = badge,
            rawCount = rawProgressCount,
            isLegacyUnlocked = uiState.myUnlockedBadges.contains(badge.id) ||
                uiState.myShowcaseBadges.contains(badge.id),
            onDismiss = { inspectedMyShowcaseBadge = null }
        )
    }
}

@Composable
private fun IncomingStudyInviteBanner(
    invite: IncomingStudyInvite,
    onAcceptAndStartFocus: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.hig_f_seni_calismaya_durttu_afb7, invite.fromName),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = invite.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onAcceptAndStartFocus,
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.hig_odak_baslat_4ac9), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Kapat",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun InlineNameSetupCard(
    isSaving: Boolean,
    onSaveName: (String) -> Unit
) {
    var nameInput by rememberSaveable { mutableStateOf("") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.hig_adini_belirle_4108),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "Arkadaşların ve lig üyelerin seni \"Öğrenci\" yerine gerçek adınla görsün.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(36) },
                    label = { Text(stringResource(R.string.hig_adin_veya_takma_adin_9b47)) },
                    singleLine = true,
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = sharkHapticClick({ onSaveName(nameInput) }),
                    enabled = nameInput.trim().length >= 2 && !isSaving,
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.height(52.dp)
                ) {
                    Text(stringResource(R.string.hig_kaydet_a927), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditStudentNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSaveName: (String) -> Unit
) {
    var nameInput by rememberSaveable(currentName) {
        mutableStateOf(if (currentName.equals("Öğrenci", ignoreCase = true)) "" else currentName)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.hig_adini_guncelle_7468),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.hig_i_ptal_2517), fontWeight = FontWeight.Medium)
                }
            }
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it.take(36) },
                label = { Text(stringResource(R.string.hig_gorunecek_adin_3635)) },
                singleLine = true,
                shape = SharkDesignTokens.SubCardShape,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = sharkHapticClick({ onSaveName(nameInput) }),
                enabled = nameInput.trim().length >= 2,
                shape = SharkDesignTokens.ButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(stringResource(R.string.hig_kaydet_a927), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LeagueContent(
    uiState: SharkLeagueUiState,
    onCopyCode: (String, String) -> Unit,
    onShareText: (String) -> Unit,
    onOpenCreateGroup: () -> Unit,
    onOpenJoinByCode: () -> Unit,
    onOpenGroupChat: () -> Unit,
    onOpenCoStudyRoom: (String?, String?) -> Unit,
    onOpenWeeklyCard: () -> Unit,
    onManageGroup: (StudyGroupSummary) -> Unit,
    onOpenDmInbox: () -> Unit,
    onOpenBadgeShowcase: () -> Unit,
    onShowcaseBadgeClick: (SharkBadgeDef) -> Unit,
    onOpenEditName: () -> Unit,
    onOpenLeagueTiers: (SharkTier?) -> Unit,
    onSelectTierFilter: (SharkTier?) -> Unit,
    onSelectGroupFilter: (String?) -> Unit,
    onToggleInstitutionFilter: (Boolean) -> Unit,
    onNudgeMember: (LeagueEntry) -> Unit,
    onMemberClick: (LeagueEntry) -> Unit,
    modifier: Modifier
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isGroupsTab = uiState.activeTab == LeagueTab.GROUPS_AND_FRIENDS
    val activeTierFilter = if (!isGroupsTab) uiState.selectedTierFilter else null

    val activeList = when {
        isGroupsTab -> uiState.friendsAndGroupMembers
        activeTierFilter != null -> uiState.entriesByTier[activeTierFilter].orEmpty()
        else -> uiState.leaderboard
    }
    val relegationStartRank = if (!isGroupsTab) {
        SharkLeagueRules.relegationStartRank(activeList.size)
    } else {
        null
    }
    val activeBellCurveStats = remember(activeList, activeTierFilter, uiState.myEntry?.studentId, isGroupsTab) {
        if (isGroupsTab || activeList.isEmpty()) null
        else SharkLeagueRules.computeBellCurveStats(
            tierEntries = activeList,
            tier = activeTierFilter ?: uiState.myEntry?.tier ?: SharkTier.CAMGOZ,
            myStudentId = uiState.myEntry?.studentId
        )
    }

    val listHeaderTitle = when (uiState.activeTab) {
        LeagueTab.GLOBAL_INDIVIDUAL -> {
            when {
                activeTierFilter != null ->
                    "${activeTierFilter.label.uppercase()} LİGİ (${activeList.size})"
                uiState.useInstitutionFilter && uiState.institutionCode.isNotBlank() ->
                    "KURUM LİGİ (${uiState.institutionCode})"
                else ->
                    "GENEL LİG (${activeList.size})"
            }
        }
        LeagueTab.GROUPS_AND_FRIENDS -> {
            if (!uiState.groupName.isNullOrBlank()) {
                uiState.groupName.orEmpty().uppercase()
            } else {
                "ARKADAŞLAR & GRUPLAR"
            }
        }
    }

    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor())
        ) {
            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.myEntry?.let { me ->
                    MyTierCard(
                        entry = me,
                        myFriendCode = uiState.myFriendCode,
                        unlockedBadgeCount = uiState.myUnlockedBadges.size,
                        myTierRank = uiState.myTierRank,
                        myTierTotal = uiState.myTierTotal,
                        lastWeekOutcome = uiState.myLastWeekOutcome,
                        relegatedFromTier = uiState.myRelegatedFromTier,
                        lastWeekBonusPoints = uiState.myLastWeekBonusPoints,
                        lastWeekFocusSeconds = uiState.lastWeekFocusSeconds,
                        bellCurveStats = uiState.myBellCurveStats,
                        onOpenLeagueTiers = { onOpenLeagueTiers(me.tier) },
                        onCopyFriendCode = { onCopyCode("Arkadaş kodun", uiState.myFriendCode) },
                        onShareFriendCode = {
                            onShareText(
                                "SharkMentor'da odak yarışına katıl. Arkadaş Kodum: ${uiState.myFriendCode}"
                            )
                        },
                        onEditBadgesClick = onOpenBadgeShowcase,
                        onShowcaseBadgeClick = onShowcaseBadgeClick,
                        onEditNameClick = onOpenEditName
                    )
                }
                SocialCodeActionCard(
                    myFriendCode = uiState.myFriendCode,
                    isGroupsTab = isGroupsTab,
                    hasJoinedGroup = uiState.joinedGroups.isNotEmpty(),
                    pendingDmCount = uiState.pendingDmRequestCount,
                    onOpenCreateGroup = onOpenCreateGroup,
                    onOpenJoinByCode = onOpenJoinByCode,
                    onCopyFriendCode = { onCopyCode("Arkadaş kodun", uiState.myFriendCode) },
                    onOpenGroupChat = onOpenGroupChat,
                    onOpenCoStudyRoom = {
                        val activeGroup = uiState.joinedGroups.firstOrNull { it.inviteCode == uiState.selectedGroupCode }
                        if (activeGroup != null) {
                            onOpenCoStudyRoom(activeGroup.inviteCode, "${activeGroup.name} Masası")
                        } else {
                            onOpenCoStudyRoom(null, null)
                        }
                    },
                    onOpenWeeklyCard = onOpenWeeklyCard,
                    onOpenDmInbox = onOpenDmInbox
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isGroupsTab || uiState.institutionCode.isNotBlank()) {
                    item {
                        LeagueFilterSection(
                            uiState = uiState,
                            onOpenLeagueTiers = onOpenLeagueTiers,
                            onSelectTierFilter = onSelectTierFilter,
                            onSelectGroupFilter = onSelectGroupFilter,
                            onToggleInstitutionFilter = onToggleInstitutionFilter,
                            onCopyGroupCode = { code -> onCopyCode("Grup davet kodu", code) },
                            onShareGroupCode = { group ->
                                onShareText(
                                    "SharkMentor'da \"${group.name}\" çalışma grubuna katıl. 6 Haneli Grup Kodu: ${group.inviteCode}"
                                )
                            },
                            onOpenGroupChat = onOpenGroupChat,
                            onOpenGroupCoStudy = { group -> onOpenCoStudyRoom(group.inviteCode, "${group.name} Masası") },
                            onManageGroup = onManageGroup
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = listHeaderTitle,
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (activeList.isEmpty()) {
                    item {
                        EmptyLeagueStateCard(
                            isGroupsTab = isGroupsTab,
                            selectedTier = activeTierFilter,
                            onClearTierFilter = { onSelectTierFilter(null) },
                            onOpenCreateGroup = onOpenCreateGroup,
                            onOpenJoinByCode = onOpenJoinByCode
                        )
                    }
                } else {
                    itemsIndexed(activeList, key = { _, e -> e.studentId.ifBlank { e.displayName } }) { index, entry ->
                        val rank = index + 1
                        val rankZone = if (isGroupsTab) {
                            when (rank) {
                                1 -> LeagueRankZone.TOP_1
                                2 -> LeagueRankZone.TOP_2
                                3 -> LeagueRankZone.TOP_3
                                else -> LeagueRankZone.SAFE
                            }
                        } else {
                            SharkLeagueRules.resolveZoneForRank(
                                rank = rank,
                                totalInTier = activeList.size,
                                tier = activeTierFilter ?: entry.tier
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (relegationStartRank != null && rank == relegationStartRank) {
                                RelegationZoneDivider(
                                    tier = activeTierFilter,
                                    safeCutoffSeconds = activeBellCurveStats?.safeCutoffSeconds ?: 0L
                                )
                            }
                            LeaderboardRow(
                                rank = rank,
                                entry = entry,
                                rankZone = rankZone,
                                showAdvanceBadge = !isGroupsTab && activeList.size > SharkLeagueRules.TOP_HIGHLIGHT_COUNT,
                                showNudgeButton = isGroupsTab && !entry.isCurrentUser,
                                onNudgeClick = { onNudgeMember(entry) },
                                onMemberClick = { onMemberClick(entry) }
                            )
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor()),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.myEntry?.let { me ->
                item {
                    MyTierCard(
                        entry = me,
                        myFriendCode = uiState.myFriendCode,
                        unlockedBadgeCount = uiState.myUnlockedBadges.size,
                        myTierRank = uiState.myTierRank,
                        myTierTotal = uiState.myTierTotal,
                        lastWeekOutcome = uiState.myLastWeekOutcome,
                        relegatedFromTier = uiState.myRelegatedFromTier,
                        lastWeekBonusPoints = uiState.myLastWeekBonusPoints,
                        lastWeekFocusSeconds = uiState.lastWeekFocusSeconds,
                        bellCurveStats = uiState.myBellCurveStats,
                        onOpenLeagueTiers = { onOpenLeagueTiers(me.tier) },
                        onCopyFriendCode = { onCopyCode("Arkadaş kodun", uiState.myFriendCode) },
                        onShareFriendCode = {
                            onShareText(
                                "SharkMentor'da odak yarışına katıl. Arkadaş Kodum: ${uiState.myFriendCode}"
                            )
                        },
                        onEditBadgesClick = onOpenBadgeShowcase,
                        onShowcaseBadgeClick = onShowcaseBadgeClick,
                        onEditNameClick = onOpenEditName
                    )
                }
            }

            item {
                SocialCodeActionCard(
                    myFriendCode = uiState.myFriendCode,
                    isGroupsTab = isGroupsTab,
                    hasJoinedGroup = uiState.joinedGroups.isNotEmpty(),
                    pendingDmCount = uiState.pendingDmRequestCount,
                    onOpenCreateGroup = onOpenCreateGroup,
                    onOpenJoinByCode = onOpenJoinByCode,
                    onCopyFriendCode = { onCopyCode("Arkadaş kodun", uiState.myFriendCode) },
                    onOpenGroupChat = onOpenGroupChat,
                    onOpenCoStudyRoom = {
                        val activeGroup = uiState.joinedGroups.firstOrNull { it.inviteCode == uiState.selectedGroupCode }
                        if (activeGroup != null) {
                            onOpenCoStudyRoom(activeGroup.inviteCode, "${activeGroup.name} Masası")
                        } else {
                            onOpenCoStudyRoom(null, null)
                        }
                    },
                    onOpenWeeklyCard = onOpenWeeklyCard,
                    onOpenDmInbox = onOpenDmInbox
                )
            }

            if (isGroupsTab || uiState.institutionCode.isNotBlank()) {
                item {
                    LeagueFilterSection(
                        uiState = uiState,
                        onOpenLeagueTiers = onOpenLeagueTiers,
                        onSelectTierFilter = onSelectTierFilter,
                        onSelectGroupFilter = onSelectGroupFilter,
                        onToggleInstitutionFilter = onToggleInstitutionFilter,
                        onCopyGroupCode = { code -> onCopyCode("Grup davet kodu", code) },
                        onShareGroupCode = { group ->
                            onShareText(
                                "SharkMentor'da \"${group.name}\" çalışma grubuna katıl. 6 Haneli Grup Kodu: ${group.inviteCode}"
                            )
                        },
                        onOpenGroupChat = onOpenGroupChat,
                        onOpenGroupCoStudy = { group -> onOpenCoStudyRoom(group.inviteCode, "${group.name} Masası") },
                        onManageGroup = onManageGroup
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    Text(
                        text = listHeaderTitle,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                }
            }

            if (activeList.isEmpty()) {
                item {
                    EmptyLeagueStateCard(
                        isGroupsTab = isGroupsTab,
                        selectedTier = activeTierFilter,
                        onClearTierFilter = { onSelectTierFilter(null) },
                        onOpenCreateGroup = onOpenCreateGroup,
                        onOpenJoinByCode = onOpenJoinByCode
                    )
                }
            } else {
                itemsIndexed(activeList, key = { _, e -> e.studentId.ifBlank { e.displayName } }) { index, entry ->
                    val rank = index + 1
                    val rankZone = if (isGroupsTab) {
                        when (rank) {
                            1 -> LeagueRankZone.TOP_1
                            2 -> LeagueRankZone.TOP_2
                            3 -> LeagueRankZone.TOP_3
                            else -> LeagueRankZone.SAFE
                        }
                    } else {
                        SharkLeagueRules.resolveZoneForRank(
                            rank = rank,
                            totalInTier = activeList.size,
                            tier = activeTierFilter ?: entry.tier
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (relegationStartRank != null && rank == relegationStartRank) {
                            RelegationZoneDivider(
                                tier = activeTierFilter,
                                safeCutoffSeconds = activeBellCurveStats?.safeCutoffSeconds ?: 0L
                            )
                        }
                        LeaderboardRow(
                            rank = rank,
                            entry = entry,
                            rankZone = rankZone,
                            showAdvanceBadge = !isGroupsTab && activeList.size > SharkLeagueRules.TOP_HIGHLIGHT_COUNT,
                            showNudgeButton = isGroupsTab && !entry.isCurrentUser,
                            onNudgeClick = { onNudgeMember(entry) },
                            onMemberClick = { onMemberClick(entry) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeagueFilterSection(
    uiState: SharkLeagueUiState,
    onOpenLeagueTiers: (SharkTier?) -> Unit,
    onSelectTierFilter: (SharkTier?) -> Unit,
    onSelectGroupFilter: (String?) -> Unit,
    onToggleInstitutionFilter: (Boolean) -> Unit,
    onCopyGroupCode: (String) -> Unit,
    onShareGroupCode: (StudyGroupSummary) -> Unit,
    onOpenGroupChat: () -> Unit,
    onOpenGroupCoStudy: (StudyGroupSummary) -> Unit,
    onManageGroup: (StudyGroupSummary) -> Unit
) {
    if (uiState.activeTab == LeagueTab.GLOBAL_INDIVIDUAL) {
        if (uiState.institutionCode.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !uiState.useInstitutionFilter,
                    onClick = { onToggleInstitutionFilter(false) },
                    label = { Text(stringResource(R.string.hig_genel_lig_49bc), fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                FilterChip(
                    selected = uiState.useInstitutionFilter,
                    onClick = { onToggleInstitutionFilter(true) },
                    label = { Text(stringResource(R.string.hig_f_kurum_ligi_9cb6, uiState.institutionCode), fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (uiState.joinedGroups.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = uiState.selectedGroupCode == null,
                            onClick = { onSelectGroupFilter(null) },
                            label = { Text(stringResource(R.string.hig_tumu_ff12)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                    items(uiState.joinedGroups, key = { it.inviteCode }) { group ->
                        val selected = uiState.selectedGroupCode == group.inviteCode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectGroupFilter(group.inviteCode) },
                            label = {
                                Text("${group.name} (${group.memberCount})")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                val selectedGroup = uiState.joinedGroups.firstOrNull { it.inviteCode == uiState.selectedGroupCode }
                if (selectedGroup != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedGroup.name} • ${selectedGroup.inviteCode}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(onClick = sharkHapticClick({ onOpenGroupCoStudy(selectedGroup) })) {
                                    Icon(
                                        imageVector = Icons.Default.Headphones,
                                        contentDescription = "Birlikte Çalış Odası",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = onOpenGroupChat) {
                                    Icon(
                                        imageVector = Icons.Default.Forum,
                                        contentDescription = "Grup Sohbeti",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = sharkHapticClick({ onCopyGroupCode(selectedGroup.inviteCode) })) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Kopyala",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = sharkHapticClick({ onShareGroupCode(selectedGroup) })) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Paylaş",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = sharkHapticClick({ onManageGroup(selectedGroup) })) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Grubu Yönet",
                                        tint = MaterialTheme.colorScheme.primary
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

@Composable
private fun SocialCodeActionCard(
    myFriendCode: String,
    isGroupsTab: Boolean,
    hasJoinedGroup: Boolean,
    pendingDmCount: Int,
    onOpenCreateGroup: () -> Unit,
    onOpenJoinByCode: () -> Unit,
    onCopyFriendCode: () -> Unit,
    onOpenGroupChat: () -> Unit,
    onOpenCoStudyRoom: () -> Unit,
    onOpenWeeklyCard: () -> Unit,
    onOpenDmInbox: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SharkDesignTokens.groupedSurfaceColor()),
        shape = SharkDesignTokens.CardShape,
        border = SharkDesignTokens.cardBorder()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gruplar & Arkadaşlar",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (myFriendCode.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        shape = SharkDesignTokens.PillShape,
                        modifier = Modifier.clickable { onCopyFriendCode() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = myFriendCode,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Kopyala",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Mark 87 Quick Row: Birlikte Çalış Odası + Haftalık Shark Kartım
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenCoStudyRoom,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.hig_birlikte_calis_odasi_69a5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenWeeklyCard,
                    modifier = Modifier.weight(0.95f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.hig_haftalik_kart_e211),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenJoinByCode,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                ) {
                    Icon(
                        imageVector = Icons.Default.GroupAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.hig_kod_gir_766e), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onOpenCreateGroup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.hig_grup_olustur_783f), fontWeight = FontWeight.Bold)
                }
            }

            if (isGroupsTab || hasJoinedGroup || pendingDmCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenGroupChat,
                        modifier = Modifier.weight(1.25f),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forum,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Grup & Soru Sohbeti",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenDmInbox,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(SharkScale.RadiusMD)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (pendingDmCount > 0) "İstekler ($pendingDmCount)" else "DM Kutusu",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyTierCard(
    entry: LeagueEntry,
    myFriendCode: String,
    unlockedBadgeCount: Int,
    myTierRank: Int = 0,
    myTierTotal: Int = 0,
    lastWeekOutcome: String? = null,
    relegatedFromTier: SharkTier? = null,
    lastWeekBonusPoints: Int = 0,
    lastWeekFocusSeconds: Long = 0L,
    bellCurveStats: LeagueBellCurveStats? = null,
    onOpenLeagueTiers: () -> Unit = {},
    onCopyFriendCode: () -> Unit,
    onShareFriendCode: () -> Unit,
    onEditBadgesClick: () -> Unit,
    onShowcaseBadgeClick: (SharkBadgeDef) -> Unit = {},
    onEditNameClick: () -> Unit
) {
    val tier = entry.tier
    val accentColor = tier.themeAwareAccentColor()
    val focusSecs = entry.weeklyFocusSeconds.coerceAtLeast(0L)
    val currentSecs = entry.effectiveLeagueSeconds
    val cappedBonusMins = entry.cappedBonusSeconds / 60L
    val nextThresh = tier.nextThreshold()
    val prevThresh = tier.previousThreshold()
    val progressFrac = if (nextThresh != null && nextThresh > prevThresh) {
        ((currentSecs - prevThresh).toFloat() / (nextThresh - prevThresh).toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val myRankZone = if (myTierRank > 0 && myTierTotal > 0) {
        SharkLeagueRules.resolveZoneForRank(myTierRank, myTierTotal, tier)
    } else {
        LeagueRankZone.SAFE
    }

    val hours = focusSecs / 3600
    val mins = (focusSecs % 3600) / 60
    val effHours = currentSecs / 3600
    val effMins = (currentSecs % 3600) / 60

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SharkDesignTokens.groupedSurfaceColor()),
        shape = SharkDesignTokens.CardShape,
        border = BorderStroke(SharkDesignTokens.HairlineWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = SharkVisualKit.getTierBadge(tier)),
                        contentDescription = tier.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(SharkScale.RadiusMD))
                            .clickable { onOpenLeagueTiers() }
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { onEditNameClick() }
                        ) {
                            Text(
                                text = entry.rawName.ifBlank { "Öğrenci" },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Adı Düzenle",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(SharkScale.RadiusSM))
                                .clickable { onOpenLeagueTiers() }
                                .padding(horizontal = 2.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = tier.label,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (myFriendCode.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = SharkDesignTokens.PillShape,
                            border = BorderStroke(SharkDesignTokens.HairlineWidth, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.clickable { onCopyFriendCode() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = myFriendCode,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Arkadaş Kodunu Kopyala",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onShareFriendCode,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Arkadaş Kodunu Paylaş",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (lastWeekOutcome == "TOP_3") {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = PODIUM_GOLD_COLOR.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    border = BorderStroke(1.dp, PODIUM_GOLD_COLOR.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val bonusText = if (lastWeekBonusPoints > 0) " +$lastWeekBonusPoints Mentor Puanı kazandın ve" else ""
                    Text(
                        text = stringResource(R.string.hig_f_gecen_hafta_ilk_3_f186, bonusText, tier.label),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = PODIUM_GOLD_COLOR,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else if (lastWeekOutcome == "PROMOTED") {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.hig_f_gecen_hafta_can_egrisi_676a, tier.label),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else if (lastWeekOutcome == "RELEGATED" && relegatedFromTier != null) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.hig_f_gecen_hafta_en_zayif_896b, relegatedFromTier.label, tier.label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else if (lastWeekOutcome == "REPEATED_CAMGOZ") {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.hig_gecen_hafta_son_3_3eab),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 3 Kıyaslama Metriği: Haftalık Odak, Günlük Ortalama, Aktif Seri
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricStatBox(
                    title = "Haftalık Odak",
                    value = "${hours}s ${mins}dk",
                    modifier = Modifier.weight(1f)
                )
                MetricStatBox(
                    title = "Günlük Ort.",
                    value = "${entry.dailyAverageMinutes} dk",
                    modifier = Modifier.weight(1f)
                )
                MetricStatBox(
                    title = "Aktif Seri",
                    value = "${entry.streakDays} gün",
                    highlight = entry.streakDays > 0,
                    modifier = Modifier.weight(1f)
                )
            }

            if (lastWeekFocusSeconds > 0L) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.hig_f_gecen_hafta_s_dk_3ae3, lastWeekFocusSeconds / 3600, (lastWeekFocusSeconds % 3600) / 60),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(8.dp))

            // Çan Eğrisi (Bell-Curve) Canlı Lig Durumu
            val bc = bellCurveStats
            val zoneColor = when {
                myRankZone.isTopThree -> PODIUM_GOLD_COLOR
                myRankZone.isRelegationZone -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.primary
            }
            val zoneHeadline = when {
                myRankZone == LeagueRankZone.TOP_1 -> "1. Sıra • Üst Lig + ${SharkLeagueRules.TOP_1_BONUS_POINTS}P"
                myRankZone == LeagueRankZone.TOP_2 -> "2. Sıra • Üst Lig + ${SharkLeagueRules.TOP_2_BONUS_POINTS}P"
                myRankZone == LeagueRankZone.TOP_3 -> "3. Sıra • Üst Lig + ${SharkLeagueRules.TOP_3_BONUS_POINTS}P"
                myRankZone.isRelegationZone -> "Son 3 Düşme Hattı ($myTierRank/$myTierTotal)"
                myTierRank > 0 && myTierTotal > 0 -> "Orta Grup ($myTierRank/$myTierTotal) • Lig Atlar ↑"
                else -> "Çan Eğrisi • İlk 3 Ek Puan, Orta Lig Atlar, Son 3 Düşer"
            }
            val bellCurveDetail = if (bc != null && bc.totalInTier > 0) {
                val avgStr = SharkLeagueRules.formatDurationShort(bc.tierAverageSeconds)
                val safeStr = SharkLeagueRules.formatDurationShort(bc.safeCutoffSeconds)
                when {
                    bc.myZone.isRelegationZone && bc.gapToSafetySeconds > 0L ->
                        "Lig Ort: $avgStr • Güvenli Çan: $safeStr • Çıkmak için +${SharkLeagueRules.formatDurationShort(bc.gapToSafetySeconds)} daha çalış!"
                    bc.myZone.isTopThree ->
                        "Lig Ort: $avgStr • Podyumdasın! Hafta sonu +${SharkLeagueRules.podiumBonusPointsForZone(bc.myZone)}P + Üst Lig"
                    bc.relegationStartRank != null && bc.gapToPodiumSeconds > 0L ->
                        "Lig Ort: $avgStr • Düşme hattının +${SharkLeagueRules.formatDurationShort(bc.marginAboveDropSeconds)} üstündesin • İlk 3 için +${SharkLeagueRules.formatDurationShort(bc.gapToPodiumSeconds)}"
                    else ->
                        "Lig Ort: $avgStr • Çan Sınırı: $safeStr • Herkes çalıştıkça eşik yükselir"
                }
            } else {
                if (cappedBonusMins > 0L) {
                    "Lig Sıralama Süresi: ${effHours}s ${effMins}dk (Odak + $cappedBonusMins dk bonus)"
                } else {
                    "İlk 3: Ek Puan + Üst Lig • Orta Grup: Sadece Lig Atlar • Son 3: Alt Lige Düşer"
                }
            }

            Surface(
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                color = zoneColor.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, zoneColor.copy(alpha = 0.32f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.hig_can_egrisi_durumu_87ac),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = zoneHeadline,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = zoneColor
                        )
                    }
                    Text(
                        text = bellCurveDetail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Mentor Puanı & Kendi Vitrinim (Maks. 5 Rozet) Satırı
            val validShowcaseBadges = remember(entry.showcaseBadges) {
                entry.showcaseBadges
                    .mapNotNull { SharkBadgeCatalog.findById(it) }
                    .distinctBy { it.id }
                    .take(SharkBadgeCatalog.MAX_SHOWCASE_BADGES)
            }
            Surface(
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.hig_f_mentor_puani_rozet_524c, entry.mentorPoints, unlockedBadgeCount, SharkBadgeCatalog.ALL_BADGES.size),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = onEditBadgesClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.hig_f_vitrini_duzenle_maks_a906, SharkBadgeCatalog.MAX_SHOWCASE_BADGES),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    if (validShowcaseBadges.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.hig_kendi_vitrinim_1392),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.hig_detay_icin_dokun_7c49),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            validShowcaseBadges.forEach { badge ->
                                val progressInfo = badge.progressFor(
                                    rawCount = entry.badgeProgress[badge.id] ?: 0,
                                    isLegacyUnlocked = true
                                )
                                SharkBadgeChip(
                                    badge = badge,
                                    tier = progressInfo.unlockedTier ?: BadgeTier.BRONZE,
                                    compact = true,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(SharkScale.RadiusMD))
                                        .clickable { onShowcaseBadgeClick(badge) }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.hig_soru_paylasarak_veya_onayli_5f8d),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Shark Rütbesi İlerleme Çubuğu
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.hig_rutbe_i_lerlemesi_c6a4),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (nextThresh != null) {
                            val remSecs = (nextThresh - currentSecs).coerceAtLeast(0L)
                            val remH = remSecs / 3600
                            val remM = (remSecs % 3600) / 60
                            "Sonraki: ${remH}s ${remM}dk"
                        } else {
                            "En üst rütbe"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progressFrac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MetricStatBox(
    title: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
        shape = SharkDesignTokens.SubCardShape,
        border = BorderStroke(
            SharkDesignTokens.HairlineWidth,
            if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RelegationZoneDivider(
    tier: SharkTier?,
    safeCutoffSeconds: Long = 0L,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.error
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = SharkLeagueRules.relegationBannerText(tier, safeCutoffSeconds),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp
            ),
            color = lineColor,
            textAlign = TextAlign.Center
        )
        HorizontalDivider(
            modifier = Modifier.fillMaxWidth(),
            thickness = 1.dp,
            color = lineColor.copy(alpha = 0.72f)
        )
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeagueEntry,
    rankZone: LeagueRankZone = LeagueRankZone.SAFE,
    showAdvanceBadge: Boolean = false,
    showNudgeButton: Boolean,
    onNudgeClick: () -> Unit,
    onMemberClick: () -> Unit
) {
    val accentColor = entry.tier.themeAwareAccentColor()
    val hours = entry.weeklyFocusSeconds / 3600
    val mins = (entry.weeklyFocusSeconds % 3600) / 60
    val effHours = entry.effectiveLeagueSeconds / 3600
    val effMins = (entry.effectiveLeagueSeconds % 3600) / 60
    val bonusMins = entry.cappedBonusSeconds / 60L
    val nowMs = System.currentTimeMillis()
    val canNudge = entry.canBeNudged(nowMs)

    val podiumAccentColor: Color? = when (rankZone) {
        LeagueRankZone.TOP_1 -> PODIUM_GOLD_COLOR
        LeagueRankZone.TOP_2 -> PODIUM_SILVER_COLOR
        LeagueRankZone.TOP_3 -> PODIUM_BRONZE_COLOR
        else -> null
    }
    val podiumBadgeLabel: String? = when (rankZone) {
        LeagueRankZone.TOP_1 -> "1. LİDER • +${SharkLeagueRules.TOP_1_BONUS_POINTS}P"
        LeagueRankZone.TOP_2 -> "2. SIRA • +${SharkLeagueRules.TOP_2_BONUS_POINTS}P"
        LeagueRankZone.TOP_3 -> "3. SIRA • +${SharkLeagueRules.TOP_3_BONUS_POINTS}P"
        else -> null
    }
    val podiumIcon = when (rankZone) {
        LeagueRankZone.TOP_1 -> Icons.Default.EmojiEvents
        LeagueRankZone.TOP_2 -> Icons.Default.WorkspacePremium
        LeagueRankZone.TOP_3 -> Icons.Default.MilitaryTech
        else -> null
    }

    val validMemberShowcase = remember(entry.showcaseBadges) {
        entry.showcaseBadges
            .map { it.trim().substringBefore(":") }
            .filter { SharkBadgeCatalog.findById(it) != null }
            .distinct()
            .take(SharkBadgeCatalog.MAX_SHOWCASE_BADGES)
    }

    val containerColor = when {
        entry.isCurrentUser -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
        podiumAccentColor != null -> podiumAccentColor.copy(alpha = 0.09f)
        rankZone.isRelegationZone -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f)
        else -> SharkDesignTokens.groupedSurfaceColor()
    }
    val borderWidth = when {
        rankZone == LeagueRankZone.TOP_1 || entry.isCurrentUser -> 1.dp
        rankZone.isTopThree -> 1.dp
        rankZone.isRelegationZone -> 0.75.dp
        else -> SharkDesignTokens.HairlineWidth
    }
    val borderColor = when {
        podiumAccentColor != null -> podiumAccentColor.copy(alpha = if (rankZone == LeagueRankZone.TOP_1) 0.75f else 0.55f)
        rankZone.isRelegationZone -> MaterialTheme.colorScheme.error.copy(alpha = 0.50f)
        entry.isCurrentUser -> MaterialTheme.colorScheme.primary.copy(alpha = 0.70f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(SharkScale.RadiusMD),
        border = BorderStroke(width = borderWidth, color = borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onMemberClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Sıralama Rozeti (İlk 3 için Altın/Gümüş/Bronz Podyum ikonu)
                Surface(
                    shape = CircleShape,
                    color = when {
                        podiumAccentColor != null -> podiumAccentColor.copy(alpha = 0.18f)
                        rankZone.isRelegationZone -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = if (podiumAccentColor != null) {
                        BorderStroke(1.dp, podiumAccentColor.copy(alpha = 0.6f))
                    } else null,
                    modifier = Modifier.size(36.dp)
                ) {
                    if (podiumIcon != null && podiumAccentColor != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = podiumIcon,
                                contentDescription = podiumBadgeLabel,
                                tint = podiumAccentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 14.sp
                                ),
                                color = podiumAccentColor
                            )
                        }
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (rankZone.isRelegationZone) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                SharkAvatar(
                    avatarBase64 = entry.avatarBase64,
                    avatarPresetId = entry.avatarPresetId,
                    displayName = entry.rawName.ifBlank { entry.displayName },
                    size = 38.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = entry.displayName,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (entry.isCurrentUser || rankZone.isTopThree) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (entry.isCurrentUser) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (podiumBadgeLabel != null && podiumAccentColor != null) {
                            Surface(
                                color = podiumAccentColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(SharkScale.RadiusXS)
                            ) {
                                Text(
                                    text = podiumBadgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = podiumAccentColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        } else if (rankZone.isRelegationZone) {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(SharkScale.RadiusXS)
                            ) {
                                Text(
                                    text = if (rankZone == LeagueRankZone.RELEGATION_REPEAT) "Son 3 • Tekrar" else "Son 3 • Düşme",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        } else if (showAdvanceBadge && rankZone == LeagueRankZone.SAFE) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(SharkScale.RadiusXS)
                            ) {
                                Text(
                                    text = if (entry.tier == SharkTier.MEGALODON) "Zirvede" else "Lig Atlar ↑",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (entry.isStudyingNow) {
                            val activeTopicText = com.example.sharkmentor.core.coaching.CoachingEngine
                                .formatCleanLeagueSubject(entry.activeSubject.orEmpty())
                                .takeIf { it.isNotBlank() && !it.equals("Genel", ignoreCase = true) }
                            val badgeLabel = if (activeTopicText != null) {
                                "Masada • $activeTopicText"
                            } else {
                                "Masada • Odakta"
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(SharkScale.RadiusSM),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hig_f_p_4a25, entry.tier.label, entry.mentorPoints),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.streakDays > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = "Su Serisi",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.hig_f_g_5f3e, entry.streakDays),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.hig_f_s_dk_0c1c, effHours, effMins),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = podiumAccentColor ?: accentColor
                    )
                    if (bonusMins > 0L) {
                        Text(
                            text = stringResource(R.string.hig_f_odak_s_dk_dk_570f, hours, mins, bonusMins),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (showNudgeButton) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = if (canNudge) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            border = BorderStroke(
                                1.dp,
                                if (canNudge) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.clickable { onNudgeClick() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Dürt",
                                    tint = if (canNudge) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (canNudge) "Dürt" else entry.remainingNudgeCooldownLabel(nowMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (canNudge) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (validMemberShowcase.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                SharkBadgeShowcaseRow(
                    badgeIds = validMemberShowcase,
                    compact = true,
                    badgeProgress = entry.badgeProgress,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SharkLeagueTiersSheet(
    selectedTier: SharkTier,
    myTier: SharkTier?,
    entriesByTier: Map<SharkTier, List<LeagueEntry>>,
    tierCounts: Map<SharkTier, Int>,
    bellCurveByTier: Map<SharkTier, LeagueBellCurveStats> = emptyMap(),
    onSelectTier: (SharkTier) -> Unit,
    onApplyTierFilter: (SharkTier) -> Unit,
    onMemberClick: (LeagueEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedEntries = entriesByTier[selectedTier].orEmpty()
    val selectedBellCurve = bellCurveByTier[selectedTier]
    val relegationStartRank = SharkLeagueRules.relegationStartRank(selectedEntries.size)
    val lowerTier = SharkLeagueRules.lowerTier(selectedTier)
    val higherTier = SharkLeagueRules.higherTier(selectedTier)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.hig_f_shark_ligleri_can_egrisi_6856, SharkLeagueRules.TOTAL_LEAGUES),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.hig_herkes_cok_calistikca_guvenli_a406),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Kural özeti: İlk 3 Ek Puan + Orta Grup Lig Atlar + Son 3 Düşer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1.1f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = PODIUM_GOLD_COLOR.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, PODIUM_GOLD_COLOR.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = PODIUM_GOLD_COLOR,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.hig_i_lk_3_150_4f01),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = PODIUM_GOLD_COLOR,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.hig_orta_lig_atlar_0dc5),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(0.95f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.hig_son_3_duser_4840),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 6 Lig Seçicisi (Megalodon -> Camgöz)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(SharkLeagueRules.LADDER_HIGH_TO_LOW, key = { it.name }) { tier ->
                    val isSelected = tier == selectedTier
                    val isMyTier = tier == myTier
                    val count = tierCounts[tier] ?: 0
                    val tierAccent = tier.themeAwareAccentColor()
                    Surface(
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier
                            .width(122.dp)
                            .clip(RoundedCornerShape(SharkScale.RadiusMD))
                            .clickable { onSelectTier(tier) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(
                                        id = SharkVisualKit.getTierBadge(tier)
                                    ),
                                    contentDescription = tier.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(SharkScale.RadiusSM))
                                )
                                if (isMyTier) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(SharkScale.RadiusXS)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.hig_sen_2f0e),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = tier.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else tierAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.hig_f_kisi_son_3_duser_9002, count),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Seçili Lig Özet Kartı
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hig_f_ligi_ogrenci_1713, selectedTier.label, selectedEntries.size),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val advanceHint = if (higherTier != null) "İlk 3 + Orta → ${higherTier.label}" else "Zirve Lig"
                        val dropHint = if (lowerTier != null) "Son 3 → ${lowerTier.label}" else "Son 3 Camgöz tekrar"
                        val bcSuffix = if (selectedBellCurve != null && selectedBellCurve.totalInTier > 0) {
                            " • Ort: ${SharkLeagueRules.formatDurationShort(selectedBellCurve.tierAverageSeconds)} • Çan: ${SharkLeagueRules.formatDurationShort(selectedBellCurve.safeCutoffSeconds)}"
                        } else ""
                        Text(
                            text = "$advanceHint • $dropHint$bcSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Seçili Ligdeki Öğrenciler Listesi
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedEntries.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.hig_f_liginde_henuz_ogrenci_yok_f6eb, selectedTier.label),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.hig_bu_lige_yukselmek_icin_b4c4),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        selectedEntries,
                        key = { _, e -> "sheet_${selectedTier.name}_${e.studentId.ifBlank { e.displayName }}" }
                    ) { index, entry ->
                        val rank = index + 1
                        val rankZone = SharkLeagueRules.resolveZoneForRank(
                            rank = rank,
                            totalInTier = selectedEntries.size,
                            tier = selectedTier
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (relegationStartRank != null && rank == relegationStartRank) {
                                RelegationZoneDivider(
                                    tier = selectedTier,
                                    safeCutoffSeconds = selectedBellCurve?.safeCutoffSeconds ?: 0L
                                )
                            }
                            LeaderboardRow(
                                rank = rank,
                                entry = entry,
                                rankZone = rankZone,
                                showAdvanceBadge = selectedEntries.size > SharkLeagueRules.TOP_HIGHLIGHT_COUNT,
                                showNudgeButton = false,
                                onNudgeClick = {},
                                onMemberClick = { onMemberClick(entry) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLeagueStateCard(
    isGroupsTab: Boolean,
    selectedTier: SharkTier? = null,
    onClearTierFilter: () -> Unit = {},
    onOpenCreateGroup: () -> Unit,
    onOpenJoinByCode: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when {
                    isGroupsTab -> "Grup veya arkadaş yok"
                    selectedTier != null -> "${selectedTier.label} liginde henüz öğrenci yok"
                    else -> "Bu hafta veri yok"
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (selectedTier != null && !isGroupsTab) {
                Text(
                    text = stringResource(R.string.hig_f_haftalik_esik_72c0, SharkLeagueRules.weeklyRequirementLabel(selectedTier)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(onClick = onClearTierFilter) {
                    Text(stringResource(R.string.hig_tum_ligleri_goster_f234))
                }
            } else if (isGroupsTab) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenJoinByCode) {
                        Text(stringResource(R.string.hig_kod_gir_766e))
                    }
                    Button(onClick = onOpenCreateGroup) {
                        Text(stringResource(R.string.hig_grup_olustur_783f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateStudyGroupDialog(
    onDismiss: () -> Unit,
    onCreateGroup: (String) -> Unit
) {
    var groupName by rememberSaveable { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.hig_grup_olustur_783f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.hig_i_ptal_2517), fontWeight = FontWeight.Medium)
                }
            }
            OutlinedTextField(
                value = groupName,
                onValueChange = { groupName = it.take(40) },
                label = { Text(stringResource(R.string.hig_grup_adi_0821)) },
                singleLine = true,
                shape = SharkDesignTokens.SubCardShape,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = sharkHapticClick({ onCreateGroup(groupName) }),
                enabled = groupName.trim().length >= 2,
                shape = SharkDesignTokens.ButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(stringResource(R.string.hig_olustur_da8c), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JoinByCodeDialog(
    myFriendCode: String,
    onDismiss: () -> Unit,
    onJoinCode: (String) -> Unit
) {
    var inputCode by rememberSaveable { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.hig_kod_ile_katil_ba14),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.hig_i_ptal_2517), fontWeight = FontWeight.Medium)
                }
            }
            if (myFriendCode.isNotBlank()) {
                Surface(
                    shape = SharkDesignTokens.SubCardShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.hig_f_senin_kodun_d644, myFriendCode),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
            OutlinedTextField(
                value = inputCode,
                onValueChange = { inputCode = it.uppercase().take(12) },
                label = { Text(stringResource(R.string.hig_arkadas_grup_kodu_33f7)) },
                singleLine = true,
                shape = SharkDesignTokens.SubCardShape,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = sharkHapticClick({ onJoinCode(inputCode) }),
                enabled = inputCode.trim().length >= 4,
                shape = SharkDesignTokens.ButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(stringResource(R.string.hig_katil_020d), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LoadingIndicator(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            shape = RoundedCornerShape(SharkScale.RadiusLG)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onRetry) {
                    Text(stringResource(R.string.hig_tekrar_dene_c69e))
                }
            }
        }
    }
}
