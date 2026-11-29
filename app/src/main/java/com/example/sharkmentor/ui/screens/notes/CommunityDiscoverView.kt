package com.example.sharkmentor.ui.screens.notes

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.ai.SharkTokenQuotaManager
import com.example.sharkmentor.core.community.CommunityHubManager
import com.example.sharkmentor.core.community.CommunityItem
import com.example.sharkmentor.core.community.CommunityItemType
import com.example.sharkmentor.core.community.CommunityRewardPolicy
import com.example.sharkmentor.core.simulation.InteractiveSimulation
import com.example.sharkmentor.core.simulation.SimulationLabEngine
import com.example.sharkmentor.data.local.entity.NoteEntity
import com.example.sharkmentor.data.repository.StreakRepository
import com.example.sharkmentor.ui.components.ModernSearchBar
import com.example.sharkmentor.ui.screens.StreakGoalChallengeDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Mark 83 `Keşfet` Community Hub inside `Stüdyo`:
 * Browse, preview/run, fork, star, and publish public Notes & HTML5 Simulations.
 * Stars earn real Mentor Points, Bonus Shark AI Tokens, and `❄️` Streak Freeze rights!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityDiscoverView(
    myNotes: List<NoteEntity>,
    mySimulations: List<InteractiveSimulation>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    val items by CommunityHubManager.items.collectAsStateWithLifecycle()
    val wallet by CommunityHubManager.wallet.collectAsStateWithLifecycle()
    val isLoading by CommunityHubManager.isLoading.collectAsStateWithLifecycle()
    val rewardToast by CommunityHubManager.lastRewardToast.collectAsStateWithLifecycle()
    val quotaSnapshot by SharkTokenQuotaManager.snapshot.collectAsStateWithLifecycle()

    val streakRepo = remember(context) { StreakRepository(context) }
    val streakState by streakRepo.streakState.collectAsStateWithLifecycle()

    var selectedFilter by remember { mutableStateOf<CommunityItemType?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var readerNoteItem by remember { mutableStateOf<CommunityItem?>(null) }
    var showPublishSheet by remember { mutableStateOf(false) }
    var showFreezeDialog by remember { mutableStateOf(false) }
    var publishSubject by remember { mutableStateOf("Matematik") }

    val actorUid = remember(context) { CommunityHubManager.currentActorUid(context) }

    LaunchedEffect(context) {
        CommunityHubManager.ensureLoaded(context)
        SharkTokenQuotaManager.ensureLoaded(context)
        CommunityHubManager.refreshFromCloud(context)
    }

    LaunchedEffect(rewardToast) {
        if (!rewardToast.isNullOrBlank()) {
            Toast.makeText(context, rewardToast, Toast.LENGTH_LONG).show()
            CommunityHubManager.clearRewardToast()
        }
    }

    val filteredItems = remember(items, selectedFilter, searchQuery) {
        val q = searchQuery.trim()
        items.filter { item ->
            val typeOk = selectedFilter == null || item.type == selectedFilter
            val queryOk = q.isBlank() ||
                item.title.contains(q, ignoreCase = true) ||
                item.subject.contains(q, ignoreCase = true) ||
                item.previewText.contains(q, ignoreCase = true) ||
                item.authorName.contains(q, ignoreCase = true)
            typeOk && queryOk
        }
    }

    if (showFreezeDialog) {
        StreakGoalChallengeDialog(
            streakState = streakState,
            onSelectGoalDays = { targetDays ->
                streakRepo.setStreakGoalDays(targetDays)
            },
            onUseManualFreeze = {
                streakRepo.useManualFreezeForToday()
            },
            onDismiss = { showFreezeDialog = false }
        )
    }

    readerNoteItem?.let { noteItem ->
        AlertDialog(
            onDismissRequest = { readerNoteItem = null },
            containerColor = colorScheme.surface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = noteItem.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${noteItem.subject} • ${noteItem.authorName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = noteItem.contentOrHtml,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = CommunityHubManager.forkItemToMyStudio(context, noteItem)
                            Toast.makeText(context, res.getOrNull() ?: "Kopyalandı", Toast.LENGTH_SHORT).show()
                        }
                        readerNoteItem = null
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Stüdyoma Kopyala")
                }
            },
            dismissButton = {
                TextButton(onClick = { readerNoteItem = null }) {
                    Text("Kapat")
                }
            }
        )
    }

    if (showPublishSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPublishSheet = false },
            sheetState = sheetState,
            containerColor = colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Keşfet'te Paylaş & Ödül Kazan",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "Her yıldız: +${CommunityRewardPolicy.POINTS_PER_STAR} Puan + ${SharkTokenQuotaManager.formatCompactTokens(CommunityRewardPolicy.BONUS_TOKENS_PER_STAR)} AI Token. Her ${CommunityRewardPolicy.STARS_PER_FREEZE} yıldızda +1 ❄️ Seri Dondurma Hakkı!",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.primary
                )

                OutlinedTextField(
                    value = publishSubject,
                    onValueChange = { if (it.length <= 32) publishSubject = it },
                    label = { Text("Ders Etiketi (Notlar için)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (mySimulations.isNotEmpty()) {
                    Text(
                        text = "Kayıtlı Simülasyonların (${mySimulations.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    mySimulations.take(10).forEach { sim ->
                        Surface(
                            onClick = {
                                scope.launch {
                                    val res = CommunityHubManager.publishSimulation(context, sim)
                                    res.onSuccess {
                                        Toast.makeText(context, "\"${sim.title}\" Keşfet'te yayınlandı! 🚀", Toast.LENGTH_SHORT).show()
                                        showPublishSheet = false
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Yayınlanamadı", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sim.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${sim.subject.ifBlank { "Simülasyon" }} • Canlı HTML5", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.CloudUpload, null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Text(
                    text = "Notların (${myNotes.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                if (myNotes.isEmpty()) {
                    Text(
                        text = "Henüz paylaşılacak notun yok. Notlar sekmesinden yeni bir özet oluşturup burada paylaşabilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                } else {
                    myNotes.take(15).forEach { note ->
                        Surface(
                            onClick = {
                                scope.launch {
                                    val res = CommunityHubManager.publishNote(context, note, publishSubject)
                                    res.onSuccess {
                                        Toast.makeText(context, "\"${note.title}\" Keşfet'te yayınlandı! ⭐", Toast.LENGTH_SHORT).show()
                                        showPublishSheet = false
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Yayınlanamadı", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        note.title.ifBlank { "Başlıksız Not" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        note.content.replace(Regex("""\s+"""), " ").take(70),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.CloudUpload, null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Creator Rewards + Live Freeze Rights Wallet Card
        item {
            Surface(
                onClick = { showFreezeDialog = true },
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.primaryContainer.copy(alpha = 0.38f),
                border = BorderStroke(0.6.dp, colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Üretici Cüzdanın & Dondurma Hakları",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Her ${CommunityRewardPolicy.STARS_PER_FREEZE} ⭐ = +1 ❄️ (Sonraki hakka ${CommunityRewardPolicy.STARS_PER_FREEZE - wallet.starsTowardNextFreeze} ⭐)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { showPublishSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Yayınla", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WalletStatPill(
                            icon = Icons.Rounded.Star,
                            text = "${wallet.totalStarsReceived} ⭐",
                            tint = colorScheme.primary
                        )
                        WalletStatPill(
                            icon = Icons.Rounded.EmojiEvents,
                            text = "+${wallet.totalPointsEarned} Puan",
                            tint = colorScheme.secondary
                        )
                        WalletStatPill(
                            icon = Icons.Rounded.Bolt,
                            text = "+${SharkTokenQuotaManager.formatCompactTokens(quotaSnapshot.bonusTokens)} Bonus Token",
                            tint = colorScheme.tertiary
                        )
                        WalletStatPill(
                            icon = Icons.Rounded.AcUnit,
                            text = "${streakState.streakFreezeAvailable} ❄️ Hak",
                            tint = colorScheme.primary
                        )
                    }
                }
            }
        }

        // Search + Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Keşfet'te not, ders veya simülasyon ara...",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChipPill("Tümü", selectedFilter == null) { selectedFilter = null }
                        FilterChipPill("Notlar", selectedFilter == CommunityItemType.NOTE) { selectedFilter = CommunityItemType.NOTE }
                        FilterChipPill("Simülasyon", selectedFilter == CommunityItemType.SIMULATION) { selectedFilter = CommunityItemType.SIMULATION }
                    }
                    IconButton(
                        onClick = { scope.launch { CommunityHubManager.refreshFromCloud(context) } },
                        enabled = !isLoading,
                        modifier = Modifier.size(32.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Yenile", tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Feed Items
        items(filteredItems, key = { it.id }) { item ->
            val alreadyStarred = actorUid in item.starredByUids
            val isOwn = item.authorUid == actorUid
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    0.6.dp,
                    if (item.type == CommunityItemType.SIMULATION) colorScheme.primary.copy(alpha = 0.28f)
                    else colorScheme.outlineVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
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
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (item.type == CommunityItemType.SIMULATION) {
                                    colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    colorScheme.secondary.copy(alpha = 0.14f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.type == CommunityItemType.SIMULATION) Icons.Rounded.Bolt else Icons.Rounded.StickyNote2,
                                        contentDescription = null,
                                        tint = if (item.type == CommunityItemType.SIMULATION) colorScheme.primary else colorScheme.secondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${item.type.label} • ${item.subject}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.type == CommunityItemType.SIMULATION) colorScheme.primary else colorScheme.secondary
                                    )
                                }
                            }
                            Text(
                                text = item.authorName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isOwn && !item.isCuratedStarter) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        CommunityHubManager.reportAndHideItem(context, item.id)
                                        Toast.makeText(context, "İçerik bildirildi ve gizlendi.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Rounded.Flag, contentDescription = "Bildir", tint = colorScheme.onSurfaceVariant.copy(alpha = 0.55f), modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = {
                                    if (item.type == CommunityItemType.SIMULATION) {
                                        SimulationLabEngine.openSimulationPreview(
                                            InteractiveSimulation(
                                                id = item.id,
                                                title = item.title,
                                                subject = item.subject,
                                                description = item.previewText,
                                                htmlContent = item.contentOrHtml,
                                                createdAtMillis = item.createdAtMillis,
                                                isBuiltIn = false
                                            )
                                        )
                                    } else {
                                        readerNoteItem = item
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.type == CommunityItemType.SIMULATION) Icons.Rounded.PlayArrow else Icons.Rounded.StickyNote2,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (item.type == CommunityItemType.SIMULATION) "Çalıştır" else "Oku",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onPrimary
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    scope.launch {
                                        val res = CommunityHubManager.forkItemToMyStudio(context, item)
                                        Toast.makeText(context, res.getOrNull() ?: "Kopyalandı", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "Kopyala (${item.forkCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                scope.launch {
                                    val res = CommunityHubManager.starItem(context, item.id)
                                    res.onSuccess { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Yıldızlanamadı", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (alreadyStarred) colorScheme.primary.copy(alpha = 0.16f) else colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.5.dp, if (alreadyStarred) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Yıldızla",
                                    tint = if (alreadyStarred) colorScheme.primary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${item.starCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (alreadyStarred) colorScheme.primary else colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: androidx.compose.ui.graphics.Color
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colorScheme.surface.copy(alpha = 0.85f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colorScheme.primary else colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}
