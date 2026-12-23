package com.example.sharkmentor.ui.screens.notes

import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkSemantic
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.sharkmentor.core.util.PaperPattern
import com.example.sharkmentor.core.util.PaperTint
import com.example.sharkmentor.ui.theme.AppleGroupedCard
import com.example.sharkmentor.ui.theme.AppleHairlineDivider
import com.example.sharkmentor.ui.theme.AppleSectionHeader
import com.example.sharkmentor.ui.theme.AppleSettingsNavRow
import com.example.sharkmentor.ui.theme.AppleSettingsSwitchRow
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import java.io.File
import kotlin.math.roundToInt

/**
 * Mark 91 Wave 2 Apple iPadOS Notes-grade unified Options & Paper Settings Bottom Sheet.
 * Replaces both the 13-item DropdownMenu and legacy PageStyleDialog AlertDialog with
 * visual miniature paper previews, tactile tint swatches, 4-tile quick actions, and grouped rows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteOptionsBottomSheet(
    currentPattern: PaperPattern,
    currentTintHex: String,
    noteZoomScale: Float,
    isPinned: Boolean,
    isNavigationOverviewMode: Boolean,
    showFloatingFocusTimer: Boolean,
    onPatternSelected: (PaperPattern) -> Unit,
    onTintSelected: (String) -> Unit,
    onAddImage: () -> Unit,
    onAddNewPage: () -> Unit,
    onToggleOverviewMode: () -> Unit,
    onOpenSearch: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onToggleFloatingTimer: (Boolean) -> Unit,
    onTogglePin: (Boolean) -> Unit,
    onExportPdf: () -> Unit,
    onShareText: () -> Unit,
    onDuplicateNote: () -> Unit,
    onOpenStats: () -> Unit,
    onDeleteNote: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val previewPaperColor = remember(currentTintHex, isDark, colorScheme.surface) {
        PaperTint.parseColor(currentTintHex, isDark) ?: colorScheme.surface
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Sheet Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.hig_not_ayarlari_bbd4),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                )
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.hig_bitti_52b3),
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary,
                    )
                }
            }

            // 1. 4-Tile Quick Actions (Apple Control Grid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NoteQuickTile(
                    icon = Icons.Default.AddPhotoAlternate,
                    label = "Görsel",
                    tint = colorScheme.primary,
                    onClick = {
                        onDismiss()
                        onAddImage()
                    },
                    modifier = Modifier.weight(1f),
                )
                NoteQuickTile(
                    icon = Icons.Default.Add,
                    label = "Sayfa",
                    tint = colorScheme.primary,
                    onClick = {
                        onDismiss()
                        onAddNewPage()
                    },
                    modifier = Modifier.weight(1f),
                )
                NoteQuickTile(
                    icon = Icons.Default.Apps,
                    label = if (isNavigationOverviewMode) "Normal" else "Gezinti",
                    tint = if (isNavigationOverviewMode) SharkDesignTokens.InfoBlue else colorScheme.onSurface,
                    isHighlighted = isNavigationOverviewMode,
                    onClick = {
                        onDismiss()
                        onToggleOverviewMode()
                    },
                    modifier = Modifier.weight(1f),
                )
                NoteQuickTile(
                    icon = Icons.Default.Search,
                    label = "Ara",
                    tint = colorScheme.onSurface,
                    onClick = {
                        onDismiss()
                        onOpenSearch()
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // 2. Visual Paper Pattern & Tint Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppleSectionHeader(title = "Kağıt Düzeni")
                AppleGroupedCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Miniature Paper Pattern Cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PaperPattern.entries.forEach { pattern ->
                                val selected = pattern == currentPattern
                                PaperPatternPreviewTile(
                                    pattern = pattern,
                                    paperColor = previewPaperColor,
                                    isSelected = selected,
                                    onClick = { onPatternSelected(pattern) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        AppleHairlineDivider()

                        // Paper Tint Swatches
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PaperTint.Options.forEach { tint ->
                                val selected = currentTintHex.equals(tint.hex, ignoreCase = true)
                                val displayColor = when {
                                    tint.hex.equals("#FFFFFF", ignoreCase = true) -> Color.White
                                    tint.hex.equals("#F8FAFC", ignoreCase = true) -> if (isDark) tint.darkColor else tint.lightColor
                                    else -> tint.lightColor
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable { onTintSelected(tint.hex) },
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(displayColor)
                                            .border(
                                                width = if (selected) 1.dp else SharkDesignTokens.HairlineWidth,
                                                color = if (selected) colorScheme.primary else colorScheme.outlineVariant,
                                                shape = CircleShape,
                                            ),
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (displayColor.luminance() > 0.5f) colorScheme.primary else Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = tint.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. View & Study Controls
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppleSectionHeader(title = "Görünüm & Çalışma")
                AppleGroupedCard {
                    // Zoom Stepper Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.hig_yakinlastirma_f63d),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                onClick = { onZoomChange((noteZoomScale - 0.15f).coerceAtLeast(0.50f)) },
                                shape = CircleShape,
                                color = colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(30.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Remove, contentDescription = "Uzaklaştır", modifier = Modifier.size(16.dp))
                                }
                            }
                            Surface(
                                onClick = { onZoomChange(1.0f) },
                                shape = SharkDesignTokens.PillShape,
                                color = colorScheme.primary.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = "%${(noteZoomScale * 100).roundToInt()}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            Surface(
                                onClick = { onZoomChange((noteZoomScale + 0.15f).coerceAtMost(3.0f)) },
                                shape = CircleShape,
                                color = colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(30.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Add, contentDescription = "Yakınlaştır", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    AppleHairlineDivider(startIndent = 14.dp)

                    AppleSettingsSwitchRow(
                        icon = Icons.Default.Timer,
                        title = "Odak Sayacı",
                        checked = showFloatingFocusTimer,
                        onCheckedChange = onToggleFloatingTimer,
                    )

                    AppleHairlineDivider(startIndent = 56.dp)

                    AppleSettingsSwitchRow(
                        icon = Icons.Default.PushPin,
                        title = "Üste Sabitle",
                        checked = isPinned,
                        iconTint = SharkDesignTokens.WarningAmber,
                        onCheckedChange = onTogglePin,
                    )
                }
            }

            // 4. Share & Tools
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppleSectionHeader(title = "Paylaş & Yönet")
                AppleGroupedCard {
                    AppleSettingsNavRow(
                        icon = Icons.Default.PictureAsPdf,
                        title = "PDF Dışa Aktar",
                        onClick = {
                            onDismiss()
                            onExportPdf()
                        },
                    )
                    AppleHairlineDivider(startIndent = 56.dp)
                    AppleSettingsNavRow(
                        icon = Icons.Default.Share,
                        title = "Metin Paylaş",
                        onClick = {
                            onDismiss()
                            onShareText()
                        },
                    )
                    AppleHairlineDivider(startIndent = 56.dp)
                    AppleSettingsNavRow(
                        icon = Icons.Default.ContentCopy,
                        title = "Kopyala",
                        onClick = {
                            onDismiss()
                            onDuplicateNote()
                        },
                    )
                    AppleHairlineDivider(startIndent = 56.dp)
                    AppleSettingsNavRow(
                        icon = Icons.Default.Info,
                        title = "Not İstatistikleri",
                        onClick = {
                            onDismiss()
                            onOpenStats()
                        },
                    )
                }
            }

            // 5. Destructive Action
            AppleGroupedCard {
                AppleSettingsNavRow(
                    icon = Icons.Default.Delete,
                    title = "Notu Sil",
                    iconTint = SharkDesignTokens.DangerRed,
                    titleColor = SharkDesignTokens.DangerRed,
                    showChevron = false,
                    onClick = {
                        onDismiss()
                        onDeleteNote()
                    },
                )
            }
        }
    }
}

@Composable
private fun NoteQuickTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(SharkScale.RadiusLG),
        color = if (isHighlighted) tint.copy(alpha = 0.14f) else colorScheme.surface,
        border = BorderStroke(
            width = SharkDesignTokens.HairlineWidth,
            color = if (isHighlighted) tint.copy(alpha = 0.45f) else colorScheme.outlineVariant.copy(alpha = 0.35f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (isHighlighted) tint else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PaperPatternPreviewTile(
    pattern: PaperPattern,
    paperColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val lineColor = if (paperColor.luminance() > 0.5f) {
        SharkSemantic.slate900.copy(alpha = 0.20f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }
    val marginColor = SharkSemantic.danger.copy(alpha = 0.40f)

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.15f)
                .clip(RoundedCornerShape(SharkScale.RadiusMD))
                .background(paperColor)
                .border(
                    width = if (isSelected) 1.dp else SharkDesignTokens.HairlineWidth,
                    color = if (isSelected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                when (pattern) {
                    PaperPattern.PLAIN -> Unit
                    PaperPattern.RULED -> {
                        val marginX = size.width * 0.22f
                        drawLine(marginColor, Offset(marginX, 0f), Offset(marginX, size.height), strokeWidth = 1.dp.toPx())
                        val step = size.height / 5f
                        var y = step
                        while (y < size.height) {
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
                            y += step
                        }
                    }
                    PaperPattern.GRID -> {
                        val step = (size.minDimension / 4.5f).coerceAtLeast(6f)
                        var y = step
                        while (y < size.height) {
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7.dp.toPx())
                            y += step
                        }
                        var x = step
                        while (x < size.width) {
                            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.7.dp.toPx())
                            x += step
                        }
                    }
                    PaperPattern.DOTTED -> {
                        val step = (size.minDimension / 4.2f).coerceAtLeast(6f)
                        val r = 1.1.dp.toPx()
                        var y = step * 0.6f
                        while (y < size.height) {
                            var x = step * 0.6f
                            while (x < size.width) {
                                drawCircle(lineColor, radius = r, center = Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }
                }
            }
        }
        Text(
            text = pattern.title,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * Clean 2-option Apple bottom sheet for adding images to the active note page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteImagePickerSheet(
    onPickFromGallery: () -> Unit,
    onCaptureFromCamera: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.hig_gorsel_ekle_51f4),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            AppleGroupedCard {
                AppleSettingsNavRow(
                    icon = Icons.Default.PhotoLibrary,
                    title = "Galeriden Seç",
                    onClick = {
                        onDismiss()
                        onPickFromGallery()
                    },
                )
                AppleHairlineDivider(startIndent = 56.dp)
                AppleSettingsNavRow(
                    icon = Icons.Default.CameraAlt,
                    title = "Fotoğraf Çek",
                    onClick = {
                        onDismiss()
                        onCaptureFromCamera()
                    },
                )
            }
        }
    }
}

/**
 * Inline Apple Notes-style image cards rendered inside a note page.
 * Tap opens fullscreen pinch-to-zoom lightbox; drawing overlay sits cleanly on top when active.
 */
