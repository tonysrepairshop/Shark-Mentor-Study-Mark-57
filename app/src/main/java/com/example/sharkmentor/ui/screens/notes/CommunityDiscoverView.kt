package com.example.sharkmentor.ui.screens.notes

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.sharkmentor.core.ai.SharkTokenQuotaManager
import com.example.sharkmentor.core.community.CommunityDeckCodec
import com.example.sharkmentor.core.community.CommunityHubManager
import com.example.sharkmentor.core.community.CommunityItem
import com.example.sharkmentor.core.community.CommunityItemType
import com.example.sharkmentor.core.community.CommunityRewardPolicy
import com.example.sharkmentor.core.flashcard.GeneratedNotePodcast
import com.example.sharkmentor.core.flashcard.NotePodcastEngine
import com.example.sharkmentor.core.flashcard.SmartFlashcardDeck
import com.example.sharkmentor.core.flashcard.SmartFlashcardManager
import com.example.sharkmentor.core.simulation.InteractiveSimulation
import com.example.sharkmentor.core.simulation.SimulationLabEngine
import com.example.sharkmentor.core.util.ImportedPdfDocument
import com.example.sharkmentor.core.util.PdfLibraryManager
import com.example.sharkmentor.data.local.entity.NoteEntity
import com.example.sharkmentor.data.repository.StreakRepository
import com.example.sharkmentor.ui.components.ModernSearchBar
import com.example.sharkmentor.ui.screens.StreakGoalChallengeDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal data class PendingCommunityPublishTarget(
    val type: CommunityItemType,
    val title: String,
    val defaultSubject: String = "Genel",
    val defaultTopic: String = "",
    val note: NoteEntity? = null,
    val pdf: ImportedPdfDocument? = null,
    val deck: SmartFlashcardDeck? = null,
    val simulation: InteractiveSimulation? = null
)

/**
 * Reusable Confirmation Modal required before ANY item is published publicly to `Keşfet`.
 * Prevents accidental public sharing and lets the author review/edit Subject & Topic first.
 */
