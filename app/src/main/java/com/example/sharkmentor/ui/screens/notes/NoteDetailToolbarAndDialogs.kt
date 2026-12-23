package com.example.sharkmentor.ui.screens.notes
import com.example.sharkmentor.ui.theme.sharkHapticClick
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkSemantic
import com.example.sharkmentor.ui.theme.SharkScale
import android.app.Activity
import android.content.ContentResolver
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.sharkmentor.core.ai.DocumentAiScope
import com.example.sharkmentor.core.ai.UserAiPreferences
import com.example.sharkmentor.core.util.DocumentTextExtractor
import com.example.sharkmentor.core.util.NoteStyleParser
import com.example.sharkmentor.core.util.PaperPattern
import com.example.sharkmentor.core.util.PaperTint
import com.example.sharkmentor.core.util.PdfBitmapConverter
import com.example.sharkmentor.core.util.PdfExporter
import com.example.sharkmentor.data.local.entity.NoteEntity
import com.example.sharkmentor.ui.components.FloatingFocusTimerOverlay
import com.example.sharkmentor.ui.components.RichSolutionContent
import com.example.sharkmentor.ui.components.formatMathAsPlainText
import com.example.sharkmentor.ui.screens.notes.drawing.DrawingCanvasOverlay
import com.example.sharkmentor.ui.screens.notes.drawing.DrawingController
import com.example.sharkmentor.ui.screens.notes.drawing.DrawingSerializer
import com.example.sharkmentor.ui.screens.notes.drawing.DrawingTextBoxFormattingPanel
import com.example.sharkmentor.ui.screens.notes.drawing.DrawingTool
import com.example.sharkmentor.ui.screens.notes.drawing.EraserPackagePickerPanel
import com.example.sharkmentor.ui.screens.notes.drawing.LassoAiSolveSheet
import com.example.sharkmentor.ui.screens.notes.drawing.NoteDrawingPreferences
import com.example.sharkmentor.ui.screens.notes.drawing.PenCustomColorDialog
import com.example.sharkmentor.ui.screens.notes.drawing.PenLassoActionsPanel
import com.example.sharkmentor.ui.screens.notes.drawing.PenPackagePickerPanel
import com.example.sharkmentor.ui.screens.notes.drawing.PenRedoGlyph
import com.example.sharkmentor.ui.screens.notes.drawing.PenShapePickerPanel
import com.example.sharkmentor.ui.screens.notes.drawing.PenStrokeSettingsPanel
import com.example.sharkmentor.ui.screens.notes.drawing.PenToolGlyph
import com.example.sharkmentor.ui.screens.notes.drawing.PenUndoGlyph
import com.example.sharkmentor.ui.screens.notes.drawing.StudioToolButton
import com.example.sharkmentor.ui.screens.pdf.PdfReaderActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

// Mark 89 Refactor: Extracted RichTextFormattingToolbar, color panels, and note dialogs from NoteDetailScreen.kt

@Composable
internal fun DragHandleView(modifier: Modifier = Modifier) {
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(width = 16.dp, height = 2.5.dp)
                .clip(CircleShape)
                .background(onSurfaceColor.copy(alpha = 0.45f))
        )
        Box(
            modifier = Modifier
                .size(width = 16.dp, height = 2.5.dp)
                .clip(CircleShape)
                .background(onSurfaceColor.copy(alpha = 0.45f))
        )
    }
}

@Composable
internal fun VerticalDragHandleView(modifier: Modifier = Modifier) {
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 2.5.dp, height = 16.dp)
                .clip(CircleShape)
                .background(onSurfaceColor.copy(alpha = 0.45f))
        )
        Box(
            modifier = Modifier
                .size(width = 2.5.dp, height = 16.dp)
                .clip(CircleShape)
                .background(onSurfaceColor.copy(alpha = 0.45f))
        )
    }
}