@Composable
fun NotePageImagesStrip(
    imagePaths: List<String>,
    isDrawingActive: Boolean,
    onOpenImage: (String) -> Unit,
    onRemoveImage: (String) -> Unit,
    modifier: Modifier = Modifier,
    syncRefreshTick: Int = 0,
) {
    if (imagePaths.isEmpty()) return
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        imagePaths.forEach { path ->
            val fileExists = remember(path, syncRefreshTick) {
                val f = File(path)
                f.exists() && f.length() > 0L
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SharkScale.RadiusMD))
                    .border(
                        width = SharkDesignTokens.HairlineWidth,
                        color = colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                    )
                    .clickable(enabled = !isDrawingActive && fileExists) { onOpenImage(path) },
            ) {
                if (fileExists) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Not görseli",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                            .padding(horizontal = 16.dp, vertical = 22.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.hig_gorsel_buluttan_yukleniyor_1ba5),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!isDrawingActive) {
                    Surface(
                        onClick = { onRemoveImage(path) },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Görseli Kaldır",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fullscreen pinch-to-zoom lightbox (1x..4x) with double-tap reset and delete action.
 */
@Composable
fun NoteImageLightboxDialog(
    imagePath: String,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var scale by remember(imagePath) { mutableFloatStateOf(1f) }
    var offset by remember(imagePath) { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .pointerInput(imagePath) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.05f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.4f
                            }
                        }
                    )
                }
                .pointerInput(imagePath) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale <= 1.02f) {
                            Offset.Zero
                        } else {
                            Offset(offset.x + pan.x, offset.y + pan.y)
                        }
                    }
                },
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = "Not görseli tam ekran",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Kapat", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                Surface(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    shape = CircleShape,
                    color = SharkDesignTokens.DangerRed.copy(alpha = 0.85f),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Delete, contentDescription = "Sil", tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
    }
}
