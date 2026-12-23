package com.example.sharkmentor.ui.screens

import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.ai.UserAiPreferences
import com.example.sharkmentor.ui.screens.notes.drawing.NoteDrawingPreferences
import com.example.sharkmentor.ui.screens.notes.drawing.StylusDoubleTapAction
import com.example.sharkmentor.ui.screens.notes.drawing.StylusHoldAction
import com.example.sharkmentor.ui.screens.notes.drawing.StylusSingleTapAction
import com.example.sharkmentor.ui.theme.AppleGroupedCard
import com.example.sharkmentor.ui.theme.AppleHairlineDivider
import com.example.sharkmentor.ui.theme.AppleSectionHeader
import com.example.sharkmentor.ui.theme.AppleSettingsNavRow
import com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteSettingsScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        NoteDrawingPreferences.ensureLoaded(context)
    }

    val userAiPrefs = remember(context) { UserAiPreferences.initialize(context) }
    val notesAiEnabled by userAiPrefs.notesAiEnabled.collectAsStateWithLifecycle()
    val drawingAiEnabled by userAiPrefs.drawingAiEnabled.collectAsStateWithLifecycle()
    val pressureEnabled by NoteDrawingPreferences.pressureSensitivityEnabled.collectAsStateWithLifecycle()
    val pressureStrength by NoteDrawingPreferences.pressureSensitivityStrength.collectAsStateWithLifecycle()
    val scribbleEnabled by NoteDrawingPreferences.scribbleToEraseEnabled.collectAsStateWithLifecycle()
    val autoShapeEnabled by NoteDrawingPreferences.autoShapeRecognitionEnabled.collectAsStateWithLifecycle()
    val stylusOnlyEnabled by NoteDrawingPreferences.stylusOnlyModeEnabled.collectAsStateWithLifecycle()
    val showFloatingTimer by NoteDrawingPreferences.showFloatingFocusTimer.collectAsStateWithLifecycle()
    val stylusButtonsEnabled by NoteDrawingPreferences.stylusButtonsEnabled.collectAsStateWithLifecycle()
    val stylusHoldAction by NoteDrawingPreferences.stylusHoldAction.collectAsStateWithLifecycle()
    val stylusSingleTapAction by NoteDrawingPreferences.stylusSingleTapAction.collectAsStateWithLifecycle()
    val stylusDoubleTapAction by NoteDrawingPreferences.stylusDoubleTapAction.collectAsStateWithLifecycle()
    val stylusCalibrated by NoteDrawingPreferences.stylusCalibrated.collectAsStateWithLifecycle()
    var showStylusCalibrationDialog by remember { mutableStateOf(false) }

    val hwProfile by com.example.sharkmentor.ui.screens.notes.drawing.HandwritingCalibrationStore.profile.collectAsStateWithLifecycle()
    LaunchedEffect(context) {
        com.example.sharkmentor.ui.screens.notes.drawing.HandwritingCalibrationStore.ensureLoaded(context)
    }

    if (showStylusCalibrationDialog) {
        com.example.sharkmentor.ui.screens.notes.drawing.StylusCalibrationDialog(
            onDismiss = { showStylusCalibrationDialog = false },
            onCalibrated = {
                android.widget.Toast.makeText(context, "Kalem senkronize edildi", android.widget.Toast.LENGTH_SHORT).show()
            }
        )
    }

    val palette = SharkDesignTokens.activePalette()
    val colorScheme = MaterialTheme.colorScheme
    val primaryColor = colorScheme.primary

    val strengthLabel = when {
        pressureStrength < 0.85f -> "Düşük"
        pressureStrength < 1.12f -> "Normal"
        pressureStrength < 1.45f -> "Yüksek"
        else -> "Çok Yüksek"
    }

    Scaffold(
        containerColor = SharkDesignTokens.screenContainerColor(palette),
        topBar = {
            TopAppBar(
                expandedHeight = 50.dp,
                title = { Text("Not & Kalem", fontWeight = FontWeight.SemiBold) },
                colors = SharkDesignTokens.topBarColors(palette),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Yapay Zeka Grubu
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppleSectionHeader(title = "Asistan")
                AppleGroupedCard(palette = palette) {
                    AppleSettingsSwitchRow(
                        icon = Icons.Default.AutoAwesome,
                        title = "Not & PDF Asistanı",
                        checked = notesAiEnabled,
                        onCheckedChange = { userAiPrefs.setNotesAiEnabled(context, it) }
                    )
                    AppleHairlineDivider(startIndent = 56.dp)
                    AppleSettingsSwitchRow(
                        icon = Icons.Default.AutoFixHigh,
                        title = "Kement Çözümü",
                        checked = drawingAiEnabled,
                        onCheckedChange = { userAiPrefs.setDrawingAiEnabled(context, it) }
                    )
                }
            }

            // 2. Kalem & Çizim Grubu
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppleSectionHeader(title = "Kalem ve Çizim")
                AppleGroupedCard(palette = palette) {
                    AppleSettingsSwitchRow(
                        icon = Icons.Default.Brush,
                        title = "Basınç Hassasiyeti",
                        checked = pressureEnabled,
                        onCheckedChange = { NoteDrawingPreferences.setPressureSensitivityEnabled(context, it) }
                    )

                    AnimatedVisibility(visible = pressureEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.hig_hassasiyet_f51e),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$strengthLabel · %${(pressureStrength * 100).roundToInt()}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryColor
                                )
                            }

                            Slider(
                                value = pressureStrength,
                                onValueChange = { NoteDrawingPreferences.setPressureSensitivityStrength(context, it) },
                                valueRange = 0.6f..1.8f,
                                colors = SliderDefaults.colors(
                                    thumbColor = primaryColor,
                                    activeTrackColor = primaryColor
                                )
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(SharkScale.RadiusMD))
                                    .background(colorScheme.surface.copy(alpha = 0.72f))
                                    .border(
                                        SharkDesignTokens.HairlineWidth,
                                        colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        RoundedCornerShape(SharkScale.RadiusMD)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val segments = 32
                                    val startX = 6f
                                    val endX = (size.width - 6f).coerceAtLeast(startX + 12f)
                                    val midY = size.height * 0.5f
                                    val amp = (size.height * 0.28f).coerceAtLeast(3f)
                                    val baseW = 5.5f
                                    var prevX = startX
                                    var prevY = midY
                                    for (i in 1..segments) {
                                        val t = i.toFloat() / segments.toFloat()
                                        val x = startX + (endX - startX) * t
                                        val y = midY - sin(t * PI.toFloat() * 2f) * amp
                                        val bell = sin(t * PI.toFloat()).coerceIn(0.05f, 1.0f)
                                        val modulated = (0.85f + (bell - 0.5f) * 1.15f * pressureStrength).coerceIn(0.08f, 1.95f)
                                        val segW = (baseW * (0.16f + 1.35f * modulated)).coerceIn(1.2f, (size.height * 0.85f).coerceAtLeast(1.2f))
                                        drawLine(
                                            color = primaryColor,
                                            start = Offset(prevX, prevY),
                                            end = Offset(x, y),
                                            strokeWidth = segW,
                                            cap = StrokeCap.Round
                                        )
                                        prevX = x
                                        prevY = y
                                    }
                                }
                            }
                        }
                    }

                    AppleHairlineDivider(startIndent = 56.dp)
                    AppleSettingsSwitchRow(
                        icon = Icons.Default.Edit,
                        title = "Yalnızca Kalem",
                        subtitle = "Avuç içi ve parmak dokunuşlarını yoksay",
                        checked = stylusOnlyEnabled,
                        onCheckedChange = { NoteDrawingPreferences.setStylusOnlyModeEnabled(context, it) }
                    )
                    AppleHairlineDivider(startIndent = 56.dp)
                    AppleSettingsSwitchRow(
                        icon = Icons.Default.Gesture,
                        title = "Karalayarak Sil",
                        checked = scribbleEnabled,
                        onCheckedChange = { NoteDrawingPreferences.setScribbleToEraseEnabled(context, it) }
                    )
                    AppleHairlineDivider(startIndent = 56.dp)
                    AppleSettingsSwitchRow(
                        icon = Icons.Default.AutoFixHigh,
                        title = "Otomatik Şekil",
                        checked = autoShapeEnabled,
                        onCheckedChange = { NoteDrawingPreferences.setAutoShapeRecognitionEnabled(context, it) }
                    )
                }
            }

            // 3. Stylus Kısayolları & Kalibrasyon
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppleSectionHeader(title = "Kalem Tuşları")
                AppleGroupedCard(palette = palette) {
                    AppleSettingsSwitchRow(
                        icon = Icons.Default.TouchApp,
                        title = "Yan Tuş Kısayolları",
                        checked = stylusButtonsEnabled,
                        onCheckedChange = { NoteDrawingPreferences.setStylusButtonsEnabled(context, it) }
                    )

                    AnimatedVisibility(visible = stylusButtonsEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppleHairlineDivider()
                            StylusActionSegmentRow(
                                label = "Basılı Tutarken",
                                options = StylusHoldAction.entries.map { it to it.label },
                                selected = stylusHoldAction,
                                onSelect = { NoteDrawingPreferences.setStylusHoldAction(context, it) },
                            )
                            StylusActionSegmentRow(
                                label = "Tek Tıklama",
                                options = StylusSingleTapAction.entries.map { it to it.label },
                                selected = stylusSingleTapAction,
                                onSelect = { NoteDrawingPreferences.setStylusSingleTapAction(context, it) },
                            )
                            StylusActionSegmentRow(
                                label = "Çift Tıklama",
                                options = StylusDoubleTapAction.entries.map { it to it.label },
                                selected = stylusDoubleTapAction,
                                onSelect = { NoteDrawingPreferences.setStylusDoubleTapAction(context, it) },
                            )
                        }
                    }

                    AppleHairlineDivider(startIndent = 56.dp)
                    AppleSettingsNavRow(
                        icon = Icons.Default.Draw,
                        title = "Kalem & El Yazısı Kalibrasyonu",
                        valueText = when {
                            hwProfile.isCalibrated -> "Hazır"
                            stylusCalibrated -> "Senkron"
                            else -> "Ayarla"
                        },
                        onClick = { showStylusCalibrationDialog = true },
                    )
                }
            }

            // 4. Çalışma Ekranı
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppleSectionHeader(title = "Çalışma Ekranı")
                AppleGroupedCard(palette = palette) {
                    AppleSettingsSwitchRow(
                        icon = Icons.Default.Timer,
                        title = "Yüzen Odak Sayacı",
                        checked = showFloatingTimer,
                        onCheckedChange = { NoteDrawingPreferences.setShowFloatingFocusTimer(context, it) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun <T> StylusActionSegmentRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (value, title) ->
                val isSelected = value == selected
                Surface(
                    onClick = { onSelect(value) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = if (isSelected) colorScheme.primary else colorScheme.surface.copy(alpha = 0.72f),
                    border = if (isSelected) null else BorderStroke(
                        SharkDesignTokens.HairlineWidth,
                        colorScheme.outlineVariant.copy(alpha = 0.45f),
                    ),
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
