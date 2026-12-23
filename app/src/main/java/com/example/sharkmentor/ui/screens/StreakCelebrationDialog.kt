package com.example.sharkmentor.ui.screens

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.sharkInfiniteRepeatable
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.sharkmentor.data.repository.StreakGoalTier
import com.example.sharkmentor.data.repository.StreakState

@Composable
fun StreakCelebrationDialog(
    streakCount: Int,
    wasFrozenToday: Boolean,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "water_drop_bounce")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = sharkInfiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = RoundedCornerShape(SharkScale.RadiusXXL),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 16.dp,
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = "Su Serisi",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(64.dp)
                            .scale(scale)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = if (wasFrozenToday) "Su Serisi Korundu" else "Su Serisi Devam Ediyor",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.hig_f_gunluk_su_serisine_ulastiniz_cddb, streakCount),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.hig_devam_et_a5fc),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Duolingo-style Streak Goal ("Hedef Seri") selector & progress sheet.
 * Lets the student commit to 7 / 14 / 30 / 50 consecutive days and preview escalating
 * League bonus points + Streak Freeze rewards.
 */
@Composable
fun StreakGoalChallengeDialog(
    streakState: StreakState,
    onSelectGoalDays: (Int) -> Unit,
    onUseManualFreeze: (() -> Boolean)? = null,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val activeTier = StreakGoalTier.fromTargetDays(streakState.streakGoalDays)
    val clampedProgress = streakState.streakCount.coerceAtMost(activeTier.targetDays)
    val remainingDays = (activeTier.targetDays - clampedProgress).coerceAtLeast(0)
    val progressFraction = (clampedProgress.toFloat() / activeTier.targetDays.toFloat()).coerceIn(0f, 1f)
    val canPickGoal = com.example.sharkmentor.data.repository.canChangeStreakGoal(streakState)
    val todayIso = remember { java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE) }
    val isTodayAlreadyProtected = streakState.lastStreakDate == todayIso
    var freezeFeedback by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = RoundedCornerShape(SharkScale.RadiusXXL),
            color = colorScheme.surface,
            contentColor = colorScheme.onSurface,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with current streak & freeze balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (canPickGoal) "Hedef Seri Meydan Okuması" else "Aktif Seri Taahhüdün",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.hig_f_mevcut_seri_gun_3377, streakState.streakCount),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AcUnit,
                                contentDescription = "Seri Dondurma",
                                tint = colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.hig_f_hak_1a54, streakState.streakFreezeAvailable),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Active Goal Progress Card
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusLG),
                    color = colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.3f)),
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
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.hig_f_aktif_hedef_gun_c936, activeTier.targetDays),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                            }
                            Text(
                                text = stringResource(R.string.hig_f_gun_42e6, clampedProgress, activeTier.targetDays),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = colorScheme.primary,
                            trackColor = colorScheme.surfaceVariant
                        )
                        Text(
                            text = if (!canPickGoal) {
                                "Hedef kilitli: ${activeTier.targetDays} günlük taahhüdün tamamlanmadan ($remainingDays gün kaldı) veya seri bozulmadan değiştirilemez."
                            } else {
                                "Ödül: +${activeTier.leaguePointsReward} Lig Puanı (+${activeTier.weeklyLeagueBonusSeconds / 60} dk lig bonusu) ve +${activeTier.freezeReward} Seri Dondurma Hakkı"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Freeze Rights Wallet & Manual Activation Card
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusLG),
                    color = colorScheme.secondaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.28f)),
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
                                Icon(
                                    imageVector = Icons.Default.AcUnit,
                                    contentDescription = null,
                                    tint = colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.hig_seri_dondurma_haklarim_8225),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${streakState.streakFreezeAvailable} / ${com.example.sharkmentor.data.repository.StreakRepository.MAX_STREAK_FREEZES}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.secondary
                            )
                        }
                        Text(
                            text = stringResource(R.string.hig_calisamadigin_bir_gunde_serini_a7f9),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        if (onUseManualFreeze != null && streakState.streakFreezeAvailable > 0 && streakState.streakCount > 0 && !isTodayAlreadyProtected) {
                            FilledTonalButton(
                                onClick = sharkHapticClick({
                                    val applied = onUseManualFreeze()
                                    freezeFeedback = if (applied) {
                                        "1 dondurma hakkı kullanıldı. Bugünkü serin koruma altında."
                                    } else {
                                        "Dondurma uygulanamadı (bugün zaten korunuyor veya yeterli hak yok)."
                                    }
                                }),
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AcUnit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.hig_bugun_i_cin_1_ebfe), fontWeight = FontWeight.SemiBold)
                            }
                        } else if (isTodayAlreadyProtected) {
                            Text(
                                text = if (streakState.wasFrozenToday) {
                                    "Bugün dondurma hakkı ile koruma altında."
                                } else {
                                    "Bugünkü su serisi hedefin tamamlandı."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.primary
                            )
                        }
                        if (!freezeFeedback.isNullOrBlank()) {
                            Text(
                                text = freezeFeedback!!,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.secondary
                            )
                        }
                    }
                }

                // Only show the 7/14/30/50 tier selector when NOT locked!
                if (canPickGoal) {
                    Text(
                        text = stringResource(R.string.hig_ardisik_gun_hedefini_sec_e5f3),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreakGoalTier.ALL_TIERS.forEach { tier ->
                            val isSelected = tier.targetDays == streakState.streakGoalDays
                            val isClaimed = tier.targetDays in streakState.claimedGoalMilestones
                            Surface(
                                onClick = { onSelectGoalDays(tier.targetDays) },
                                shape = RoundedCornerShape(SharkScale.RadiusMD),
                                color = when {
                                    isSelected -> colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    isClaimed -> colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                                    else -> colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = when {
                                        isSelected -> colorScheme.primary
                                        isClaimed -> colorScheme.tertiary.copy(alpha = 0.55f)
                                        else -> colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = tier.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colorScheme.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(SharkScale.RadiusXS),
                                                color = if (isSelected) colorScheme.primary else colorScheme.surface
                                            ) {
                                                Text(
                                                    text = tier.badgeTitle,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = stringResource(R.string.hig_f_lig_puani_dk_bonus_e59e, tier.leaguePointsReward, tier.weeklyLeagueBonusSeconds / 60, tier.freezeReward),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isClaimed) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Tamamlandı",
                                            tint = colorScheme.tertiary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else if (isSelected) {
                                        Surface(
                                            shape = RoundedCornerShape(SharkScale.RadiusSM),
                                            color = colorScheme.primary
                                        ) {
                                            Text(
                                                text = stringResource(R.string.hig_sec_66e5),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.hig_tamam_4dfd), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Celebration modal shown when a student unlocks a 7 / 14 / 30 / 50-day Streak Goal milestone.
 */
@Composable
fun StreakGoalRewardCelebrationDialog(
    unlockedTier: StreakGoalTier,
    nextGoalDays: Int,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = RoundedCornerShape(SharkScale.RadiusXXL),
            color = colorScheme.surface,
            contentColor = colorScheme.onSurface,
            shadowElevation = 16.dp,
            border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primaryContainer,
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Hedef Seri Ödülü",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.hig_f_gunluk_seri_hedefi_tamam_dbed, unlockedTier.targetDays),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "\"${unlockedTier.badgeTitle}\" ödülün hesabına ve Shark Ligi'ne eklendi:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "+${unlockedTier.leaguePointsReward} Lig Puanı & +${unlockedTier.weeklyLeagueBonusSeconds / 60} dk Haftalık Lig Bonusu",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.hig_f_seri_dondurma_hakki_e4dd, unlockedTier.freezeReward),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.secondary
                        )
                    }
                }

                if (nextGoalDays > unlockedTier.targetDays) {
                    Text(
                        text = stringResource(R.string.hig_f_siradaki_hedefin_otomatik_olar_0be6, nextGoalDays),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.hig_harika_devam_et_2f0f), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
