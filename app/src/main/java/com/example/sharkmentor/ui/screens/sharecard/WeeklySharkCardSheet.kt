package com.example.sharkmentor.ui.screens.sharecard

import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharkmentor.core.sharecard.SharkCardFormat
import com.example.sharkmentor.core.sharecard.SharkCardTheme
import com.example.sharkmentor.core.sharecard.WeeklySharkCardData
import com.example.sharkmentor.core.sharecard.WeeklySharkCardEngine
import com.example.sharkmentor.ui.viewmodel.SharkTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WeeklySharkCardSheet(
    displayNameOverride: String? = null,
    tierOverride: SharkTier? = null,
    leagueRank: Int? = null,
    leagueTotalInTier: Int? = null,
    weeklyFocusSecondsHint: Long = 0L,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFormat by remember { mutableStateOf(SharkCardFormat.STORY_9_16) }
    var selectedTheme by remember { mutableStateOf(SharkCardTheme.DEEP_OCEAN) }
    var cardData by remember { mutableStateOf<WeeklySharkCardData?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(displayNameOverride, tierOverride, leagueRank, leagueTotalInTier, weeklyFocusSecondsHint) {
        cardData = WeeklySharkCardEngine.loadWeeklyCardData(
            context = context,
            displayNameOverride = displayNameOverride,
            tierOverride = tierOverride,
            leagueRank = leagueRank,
            leagueTotalInTier = leagueTotalInTier,
            weeklyFocusSecondsHint = weeklyFocusSecondsHint
        )
    }

    LaunchedEffect(cardData, selectedTheme, selectedFormat) {
        val data = cardData ?: return@LaunchedEffect
        previewBitmap = withContext(Dispatchers.Default) {
            WeeklySharkCardEngine.renderCardBitmap(data, selectedTheme, selectedFormat)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.hig_haftalik_shark_kartim_3e1a),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black)
                )
                Text(
                    text = stringResource(R.string.hig_instagram_story_veya_whatsapp_91cd),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Format Selector (Story 9:16 | Square 1:1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SharkCardFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = selectedFormat == fmt,
                        onClick = { selectedFormat = fmt },
                        label = { Text(fmt.label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Theme Selector
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SharkCardTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = selectedTheme == theme,
                        onClick = { selectedTheme = theme },
                        label = { Text(theme.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }

            // Live Card Preview
            Surface(
                shape = RoundedCornerShape(SharkScale.RadiusLG),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = if (selectedFormat == SharkCardFormat.STORY_9_16) 420.dp else 320.dp)
            ) {
                val bmp = previewBitmap
                if (bmp == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Haftalık Shark Kartı Önizleme",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(SharkScale.RadiusMD))
                        )
                    }
                }
            }

            // Share & Save Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val bmp = previewBitmap ?: return@OutlinedButton
                        isSaving = true
                        scope.launch {
                            val res = WeeklySharkCardEngine.saveCardToGallery(context, bmp, selectedFormat)
                            isSaving = false
                            Toast.makeText(
                                context,
                                res.getOrElse { "Kaydedilemedi: ${it.localizedMessage ?: "hata"}" },
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    enabled = previewBitmap != null && !isSaving,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.hig_galeriye_kaydet_f060), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        val bmp = previewBitmap ?: return@Button
                        val res = WeeklySharkCardEngine.shareCardPng(context, bmp, selectedFormat)
                        res.onFailure {
                            Toast.makeText(context, "Paylaşılamadı: ${it.localizedMessage ?: "hata"}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = previewBitmap != null && !isSaving,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.hig_paylas_b4be), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}