@Composable
internal fun PublicPublishConfirmDialog(
    target: PendingCommunityPublishTarget,
    isPublishing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (subject: String, topic: String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var subjectText by remember(target) { mutableStateOf(target.defaultSubject.ifBlank { "Genel" }) }
    var topicText by remember(target) { mutableStateOf(target.defaultTopic) }

    AlertDialog(
        onDismissRequest = { if (!isPublishing) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.CloudUpload,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Herkese Açık Yayınla — Emin misin?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = target.type.label.uppercase(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary
                        )
                        Text(
                            text = target.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.hig_bu_icerik_tum_shark_3913),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = subjectText,
                    onValueChange = { subjectText = it },
                    label = { Text(stringResource(R.string.hig_ders_db3c)) },
                    singleLine = true,
                    enabled = !isPublishing,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topicText,
                    onValueChange = { topicText = it },
                    label = { Text(stringResource(R.string.hig_konu_i_stege_bagli_0890)) },
                    singleLine = true,
                    enabled = !isPublishing,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isPublishing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.hig_kesfet_e_yayinlaniyor_ecf6), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isPublishing,
                onClick = { onConfirm(subjectText.trim().ifBlank { "Genel" }, topicText.trim()) }
            ) {
                Text(stringResource(R.string.hig_evet_yayinla_db40), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(enabled = !isPublishing, onClick = onDismiss) {
                Text(stringResource(R.string.hig_vazgec_bf81))
            }
        }
    )
}

private enum class DiscoverFeedFilter(val label: String) {
    ALL("Tümü"),
    NOTE("Notlar"),
    PDF("PDF"),
    FLASHCARD_DECK("Kartlar"),
    SIMULATION("Simülasyon"),
    MY_POSTS("Paylaşımlarım")
}

/**
 * Mark 84 `Keşfet` Opening View inside `Stüdyo`:
 * - Top lightweight editorial **Mini Sergi Paneli** (NOT a heavy dashboard):
 *   horizontal swipeable quick-access strip for Recent PDFs, Recent Notes, Recent Flashcard Decks,
 *   Cached Podcasts, and 1-3-7 Error Bank shortcut.
 * - Below: Horizontal swipeable Quick-Discover showcase + full real-data Community Hub supporting
 *   Notes, PDFs, Flashcard Decks, and Simulations with Confirmation Dialog, Author Edit & Delete,
 *   anti-plagiarism fork lock, and Stars -> Points + Bonus AI Tokens + `❄️` Streak Freeze rewards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityDiscoverView(
    myNotes: List<NoteEntity>,
    myPdfs: List<ImportedPdfDocument>,
    mySimulations: List<InteractiveSimulation>,
    dueErrorCount: Int,
    onOpenNote: (NoteEntity) -> Unit,
    onOpenPdf: (ImportedPdfDocument) -> Unit,
    onOpenFlashcardDeck: (String) -> Unit,
    onOpenPodcastPlayer: () -> Unit,
    onOpenErrorBankTab: () -> Unit,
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
    val myDecks by SmartFlashcardManager.savedDecks.collectAsStateWithLifecycle()

    var cachedPodcasts by remember { mutableStateOf<List<GeneratedNotePodcast>>(emptyList()) }

    val streakRepo = remember(context) { StreakRepository(context) }
    val streakState by streakRepo.streakState.collectAsStateWithLifecycle()

    var selectedFilter by remember { mutableStateOf(DiscoverFeedFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var readerNoteItem by remember { mutableStateOf<CommunityItem?>(null) }
    var previewDeckItem by remember { mutableStateOf<CommunityItem?>(null) }
    var previewPdfItem by remember { mutableStateOf<CommunityItem?>(null) }
    var showPublishSheet by remember { mutableStateOf(false) }
    var pendingPublishTarget by remember { mutableStateOf<PendingCommunityPublishTarget?>(null) }
    var isPublishingNow by remember { mutableStateOf(false) }
    var isForkingItemId by remember { mutableStateOf<String?>(null) }
    var itemToEdit by remember { mutableStateOf<CommunityItem?>(null) }
    var itemToDelete by remember { mutableStateOf<CommunityItem?>(null) }
    var showFreezeDialog by remember { mutableStateOf(false) }

    val actorUid = remember(context) { CommunityHubManager.currentActorUid(context) }

    LaunchedEffect(context) {
        CommunityHubManager.ensureLoaded(context)
        SmartFlashcardManager.ensureLoaded(context)
        SharkTokenQuotaManager.ensureLoaded(context)
        cachedPodcasts = withContext(Dispatchers.IO) { NotePodcastEngine.listCachedEpisodes(context) }
        CommunityHubManager.refreshFromCloud(context)
    }

    LaunchedEffect(rewardToast) {
        if (!rewardToast.isNullOrBlank()) {
            Toast.makeText(context, rewardToast, Toast.LENGTH_LONG).show()
            CommunityHubManager.consumeRewardToast()
        }
    }

    val filteredItems = remember(items, selectedFilter, searchQuery, actorUid) {
        val q = searchQuery.trim()
        items.filter { item ->
            val filterOk = when (selectedFilter) {
                DiscoverFeedFilter.ALL -> true
                DiscoverFeedFilter.NOTE -> item.type == CommunityItemType.NOTE
                DiscoverFeedFilter.PDF -> item.type == CommunityItemType.PDF
                DiscoverFeedFilter.FLASHCARD_DECK -> item.type == CommunityItemType.FLASHCARD_DECK
                DiscoverFeedFilter.SIMULATION -> item.type == CommunityItemType.SIMULATION
                DiscoverFeedFilter.MY_POSTS -> item.authorUid == actorUid
            }
            val queryOk = q.isBlank() ||
                item.title.contains(q, ignoreCase = true) ||
                item.subject.contains(q, ignoreCase = true) ||
                item.topic.contains(q, ignoreCase = true) ||
                item.previewText.contains(q, ignoreCase = true) ||
                item.authorName.contains(q, ignoreCase = true)
            filterOk && queryOk
        }
    }

    val quickFeaturedItems = remember(items) {
        items.take(8)
    }

    // 1. Public Publish Confirmation Dialog (ALWAYS shown before publishing!)
    pendingPublishTarget?.let { target ->
        PublicPublishConfirmDialog(
            target = target,
            isPublishing = isPublishingNow,
            onDismiss = { pendingPublishTarget = null },
            onConfirm = { chosenSubject, chosenTopic ->
                isPublishingNow = true
                scope.launch {
                    val result = when (target.type) {
                        CommunityItemType.NOTE -> {
                            val n = target.note
                            if (n != null) CommunityHubManager.publishNote(context, n, chosenSubject, chosenTopic)
                            else Result.failure(IllegalStateException("Not bulunamadı"))
                        }
                        CommunityItemType.PDF -> {
                            val p = target.pdf
                            if (p != null) CommunityHubManager.publishPdf(context, p, chosenSubject, chosenTopic)
                            else Result.failure(IllegalStateException("PDF bulunamadı"))
                        }
                        CommunityItemType.FLASHCARD_DECK -> {
                            val d = target.deck
                            if (d != null) CommunityHubManager.publishFlashcardDeck(context, d, chosenSubject, chosenTopic)
                            else Result.failure(IllegalStateException("Kart destesi bulunamadı"))
                        }
                        CommunityItemType.SIMULATION -> {
                            val s = target.simulation
                            if (s != null) CommunityHubManager.publishSimulation(context, s, chosenSubject, chosenTopic)
                            else Result.failure(IllegalStateException("Simülasyon bulunamadı"))
                        }
                    }
                    isPublishingNow = false
                    result.onSuccess {
                        pendingPublishTarget = null
                        showPublishSheet = false
                        Toast.makeText(context, "\"${target.title}\" Keşfet'te yayınlandı! ⭐", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Yayınlanamadı", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    // 2. Own Post Edit Dialog
    itemToEdit?.let { editing ->
        var editTitle by remember(editing.id) { mutableStateOf(editing.title) }
        var editSubject by remember(editing.id) { mutableStateOf(editing.subject) }
        var editTopic by remember(editing.id) { mutableStateOf(editing.topic) }
        var editPreview by remember(editing.id) { mutableStateOf(editing.previewText) }
        var editContent by remember(editing.id) { mutableStateOf(editing.contentOrHtml) }
        var isSavingEdit by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSavingEdit) itemToEdit = null },
            title = { Text(stringResource(R.string.hig_paylasimini_duzenle_9599), fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text(stringResource(R.string.hig_baslik_0266)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editSubject,
                        onValueChange = { editSubject = it },
                        label = { Text(stringResource(R.string.hig_ders_db3c)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editTopic,
                        onValueChange = { editTopic = it },
                        label = { Text(stringResource(R.string.hig_konu_128e)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (editing.type == CommunityItemType.NOTE) {
                        OutlinedTextField(
                            value = editContent,
                            onValueChange = { editContent = it },
                            label = { Text(stringResource(R.string.hig_not_i_cerigi_18d8)) },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = editPreview,
                            onValueChange = { editPreview = it },
                            label = { Text(stringResource(R.string.hig_kisa_aciklama_3f1a)) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingEdit,
                    onClick = {
                        isSavingEdit = true
                        scope.launch {
                            val res = CommunityHubManager.updateOwnItem(
                                context = context,
                                itemId = editing.id,
                                newTitle = editTitle,
                                newSubject = editSubject,
                                newTopic = editTopic,
                                newPreviewText = editPreview,
                                newContentOrHtml = if (editing.type == CommunityItemType.NOTE) editContent else null
                            )
                            isSavingEdit = false
                            res.onSuccess {
                                itemToEdit = null
                                Toast.makeText(context, "Paylaşımın güncellendi ✓", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Güncellenemedi", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text(if (isSavingEdit) "Kaydediliyor..." else "Kaydet")
                }
            },
            dismissButton = {
                TextButton(enabled = !isSavingEdit, onClick = { itemToEdit = null }) {
                    Text(stringResource(R.string.hig_vazgec_bf81))
                }
            }
        )
    }

    // 3. Own Post Delete Confirmation Dialog
    itemToDelete?.let { deleting ->
        var isDeletingNow by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!isDeletingNow) itemToDelete = null },
            title = { Text(stringResource(R.string.hig_paylasimi_sil_b9a5), fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${deleting.title}\" paylaşımını Keşfet'ten kalıcı olarak silmek istediğine emin misin?")
            },
            confirmButton = {
                Button(
                    enabled = !isDeletingNow,
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.error),
                    onClick = {
                        isDeletingNow = true
                        scope.launch {
                            val res = CommunityHubManager.deleteOwnItem(context, deleting.id)
                            isDeletingNow = false
                            res.onSuccess {
                                itemToDelete = null
                                Toast.makeText(context, "Paylaşım Keşfet'ten silindi.", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Silinemedi", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text(if (isDeletingNow) "Siliniyor..." else "Evet, Sil")
                }
            },
            dismissButton = {
                TextButton(enabled = !isDeletingNow, onClick = { itemToDelete = null }) {
                    Text(stringResource(R.string.hig_vazgec_bf81))
                }
            }
        )
    }

    // 4. Freeze Rights Dialog
    if (showFreezeDialog) {
        StreakGoalChallengeDialog(
            streakState = streakState,
            onSelectGoalDays = { days ->
                streakRepo.setStreakGoalDays(days)
                Toast.makeText(context, "$days günlük seri hedefin kilitlendi!", Toast.LENGTH_SHORT).show()
            },
            onUseManualFreeze = {
                streakRepo.useManualFreezeForToday()
            },
            onDismiss = { showFreezeDialog = false }
        )
    }

    // 5. Public Note Reader Modal
    readerNoteItem?.let { noteItem ->
        AlertDialog(
            onDismissRequest = { readerNoteItem = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(noteItem.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${noteItem.subject} • ${noteItem.authorName}", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                }
            },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(noteItem.contentOrHtml, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurface)
                }
            },
            confirmButton = {
                Button(onClick = sharkHapticClick({
                    scope.launch {
                        val res = CommunityHubManager.forkItemToMyStudio(context, noteItem)
                        res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                            .onFailure { Toast.makeText(context, it.message ?: "Kopyalanamadı", Toast.LENGTH_SHORT).show() }
                        readerNoteItem = null
                    }
                })) {
                    Text(stringResource(R.string.hig_studyoma_kopyala_f5ae))
                }
            },
            dismissButton = {
                TextButton(onClick = sharkHapticClick({ readerNoteItem = null })) { Text(stringResource(R.string.hig_kapat_4336)) }
            }
        )
    }

    // 6. Public Flashcard Deck Flip Preview Modal
    previewDeckItem?.let { deckItem ->
        val previewCards = remember(deckItem.id) { CommunityDeckCodec.decode(deckItem.contentOrHtml) }
        var cardIdx by remember(deckItem.id) { mutableIntStateOf(0) }
        var flipped by remember(deckItem.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { previewDeckItem = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(deckItem.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.hig_f_kart_d89f, deckItem.subject, previewCards.size, deckItem.authorName), style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                }
            },
            text = {
                if (previewCards.isEmpty()) {
                    Text(stringResource(R.string.hig_onizlenecek_kart_bulunamadi_d771))
                } else {
                    val c = previewCards[cardIdx % previewCards.size]
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            onClick = { flipped = !flipped },
                            shape = RoundedCornerShape(SharkScale.RadiusLG),
                            color = if (flipped) colorScheme.secondaryContainer.copy(alpha = 0.55f) else colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(0.8.dp, colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (flipped) "CEVAP (Ön yüze dönmek için dokun)" else "SORU (Cevabı görmek için dokun)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary
                                )
                                Text(
                                    text = if (flipped) c.back else c.front,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = sharkHapticClick({
                                cardIdx = if (cardIdx <= 0) previewCards.lastIndex else cardIdx - 1
                                flipped = false
                            })) { Text(stringResource(R.string.hig_onceki_ffd4)) }
                            Text("${(cardIdx % previewCards.size) + 1} / ${previewCards.size}", style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = sharkHapticClick({
                                cardIdx = (cardIdx + 1) % previewCards.size
                                flipped = false
                            })) { Text(stringResource(R.string.hig_sonraki_62a9)) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = sharkHapticClick({
                    scope.launch {
                        val res = CommunityHubManager.forkItemToMyStudio(context, deckItem)
                        res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                            .onFailure { Toast.makeText(context, it.message ?: "Eklenemedi", Toast.LENGTH_LONG).show() }
                        previewDeckItem = null
                    }
                })) {
                    Text(stringResource(R.string.hig_kartlarima_ekle_45ab))
                }
            },
            dismissButton = {
                TextButton(onClick = sharkHapticClick({ previewDeckItem = null })) { Text(stringResource(R.string.hig_kapat_4336)) }
            }
        )
    }

    // 7. Public PDF Preview & Download Modal
    previewPdfItem?.let { pdfItem ->
        AlertDialog(
            onDismissRequest = { previewPdfItem = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(pdfItem.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${pdfItem.subject} • ${pdfItem.authorName}", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val meta = buildList {
                        if (pdfItem.pageCount > 0) add("${pdfItem.pageCount} sayfa")
                        if (pdfItem.fileSizeBytes > 0L) add(PdfLibraryManager.formatFileSize(pdfItem.fileSizeBytes))
                    }.joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colorScheme.primary)
                    }
                    Text(
                        text = pdfItem.previewText.ifBlank { "Bu PDF belgesini Stüdyo → PDF kütüphanene indirip üzerinde çizim ve not alarak çalışabilirsin." },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = sharkHapticClick({
                    isForkingItemId = pdfItem.id
                    previewPdfItem = null
                    scope.launch {
                        val res = CommunityHubManager.forkItemToMyStudio(context, pdfItem)
                        isForkingItemId = null
                        res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                            .onFailure { Toast.makeText(context, it.message ?: "İndirilemedi", Toast.LENGTH_LONG).show() }
                    }
                })) {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.hig_pdf_lerime_i_ndir_a7ca))
                }
            },
            dismissButton = {
                TextButton(onClick = sharkHapticClick({ previewPdfItem = null })) { Text(stringResource(R.string.hig_kapat_4336)) }
            }
        )
    }

    // 8. Publish Picker Sheet (Notes + PDFs + Flashcard Decks + Simulations — blocks forked copies!)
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
                Text(stringResource(R.string.hig_kesfet_te_paylas_284b), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = stringResource(R.string.hig_kendi_ozgun_notlarini_pdf_bebc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )

                // Notes
                if (myNotes.isNotEmpty()) {
                    Text(stringResource(R.string.hig_f_notlarim_dc11, myNotes.size), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    myNotes.take(10).forEach { note ->
                        val isForked = CommunityHubManager.isLocalItemForkedFromCommunity(context, note.id, note.title, note.content)
                        PublishPickerRow(
                            icon = Icons.Rounded.StickyNote2,
                            title = note.title.ifBlank { "İsimsiz Not" },
                            subtitle = NoteRichTextHelper.toPlainText(note.content).take(75),
                            isForkedBlocked = isForked,
                            onSelect = {
                                pendingPublishTarget = PendingCommunityPublishTarget(
                                    type = CommunityItemType.NOTE,
                                    title = note.title.ifBlank { "Ders Notu" },
                                    note = note
                                )
                            }
                        )
                    }
                }

                // PDFs
                if (myPdfs.isNotEmpty()) {
                    Text(stringResource(R.string.hig_f_pdf_lerim_2503, myPdfs.size), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    myPdfs.take(10).forEach { pdf ->
                        val isForked = CommunityHubManager.isLocalItemForkedFromCommunity(context, pdf.id, pdf.title, pdf.displayName)
                        val meta = "${pdf.pageCount} sayfa • ${PdfLibraryManager.formatFileSize(pdf.fileSizeBytes)}"
                        PublishPickerRow(
                            icon = Icons.Rounded.PictureAsPdf,
                            title = pdf.title.ifBlank { pdf.displayName },
                            subtitle = meta,
                            isForkedBlocked = isForked,
                            onSelect = {
                                pendingPublishTarget = PendingCommunityPublishTarget(
                                    type = CommunityItemType.PDF,
                                    title = pdf.title.ifBlank { pdf.displayName },
                                    pdf = pdf
                                )
                            }
                        )
                    }
                }

                // Flashcard Decks
                if (myDecks.isNotEmpty()) {
                    Text(stringResource(R.string.hig_f_calisma_karti_destelerim_3c5b, myDecks.size), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    myDecks.take(10).forEach { deck ->
                        val isForked = CommunityHubManager.isLocalItemForkedFromCommunity(context, deck.id, deck.name)
                        PublishPickerRow(
                            icon = Icons.Rounded.Style,
                            title = deck.name,
                            subtitle = "${deck.cards.size} soru-cevap kartı",
                            isForkedBlocked = isForked,
                            onSelect = {
                                pendingPublishTarget = PendingCommunityPublishTarget(
                                    type = CommunityItemType.FLASHCARD_DECK,
                                    title = deck.name,
                                    defaultSubject = deck.cards.firstOrNull()?.subject?.ifBlank { "Genel" } ?: "Genel",
                                    deck = deck
                                )
                            }
                        )
                    }
                }

                // Simulations
                if (mySimulations.isNotEmpty()) {
                    Text(stringResource(R.string.hig_f_simulasyonlarim_ade7, mySimulations.size), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    mySimulations.take(10).forEach { sim ->
                        val isForked = CommunityHubManager.isLocalItemForkedFromCommunity(context, sim.id, sim.title, sim.htmlContent)
                        PublishPickerRow(
                            icon = Icons.Rounded.PlayArrow,
                            title = sim.title,
                            subtitle = sim.subject.ifBlank { "İnteraktif Simülasyon" },
                            isForkedBlocked = isForked,
                            onSelect = {
                                pendingPublishTarget = PendingCommunityPublishTarget(
                                    type = CommunityItemType.SIMULATION,
                                    title = sim.title,
                                    defaultSubject = sim.subject.ifBlank { "Fen / Matematik" },
                                    simulation = sim
                                )
                            }
                        )
                    }
                }

                if (myNotes.isEmpty() && myPdfs.isEmpty() && myDecks.isEmpty() && mySimulations.isEmpty()) {
                    Text(
                        text = stringResource(R.string.hig_once_studyo_da_bir_d7b3),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── SECTION 1: Stüdyo Mini Sergi Paneli (Lightweight Editorial Quick-Continue Strip) ──
        item(key = "mini_showcase_strip") {
            StudioMiniShowcaseStrip(
                recentPdfs = myPdfs.take(4),
                recentNotes = myNotes.take(4),
                recentDecks = myDecks.take(4),
                recentPodcasts = cachedPodcasts.take(3),
                dueErrorCount = dueErrorCount,
                onOpenPdf = onOpenPdf,
                onOpenNote = onOpenNote,
                onOpenDeck = onOpenFlashcardDeck,
                onOpenPodcast = onOpenPodcastPlayer,
                onOpenErrorBank = onOpenErrorBankTab
            )
        }

        // ── SECTION 2: Compact Keşfet Reward Wallet & Publish CTA ──
        item(key = "discover_wallet_banner") {
            Surface(
                shape = RoundedCornerShape(SharkScale.RadiusXL),
                color = colorScheme.primaryContainer.copy(alpha = 0.36f),
                border = BorderStroke(0.7.dp, colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.hig_kesfet_b349),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Not, PDF, kart & simülasyon paylaş • ⭐ kazan",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = sharkHapticClick({ scope.launch { CommunityHubManager.refreshFromCloud(context, force = true) } }),
                                modifier = Modifier.size(32.dp)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Yenile", tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Button(
                                onClick = sharkHapticClick({ showPublishSheet = true }),
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.hig_paylas_b4be), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        WalletPill(Icons.Rounded.Star, "${wallet.totalCreditedStars} ⭐", colorScheme.primary)
                        WalletPill(Icons.Rounded.EmojiEvents, "+${wallet.earnedPoints} Puan", colorScheme.secondary)
                        WalletPill(
                            Icons.Rounded.Bolt,
                            "+${SharkTokenQuotaManager.formatCompactTokens(quotaSnapshot.bonusTokens)} Token",
                            colorScheme.tertiary
                        )
                        Surface(
                            onClick = { showFreezeDialog = true },
                            shape = RoundedCornerShape(SharkScale.RadiusPill),
                            color = colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(0.6.dp, colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.AcUnit, null, tint = colorScheme.primary, modifier = Modifier.size(13.dp))
                                Text(
                                    text = stringResource(R.string.hig_f_kaldi_7b6c, streakState.streakFreezeAvailable, wallet.starsToNextFreeze),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── SECTION 3: Horizontal Swipeable Quick-Discover Featured Strip (only real items) ──
        if (quickFeaturedItems.isNotEmpty() && searchQuery.isBlank() && selectedFilter == DiscoverFeedFilter.ALL) {
            item(key = "quick_discover_carousel") {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = stringResource(R.string.hig_hizli_kesfet_282d),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(quickFeaturedItems, key = { "quick_${it.id}" }) { qItem ->
                            Surface(
                                onClick = {
                                    when (qItem.type) {
                                        CommunityItemType.NOTE -> readerNoteItem = qItem
                                        CommunityItemType.PDF -> previewPdfItem = qItem
                                        CommunityItemType.FLASHCARD_DECK -> previewDeckItem = qItem
                                        CommunityItemType.SIMULATION -> SimulationLabEngine.openSimulationPreview(
                                            InteractiveSimulation(
                                                id = qItem.id,
                                                title = qItem.title,
                                                subject = qItem.subject,
                                                description = qItem.previewText,
                                                htmlContent = qItem.contentOrHtml
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(SharkScale.RadiusLG),
                                color = colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.6.dp, colorScheme.outlineVariant.copy(alpha = 0.32f)),
                                modifier = Modifier.width(196.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(SharkScale.RadiusPill),
                                            color = colorScheme.primary.copy(alpha = 0.13f)
                                        ) {
                                            Text(
                                                text = qItem.type.label,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "⭐ ${qItem.starCount}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = qItem.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${qItem.subject} • ${qItem.authorName}",
                                        fontSize = 10.5.sp,
                                        color = colorScheme.onSurfaceVariant,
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

        // ── SECTION 4: Search + Filter Chips ──
        item(key = "discover_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Keşfet'te not, PDF, kart veya simülasyon ara...",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    DiscoverFeedFilter.entries.forEach { filter ->
                        val selected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(SharkScale.RadiusPill),
                            color = if (selected) colorScheme.primary else colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // ── SECTION 5: Real Community Feed (Zero Dummy Data!) ──
        if (filteredItems.isEmpty()) {
            item(key = "empty_discover") {
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusXL),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = colorScheme.primary.copy(alpha = 0.55f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = when {
                                selectedFilter == DiscoverFeedFilter.MY_POSTS -> "Henüz Keşfet'te paylaşımın yok"
                                searchQuery.isNotBlank() -> "Aramana uygun paylaşım bulunamadı"
                                else -> "Keşfet henüz tertemiz"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.hig_i_lk_notunu_pdf_1cb1),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(onClick = sharkHapticClick({ showPublishSheet = true }), shape = RoundedCornerShape(SharkScale.RadiusMD)) {
                            Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.hig_i_lk_paylasimi_yap_5d72))
                        }
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val isOwn = item.authorUid == actorUid
                val hasStarred = actorUid in item.starredByUids
                val canStar = CommunityRewardPolicy.canUserStar(item, actorUid)
                CommunityFeedCard(
                    item = item,
                    isOwn = isOwn,
                    hasStarred = hasStarred,
                    canStar = canStar,
                    isForking = isForkingItemId == item.id,
                    onPreview = {
                        when (item.type) {
                            CommunityItemType.NOTE -> readerNoteItem = item
                            CommunityItemType.PDF -> previewPdfItem = item
                            CommunityItemType.FLASHCARD_DECK -> previewDeckItem = item
                            CommunityItemType.SIMULATION -> SimulationLabEngine.openSimulationPreview(
                                InteractiveSimulation(
                                    id = item.id,
                                    title = item.title,
                                    subject = item.subject,
                                    description = item.previewText,
                                    htmlContent = item.contentOrHtml
                                )
                            )
                        }
                    },
                    onFork = {
                        isForkingItemId = item.id
                        scope.launch {
                            val res = CommunityHubManager.forkItemToMyStudio(context, item)
                            isForkingItemId = null
                            res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                                .onFailure { Toast.makeText(context, it.message ?: "Eklenemedi", Toast.LENGTH_LONG).show() }
                        }
                    },
                    onStar = {
                        scope.launch {
                            val res = CommunityHubManager.starItem(context, item.id)
                            res.onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                .onFailure { Toast.makeText(context, it.message ?: "Yıldızlanamadı", Toast.LENGTH_SHORT).show() }
                        }
                    },
                    onEditOwn = { itemToEdit = item },
                    onDeleteOwn = { itemToDelete = item },
                    onReport = {
                        scope.launch {
                            CommunityHubManager.reportAndHideItem(context, item.id)
                            Toast.makeText(context, "İçerik bildirildi ve gizlendi.", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }
}

/**
 * Lightweight Editorial Mini Showcase Panel ("Mini Sergi Paneli") at the top of `Stüdyo -> Keşfet`:
 * Swipeable quick-access cards for Recent PDFs, Recent Notes, Recent Flashcard Decks,
 * Cached Podcasts, and 1-3-7 Error Bank — strictly real data only (no heavy dashboard grid!).
 */
@Composable
private fun StudioMiniShowcaseStrip(
    recentPdfs: List<ImportedPdfDocument>,
    recentNotes: List<NoteEntity>,
    recentDecks: List<SmartFlashcardDeck>,
    recentPodcasts: List<GeneratedNotePodcast>,
    dueErrorCount: Int,
    onOpenPdf: (ImportedPdfDocument) -> Unit,
    onOpenNote: (NoteEntity) -> Unit,
    onOpenDeck: (String) -> Unit,
    onOpenPodcast: () -> Unit,
    onOpenErrorBank: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.hig_studyo_vitrini_kaldigin_yer_4191),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface
            )
            // Compact 1-3-7 Error Bank quick pill
            Surface(
                onClick = onOpenErrorBank,
                shape = RoundedCornerShape(SharkScale.RadiusPill),
                color = if (dueErrorCount > 0) colorScheme.tertiaryContainer else colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FitnessCenter,
                        contentDescription = "Hata Bankası",
                        tint = if (dueErrorCount > 0) colorScheme.tertiary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (dueErrorCount > 0) "$dueErrorCount Hata" else "Hata Bankası",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dueErrorCount > 0) colorScheme.tertiary else colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val hasAnyRecent = recentPdfs.isNotEmpty() ||
            recentNotes.isNotEmpty() ||
            recentDecks.isNotEmpty() ||
            recentPodcasts.isNotEmpty()

        if (!hasAnyRecent) {
            // Single sleek horizontal shortcut bar when the student hasn't created Studio items yet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShowcaseShortcutCard(
                    icon = Icons.Rounded.FitnessCenter,
                    tag = "1-3-7 HATA",
                    title = if (dueErrorCount > 0) "$dueErrorCount tekrar bekliyor" else "Hata Bankası",
                    subtitle = "Yanlışlarını 1-3-7 ile çöz",
                    accent = colorScheme.tertiary,
                    onClick = onOpenErrorBank
                )
                ShowcaseShortcutCard(
                    icon = Icons.Rounded.Headphones,
                    tag = "PODCAST",
                    title = "Not Podcast Özeti",
                    subtitle = "Not & PDF'leri dinle",
                    accent = colorScheme.secondary,
                    onClick = onOpenPodcast
                )
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Recent PDFs (with cover thumb!)
                items(recentPdfs, key = { "showcase_pdf_${it.id}" }) { pdf ->
                    val pageHint = if (pdf.pageCount > 0) "S. ${pdf.lastReadPage + 1}/${pdf.pageCount}" else "PDF"
                    Surface(
                        onClick = { onOpenPdf(pdf) },
                        shape = RoundedCornerShape(SharkScale.RadiusLG),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.6.dp, colorScheme.primary.copy(alpha = 0.22f)),
                        modifier = Modifier.width(172.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            if (!pdf.thumbnailPath.isNullOrBlank() && File(pdf.thumbnailPath).exists()) {
                                AsyncImage(
                                    model = File(pdf.thumbnailPath),
                                    contentDescription = pdf.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 38.dp, height = 50.dp)
                                        .clip(RoundedCornerShape(SharkScale.RadiusSM))
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                                    color = colorScheme.primary.copy(alpha = 0.14f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.PictureAsPdf, null, tint = colorScheme.primary, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stringResource(R.string.hig_son_pdf_e4cc), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorScheme.primary)
                                Text(
                                    text = pdf.title.ifBlank { pdf.displayName },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(pageHint, fontSize = 12.sp, color = colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }

                // 2. Recent Notes
                items(recentNotes, key = { "showcase_note_${it.id}" }) { note ->
                    val snippet = remember(note.content) {
                        NoteRichTextHelper.toPlainText(note.content).replace(Regex("""\s+"""), " ").trim().take(42)
                    }
                    ShowcaseShortcutCard(
                        icon = Icons.Rounded.StickyNote2,
                        tag = "SON NOT",
                        title = note.title.ifBlank { "Ders Notu" },
                        subtitle = snippet.ifBlank { "Devam etmek için dokun" },
                        accent = colorScheme.secondary,
                        onClick = { onOpenNote(note) }
                    )
                }

                // 3. Recent Flashcard Decks
                items(recentDecks, key = { "showcase_deck_${it.id}" }) { deck ->
                    ShowcaseShortcutCard(
                        icon = Icons.Rounded.Style,
                        tag = "KART DESTESİ",
                        title = deck.name,
                        subtitle = "${deck.cards.size} çalışma kartı",
                        accent = colorScheme.primary,
                        onClick = { onOpenDeck(deck.id) }
                    )
                }

                // 4. Cached Podcasts ("Kodcast / Podcast")
                items(recentPodcasts, key = { "showcase_pod_${it.cacheKey}" }) { pod ->
                    ShowcaseShortcutCard(
                        icon = Icons.Rounded.Headphones,
                        tag = "PODCAST",
                        title = pod.episodeTitle.ifBlank { "Sesli Özet" },
                        subtitle = "${pod.segments.size} bölüm • Dinle",
                        accent = colorScheme.tertiary,
                        onClick = onOpenPodcast
                    )
                }

                // 5. Error Bank 1-3-7 Quick Card
                item(key = "showcase_error_bank") {
                    ShowcaseShortcutCard(
                        icon = Icons.Rounded.FitnessCenter,
                        tag = "1-3-7 HATA",
                        title = if (dueErrorCount > 0) "$dueErrorCount Soru Bekliyor" else "Hata Bankası",
                        subtitle = if (dueErrorCount > 0) "Tekrar vaktin geldi" else "Yanlışlarını incele",
                        accent = colorScheme.tertiary,
                        onClick = onOpenErrorBank
                    )
                }
            }
        }
    }
}