@Composable
fun CollapsedToolbarBubble(
    isPenModeActive: Boolean = false,
    modifier: Modifier = Modifier,
    onExpand: () -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    val primaryColor = colorScheme.primary
    val surfaceColor = colorScheme.surface

    Surface(
        modifier = modifier.size(46.dp),
        shape = CircleShape,
        color = surfaceColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, primaryColor.copy(alpha = 0.65f)),
        shadowElevation = 8.dp,
        tonalElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = onExpand
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPenModeActive) Icons.Default.Edit else Icons.Default.BorderColor,
                contentDescription = "Araç Çubuğunu Aç",
                tint = primaryColor,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(primaryColor)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun RichTextFormattingToolbar(
    drawingController: DrawingController,
    selectedColor: Color?,
    selectedHighlightColor: Color?,
    selectedFontSizeSp: Float = NoteRichTextHelper.DEFAULT_FONT_SIZE_SP,
    selectedFontOption: NoteFontOption = NoteFontOption.DEFAULT,
    isBoldActive: Boolean,
    isItalicActive: Boolean,
    isUnderlineActive: Boolean,
    isBulletActive: Boolean,
    isNumberedActive: Boolean,
    isCheckboxActive: Boolean,
    isCheckboxChecked: Boolean,
    activeColorPanel: ActiveColorPanel,
    activePenPanel: ActivePenPanel,
    customColors: List<Color>,
    dockState: ToolbarDockState = ToolbarDockState.BOTTOM,
    highlightIntensity: Float = 0.60f,
    onHighlightIntensityChanged: (Float) -> Unit = {},
    onCollapse: () -> Unit = {},
    onSelectTextMode: () -> Unit = {},
    onSelectPenMode: () -> Unit = {},
    onOpenPenPackages: () -> Unit = {},
    onOpenEraserPackages: () -> Unit = {},
    onToggleColorPanel: (ActiveColorPanel) -> Unit,
    onTogglePenPanel: (ActivePenPanel) -> Unit,
    onColorSelected: (Color) -> Unit,
    onHighlightSelected: (Color?) -> Unit,
    onFontSizeSelected: (Float) -> Unit = {},
    onFontOptionSelected: (NoteFontOption) -> Unit = {},
    onOpenCustomColorPicker: (isHighlight: Boolean) -> Unit,
    onBulletToggled: () -> Unit,
    onNumberedToggled: () -> Unit,
    onCheckboxToggled: () -> Unit,
    onBoldToggled: () -> Unit,
    onItalicToggled: () -> Unit,
    onUnderlineToggled: () -> Unit,
    onAddImage: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    dragModifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val onSurfaceColor = colorScheme.onSurface
    val primaryColor = colorScheme.primary
    val surfaceColor = colorScheme.surface

    val isVertical = dockState == ToolbarDockState.LEFT || dockState == ToolbarDockState.RIGHT
    val isPenMode = drawingController.isDrawingActive
    val activeDrawTool = drawingController.activeTool
    val currentPenTool = if (activeDrawTool.isPenTool) activeDrawTool else drawingController.lastSelectedPenTool
    val currentEraserTool = if (activeDrawTool.isEraserTool) activeDrawTool else drawingController.lastSelectedEraserTool
    val haptic = LocalHapticFeedback.current

    val shape = when (dockState) {
        ToolbarDockState.BOTTOM -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ToolbarDockState.TOP -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
        ToolbarDockState.LEFT -> RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
        ToolbarDockState.RIGHT -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
        ToolbarDockState.FLOATING -> RoundedCornerShape(SharkScale.RadiusXXL)
    }

    val border = when (dockState) {
        ToolbarDockState.FLOATING -> androidx.compose.foundation.BorderStroke(0.5.dp, primaryColor.copy(alpha = 0.36f))
        ToolbarDockState.BOTTOM,
        ToolbarDockState.TOP,
        ToolbarDockState.LEFT,
        ToolbarDockState.RIGHT -> androidx.compose.foundation.BorderStroke(0.5.dp, onSurfaceColor.copy(alpha = 0.14f))
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = surfaceColor.copy(alpha = 0.96f),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        border = border
    ) {
        if (isVertical) {
            // VERTICAL TOOLBAR STRIP (LEFT & RIGHT)
            Column(
                modifier = Modifier
                    .width(54.dp)
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = Color.Transparent,
                    modifier = Modifier.then(dragModifier)
                ) {
                    VerticalDragHandleView()
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier.size(30.dp)
                ) {
                    IconButton(
                        onClick = onCollapse,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Küçült",
                            tint = onSurfaceColor.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Vertical concise mode switcher ("Metin" <-> "Kalem", long-press opens Pen Packages)
                Surface(
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    color = if (isPenMode) primaryColor.copy(alpha = 0.18f) else onSurfaceColor.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = if (isPenMode) primaryColor else onSurfaceColor.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SharkScale.RadiusMD))
                        .combinedClickable(
                            onClick = {
                                if (isPenMode) onSelectTextMode() else onSelectPenMode()
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenPenPackages()
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Icon(
                            imageVector = if (isPenMode) Icons.Default.Edit else Icons.Default.BorderColor,
                            contentDescription = if (isPenMode) "Metin Moduna Geç" else "Kalem Moduna Geç",
                            tint = if (isPenMode) primaryColor else onSurfaceColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isPenMode) "Kalem" else "Metin",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPenMode) primaryColor else onSurfaceColor
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), color = onSurfaceColor.copy(alpha = 0.18f))

                if (!isPenMode) {
                    ToolbarColorSymbolButton(
                        contentDescription = "Yazı Rengi",
                        currentColor = selectedColor,
                        isPanelOpen = activeColorPanel == ActiveColorPanel.PEN,
                        isHighlight = false,
                        isVertical = true,
                        onClick = { onToggleColorPanel(ActiveColorPanel.PEN) },
                        primaryColor = primaryColor,
                        onSurfaceColor = onSurfaceColor,
                        surfaceColor = surfaceColor
                    )

                    ToolbarColorSymbolButton(
                        contentDescription = "Vurgu Rengi",
                        currentColor = selectedHighlightColor,
                        isPanelOpen = activeColorPanel == ActiveColorPanel.HIGHLIGHT,
                        isHighlight = true,
                        isVertical = true,
                        onClick = { onToggleColorPanel(ActiveColorPanel.HIGHLIGHT) },
                        primaryColor = primaryColor,
                        onSurfaceColor = onSurfaceColor,
                        surfaceColor = surfaceColor
                    )

                    // Font selector button (vertical)
                    Surface(
                        onClick = { onToggleColorPanel(ActiveColorPanel.FONT) },
                        shape = RoundedCornerShape(SharkScale.RadiusSM),
                        color = if (activeColorPanel == ActiveColorPanel.FONT) primaryColor.copy(alpha = 0.16f) else Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (activeColorPanel == ActiveColorPanel.FONT) primaryColor else onSurfaceColor.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.hig_aa_9856),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = selectedFontOption.resolveFontFamily(),
                                color = if (activeColorPanel == ActiveColorPanel.FONT) primaryColor else onSurfaceColor
                            )
                        }
                    }

                    // Punto font size button (vertical)
                    Surface(
                        onClick = { onToggleColorPanel(ActiveColorPanel.FONT_SIZE) },
                        shape = RoundedCornerShape(SharkScale.RadiusSM),
                        color = if (activeColorPanel == ActiveColorPanel.FONT_SIZE) primaryColor.copy(alpha = 0.16f) else Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (activeColorPanel == ActiveColorPanel.FONT_SIZE) primaryColor else onSurfaceColor.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${selectedFontSizeSp.roundToInt()}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (activeColorPanel == ActiveColorPanel.FONT_SIZE) primaryColor else onSurfaceColor
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), color = onSurfaceColor.copy(alpha = 0.18f))

                    ToolbarToggleButton(
                        icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                        contentDescription = "Madde İşaretli Liste",
                        isActive = isBulletActive,
                        onClick = onBulletToggled,
                        primaryColor = primaryColor,
                        onSurfaceColor = onSurfaceColor
                    )

                    ToolbarToggleButton(
                        icon = Icons.Default.FormatListNumbered,
                        contentDescription = "Numaralı Liste",
                        isActive = isNumberedActive,
                        onClick = onNumberedToggled,
                        primaryColor = primaryColor,
                        onSurfaceColor = onSurfaceColor
                    )

                    ToolbarToggleButton(
                        icon = if (isCheckboxChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = "Onay Kutusu",
                        isActive = isCheckboxActive || isCheckboxChecked,
                        onClick = onCheckboxToggled,
                        primaryColor = if (isCheckboxChecked) SharkSemantic.success else primaryColor,
                        onSurfaceColor = onSurfaceColor
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), color = onSurfaceColor.copy(alpha = 0.18f))

                    ToolbarToggleButton(
                        icon = Icons.Default.FormatBold,
                        contentDescription = "Kalın",
                        isActive = isBoldActive,
                        onClick = onBoldToggled,
                        primaryColor = primaryColor,
                        onSurfaceColor = onSurfaceColor
                    )

                    ToolbarToggleButton(
                        icon = Icons.Default.FormatItalic,
                        contentDescription = "İtalik",
                        isActive = isItalicActive,
                        onClick = onItalicToggled,
                        primaryColor = primaryColor,
                        onSurfaceColor = onSurfaceColor
                    )

                    ToolbarToggleButton(
                        icon = Icons.Default.FormatUnderlined,
                        contentDescription = "Altı Çizili",
                        isActive = isUnderlineActive,
                        onClick = onUnderlineToggled,
                        primaryColor = primaryColor,
                        onSurfaceColor = onSurfaceColor
                    )

                    if (onAddImage != null) {
                        ToolbarToggleButton(
                            icon = androidx.compose.material.icons.Icons.Default.AddPhotoAlternate,
                            contentDescription = "Görsel Ekle",
                            isActive = false,
                            onClick = onAddImage,
                            primaryColor = primaryColor,
                            onSurfaceColor = onSurfaceColor
                        )
                    }
                } else {
                    PenVerticalToolButton(
                        isSelected = activeDrawTool.isPenTool || activePenPanel == ActivePenPanel.PEN_PACKAGES,
                        accentColor = if (currentPenTool == DrawingTool.HIGHLIGHTER) Color(0xFFFBC02D) else drawingController.penColor,
                        onSurfaceColor = onSurfaceColor,
                        primaryColor = primaryColor,
                        onClick = {
                            if (activeDrawTool.isPenTool) {
                                onTogglePenPanel(ActivePenPanel.PEN_PACKAGES)
                            } else {
                                onTogglePenPanel(ActivePenPanel.NONE)
                                drawingController.selectActiveOrLastPen()
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenPenPackages()
                        }
                    ) { tint -> PenToolGlyph(tool = currentPenTool, tint = tint) }

                    // Unified Eraser (tap selects/toggles; long-press opens Eraser picker)
                    PenVerticalToolButton(
                        isSelected = activeDrawTool.isEraserTool || activePenPanel == ActivePenPanel.ERASER_PACKAGES,
                        accentColor = SharkSemantic.danger,
                        onSurfaceColor = onSurfaceColor,
                        primaryColor = primaryColor,
                        onClick = {
                            if (activeDrawTool.isEraserTool) {
                                onTogglePenPanel(ActivePenPanel.ERASER_PACKAGES)
                            } else {
                                onTogglePenPanel(ActivePenPanel.NONE)
                                drawingController.selectActiveOrLastEraser()
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenEraserPackages()
                        }
                    ) { tint -> PenToolGlyph(tool = currentEraserTool, tint = tint) }

                    PenVerticalToolButton(
                        isSelected = activeDrawTool.isShapeTool || activePenPanel == ActivePenPanel.SHAPES,
                        accentColor = primaryColor,
                        onSurfaceColor = onSurfaceColor,
                        primaryColor = primaryColor,
                        onClick = {
                            if (!activeDrawTool.isShapeTool) {
                                drawingController.selectTool(DrawingTool.SHAPE_RECTANGLE)
                            }
                            onTogglePenPanel(ActivePenPanel.SHAPES)
                        }
                    ) { tint -> PenToolGlyph(tool = DrawingTool.SHAPE_RECTANGLE, tint = tint) }

                    PenVerticalToolButton(
                        isSelected = activeDrawTool == DrawingTool.LASSO,
                        accentColor = SharkSemantic.accentBlueDeep,
                        onSurfaceColor = onSurfaceColor,
                        primaryColor = primaryColor,
                        onClick = {
                            if (activeDrawTool != DrawingTool.LASSO) {
                                onTogglePenPanel(ActivePenPanel.NONE)
                                drawingController.selectTool(DrawingTool.LASSO)
                            } else {
                                onTogglePenPanel(ActivePenPanel.LASSO)
                            }
                        }
                    ) { tint -> PenToolGlyph(tool = DrawingTool.LASSO, tint = tint) }

                    // Text Box tool button (vertical)
                    PenVerticalToolButton(
                        isSelected = activeDrawTool == DrawingTool.TEXT_BOX,
                        accentColor = primaryColor,
                        onSurfaceColor = onSurfaceColor,
                        primaryColor = primaryColor,
                        onClick = {
                            if (activeDrawTool == DrawingTool.TEXT_BOX) {
                                drawingController.addTextBox()
                            } else {
                                drawingController.selectTool(DrawingTool.TEXT_BOX)
                                onTogglePenPanel(ActivePenPanel.TEXT_BOX)
                            }
                        }
                    ) { tint -> PenToolGlyph(tool = DrawingTool.TEXT_BOX, tint = tint) }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), color = onSurfaceColor.copy(alpha = 0.18f))

                    IconButton(
                        onClick = sharkHapticClick({ onTogglePenPanel(ActivePenPanel.SETTINGS) }),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (activePenPanel == ActivePenPanel.SETTINGS) Icons.Default.Tune else Icons.Default.Palette,
                                contentDescription = "Kalem Ayarları",
                                tint = if (activePenPanel == ActivePenPanel.SETTINGS) primaryColor else onSurfaceColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(drawingController.penColor)
                                    .border(1.dp, surfaceColor, CircleShape)
                            )
                        }
                    }

                    IconButton(
                        onClick = sharkHapticClick({ drawingController.undo() }),
                        enabled = drawingController.canUndo,
                        modifier = Modifier.size(32.dp)
                    ) {
                        PenUndoGlyph(
                            tint = if (drawingController.canUndo) onSurfaceColor else onSurfaceColor.copy(alpha = 0.3f)
                        )
                    }

                    IconButton(
                        onClick = sharkHapticClick({ drawingController.redo() }),
                        enabled = drawingController.canRedo,
                        modifier = Modifier.size(32.dp)
                    ) {
                        PenRedoGlyph(
                            tint = if (drawingController.canRedo) onSurfaceColor else onSurfaceColor.copy(alpha = 0.3f)
                        )
                    }

                    if (drawingController.hasAnyAnnotations) {
                        IconButton(
                            onClick = sharkHapticClick({ drawingController.clearAll() }),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Çizimleri Temizle",
                                tint = colorScheme.error.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // HORIZONTAL TOOLBAR (BOTTOM, TOP, FLOATING)
            Column(modifier = Modifier.fillMaxWidth()) {
                if (dockState == ToolbarDockState.BOTTOM) {
                    HorizontalToolbarSubPanels(
                        isPenMode = isPenMode,
                        drawingController = drawingController,
                        activeColorPanel = activeColorPanel,
                        activePenPanel = activePenPanel,
                        selectedColor = selectedColor,
                        selectedHighlightColor = selectedHighlightColor,
                        selectedFontSizeSp = selectedFontSizeSp,
                        selectedFontOption = selectedFontOption,
                        highlightIntensity = highlightIntensity,
                        onHighlightIntensityChanged = onHighlightIntensityChanged,
                        customColors = customColors,
                        onToggleColorPanel = onToggleColorPanel,
                        onTogglePenPanel = onTogglePenPanel,
                        onColorSelected = onColorSelected,
                        onHighlightSelected = onHighlightSelected,
                        onFontSizeSelected = onFontSizeSelected,
                        onFontOptionSelected = onFontOptionSelected,
                        onOpenCustomColorPicker = onOpenCustomColorPicker,
                        primaryColor = primaryColor,
                        onSurfaceColor = onSurfaceColor,
                        surfaceColor = surfaceColor,
                        colorScheme = colorScheme,
                        expandFromTop = false
                    )
                }

                // Main horizontal toolbar row (compact vertical padding — zero excess bottom whitespace)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Pinned Left Cluster: Drag Handle + Collapse + Metin/Kalem Toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            color = Color.Transparent,
                            modifier = Modifier.then(dragModifier)
                        ) {
                            DragHandleView()
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier.size(26.dp)
                        ) {
                            IconButton(
                                onClick = onCollapse,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Küçült",
                                    tint = onSurfaceColor.copy(alpha = 0.6f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        // Compact segmented switch: Metin | Kalem
                        Surface(
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            color = onSurfaceColor.copy(alpha = 0.06f),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, onSurfaceColor.copy(alpha = 0.14f))
                        ) {
                            Row(
                                modifier = Modifier.padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ToolbarModeChip(
                                    label = "Metin",
                                    isSelected = !isPenMode,
                                    primaryColor = primaryColor,
                                    onSurfaceColor = onSurfaceColor,
                                    onClick = onSelectTextMode
                                )
                                ToolbarModeChip(
                                    label = "Kalem",
                                    isSelected = isPenMode,
                                    primaryColor = primaryColor,
                                    onSurfaceColor = onSurfaceColor,
                                    onClick = onSelectPenMode,
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenPenPackages()
                                    }
                                )
                            }
                        }
                    }

                    VerticalDivider(modifier = Modifier.height(22.dp), color = onSurfaceColor.copy(alpha = 0.18f))

                    // Scrollable Tools Area
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (!isPenMode) {
                            // Universal "T" Text Color symbol (no "Yazı" text, no color circle — symbol itself syncs to selected color)
                            ToolbarColorSymbolButton(
                                contentDescription = "Yazı Rengi",
                                currentColor = selectedColor,
                                isPanelOpen = activeColorPanel == ActiveColorPanel.PEN,
                                isHighlight = false,
                                onClick = { onToggleColorPanel(ActiveColorPanel.PEN) },
                                primaryColor = primaryColor,
                                onSurfaceColor = onSurfaceColor,
                                surfaceColor = surfaceColor
                            )

                            // Highlight icon (symbol untouched, no "Vurgu" text, synced color tint)
                            ToolbarColorSymbolButton(
                                contentDescription = "Vurgu Rengi",
                                currentColor = selectedHighlightColor,
                                isPanelOpen = activeColorPanel == ActiveColorPanel.HIGHLIGHT,
                                isHighlight = true,
                                onClick = { onToggleColorPanel(ActiveColorPanel.HIGHLIGHT) },
                                primaryColor = primaryColor,
                                onSurfaceColor = onSurfaceColor,
                                surfaceColor = surfaceColor
                            )

                            // Font Family Selector chip
                            Surface(
                                onClick = { onToggleColorPanel(ActiveColorPanel.FONT) },
                                shape = RoundedCornerShape(SharkScale.RadiusSM),
                                color = if (activeColorPanel == ActiveColorPanel.FONT) primaryColor.copy(alpha = 0.14f) else Color.Transparent,
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (activeColorPanel == ActiveColorPanel.FONT) 1.5.dp else 1.dp,
                                    color = if (activeColorPanel == ActiveColorPanel.FONT) primaryColor else onSurfaceColor.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = selectedFontOption.shortLabel,
                                        fontSize = 11.5.sp,
                                        fontFamily = selectedFontOption.resolveFontFamily(),
                                        fontWeight = if (activeColorPanel == ActiveColorPanel.FONT) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (activeColorPanel == ActiveColorPanel.FONT) primaryColor else onSurfaceColor
                                    )
                                }
                            }

                            // Punto Font Size Selector chip
                            Surface(
                                onClick = { onToggleColorPanel(ActiveColorPanel.FONT_SIZE) },
                                shape = RoundedCornerShape(SharkScale.RadiusSM),
                                color = if (activeColorPanel == ActiveColorPanel.FONT_SIZE) primaryColor.copy(alpha = 0.14f) else Color.Transparent,
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (activeColorPanel == ActiveColorPanel.FONT_SIZE) 1.5.dp else 1.dp,
                                    color = if (activeColorPanel == ActiveColorPanel.FONT_SIZE) primaryColor else onSurfaceColor.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hig_f_pt_64e3, selectedFontSizeSp.roundToInt()),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (activeColorPanel == ActiveColorPanel.FONT_SIZE) primaryColor else onSurfaceColor
                                    )
                                }
                            }

                            VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.16f))

                            ToolbarToggleButton(
                                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                                contentDescription = "Madde İşaretli Liste",
                                isActive = isBulletActive,
                                onClick = onBulletToggled,
                                primaryColor = primaryColor,
                                onSurfaceColor = onSurfaceColor
                            )

                            ToolbarToggleButton(
                                icon = Icons.Default.FormatListNumbered,
                                contentDescription = "Numaralı Liste",
                                isActive = isNumberedActive,
                                onClick = onNumberedToggled,
                                primaryColor = primaryColor,
                                onSurfaceColor = onSurfaceColor
                            )

                            ToolbarToggleButton(
                                icon = if (isCheckboxChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = "Onay Kutusu",
                                isActive = isCheckboxActive || isCheckboxChecked,
                                onClick = onCheckboxToggled,
                                primaryColor = if (isCheckboxChecked) SharkSemantic.success else primaryColor,
                                onSurfaceColor = onSurfaceColor
                            )

                            VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.16f))

                            ToolbarToggleButton(
                                icon = Icons.Default.FormatBold,
                                contentDescription = "Kalın",
                                isActive = isBoldActive,
                                onClick = onBoldToggled,
                                primaryColor = primaryColor,
                                onSurfaceColor = onSurfaceColor
                            )

                            ToolbarToggleButton(
                                icon = Icons.Default.FormatItalic,
                                contentDescription = "İtalik",
                                isActive = isItalicActive,
                                onClick = onItalicToggled,
                                primaryColor = primaryColor,
                                onSurfaceColor = onSurfaceColor
                            )

                            ToolbarToggleButton(
                                icon = Icons.Default.FormatUnderlined,
                                contentDescription = "Altı Çizili",
                                isActive = isUnderlineActive,
                                onClick = onUnderlineToggled,
                                primaryColor = primaryColor,
                                onSurfaceColor = onSurfaceColor
                            )

                            if (onAddImage != null) {
                                ToolbarToggleButton(
                                    icon = Icons.Default.AddPhotoAlternate,
                                    contentDescription = "Görsel Ekle",
                                    isActive = false,
                                    onClick = onAddImage,
                                    primaryColor = primaryColor,
                                    onSurfaceColor = onSurfaceColor
                                )
                            }
                        } else {
                            // Icon-only dynamic Pen button (no redundant text label; long-press opens Pen Packages)
                            StudioToolButton(
                                label = null,
                                isSelected = activeDrawTool.isPenTool || activePenPanel == ActivePenPanel.PEN_PACKAGES,
                                accentColor = if (currentPenTool == DrawingTool.HIGHLIGHTER) Color(0xFFFBC02D) else drawingController.penColor,
                                onClick = {
                                    if (activeDrawTool.isPenTool) {
                                        onTogglePenPanel(ActivePenPanel.PEN_PACKAGES)
                                    } else {
                                        onTogglePenPanel(ActivePenPanel.NONE)
                                        drawingController.selectActiveOrLastPen()
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenPenPackages()
                                }
                            ) { tint -> PenToolGlyph(tool = currentPenTool, tint = tint) }

                            // Unified Icon-only Eraser button (tap selects/toggles; long-press opens Stroke/Area Eraser picker)
                            StudioToolButton(
                                label = null,
                                isSelected = activeDrawTool.isEraserTool || activePenPanel == ActivePenPanel.ERASER_PACKAGES,
                                accentColor = SharkSemantic.danger,
                                onClick = {
                                    if (activeDrawTool.isEraserTool) {
                                        onTogglePenPanel(ActivePenPanel.ERASER_PACKAGES)
                                    } else {
                                        onTogglePenPanel(ActivePenPanel.NONE)
                                        drawingController.selectActiveOrLastEraser()
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenEraserPackages()
                                }
                            ) { tint -> PenToolGlyph(tool = currentEraserTool, tint = tint) }

                            StudioToolButton(
                                label = "Şekil",
                                isSelected = activeDrawTool.isShapeTool || activePenPanel == ActivePenPanel.SHAPES,
                                accentColor = primaryColor,
                                onClick = {
                                    onTogglePenPanel(ActivePenPanel.SHAPES)
                                    if (!activeDrawTool.isShapeTool) {
                                        drawingController.selectTool(DrawingTool.SHAPE_RECTANGLE)
                                    }
                                }
                            ) { tint -> PenToolGlyph(tool = DrawingTool.SHAPE_RECTANGLE, tint = tint) }

                            StudioToolButton(
                                label = "Kement",
                                isSelected = activeDrawTool == DrawingTool.LASSO,
                                accentColor = SharkSemantic.accentBlueDeep,
                                onClick = {
                                    onTogglePenPanel(ActivePenPanel.NONE)
                                    drawingController.selectTool(DrawingTool.LASSO)
                                }
                            ) { tint -> PenToolGlyph(tool = DrawingTool.LASSO, tint = tint) }

                            // Text Box tool button (rich-text boxes inside drawing mode)
                            StudioToolButton(
                                label = null,
                                isSelected = activeDrawTool == DrawingTool.TEXT_BOX,
                                accentColor = primaryColor,
                                onClick = {
                                    if (activeDrawTool == DrawingTool.TEXT_BOX) {
                                        drawingController.addTextBox()
                                    } else {
                                        drawingController.selectTool(DrawingTool.TEXT_BOX)
                                        onTogglePenPanel(ActivePenPanel.TEXT_BOX)
                                    }
                                }
                            ) { tint -> PenToolGlyph(tool = DrawingTool.TEXT_BOX, tint = tint) }

                            VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.16f))

                            IconButton(
                                onClick = sharkHapticClick({ onTogglePenPanel(ActivePenPanel.SETTINGS) }),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (activePenPanel == ActivePenPanel.SETTINGS) Icons.Default.Tune else Icons.Default.Palette,
                                        contentDescription = "Kalem Ayarları",
                                        tint = if (activePenPanel == ActivePenPanel.SETTINGS) primaryColor else onSurfaceColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(drawingController.penColor)
                                            .border(1.dp, surfaceColor, CircleShape)
                                    )
                                }
                            }

                            IconButton(
                                onClick = sharkHapticClick({ drawingController.undo() }),
                                enabled = drawingController.canUndo,
                                modifier = Modifier.size(30.dp)
                            ) {
                                PenUndoGlyph(
                                    tint = if (drawingController.canUndo) onSurfaceColor else onSurfaceColor.copy(alpha = 0.3f)
                                )
                            }

                            IconButton(
                                onClick = sharkHapticClick({ drawingController.redo() }),
                                enabled = drawingController.canRedo,
                                modifier = Modifier.size(30.dp)
                            ) {
                                PenRedoGlyph(
                                    tint = if (drawingController.canRedo) onSurfaceColor else onSurfaceColor.copy(alpha = 0.3f)
                                )
                            }

                            if (drawingController.hasAnyAnnotations) {
                                IconButton(
                                    onClick = sharkHapticClick({ drawingController.clearAll() }),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Çizimleri Temizle",
                                        tint = colorScheme.error.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (dockState == ToolbarDockState.TOP || dockState == ToolbarDockState.FLOATING) {
                    HorizontalToolbarSubPanels(
                        isPenMode = isPenMode,
                        drawingController = drawingController,
                        activeColorPanel = activeColorPanel,
                        activePenPanel = activePenPanel,
                        selectedColor = selectedColor,
                        selectedHighlightColor = selectedHighlightColor,
                        selectedFontSizeSp = selectedFontSizeSp,
                        selectedFontOption = selectedFontOption,
                        highlightIntensity = highlightIntensity,
                        onHighlightIntensityChanged = onHighlightIntensityChanged,
                        customColors = customColors,
                        onToggleColorPanel = onToggleColorPanel,
                        onTogglePenPanel = onTogglePenPanel,
                        onColorSelected = onColorSelected,
                        onHighlightSelected = onHighlightSelected,
                        onFontSizeSelected = onFontSizeSelected,
                        onFontOptionSelected = onFontOptionSelected,
                        onOpenCustomColorPicker = onOpenCustomColorPicker,
                        primaryColor = primaryColor,
                        onSurfaceColor = onSurfaceColor,
                        surfaceColor = surfaceColor,
                        colorScheme = colorScheme,
                        expandFromTop = true
                    )
                }
            }
        }
    }
}

