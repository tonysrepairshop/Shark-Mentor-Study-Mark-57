package com.example.sharkmentor.ui.screens.wrapped

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharkmentor.R
import com.example.sharkmentor.core.wrapped.SharkWrappedEngine
import com.example.sharkmentor.core.wrapped.SharkWrappedSummary
import com.example.sharkmentor.core.wrapped.WrappedPosterTheme
import com.example.sharkmentor.core.wrapped.WrappedStoryPlaybackMachine
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

private val WrappedTeal = Color(0xFF5EEAD4)
private val WrappedGold = Color(0xFFFDE68A)
private val WrappedCoral = Color(0xFFFB7185)
private val WrappedViolet = Color(0xFFA78BFA)
private val WrappedSky = Color(0xFF38BDF8)
private val WrappedEmerald = Color(0xFF34D399)
private val WrappedGlassBg = Color(0xFF071324).copy(alpha = 0.68f)
private val WrappedGlassBorder = Color.White.copy(alpha = 0.16f)

private const val SLIDE_DURATION_MS = 6_800f

/**
 * Mark 91 Wave 4 — Spotify Wrapped & Apple Replay-grade 10-Slide Kinetic Story Viewer.
 *
 * - Deterministic single-source-of-truth playback state machine (zero cascade-to-last-slide bug).
 * - Tap left 30% → Previous slide · Tap right 70% → Next slide · Horizontal swipe → Prev/Next.
 * - Press & hold OR Play/Pause toggle → Pause cleanly without resetting progress.
 * - Tap any top progress bar segment → Jump directly to that slide.
 * - Interactive Mini-Quiz slide, Study Eras, Golden Day record, and 4-theme 9:16 Share Studio.
 */
