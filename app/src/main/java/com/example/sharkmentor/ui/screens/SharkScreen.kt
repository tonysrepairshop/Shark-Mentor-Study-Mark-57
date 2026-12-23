package com.example.sharkmentor.ui.screens

import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharkmentor.core.analytics.SubjectMastery
import com.example.sharkmentor.ui.components.ModernSegmentOption
import com.example.sharkmentor.ui.components.ModernSegmentedBar
import com.example.sharkmentor.ui.viewmodel.AnalyticsViewModel

@Composable
fun SharkScreen(
    modifier: Modifier = Modifier,
    viewModel: AnalyticsViewModel = viewModel(),
    onNavigateToDetailed: () -> Unit = {},
    onNavigateToLeague: () -> Unit = {},
    onNavigateToPlans: (String) -> Unit = {}
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: Shark AI, 1: Arena
    val openInterviewRequested by com.example.sharkmentor.core.coaching.StudentDossierNavBus.openInterviewRequested.collectAsStateWithLifecycle()
    LaunchedEffect(openInterviewRequested) {
        if (openInterviewRequested) {
            selectedTab = 0
        }
    }

    val segments = remember {
        listOf(
            ModernSegmentOption(0, "Shark AI", icon = Icons.Rounded.AutoAwesome),
            ModernSegmentOption(1, "Arena & Lig", icon = Icons.Rounded.EmojiEvents)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor())
    ) {
        // 2026 Floating Segmented Control (replaces legacy Material 2 full-width TabRow & divider)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            ModernSegmentedBar(
                options = segments,
                selected = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            )
        }

        if (selectedTab == 0) {
            SharkAiScreen(onNavigateToPlans = onNavigateToPlans)
        } else {
            SharkArenaContent(
                viewModel = viewModel,
                onNavigateToDetailed = onNavigateToDetailed,
                onNavigateToLeague = onNavigateToLeague
            )
        }
    }
}

@Composable
fun SharkArenaContent(
    viewModel: AnalyticsViewModel,
    onNavigateToDetailed: () -> Unit,
    onNavigateToLeague: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val masteryReport = uiState.masteryReport
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (isLandscape) 16.dp else 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Header
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "USTALIK & REKABET",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
            Text(
                text = stringResource(R.string.hig_shark_arena_2185),
                style = MaterialTheme.typography.headlineMedium,
                color = colorScheme.onSurface
            )
        }

        // Genel Ustalık Puanı
        if (masteryReport != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(SharkScale.RadiusXXL)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(R.string.hig_genel_ustalik_puani_5dfd),
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.hig_tum_kaynaklar_ve_hedefler_27f8),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${masteryReport.overallScore.toInt()}/100",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colorScheme.primary
                    )
                }
            }
        }

        // Ders Bazlı Yetkinlik (Collapsible Accordion)
        if (masteryReport != null && masteryReport.subjectBreakdown.isNotEmpty()) {
            SubjectCompetencyAccordion(subjects = masteryReport.subjectBreakdown)
        }

        // Shark League entry card
        Surface(
            onClick = onNavigateToLeague,
            modifier = Modifier.fillMaxWidth(),
            color = colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(SharkScale.RadiusXXL)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Sıralama Ligi & Gruplar",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.hig_bireysel_genel_lig_kodlu_3ee8),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colorScheme.primary
                )
            }
        }

        // Detailed Analytics CTA
        Surface(
            onClick = onNavigateToDetailed,
            modifier = Modifier.fillMaxWidth(),
            color = colorScheme.primary.copy(alpha = 0.11f),
            shape = RoundedCornerShape(SharkScale.RadiusLG)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.hig_tum_i_statistik_ve_a47a),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun SubjectCompetencyAccordion(subjects: List<SubjectMastery>) {
    var expanded by remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(SharkScale.RadiusXXL)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.hig_ders_bazli_yetkinlik_05fb),
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Daralt" else "Genişlet",
                    tint = colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                    subjects.forEach { subject ->
                        Column(modifier = Modifier.padding(bottom = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = subject.subjectName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "${subject.score.toInt()}/100",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (subject.score / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(SharkScale.RadiusPill)),
                                color = colorScheme.primary,
                                trackColor = colorScheme.outlineVariant.copy(alpha = 0.25f),
                            )
                        }
                    }
                }
            }
        }
    }
}