@Composable
internal fun HorizontalToolbarSubPanels(
    isPenMode: Boolean,
    drawingController: DrawingController,
    activeColorPanel: ActiveColorPanel,
    activePenPanel: ActivePenPanel,
    selectedColor: Color?,
    selectedHighlightColor: Color?,
    selectedFontSizeSp: Float,
    selectedFontOption: NoteFontOption,
    highlightIntensity: Float,
    onHighlightIntensityChanged: (Float) -> Unit,
    customColors: List<Color>,
    onToggleColorPanel: (ActiveColorPanel) -> Unit,
    onTogglePenPanel: (ActivePenPanel) -> Unit,
    onColorSelected: (Color) -> Unit,
    onHighlightSelected: (Color?) -> Unit,
    onFontSizeSelected: (Float) -> Unit,
    onFontOptionSelected: (NoteFontOption) -> Unit,
    onOpenCustomColorPicker: (isHighlight: Boolean) -> Unit,
    primaryColor: Color,
    onSurfaceColor: Color,
    surfaceColor: Color,
    colorScheme: androidx.compose.material3.ColorScheme,
    expandFromTop: Boolean
) {
    val expandOrigin = if (expandFromTop) Alignment.Top else Alignment.Bottom
    if (!isPenMode) {
        if (expandFromTop && activeColorPanel != ActiveColorPanel.NONE) {
            HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.12f))
        }
        AnimatedVisibility(
            visible = activeColorPanel != ActiveColorPanel.NONE,
            enter = expandVertically(expandFrom = expandOrigin) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = expandOrigin) + fadeOut()
        ) {
            FormattingColorPanel(
                activeColorPanel = activeColorPanel,
                selectedColor = selectedColor,
                selectedHighlightColor = selectedHighlightColor,
                selectedFontSizeSp = selectedFontSizeSp,
                selectedFontOption = selectedFontOption,
                highlightIntensity = highlightIntensity,
                onHighlightIntensityChanged = onHighlightIntensityChanged,
                customColors = customColors,
                onToggleColorPanel = onToggleColorPanel,
                onColorSelected = onColorSelected,
                onHighlightSelected = onHighlightSelected,
                onFontSizeSelected = onFontSizeSelected,
                onFontOptionSelected = onFontOptionSelected,
                onOpenCustomColorPicker = onOpenCustomColorPicker,
                primaryColor = primaryColor,
                onSurfaceColor = onSurfaceColor,
                surfaceColor = surfaceColor,
                colorScheme = colorScheme
            )
        }
        if (!expandFromTop && activeColorPanel != ActiveColorPanel.NONE) {
            HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.12f))
        }
    } else {
        val showPenPackages = activePenPanel == ActivePenPanel.PEN_PACKAGES
        val showEraserPackages = activePenPanel == ActivePenPanel.ERASER_PACKAGES
        val showShapes = activePenPanel == ActivePenPanel.SHAPES || drawingController.activeTool.isShapeTool
        val showLasso = drawingController.activeTool == DrawingTool.LASSO
        val showTextBoxPanel = drawingController.activeTool == DrawingTool.TEXT_BOX || activePenPanel == ActivePenPanel.TEXT_BOX
        val showSettings = activePenPanel == ActivePenPanel.SETTINGS

        AnimatedVisibility(
            visible = showPenPackages,
            enter = expandVertically(expandFrom = expandOrigin) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = expandOrigin) + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
                PenPackagePickerPanel(
                    controller = drawingController,
                    onDismiss = { onTogglePenPanel(ActivePenPanel.NONE) }
                )
                if (!expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
            }
        }

        AnimatedVisibility(
            visible = showEraserPackages,
            enter = expandVertically(expandFrom = expandOrigin) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = expandOrigin) + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
                EraserPackagePickerPanel(
                    controller = drawingController,
                    onDismiss = { onTogglePenPanel(ActivePenPanel.NONE) }
                )
                if (!expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
            }
        }

        AnimatedVisibility(
            visible = showShapes,
            enter = expandVertically(expandFrom = expandOrigin) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = expandOrigin) + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
                PenShapePickerPanel(controller = drawingController)
                if (!expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
            }
        }

        AnimatedVisibility(
            visible = showLasso,
            enter = expandVertically(expandFrom = expandOrigin) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = expandOrigin) + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
                PenLassoActionsPanel(controller = drawingController)
                if (!expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
            }
        }

        AnimatedVisibility(
            visible = showTextBoxPanel,
            enter = expandVertically(expandFrom = expandOrigin) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = expandOrigin) + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
                DrawingTextBoxFormattingPanel(controller = drawingController)
                if (!expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
            }
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = expandVertically(expandFrom = expandOrigin) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = expandOrigin) + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
                PenStrokeSettingsPanel(
                    controller = drawingController,
                    onDismiss = { onTogglePenPanel(ActivePenPanel.NONE) }
                )
                if (!expandFromTop) HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.10f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ToolbarModeChip(
    label: String,
    isSelected: Boolean,
    primaryColor: Color,
    onSurfaceColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(SharkScale.RadiusSM),
        color = if (isSelected) primaryColor else Color.Transparent,
        modifier = Modifier
            .clip(RoundedCornerShape(SharkScale.RadiusSM))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else onSurfaceColor.copy(alpha = 0.8f),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PenVerticalToolButton(
    isSelected: Boolean,
    accentColor: Color,
    onSurfaceColor: Color,
    primaryColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    iconContent: @Composable (tint: Color) -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val effectiveAccent = if (kotlin.math.abs(accentColor.luminance() - surfaceColor.luminance()) < 0.22f) {
        primaryColor
    } else {
        accentColor
    }
    val bgColor = if (isSelected) effectiveAccent.copy(alpha = 0.18f) else Color.Transparent
    val borderColor = if (isSelected) effectiveAccent else Color.Transparent
    val contentTint = if (isSelected) effectiveAccent else onSurfaceColor.copy(alpha = 0.8f)

    Surface(
        shape = RoundedCornerShape(SharkScale.RadiusSM),
        color = bgColor,
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, borderColor) else null,
        modifier = Modifier
            .minimumInteractiveComponentSize().size(34.dp)
            .clip(RoundedCornerShape(SharkScale.RadiusSM))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            iconContent(contentTint)
            if (onLongClick != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(contentTint.copy(alpha = 0.7f))
                )
            }
        }
    }
}

