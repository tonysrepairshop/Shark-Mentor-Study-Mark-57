package com.example.sharkmentor.ui.components

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import com.example.sharkmentor.ui.theme.tactileThemeCardSurface
import com.example.sharkmentor.core.data.ThemePreferences
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

data class SimpleDailyTaskPreview(
    val id: String,
    val title: String,
    val isDone: Boolean,
)

/**
 * Mark 89 Basit Mod Landing Card.
 *
 * Gives students a calm, zero-friction daily workspace:
 * - Today's 3 priority tasks
 * - 1-tap Focus Start button
 * - Direct shortcuts for 3s Error Capture & Okulizyon Exam Analytics
 * - 1-tap toggle to switch to the 14-widget Pro Mod (Study OS) panel
 */
@Composable
fun SimpleModeHeroCard(
    todayFocusMinutes: Int,
    dailyGoalMinutes: Int,
    primarySubject: String,
    topTasks: List<SimpleDailyTaskPreview>,
    onStartFocusNow: () -> Unit,
    onOpenQuickErrorCapture: () -> Unit,
    onOpenExamAnalytics: () -> Unit,
    onSwitchToProMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = if (dailyGoalMinutes > 0) {
        (todayFocusMinutes.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val cardCtx = LocalContext.current
    val activeCardPalette by remember(cardCtx) { ThemePreferences.initialize(cardCtx.applicationContext) }.palette.collectAsStateWithLifecycle()
    val headingFont = com.example.sharkmentor.ui.theme.SharkProThemeAccess.headingFontFamily(activeCardPalette)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = SharkDesignTokens.CardShape,
        border = com.example.sharkmentor.ui.theme.SharkProThemeAccess.cardBorder(activeCardPalette, MaterialTheme.colorScheme.outlineVariant),
        colors = SharkDesignTokens.elevatedCardColors(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .tactileThemeCardSurface(activeCardPalette)
                .padding(SharkDesignTokens.CardInternalPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.hig_bugun_0147),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = headingFont,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.hig_f_bugun_dk_6bb0, todayFocusMinutes, dailyGoalMinutes, primarySubject),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onSwitchToProMode) {
                    Icon(
                        imageVector = Icons.Rounded.DashboardCustomize,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.hig_pro_panel_b19a), style = MaterialTheme.typography.labelMedium)
                }
            }

            com.example.sharkmentor.ui.theme.SharkSignatureProgressBar(
                progress = progress,
                palette = activeCardPalette,
            )

            // Today's Top 3 Tasks
            val previewTasks = if (topTasks.isNotEmpty()) {
                topTasks.take(3)
            } else {
                listOf(
                    SimpleDailyTaskPreview("t1", "$primarySubject · 25 dk odak oturumu", false),
                    SimpleDailyTaskPreview("t2", "Hata Kumbarasından 5 soru tekrar et", false),
                    SimpleDailyTaskPreview("t3", "Son deneme yanlış konularını incele", false),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.hig_bugunku_3_oncelik_e7e8),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                previewTasks.forEach { task ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (task.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (task.isDone) SharkDesignTokens.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            com.example.sharkmentor.ui.theme.SharkSignatureButton(
                palette = activeCardPalette,
                onClick = onStartFocusNow,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.hig_odak_baslat_25_dk_ed73), fontWeight = FontWeight.SemiBold, color = androidx.compose.ui.graphics.Color.White)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenQuickErrorCapture,
                    modifier = Modifier.weight(1f),
                    shape = SharkDesignTokens.ButtonShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.hig_hata_ekle_4fe2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenExamAnalytics,
                    modifier = Modifier.weight(1f),
                    shape = SharkDesignTokens.ButtonShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SharkDesignTokens.OkulizyonTeal,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoGraph,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.hig_deneme_a9d2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Mark 89 60-Second Smart Quick Setup Dialog.
 *
 * 3 compact steps: Target Exam -> Daily Goal -> First Focus Subject -> Immediate 25-min Start.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickSixtySecondSetupDialog(
    initialExam: String?,
    initialGoalMinutes: Int,
    initialSubject: String,
    onDismiss: () -> Unit,
    onCompleteAndStart: (exam: String, goalMinutes: Int, subject: String) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedExam by remember { mutableStateOf(initialExam?.takeIf { it.isNotBlank() } ?: "YKS (TYT + AYT)") }
    var selectedGoalMinutes by remember { mutableIntStateOf(initialGoalMinutes.coerceIn(60, 600)) }
    var selectedSubject by remember { mutableStateOf(initialSubject.ifBlank { "Matematik" }) }

    val examOptions = listOf("YKS (TYT + AYT)", "LGS", "KPSS", "Üniversite / Vize", "YDS / Dil")
    val goalOptions = listOf(120 to "2 saat", 180 to "3 saat", 240 to "4 saat", 360 to "6 saat", 480 to "8 saat")
    val subjectOptions = listOf("Matematik", "Türkçe", "Fizik", "Kimya", "Biyoloji", "Tarih", "Coğrafya", "Geometri")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = SharkDesignTokens.CardShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = SharkDesignTokens.cardBorder(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RocketLaunch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.hig_hizli_kurulum_e09b),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.hig_f_adim_3_a2f5, step + 1),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (step + 1) / 3f },
                    modifier = Modifier.fillMaxWidth(),
                )

                when (step) {
                    0 -> {
                        Text(stringResource(R.string.hig_hedef_sinav_65f0), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            examOptions.forEach { exam ->
                                FilterChip(
                                    selected = selectedExam == exam,
                                    onClick = { selectedExam = exam },
                                    label = { Text(exam) },
                                )
                            }
                        }
                    }
                    1 -> {
                        Text(stringResource(R.string.hig_gunluk_hedef_9c9b), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            goalOptions.forEach { (mins, label) ->
                                FilterChip(
                                    selected = selectedGoalMinutes == mins,
                                    onClick = { selectedGoalMinutes = mins },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                    else -> {
                        Text(stringResource(R.string.hig_i_lk_ders_d7af), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            subjectOptions.forEach { subj ->
                                FilterChip(
                                    selected = selectedSubject == subj,
                                    onClick = { selectedSubject = subj },
                                    label = { Text(subj) },
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = sharkHapticClick({ if (step > 0) step-- else onDismiss() })) {
                        Text(if (step > 0) "Geri" else "Şimdi Değil")
                    }
                    Button(
                        onClick = sharkHapticClick({
                            if (step < 2) {
                                step++
                            } else {
                                onCompleteAndStart(selectedExam, selectedGoalMinutes, selectedSubject)
                            }
                        }),
                        shape = SharkDesignTokens.ButtonShape,
                    ) {
                        Text(if (step < 2) "Devam" else "İlk 25 dk Başlat")
                    }
                }
            }
        }
    }
}