@Composable
private fun ShowcaseShortcutCard(
    icon: ImageVector,
    tag: String,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(0.6.dp, accent.copy(alpha = 0.24f)),
        modifier = Modifier.width(168.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(SharkScale.RadiusMD),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(tag, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PublishPickerRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isForkedBlocked: Boolean,
    onSelect: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = { if (!isForkedBlocked) onSelect() },
        shape = RoundedCornerShape(SharkScale.RadiusMD),
        color = if (isForkedBlocked) colorScheme.surfaceContainerLow.copy(alpha = 0.55f) else colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isForkedBlocked) Icons.Rounded.Lock else icon,
                contentDescription = null,
                tint = if (isForkedBlocked) colorScheme.onSurfaceVariant else colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isForkedBlocked) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isForkedBlocked) "Keşfet'ten kopyalandı • Kendi adına yayınlanamaz" else subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isForkedBlocked) {
                Text(stringResource(R.string.hig_sec_66e5), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorScheme.primary)
            }
        }
    }
}

@Composable
private fun WalletPill(icon: ImageVector, text: String, accent: Color) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(SharkScale.RadiusPill), color = colorScheme.surface.copy(alpha = 0.90f)) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(13.dp))
            Text(text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
        }
    }
}

@Composable
private fun CommunityFeedCard(
    item: CommunityItem,
    isOwn: Boolean,
    hasStarred: Boolean,
    canStar: Boolean,
    isForking: Boolean,
    onPreview: () -> Unit,
    onFork: () -> Unit,
    onStar: () -> Unit,
    onEditOwn: () -> Unit,
    onDeleteOwn: () -> Unit,
    onReport: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val typeAccent = when (item.type) {
        CommunityItemType.NOTE -> colorScheme.secondary
        CommunityItemType.PDF -> colorScheme.error
        CommunityItemType.FLASHCARD_DECK -> colorScheme.tertiary
        CommunityItemType.SIMULATION -> colorScheme.primary
    }
    val typeIcon = when (item.type) {
        CommunityItemType.NOTE -> Icons.Rounded.StickyNote2
        CommunityItemType.PDF -> Icons.Rounded.PictureAsPdf
        CommunityItemType.FLASHCARD_DECK -> Icons.Rounded.Style
        CommunityItemType.SIMULATION -> Icons.Rounded.PlayArrow
    }

    Surface(
        onClick = onPreview,
        shape = RoundedCornerShape(SharkScale.RadiusXL),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 0.7.dp,
            color = if (isOwn) colorScheme.primary.copy(alpha = 0.35f) else colorScheme.outlineVariant.copy(alpha = 0.30f)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(shape = RoundedCornerShape(SharkScale.RadiusPill), color = typeAccent.copy(alpha = 0.14f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(typeIcon, null, tint = typeAccent, modifier = Modifier.size(12.dp))
                            Text(item.type.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = typeAccent)
                        }
                    }
                    Text(
                        text = item.subject,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isOwn) {
                        Surface(shape = RoundedCornerShape(SharkScale.RadiusPill), color = colorScheme.primary.copy(alpha = 0.14f)) {
                            Text(
                                text = stringResource(R.string.hig_senin_bf7d),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (isOwn) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEditOwn, modifier = Modifier.size(SharkScale.MinTouchTarget)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Düzenle", tint = colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDeleteOwn, modifier = Modifier.size(SharkScale.MinTouchTarget)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colorScheme.error, modifier = Modifier.size(17.dp))
                        }
                    }
                } else {
                    IconButton(onClick = onReport, modifier = Modifier.size(SharkScale.MinTouchTarget)) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Bildir",
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(15.dp)
                        )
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

            if (item.previewText.isNotBlank()) {
                Text(
                    text = item.previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.hig_f_kopya_13a0, item.authorName, item.forkCount),
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Star Button
                    Surface(
                        onClick = { if (canStar) onStar() },
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = when {
                            hasStarred -> colorScheme.primary.copy(alpha = 0.16f)
                            isOwn -> colorScheme.surfaceContainerHigh
                            else -> colorScheme.surface
                        },
                        border = BorderStroke(0.6.dp, colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Yıldızla",
                                tint = if (hasStarred || item.starCount > 0) colorScheme.primary else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = item.starCount.toString(),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                        }
                    }

                    // Fork / Download / Study action (hidden for own items so user doesn't duplicate own work)
                    if (!isOwn) {
                        Surface(
                            onClick = { if (!isForking) onFork() },
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            color = colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isForking) {
                                    CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 1.8.dp)
                                } else {
                                    Icon(
                                        imageVector = if (item.type == CommunityItemType.PDF) Icons.Rounded.Download else Icons.Rounded.ContentCopy,
                                        contentDescription = "Stüdyoma Ekle",
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = if (item.type == CommunityItemType.PDF) "İndir" else "Ekle",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Primary Preview / Run button
                    Surface(
                        onClick = onPreview,
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = typeAccent
                    ) {
                        Text(
                            text = when (item.type) {
                                CommunityItemType.SIMULATION -> "Çalıştır"
                                CommunityItemType.FLASHCARD_DECK -> "Kartlar"
                                CommunityItemType.PDF -> "İncele"
                                CommunityItemType.NOTE -> "Oku"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