@Composable
fun SharkWrappedScreen(
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var summary by remember { mutableStateOf<SharkWrappedSummary?>(null) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var slideGeneration by remember { mutableIntStateOf(0) }
    var isManualPaused by remember { mutableStateOf(false) }
    var isHoldPaused by remember { mutableStateOf(false) }
    var selectedQuizAnswer by remember { mutableStateOf<Int?>(null) }
    var selectedPosterTheme by remember { mutableStateOf(WrappedPosterTheme.OCEAN) }
    var isSharing by remember { mutableStateOf(false) }

    val totalSlides = WrappedStoryPlaybackMachine.TOTAL_SLIDES
    val slideProgress = remember { Animatable(0f) }

    val isQuizBlocking = slideIndex == WrappedStoryPlaybackMachine.QUIZ_SLIDE_INDEX && selectedQuizAnswer == null
    val effectivePaused = isManualPaused || isHoldPaused || isQuizBlocking
    val latestEffectivePaused by rememberUpdatedState(effectivePaused)
    val latestQuizBlocking by rememberUpdatedState(isQuizBlocking)

    LaunchedEffect(Unit) {
        summary = SharkWrappedEngine.buildSummary(context)
    }

    fun navigateToSlide(target: Int) {
        val clamped = WrappedStoryPlaybackMachine.jumpTo(target, totalSlides)
        slideIndex = clamped
        slideGeneration++
    }

    fun goNext() {
        if (slideIndex < totalSlides - 1) {
            navigateToSlide(WrappedStoryPlaybackMachine.nextIndex(slideIndex, totalSlides))
        }
    }

    fun goPrev() {
        if (slideIndex > 0) {
            navigateToSlide(WrappedStoryPlaybackMachine.prevIndex(slideIndex, totalSlides))
        } else {
            // Restart slide 0 cleanly
            slideGeneration++
        }
    }

    fun shareCard(theme: WrappedPosterTheme, slideFocus: Int?) {
        val data = summary ?: return
        if (isSharing) return
        isSharing = true
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    SharkWrappedEngine.generateStoryPng(
                        context = context,
                        summary = data,
                        theme = theme,
                        slideFocusIndex = slideFocus,
                    )
                }
                SharkWrappedEngine.shareStoryPng(context, file)
            } catch (_: Throwable) {
                Toast.makeText(context, "Kart oluşturulamadı", Toast.LENGTH_SHORT).show()
            } finally {
                isSharing = false
            }
        }
    }

    val isSummaryLoaded = summary != null

    // Deterministic per-slide timer: ALWAYS snaps progress to 0f FIRST on every slide entry,
    // suspends cleanly while paused/holding/quiz-unanswered, and ONLY advances on natural completion.
    LaunchedEffect(slideIndex, slideGeneration, isSummaryLoaded) {
        if (!isSummaryLoaded) return@LaunchedEffect
        if (slideIndex >= totalSlides - 1) {
            slideProgress.snapTo(1f)
            return@LaunchedEffect
        }
        slideProgress.snapTo(0f)

        while (slideProgress.value < 0.999f) {
            if (latestEffectivePaused) {
                snapshotFlow { latestEffectivePaused }.first { !it }
            }
            val remaining = (1f - slideProgress.value).coerceIn(0f, 1f)
            if (remaining <= 0.001f) break
            val durationMs = (remaining * SLIDE_DURATION_MS).toInt().coerceAtLeast(180)
            val result = slideProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
            )
            if (result.endReason != AnimationEndReason.Finished) {
                // Interrupted by pause/snap; loop re-checks pause state
                continue
            }
            if (WrappedStoryPlaybackMachine.canAdvanceAfterAnimation(
                    current = slideIndex,
                    animatedProgress = slideProgress.value,
                    finishedNaturally = true,
                    isPaused = latestEffectivePaused,
                    isQuizWaitingForAnswer = latestQuizBlocking,
                    total = totalSlides,
                )
            ) {
                slideIndex = WrappedStoryPlaybackMachine.nextIndex(slideIndex, totalSlides)
                slideGeneration++
                break
            }
        }
    }

    // Pause active animation immediately when user holds screen or taps Pause
    LaunchedEffect(effectivePaused) {
        if (effectivePaused && slideProgress.isRunning) {
            slideProgress.stop()
        }
    }

    val slideArtworks = remember {
        listOf(
            R.drawable.wrapped_bg_1,
            R.drawable.wrapped_bg_2,
            R.drawable.wrapped_bg_3,
            R.drawable.wrapped_bg_4,
            R.drawable.wrapped_bg_5,
            R.drawable.wrapped_bg_2,
            R.drawable.wrapped_bg_4,
            R.drawable.wrapped_bg_3,
            R.drawable.wrapped_bg_5,
            R.drawable.wrapped_bg_6,
        )
    }

    val slideAccents = remember {
        listOf(
            WrappedTeal,    // 0: Intro
            WrappedSky,     // 1: Total Focus
            WrappedGold,    // 2: 12-Month Rhythm & Golden Day
            WrappedViolet,  // 3: Interactive Quiz
            WrappedTeal,    // 4: Top 5 Subjects Podium
            WrappedCoral,   // 5: Study Eras
            WrappedEmerald, // 6: Study Persona
            WrappedGold,    // 7: League, Streak & Exams
            WrappedSky,     // 8: Shark Twin & League Standing
            WrappedTeal,    // 9: 9:16 Share Studio
        )
    }
    val activeAccent = slideAccents.getOrElse(slideIndex) { WrappedTeal }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06111F)),
    ) {
        // 1. Dynamic Full-Bleed Artwork Layer (Finale adapts live to selected Poster Theme!)
        val bgRes = if (slideIndex == WrappedStoryPlaybackMachine.FINALE_SLIDE_INDEX) {
            selectedPosterTheme.bgDrawableRes
        } else {
            slideArtworks[slideIndex % slideArtworks.size]
        }
        Crossfade(
            targetState = bgRes,
            animationSpec = tween(durationMillis = 420),
            label = "wrapped_bg_crossfade",
        ) { resId ->
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 2. Editorial Scrim + Per-Slide Color Glow
        val isLightFinale = slideIndex == WrappedStoryPlaybackMachine.FINALE_SLIDE_INDEX && selectedPosterTheme.isLight
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isLightFinale) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF06111F).copy(alpha = 0.72f),
                                Color(0xFF06111F).copy(alpha = 0.56f),
                                Color(0xFF06111F).copy(alpha = 0.82f),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.62f),
                                activeAccent.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.80f),
                            ),
                        )
                    },
                ),
        )

        // 3. Dedicated Background Tap / Swipe / Press-and-Hold Gesture Layer
        // Placed BELOW interactive controls so buttons, quiz options, and theme pills never collide!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(totalSlides) {
                    val swipeThresholdPx = 72.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val downPos = down.position
                        val downTime = System.currentTimeMillis()
                        isHoldPaused = true
                        var lastPos = downPos
                        var endedCleanly = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                if (change != null) {
                                    lastPos = change.position
                                    endedCleanly = !change.isConsumed
                                }
                                break
                            }
                            lastPos = change.position
                        }
                        isHoldPaused = false

                        if (endedCleanly) {
                            val dx = lastPos.x - downPos.x
                            val dy = lastPos.y - downPos.y
                            val elapsed = System.currentTimeMillis() - downTime
                            when {
                                abs(dx) >= swipeThresholdPx && abs(dx) > abs(dy) * 1.2f -> {
                                    if (dx < 0f) goNext() else goPrev()
                                }
                                elapsed < 270L && abs(dx) < swipeThresholdPx && abs(dy) < swipeThresholdPx -> {
                                    val width = size.width.toFloat().coerceAtLeast(1f)
                                    if (lastPos.x < width * 0.30f) {
                                        goPrev()
                                    } else {
                                        goNext()
                                    }
                                }
                            }
                        }
                    }
                },
        )

        // 4. Foreground Story UI (Progress Bars, Header Controls, Kinetic Slides, Bottom Bar)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Animated Story Progress Bars (tappable to jump!) + Clean Header Controls
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(totalSlides) { i ->
                        val fillFraction = when {
                            i < slideIndex -> 1f
                            i == slideIndex -> slideProgress.value.coerceIn(0f, 1f)
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(14.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    navigateToSlide(i)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.28f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fillFraction)
                                        .clip(CircleShape)
                                        .background(if (i == slideIndex) activeAccent else Color.White),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "SHARK ÖZETİ ${summary?.year ?: ""}",
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                            fontWeight = FontWeight.Bold,
                        )
                        if (summary?.isCloudSynced == true) {
                            Surface(
                                shape = SharkDesignTokens.PillShape,
                                color = activeAccent.copy(alpha = 0.16f),
                                border = BorderStroke(0.5.dp, activeAccent.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "Lig Senkron",
                                    color = activeAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (summary != null && slideIndex < totalSlides - 1) {
                            IconButton(
                                onClick = { isManualPaused = !isManualPaused },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = if (isManualPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isManualPaused) "Devam Et" else "Duraklat",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (summary != null) {
                            IconButton(
                                onClick = { shareCard(selectedPosterTheme, slideIndex) },
                                enabled = !isSharing,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Kartı Paylaş",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Kapat",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }

            // Center Kinetic Story Stage
            val data = summary
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (data == null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = WrappedTeal, strokeWidth = 2.5.dp)
                        Text(
                            text = "Yıllık hikâyen hazırlanıyor",
                            color = Color.White.copy(alpha = 0.80f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                } else {
                    AnimatedContent(
                        targetState = slideIndex,
                        transitionSpec = {
                            val forward = targetState >= initialState
                            (fadeIn(tween(340)) + slideInVertically(tween(360, easing = FastOutSlowInEasing)) {
                                if (forward) it / 8 else -it / 8
                            }) togetherWith (fadeOut(tween(220)) + slideOutVertically(tween(240)) {
                                if (forward) -it / 10 else it / 10
                            })
                        },
                        label = "wrapped_slide_transition",
                    ) { targetIdx ->
                        when (targetIdx) {
                            0 -> SlideOpeningScene(data, accent = slideAccents[0])
                            1 -> SlideTotalFocusAndComparison(data, accent = slideAccents[1])
                            2 -> SlideMonthlyRhythmAndGoldenDay(data, accent = slideAccents[2])
                            3 -> SlideSubjectQuiz(
                                data = data,
                                accent = slideAccents[3],
                                selectedAnswer = selectedQuizAnswer,
                                onSelectAnswer = { idx ->
                                    if (selectedQuizAnswer == null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedQuizAnswer = idx
                                    }
                                },
                                onContinue = { goNext() },
                            )
                            4 -> SlideTopSubjectsPodium(data, accent = slideAccents[4])
                            5 -> SlideStudyEras(data, accent = slideAccents[5])
                            6 -> SlideStudyPersona(data, accent = slideAccents[6])
                            7 -> SlideLeagueAndVictory(data, accent = slideAccents[7])
                            8 -> SlideSharkTwinAndStanding(data, accent = slideAccents[8])
                            else -> SlideShareStudioFinale(
                                data = data,
                                selectedTheme = selectedPosterTheme,
                                isSharing = isSharing,
                                onSelectTheme = { selectedPosterTheme = it },
                                onShare = { shareCard(selectedPosterTheme, null) },
                                onReplay = {
                                    selectedQuizAnswer = null
                                    isManualPaused = false
                                    navigateToSlide(0)
                                },
                            )
                        }
                    }
                }
            }

            // Bottom Minimal Navigation Hint Bar
            if (data != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (slideIndex > 0) "‹ Önceki" else " ",
                        color = Color.White.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clip(SharkDesignTokens.PillShape)
                            .clickable(enabled = slideIndex > 0) { goPrev() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                    Text(
                        text = "${slideIndex + 1} / $totalSlides",
                        color = Color.White.copy(alpha = 0.70f),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = if (slideIndex < totalSlides - 1) "Sonraki ›" else " ",
                        color = activeAccent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(SharkDesignTokens.PillShape)
                            .clickable(enabled = slideIndex < totalSlides - 1) { goNext() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

// ── Slide 0: Opening Scene ───────────────────────────────────────────────────

@Composable
private fun SlideOpeningScene(data: SharkWrappedSummary, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WrappedEyebrowPill(text = "${data.year} ÇALIŞMA HİKÂYEN", accent = accent)
        Text(
            text = "${data.year}'de masanın başına oturdun.",
            color = Color.White,
            fontSize = 42.sp,
            lineHeight = 46.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = "Her odak seansı, her çözülen hata ve her deneme bu yılın ritmini yazdı.",
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.bodyLarge,
        )
        WrappedGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WrappedMetricCell(label = "İlk Oturum", value = data.firstSessionDateLabel.ifBlank { "${data.year}" })
                WrappedMetricCell(label = "Aktif Gün", value = "${data.activeStudyDays}")
                WrappedMetricCell(label = "Oturum", value = "${data.totalSessions}")
            }
        }
    }
}

// ── Slide 1: Total Focus & Real-World Comparison ─────────────────────────────

@Composable
private fun SlideTotalFocusAndComparison(data: SharkWrappedSummary, accent: Color) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animatedMinutes by animateIntAsState(
        targetValue = if (started) data.totalFocusMinutes else 0,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "wrapped_total_mins",
    )
    val h = animatedMinutes / 60
    val m = animatedMinutes % 60

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WrappedEyebrowPill(text = "TOPLAM ODAK", accent = accent)
        Text(
            text = "${h}s ${m}dk",
            color = accent,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 58.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
        )
        if (data.realWorldComparison.isNotBlank()) {
            Text(
                text = data.realWorldComparison,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        WrappedGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WrappedMetricCell(label = "Aktif Gün", value = "${data.activeStudyDays}")
                WrappedMetricCell(label = "Gün Ort.", value = formatShortDuration(data.avgActiveDayMinutes))
                WrappedMetricCell(label = "En Uzun Blok", value = formatShortDuration(data.longestSessionMinutes))
            }
        }
    }
}

// ── Slide 2: 12-Month Rhythm & Golden Day ────────────────────────────────────

@Composable
private fun SlideMonthlyRhythmAndGoldenDay(data: SharkWrappedSummary, accent: Color) {
    var animateBars by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateBars = true }
    val barReveal by animateFloatAsState(
        targetValue = if (animateBars) 1f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "wrapped_month_bars",
    )
    val maxVal = (data.monthlyMinutes.maxOrNull() ?: 1).coerceAtLeast(1)
    val peakIdx = data.monthlyMinutes.indices.maxByOrNull { data.monthlyMinutes[it] } ?: -1

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WrappedEyebrowPill(text = "12 AYLIK RİTİM", accent = accent)
        Text(
            text = if (data.peakMonthMinutes > 0) data.peakMonthName else "Yıl Boyu",
            color = Color.White,
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = if (data.peakMonthMinutes > 0) {
                "En güçlü ayın: ${formatShortDuration(data.peakMonthMinutes)}"
            } else {
                "Çalıştıkça aylık ritmin burada şekillenecek"
            },
            color = accent,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )

        WrappedGlassCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                data.monthlyMinutes.forEachIndexed { idx, mins ->
                    val fraction = ((mins.toFloat() / maxVal.toFloat()) * barReveal).coerceIn(0f, 1f)
                    val isPeak = idx == peakIdx && mins > 0
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(((98f * fraction).coerceAtLeast(if (mins > 0) 7f else 3f)).dp)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(
                                    if (isPeak) accent
                                    else Color.White.copy(alpha = if (mins > 0) 0.55f else 0.16f),
                                ),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = SharkWrappedEngine.MONTH_SHORT_TR[idx].take(1),
                            color = if (isPeak) accent else Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        data.goldenDay?.let { gd ->
            WrappedGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ALTIN GÜNÜN · ${gd.dateLabel}",
                            color = accent,
                            fontSize = 11.sp,
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = gd.topSubject,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = formatShortDuration(gd.minutes),
                        color = accent,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

// ── Slide 3: Interactive Subject Quiz ────────────────────────────────────────

@Composable
private fun SlideSubjectQuiz(
    data: SharkWrappedSummary,
    accent: Color,
    selectedAnswer: Int?,
    onSelectAnswer: (Int) -> Unit,
    onContinue: () -> Unit,
) {
    val quiz = data.subjectQuiz
    val isAnswered = selectedAnswer != null
    val isCorrect = selectedAnswer == quiz.correctIndex

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WrappedEyebrowPill(text = "KÜÇÜK BİR TAHMİN", accent = accent)
        Text(
            text = quiz.question,
            color = Color.White,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            quiz.options.forEachIndexed { idx, option ->
                val isThisCorrect = idx == quiz.correctIndex
                val isThisPicked = idx == selectedAnswer
                val borderColor = when {
                    !isAnswered -> Color.White.copy(alpha = 0.24f)
                    isThisCorrect -> WrappedEmerald
                    isThisPicked -> WrappedCoral
                    else -> Color.White.copy(alpha = 0.10f)
                }
                val bgColor = when {
                    !isAnswered -> WrappedGlassBg
                    isThisCorrect -> WrappedEmerald.copy(alpha = 0.24f)
                    isThisPicked -> WrappedCoral.copy(alpha = 0.22f)
                    else -> Color(0xFF071324).copy(alpha = 0.36f)
                }
                val letter = ('A' + idx).toString()

                Surface(
                    onClick = { onSelectAnswer(idx) },
                    enabled = !isAnswered,
                    shape = SharkDesignTokens.CardShape,
                    color = bgColor,
                    border = BorderStroke(if (isAnswered && (isThisCorrect || isThisPicked)) 1.dp else 0.5.dp, borderColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isAnswered && isThisCorrect) WrappedEmerald else accent.copy(alpha = 0.20f),
                            modifier = Modifier.size(28.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = letter,
                                    color = if (isAnswered && isThisCorrect) Color(0xFF06111F) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                        Text(
                            text = option,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isAnswered && isThisCorrect) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = WrappedEmerald,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        if (isAnswered) {
            WrappedGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isCorrect) "Tam isabet" else "Lider: ${data.topSubject}",
                            color = if (isCorrect) WrappedEmerald else accent,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Sıralamanın tamamını görmek için ilerle",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Surface(
                        onClick = onContinue,
                        shape = SharkDesignTokens.PillShape,
                        color = accent,
                    ) {
                        Text(
                            text = "Podyumu Gör ›",
                            color = Color(0xFF06111F),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
    }
}

// ── Slide 4: Top 5 Subjects Podium ───────────────────────────────────────────

@Composable
private fun SlideTopSubjectsPodium(data: SharkWrappedSummary, accent: Color) {
    var reveal by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { reveal = true }
    val fillAnim by animateFloatAsState(
        targetValue = if (reveal) 1f else 0f,
        animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
        label = "wrapped_podium_bars",
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WrappedEyebrowPill(text = "TOP 5 DERS PODYUMU", accent = accent)
        Text(
            text = data.topSubject,
            color = accent,
            fontSize = 42.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        WrappedGlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (data.topSubjects.isEmpty()) {
                    Text(
                        text = "En uzun tek blok: ${formatShortDuration(data.longestSessionMinutes)}",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    val topMax = data.topSubjects.first().minutes.coerceAtLeast(1)
                    data.topSubjects.forEachIndexed { idx, item ->
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${idx + 1}. ${item.subject}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${formatShortDuration(item.minutes)} · %${item.percent}",
                                    color = if (idx == 0) accent else Color.White.copy(alpha = 0.80f),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f)),
                            ) {
                                val targetFrac = (item.minutes.toFloat() / topMax.toFloat()).coerceIn(0.08f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth((targetFrac * fillAnim).coerceIn(0.03f, 1f))
                                        .clip(CircleShape)
                                        .background(if (idx == 0) accent else Color.White.copy(alpha = 0.72f)),
                                )
                            }
                        }
                    }
                    if (data.longestSessionMinutes > 0) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "En uzun kesintisiz blok: ${formatShortDuration(data.longestSessionMinutes)}",
                            color = Color.White.copy(alpha = 0.76f),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

// ── Slide 5: Study Eras (Spotify Musical Eras Equivalent) ────────────────────

@Composable
private fun SlideStudyEras(data: SharkWrappedSummary, accent: Color) {
    val eraDots = listOf(WrappedSky, WrappedCoral, WrappedGold)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WrappedEyebrowPill(text = "ÇALIŞMA EVRELERİN", accent = accent)
        Text(
            text = "Yıl boyunca ritmin böyle dönüştü.",
            color = Color.White,
            fontSize = 36.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.ExtraBold,
        )

        if (data.studyEras.isEmpty()) {
            WrappedGlassCard {
                Text(
                    text = "Zirve dönem: ${data.peakMonthName} · ${data.topSubject} odağı",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                data.studyEras.forEachIndexed { idx, era ->
                    val dotColor = eraDots[idx % eraDots.size]
                    WrappedGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = era.periodLabel.uppercase(Locale("tr")),
                                    color = dotColor,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = era.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Ana ders: ${era.dominantSubject}",
                                    color = Color.White.copy(alpha = 0.74f),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            Text(
                                text = formatShortDuration(era.minutes),
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Slide 6: Study Persona & Rhythm ──────────────────────────────────────────

@Composable
private fun SlideStudyPersona(data: SharkWrappedSummary, accent: Color) {
    val weekdayPct = (100 - data.weekendSharePercent).coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WrappedEyebrowPill(text = "ÇALIŞMA KİŞİLİĞİN", accent = accent)
        Text(
            text = data.persona.title,
            color = Color.White,
            fontSize = 42.sp,
            lineHeight = 46.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = data.persona.tagline,
            color = accent,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )

        WrappedGlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WrappedMetricCell(label = "Zirve 3 Saat", value = data.peakHourWindowLabel)
                    WrappedMetricCell(label = "Hafta İçi / Sonu", value = "%$weekdayPct / %${data.weekendSharePercent}")
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((weekdayPct / 100f).coerceIn(0.05f, 0.95f))
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
            }
        }
    }
}

// ── Slide 7: Shark League, Streak & Exam/Error Victory ───────────────────────

@Composable
private fun SlideLeagueAndVictory(data: SharkWrappedSummary, accent: Color) {
    val deltaLabel = data.examNetDelta?.let {
        val sign = if (it >= 0) "+" else ""
        "$sign${String.format(Locale.US, "%.1f", it)} Net"
    } ?: data.bestExamNet?.let { "${String.format(Locale.US, "%.1f", it)} Net" } ?: "—"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WrappedEyebrowPill(text = "SHARK LİGİ & ZAFERLERİN", accent = accent)
        Text(
            text = data.leagueTierTitle,
            color = accent,
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        WrappedGlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WrappedMetricCell(label = "En Uzun Seri", value = "${data.bestStreakDays} gün")
                    WrappedMetricCell(label = "Haftalık Rekor", value = formatShortDuration(data.weeklyRecordMinutes))
                    WrappedMetricCell(label = "Mentor Puanı", value = "${data.mentorPoints}")
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WrappedMetricCell(label = "Deneme İvmesi", value = deltaLabel)
                    WrappedMetricCell(label = "Çözülen Hata", value = "${data.conqueredErrorCount}")
                    WrappedMetricCell(label = "Rozet", value = "${data.unlockedBadgesCount}")
                }
            }
        }
    }
}

// ── Slide 8: Anonymous Shark Twin & League Standing ──────────────────────────

@Composable
private fun SlideSharkTwinAndStanding(data: SharkWrappedSummary, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WrappedEyebrowPill(text = "KÖPEKBALIĞI İKİZİN", accent = accent)
        Text(
            text = data.twinMatch.codename,
            color = accent,
            fontSize = 38.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        WrappedGlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Çalışma Uyumu",
                        color = Color.White.copy(alpha = 0.76f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Surface(
                        shape = SharkDesignTokens.PillShape,
                        color = accent.copy(alpha = 0.20f),
                        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.50f)),
                    ) {
                        Text(
                            text = "%${data.twinMatch.compatibilityPercent}",
                            color = accent,
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = "Ortak odak: ${data.twinMatch.sharedSubjects.joinToString(" · ")}",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                if (data.leagueComparisonSummary.isNotBlank()) {
                    Text(
                        text = data.leagueComparisonSummary,
                        color = Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    text = "Anonim eşleşme · Kişisel veri paylaşılmaz",
                    color = Color.White.copy(alpha = 0.58f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

// ── Slide 9: 9:16 Share Studio Finale (4 Selectable Poster Themes) ───────────

@Composable
private fun SlideShareStudioFinale(
    data: SharkWrappedSummary,
    selectedTheme: WrappedPosterTheme,
    isSharing: Boolean,
    onSelectTheme: (WrappedPosterTheme) -> Unit,
    onShare: () -> Unit,
    onReplay: () -> Unit,
) {
    val previewAccent = Color(android.graphics.Color.parseColor(selectedTheme.accentHex))
    val previewCardBg = if (selectedTheme.isLight) {
        Color(0xFFF5F1E6).copy(alpha = 0.94f)
    } else {
        Color(android.graphics.Color.parseColor(selectedTheme.bgHex)).copy(alpha = 0.78f)
    }
    val previewText = Color(android.graphics.Color.parseColor(selectedTheme.textHex))
    val previewMuted = Color(android.graphics.Color.parseColor(selectedTheme.mutedHex))

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WrappedEyebrowPill(text = "${data.year} PAYLAŞIM STÜDYOSU", accent = previewAccent)

        // Live Styled Poster Preview Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SharkDesignTokens.CardShape,
            color = previewCardBg,
            border = BorderStroke(0.5.dp, previewAccent.copy(alpha = 0.45f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "SHARK ÖZETİ ${data.year}",
                        color = previewAccent,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = data.leagueTierTitle,
                        color = previewMuted,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = formatShortDuration(data.totalFocusMinutes),
                    color = previewText,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(data.topSubject, color = previewText, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                        Text("Lider Ders", color = previewMuted, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${data.bestStreakDays} gün", color = previewText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("En Uzun Seri", color = previewMuted, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(data.peakMonthName, color = previewText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Zirve Ay", color = previewMuted, fontSize = 11.sp)
                    }
                }
            }
        }

        // 4 Poster Theme Selector Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WrappedPosterTheme.entries.forEach { theme ->
                val active = theme == selectedTheme
                val chipAccent = Color(android.graphics.Color.parseColor(theme.accentHex))
                Surface(
                    onClick = { onSelectTheme(theme) },
                    shape = SharkDesignTokens.PillShape,
                    color = if (active) chipAccent.copy(alpha = 0.24f) else WrappedGlassBg,
                    border = BorderStroke(
                        width = if (active) 1.dp else 0.5.dp,
                        color = if (active) chipAccent else WrappedGlassBorder,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = theme.title,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Primary 9:16 Share CTA + Replay
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onReplay,
                shape = SharkDesignTokens.ButtonShape,
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.30f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                modifier = Modifier.height(50.dp),
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = "Baştan İzle", modifier = Modifier.size(18.dp))
            }

            Button(
                onClick = onShare,
                enabled = !isSharing,
                shape = SharkDesignTokens.ButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = previewAccent,
                    contentColor = if (selectedTheme.isLight) Color.White else Color(0xFF06111F),
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSharing) "Hazırlanıyor..." else "9:16 Kartı Paylaş",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

// ── Shared Primitives ────────────────────────────────────────────────────────

@Composable
private fun WrappedEyebrowPill(text: String, accent: Color) {
    Surface(
        shape = SharkDesignTokens.PillShape,
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.45f)),
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun WrappedGlassCard(
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SharkDesignTokens.CardShape,
        color = WrappedGlassBg,
        border = BorderStroke(0.5.dp, WrappedGlassBorder),
    ) {
        Box(modifier = Modifier.padding(18.dp)) {
            content()
        }
    }
}

@Composable
private fun WrappedMetricCell(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.68f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

private fun formatShortDuration(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}s ${m}dk"
        h > 0 -> "${h}s"
        else -> "${m}dk"
    }
}
