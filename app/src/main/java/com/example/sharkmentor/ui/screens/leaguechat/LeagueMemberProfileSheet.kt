package com.example.sharkmentor.ui.screens.leaguechat

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharkmentor.core.badges.BadgeTier
import com.example.sharkmentor.core.badges.SharkBadgeCatalog
import com.example.sharkmentor.core.badges.SharkBadgeChip
import com.example.sharkmentor.core.badges.SharkBadgeDef
import com.example.sharkmentor.core.league.SharkCardManager
import com.example.sharkmentor.core.league.SharkCardSnapshot
import com.example.sharkmentor.core.util.SharkAvatar
import com.example.sharkmentor.ui.components.SharkCardPreviewDialog
import com.example.sharkmentor.ui.viewmodel.LeagueEntry

/**
 * Member profile modal sheet displaying real name, weekly study stats & bonus breakdown,
 * Mentor Points, clickable 5-badge showcase with tier detail inspection, request-approved
 * DM action, and Block / Report moderation.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LeagueMemberProfileSheet(
    entry: LeagueEntry,
    existingDmStatus: String? = null, // null / "NONE" / "PENDING" / "ACCEPTED" / "REJECTED"
    isBlocked: Boolean = false,
    onDismiss: () -> Unit,
    onSendDmRequest: (entry: LeagueEntry, note: String) -> Unit,
    onOpenAcceptedDm: (entry: LeagueEntry) -> Unit = {},
    onBlockUser: (entry: LeagueEntry, block: Boolean) -> Unit = { _, _ -> },
    onReportUser: (entry: LeagueEntry, reason: String, details: String) -> Unit = { _, _, _ -> },
    isIncomingDmRequest: Boolean = false,
    onAcceptDmRequest: (() -> Unit)? = null,
    onRejectDmRequest: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val realName = remember(entry.rawName, entry.displayName) {
        val raw = entry.rawName.trim()
        if (raw.isNotBlank()) raw else entry.displayName.removePrefix("Sen (").removeSuffix(")")
    }
    val hours = entry.weeklyFocusSeconds / 3600L
    val mins = (entry.weeklyFocusSeconds % 3600L) / 60L
    val cappedBonusMins = entry.cappedBonusSeconds / 60L
    val effHours = entry.effectiveLeagueSeconds / 3600L
    val effMins = (entry.effectiveLeagueSeconds % 3600L) / 60L

    val context = LocalContext.current
    var noteInput by rememberSaveable(entry.studentId) { mutableStateOf("") }
    var showBlockConfirmDialog by rememberSaveable(entry.studentId) { mutableStateOf(false) }
    var showReportDialog by rememberSaveable(entry.studentId) { mutableStateOf(false) }
    var inspectedBadge by remember(entry.studentId) { mutableStateOf<SharkBadgeDef?>(null) }
    var memberSharkCard by remember(entry.studentId) { mutableStateOf<SharkCardSnapshot?>(null) }
    var isMemberCardPublic by remember(entry.studentId) { mutableStateOf(false) }
    var showSharkCardModal by remember(entry.studentId) { mutableStateOf(false) }

    LaunchedEffect(entry.studentId, entry.isCurrentUser) {
        if (entry.isCurrentUser) {
            SharkCardManager.ensureLoaded(context)
            val mine = SharkCardManager.myCard.value
            val resolved = if (mine.updatedAtMillis > 0L) mine else SharkCardManager.refreshCard(context, syncToCloud = false)
            memberSharkCard = resolved
            isMemberCardPublic = true
        } else if (entry.studentId.isNotBlank()) {
            val (pub, fetched) = SharkCardManager.fetchMemberPublicCardCached(context, entry.studentId)
            isMemberCardPublic = pub
            memberSharkCard = fetched
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SharkAvatar(
                        avatarBase64 = entry.avatarBase64,
                        avatarPresetId = entry.avatarPresetId,
                        displayName = realName,
                        size = 66.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = realName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusSM),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = entry.tier.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (entry.isStudyingNow) {
                                Surface(
                                    shape = RoundedCornerShape(SharkScale.RadiusSM),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                ) {
                                    val cleanActiveSubject = com.example.sharkmentor.core.coaching.CoachingEngine
                                        .formatCleanLeagueSubject(entry.activeSubject.orEmpty())
                                    Text(
                                        text = if (cleanActiveSubject.isNotBlank()) "Masada • $cleanActiveSubject" else "Şu An Masada",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Metrics row: Haftalık Odak, Mentor Puanı, Seri
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MemberStatTile(
                    label = "Haftalık Odak",
                    value = "${hours}s ${mins}dk",
                    modifier = Modifier.weight(1f)
                )
                MemberStatTile(
                    label = "Mentor Puanı",
                    value = "${entry.mentorPoints} P",
                    icon = Icons.Default.Star,
                    modifier = Modifier.weight(1f)
                )
                MemberStatTile(
                    label = "Su Serisi",
                    value = "${entry.streakDays} gün",
                    icon = Icons.Rounded.WaterDrop,
                    modifier = Modifier.weight(1f)
                )
            }

            if (cappedBonusMins > 0L) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = stringResource(R.string.hig_f_lig_siralama_suresi_s_605d, effHours, effMins, hours, mins, cappedBonusMins),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (isMemberCardPublic && memberSharkCard != null) {
                OutlinedButton(
                    onClick = sharkHapticClick({ showSharkCardModal = true }),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.hig_shark_kartini_gor_5063),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 5 Rozet Vitrini
            val validShowcaseBadges = remember(entry.showcaseBadges) {
                entry.showcaseBadges
                    .mapNotNull { SharkBadgeCatalog.findById(it) }
                    .distinctBy { it.id }
                    .take(SharkBadgeCatalog.MAX_SHOWCASE_BADGES)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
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
                        Text(
                            text = stringResource(R.string.hig_5_rozet_vi_tri_19c8),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (validShowcaseBadges.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.hig_detay_icin_dokun_7c49),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (validShowcaseBadges.isEmpty()) {
                        Text(
                            text = stringResource(R.string.hig_bu_ogrenci_henuz_vitrin_77b2),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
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
                                    compact = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(SharkScale.RadiusMD))
                                        .clickable { inspectedBadge = badge }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            if (!entry.isCurrentUser && entry.studentId.isNotBlank()) {
                if (isBlocked) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = stringResource(R.string.hig_bu_ogrenciyi_engelledin_mesajl_9048),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                } else {
                    when (existingDmStatus) {
                        "ACCEPTED" -> {
                            Button(
                                onClick = sharkHapticClick({
                                    onDismiss()
                                    onOpenAcceptedDm(entry)
                                }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(SharkScale.RadiusMD)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Forum,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.hig_onayli_direkt_sohbeti_ac_9de9), fontWeight = FontWeight.Bold)
                            }
                        }

                        "PENDING" -> { 
                            if (isIncomingDmRequest && onAcceptDmRequest != null && onRejectDmRequest != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                    Button(
                                        onClick = sharkHapticClick({ onAcceptDmRequest(); onDismiss() }),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                                        ) { Text(stringResource(R.string.hig_i_stegi_onayla_38f2), fontWeight = FontWeight.Bold) }
                                    OutlinedButton(
                                        onClick = sharkHapticClick({ onRejectDmRequest(); onDismiss() }),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) { Text(stringResource(R.string.hig_reddet_08b2), fontWeight = FontWeight.Bold) }
                                    } } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = stringResource(R.string.hig_i_stek_gonderildi_onay_0346),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }}

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = stringResource(R.string.hig_i_stek_onayli_direkt_4e5f),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedTextField(
                                    value = noteInput,
                                    onValueChange = { noteInput = it.take(140) },
                                    label = { Text(stringResource(R.string.hig_kisa_not_istege_bagli_00da)) },
                                    placeholder = { Text("Örn: Merhaba, bir soru hakkında danışabilir miyim?") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = sharkHapticClick({
                                        val cleanNote = noteInput.trim().ifBlank {
                                            "Soru & çalışma hakkında direkt mesaj isteği"
                                        }
                                        onSendDmRequest(entry, cleanNote)
                                        onDismiss()
                                    }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.hig_soru_mesaj_i_stegi_bc83), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                // Moderation actions: Block & Report
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = sharkHapticClick({
                            if (isBlocked) {
                                onBlockUser(entry, false)
                                onDismiss()
                            } else {
                                showBlockConfirmDialog = true
                            }
                        }),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        border = BorderStroke(
                            1.dp,
                            if (isBlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                        )
                    ) {
                        Icon(
                            imageVector = if (isBlocked) Icons.Default.CheckCircle else Icons.Default.Block,
                            contentDescription = null,
                            tint = if (isBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBlocked) "Engeli Kaldır" else "Engelle",
                            color = if (isBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = sharkHapticClick({ showReportDialog = true }),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.hig_sikayet_et_39de),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                ) {
                    Text(stringResource(R.string.hig_kapat_4336))
                }
            }
        }
    }

    if (showBlockConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showBlockConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.hig_f_engellensin_mi_f380, realName),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.hig_engellediginizde_bu_kullanicin_5320),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = sharkHapticClick({
                        showBlockConfirmDialog = false
                        onBlockUser(entry, true)
                        onDismiss()
                    }),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.hig_engelle_5430), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = sharkHapticClick({ showBlockConfirmDialog = false })) {
                    Text(stringResource(R.string.hig_vazgec_bf81))
                }
            }
        )
    }

    if (showReportDialog) {
        ReportMemberDialog(
            targetName = realName,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                showReportDialog = false
                onReportUser(entry, reason, details)
                onDismiss()
            }
        )
    }

    inspectedBadge?.let { badge ->
        BadgeTierDetailDialog(
            badge = badge,
            rawCount = entry.badgeProgress[badge.id] ?: 0,
            isLegacyUnlocked = true,
            ownerLabel = realName,
            onDismiss = { inspectedBadge = null }
        )
    }

    if (showSharkCardModal && memberSharkCard != null) {
        SharkCardPreviewDialog(
            card = memberSharkCard!!,
            avatarBase64 = entry.avatarBase64,
            avatarPresetId = entry.avatarPresetId,
            onDismiss = { showSharkCardModal = false }
        )
    }
}

@Composable
private fun ReportMemberDialog(
    targetName: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = remember {
        listOf(
            "Hakaret veya saygısız üslup",
            "Spam veya reklam içeriği",
            "Ders dışı uygunsuz paylaşım",
            "Sahte puan / çözüm suistimali"
        )
    }
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.hig_f_hakkinda_sikayet_d50b, targetName),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.hig_lutfen_sikayet_nedenini_sec_08d2),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (selectedReason == reason),
                            onClick = { selectedReason = reason }
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(240) },
                    label = { Text(stringResource(R.string.hig_ek_aciklama_istege_bagli_db28)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = sharkHapticClick({ onSubmit(selectedReason, details) })
            ) {
                Text(stringResource(R.string.hig_sikayeti_gonder_f838), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.hig_i_ptal_2517))
            }
        }
    )
}

@Composable
private fun MemberStatTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(SharkScale.RadiusMD),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