@Composable
internal fun FormattingColorPanel(
    activeColorPanel: ActiveColorPanel,
    selectedColor: Color?,
    selectedHighlightColor: Color?,
    selectedFontSizeSp: Float = NoteRichTextHelper.DEFAULT_FONT_SIZE_SP,
    selectedFontOption: NoteFontOption = NoteFontOption.DEFAULT,
    highlightIntensity: Float,
    onHighlightIntensityChanged: (Float) -> Unit,
    customColors: List<Color>,
    onToggleColorPanel: (ActiveColorPanel) -> Unit,
    onColorSelected: (Color) -> Unit,
    onHighlightSelected: (Color?) -> Unit,
    onFontSizeSelected: (Float) -> Unit = {},
    onFontOptionSelected: (NoteFontOption) -> Unit = {},
    onOpenCustomColorPicker: (isHighlight: Boolean) -> Unit,
    primaryColor: Color,
    onSurfaceColor: Color,
    surfaceColor: Color,
    colorScheme: androidx.compose.material3.ColorScheme
) {
    Surface(
        color = colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (activeColorPanel) {
                        ActiveColorPanel.PEN -> "Yazı Rengi"
                        ActiveColorPanel.HIGHLIGHT -> "Vurgu Rengi"
                        ActiveColorPanel.FONT -> "Yazı Tipi"
                        ActiveColorPanel.FONT_SIZE -> "Punto Boyutu"
                        ActiveColorPanel.NONE -> ""
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = onSurfaceColor
                )
                IconButton(
                    onClick = sharkHapticClick({ onToggleColorPanel(ActiveColorPanel.NONE) }),
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Paneli Kapat",
                        tint = onSurfaceColor.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeColorPanel == ActiveColorPanel.PEN) {
                    // 1. Her temanın kendine özel 3 dinamik rengi
                    Surface(
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = primaryColor.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, primaryColor.copy(alpha = 0.35f)),
                        modifier = Modifier.padding(end = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.hig_tema_ca31),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                            listOf(colorScheme.primary, colorScheme.secondary, colorScheme.tertiary).forEach { themeColor ->
                                val isSelected = selectedColor == themeColor
                                ColorCircleSwatch(
                                    color = themeColor,
                                    isSelected = isSelected,
                                    primaryColor = primaryColor,
                                    borderColor = onSurfaceColor.copy(alpha = 0.3f),
                                    onClick = { onColorSelected(themeColor) }
                                )
                            }
                        }
                    }

                    VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.2f))

                    // 2. Ana Yazı Renkleri
                    val isDefaultSelected = selectedColor == null || selectedColor == onSurfaceColor
                    ColorCircleSwatch(
                        color = onSurfaceColor,
                        isSelected = isDefaultSelected,
                        primaryColor = primaryColor,
                        checkTint = surfaceColor,
                        borderColor = onSurfaceColor.copy(alpha = 0.3f),
                        onClick = { onColorSelected(onSurfaceColor) }
                    )

                    NoteRichTextHelper.TextColorPalette.forEach { (_, color) ->
                        val isSelected = selectedColor == color
                        ColorCircleSwatch(
                            color = color,
                            isSelected = isSelected,
                            primaryColor = primaryColor,
                            checkTint = if (color.luminance() > 0.6f) SharkSemantic.slate900 else Color.White,
                            borderColor = onSurfaceColor.copy(alpha = 0.3f),
                            onClick = { onColorSelected(color) }
                        )
                    }

                    // Custom Colors if any
                    if (customColors.isNotEmpty()) {
                        VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.2f))
                        customColors.forEach { cColor ->
                            val isSelected = selectedColor == cColor
                            ColorCircleSwatch(
                                color = cColor,
                                isSelected = isSelected,
                                primaryColor = primaryColor,
                                checkTint = if (cColor.luminance() > 0.6f) SharkSemantic.slate900 else Color.White,
                                borderColor = onSurfaceColor.copy(alpha = 0.3f),
                                onClick = { onColorSelected(cColor) }
                            )
                        }
                    }

                    VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.2f))

                    // 3. Renk Oluşturma Sistemi Butonu
                    OutlinedButton(
                        onClick = sharkHapticClick({ onOpenCustomColorPicker(false) }),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Özel Renk Oluştur",
                            tint = primaryColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.hig_ozel_7cbb),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                    }
                } else if (activeColorPanel == ActiveColorPanel.HIGHLIGHT) {
                    // Vurguyu kaldır (Sıfırla)
                    val isNoneSelected = selectedHighlightColor == null
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(SharkScale.RadiusXS))
                            .background(
                                if (isNoneSelected) primaryColor.copy(alpha = 0.15f) else Color.Transparent
                            )
                            .border(
                                width = if (isNoneSelected) 1.5.dp else 1.dp,
                                color = if (isNoneSelected) primaryColor else onSurfaceColor.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(SharkScale.RadiusXS)
                            )
                            .clickable { onHighlightSelected(null) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatColorReset,
                            contentDescription = "Vurguyu Kaldır",
                            tint = if (isNoneSelected) primaryColor else onSurfaceColor.copy(alpha = 0.6f),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.2f))

                    // 1. Her temanın 3 dinamik vurgu rengi
                    Surface(
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        color = primaryColor.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, primaryColor.copy(alpha = 0.35f)),
                        modifier = Modifier.padding(end = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.hig_tema_ca31),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                            listOf(
                                colorScheme.primary,
                                colorScheme.secondary,
                                colorScheme.tertiary
                            ).forEach { themeBase ->
                                val themeHighlight = themeBase.copy(alpha = highlightIntensity)
                                val isSelected = selectedHighlightColor != null &&
                                    selectedHighlightColor.red == themeBase.red &&
                                    selectedHighlightColor.green == themeBase.green &&
                                    selectedHighlightColor.blue == themeBase.blue
                                HighlightBoxSwatch(
                                    color = themeHighlight,
                                    isSelected = isSelected,
                                    primaryColor = primaryColor,
                                    borderColor = onSurfaceColor.copy(alpha = 0.3f),
                                    onClick = {
                                        if (isSelected) onHighlightSelected(null)
                                        else onHighlightSelected(themeHighlight)
                                    }
                                )
                            }
                        }
                    }

                    VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.2f))

                    // 2. Ana Vurgu Renkleri
                    NoteRichTextHelper.HighlightPalette.forEach { option ->
                        val effectiveColor = option.color.copy(alpha = highlightIntensity)
                        val isSelected = selectedHighlightColor != null &&
                            selectedHighlightColor.red == option.color.red &&
                            selectedHighlightColor.green == option.color.green &&
                            selectedHighlightColor.blue == option.color.blue
                        HighlightBoxSwatch(
                            color = effectiveColor,
                            isSelected = isSelected,
                            primaryColor = primaryColor,
                            borderColor = onSurfaceColor.copy(alpha = 0.3f),
                            onClick = {
                                if (isSelected) onHighlightSelected(null)
                                else onHighlightSelected(effectiveColor)
                            }
                        )
                    }

                    // Custom Highlight Colors
                    if (customColors.isNotEmpty()) {
                        VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.2f))
                        customColors.forEach { cColor ->
                            val hl = cColor.copy(alpha = highlightIntensity)
                            val isSelected = selectedHighlightColor != null &&
                                selectedHighlightColor.red == cColor.red &&
                                selectedHighlightColor.green == cColor.green &&
                                selectedHighlightColor.blue == cColor.blue
                            HighlightBoxSwatch(
                                color = hl,
                                isSelected = isSelected,
                                primaryColor = primaryColor,
                                borderColor = onSurfaceColor.copy(alpha = 0.3f),
                                onClick = {
                                    if (isSelected) onHighlightSelected(null)
                                    else onHighlightSelected(hl)
                                }
                            )
                        }
                    }

                    VerticalDivider(modifier = Modifier.height(20.dp), color = onSurfaceColor.copy(alpha = 0.2f))

                    // 3. Özel Vurgu Oluşturma Butonu
                    OutlinedButton(
                        onClick = sharkHapticClick({ onOpenCustomColorPicker(true) }),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Özel Vurgu Oluştur",
                            tint = primaryColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.hig_ozel_7cbb),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                    }
                } else if (activeColorPanel == ActiveColorPanel.FONT) {
                    NoteFontOption.entries.forEach { fontOpt ->
                        val isSelected = selectedFontOption == fontOpt
                        Surface(
                            onClick = { onFontOptionSelected(fontOpt) },
                            shape = RoundedCornerShape(SharkScale.RadiusMD),
                            color = if (isSelected) primaryColor.copy(alpha = 0.16f) else surfaceColor,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) primaryColor else onSurfaceColor.copy(alpha = 0.2f)
                            )
                        ) {
                            Text(
                                text = fontOpt.displayName,
                                fontSize = 12.5.sp,
                                fontFamily = fontOpt.resolveFontFamily(),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) primaryColor else onSurfaceColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                } else if (activeColorPanel == ActiveColorPanel.FONT_SIZE) {
                    Surface(
                        onClick = { onFontSizeSelected((selectedFontSizeSp - 2f).coerceAtLeast(NoteRichTextHelper.MIN_FONT_SIZE_SP)) },
                        shape = RoundedCornerShape(SharkScale.RadiusSM),
                        color = surfaceColor,
                        border = androidx.compose.foundation.BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Küçült",
                            tint = onSurfaceColor,
                            modifier = Modifier.padding(6.dp).size(15.dp)
                        )
                    }

                    NoteRichTextHelper.FontSizePresets.forEach { pt ->
                        val isSelected = selectedFontSizeSp.roundToInt() == pt
                        Surface(
                            onClick = { onFontSizeSelected(pt.toFloat()) },
                            shape = RoundedCornerShape(SharkScale.RadiusSM),
                            color = if (isSelected) primaryColor.copy(alpha = 0.16f) else surfaceColor,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) primaryColor else onSurfaceColor.copy(alpha = 0.2f)
                            )
                        ) {
                            Text(
                                text = "$pt",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) primaryColor else onSurfaceColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { onFontSizeSelected((selectedFontSizeSp + 2f).coerceAtMost(NoteRichTextHelper.MAX_FONT_SIZE_SP)) },
                        shape = RoundedCornerShape(SharkScale.RadiusSM),
                        color = surfaceColor,
                        border = androidx.compose.foundation.BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Büyüt",
                            tint = onSurfaceColor,
                            modifier = Modifier.padding(6.dp).size(15.dp)
                        )
                    }
                }
            }

            // Vurgu Sertliği (Intensity / Opacity) Ayarı
            if (activeColorPanel == ActiveColorPanel.HIGHLIGHT) {
                HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hig_sertlik_a83f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = onSurfaceColor.copy(alpha = 0.8f)
                    )

                    listOf(
                        "Hafif" to 0.30f,
                        "Dengeli" to 0.60f,
                        "Belirgin" to 0.85f
                    ).forEach { (label, presetVal) ->
                        val isSelected = kotlin.math.abs(highlightIntensity - presetVal) < 0.08f
                        Surface(
                            shape = RoundedCornerShape(SharkScale.RadiusSM),
                            color = if (isSelected) primaryColor.copy(alpha = 0.16f) else surfaceColor,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 1.5.dp else 0.5.dp,
                                color = if (isSelected) primaryColor else onSurfaceColor.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.clickable {
                                onHighlightIntensityChanged(presetVal)
                            }
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) primaryColor else onSurfaceColor.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Slider(
                        value = highlightIntensity,
                        onValueChange = onHighlightIntensityChanged,
                        valueRange = 0.20f..0.95f,
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = primaryColor,
                            activeTrackColor = primaryColor
                        )
                    )

                    Text(
                        text = "%${(highlightIntensity * 100).toInt()}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }
            }
        }
    }
}

@Composable
internal fun ToolbarColorSymbolButton(
    contentDescription: String,
    currentColor: Color?,
    isHighlight: Boolean = false,
    isPanelOpen: Boolean,
    isVertical: Boolean = false,
    onClick: () -> Unit,
    primaryColor: Color,
    onSurfaceColor: Color,
    surfaceColor: Color = MaterialTheme.colorScheme.surface
) {
    val activeColorSolid = currentColor?.takeIf { it != Color.Transparent }?.copy(alpha = 1f)
    val lowContrast = activeColorSolid != null &&
        kotlin.math.abs(activeColorSolid.luminance() - surfaceColor.luminance()) < 0.18f

    val activeBorder = when {
        isPanelOpen -> primaryColor
        activeColorSolid != null -> activeColorSolid.copy(alpha = 0.65f)
        else -> onSurfaceColor.copy(alpha = 0.22f)
    }
    val activeBg = when {
        isPanelOpen -> primaryColor.copy(alpha = 0.14f)
        lowContrast -> onSurfaceColor.copy(alpha = 0.14f)
        isHighlight && activeColorSolid != null -> activeColorSolid.copy(alpha = 0.16f)
        else -> Color.Transparent
    }

    Surface(
        shape = RoundedCornerShape(SharkScale.RadiusSM),
        color = activeBg,
        border = androidx.compose.foundation.BorderStroke(if (isPanelOpen) 1.5.dp else 1.dp, activeBorder),
        modifier = (if (isVertical) Modifier.size(44.dp) else Modifier.size(width = 44.dp, height = 44.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (!isHighlight) {
                // Universal typographic "T" symbol synchronized directly to selected text color
                Text(
                    text = stringResource(R.string.hig_t_b9ec),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Serif,
                    color = activeColorSolid ?: onSurfaceColor
                )
            } else {
                // Highlight icon kept untouched, synchronized directly to selected highlight color
                Icon(
                    imageVector = Icons.Default.BorderColor,
                    contentDescription = contentDescription,
                    tint = activeColorSolid ?: onSurfaceColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
internal fun ColorCircleSwatch(
    color: Color,
    isSelected: Boolean,
    primaryColor: Color,
    checkTint: Color = Color.White,
    borderColor: Color,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) primaryColor else borderColor,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = checkTint,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
internal fun HighlightBoxSwatch(
    color: Color,
    isSelected: Boolean,
    primaryColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(SharkScale.RadiusXS))
            .background(color)
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) primaryColor else borderColor,
                shape = RoundedCornerShape(SharkScale.RadiusXS)
            )
            .clickable(onClick = onClick)
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color(0xFF212121),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
internal fun ToolbarToggleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    primaryColor: Color,
    onSurfaceColor: Color
) {
    Surface(
        shape = RoundedCornerShape(SharkScale.RadiusSM),
        color = if (isActive) primaryColor.copy(alpha = 0.18f) else Color.Transparent,
        border = if (isActive) androidx.compose.foundation.BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f)) else null,
        modifier = Modifier.size(34.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) primaryColor else onSurfaceColor.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun CustomColorPickerDialog(
    initialColor: Color,
    isHighlightMode: Boolean = false,
    highlightIntensity: Float = 0.60f,
    onDismissRequest: () -> Unit,
    onColorSelected: (Color) -> Unit
) {
    PenCustomColorDialog(
        initialColor = initialColor,
        onDismiss = onDismissRequest,
        onColorSelected = onColorSelected,
        title = if (isHighlightMode) "Özel Vurgu Rengi Oluştur" else "Özel Renk Oluştur",
        confirmLabel = "Bu Rengi Seç",
        isHighlightMode = isHighlightMode,
        highlightIntensity = highlightIntensity
    )
}

@Composable
fun PageStyleDialog(
    currentPattern: PaperPattern,
    currentTintHex: String,
    onPatternSelected: (PaperPattern) -> Unit,
    onTintSelected: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(R.string.hig_sayfa_duzeni_cd43),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Kağıt Deseni
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.hig_kagit_deseni_6e15),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaperPattern.entries.forEach { pattern ->
                            val isSelected = pattern == currentPattern
                            Surface(
                                shape = RoundedCornerShape(SharkScale.RadiusSM),
                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 1.5.dp else 0.5.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onPatternSelected(pattern) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = pattern.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                // 2. Kağıt Rengi
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.hig_kagit_rengi_fb3a),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PaperTint.Options.forEach { tint ->
                            val isSelected = currentTintHex.equals(tint.hex, ignoreCase = true)
                            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                            val displayColor = if (tint.hex.equals("#FFFFFF", ignoreCase = true)) {
                                Color.White
                            } else if (tint.hex.equals("#F8FAFC", ignoreCase = true)) {
                                if (isDark) tint.darkColor else tint.lightColor
                            } else {
                                tint.lightColor
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onTintSelected(tint.hex) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(displayColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = if (displayColor.luminance() > 0.5f) MaterialTheme.colorScheme.primary else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = tint.title,
                                    fontSize = 12.sp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.hig_tamam_4dfd))
            }
        }
    )
}

@Composable
fun NoteStatsDialog(
    words: Int,
    chars: Int,
    lines: Int,
    spentSeconds: Long = 0L,
    imageCount: Int = 0,
    onDismissRequest: () -> Unit
) {
    val readMinutes = if (words == 0) 0 else (words / 200).coerceAtLeast(1)
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(SharkScale.RadiusXXL),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                text = stringResource(R.string.hig_not_i_statistikleri_bfd6),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatRow(label = "Kelime", value = "$words")
                StatRow(label = "Karakter", value = "$chars")
                StatRow(label = "Satır", value = "$lines")
                if (imageCount > 0) {
                    StatRow(label = "Görsel", value = "$imageCount")
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                StatRow(
                    label = "Geçirilen Süre",
                    value = NoteTimeTracker.formatDuration(spentSeconds)
                )
                StatRow(
                    label = "Okuma Süresi",
                    value = if (readMinutes == 0) "< 1 dk" else "~$readMinutes dk"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.hig_bitti_52b3), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
internal fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

internal fun resolveFileDisplayName(resolver: ContentResolver, uri: Uri): String {
    if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx != -1 && cursor.moveToFirst()) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    }
    return uri.lastPathSegment ?: "İçe Aktarılan Not"
}
