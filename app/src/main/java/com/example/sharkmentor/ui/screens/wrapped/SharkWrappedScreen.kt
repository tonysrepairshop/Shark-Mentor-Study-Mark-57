package com.example.sharkmentor.ui.screens.wrapped

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharkmentor.R
import com.example.sharkmentor.core.wrapped.SharkWrappedEngine
import com.example.sharkmentor.core.wrapped.SharkWrappedSummary
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val WrappedTeal = Color(0xFF5EEAD4)
private val WrappedGold = Color(0xFFFDE68A)
private val WrappedGlassBg = Color(0xFF071324).copy(alpha = 0.64f)
private val WrappedGlassBorder = Color.White.copy(alpha = 0.16f)

/**
 * Mark 91 Wave 2 — Apple Music Replay / Spotify Wrapped-grade 8-Slide Annual Story Viewer.
 * - Tap left 30% → Previous slide
 * - Tap right 70% → Next slide
 * - Press & hold → Pause progress bar cleanly
 * - 100% synced with Room + Firestore + Shark League
 */
@Composable
fun SharkWrappedScreen(
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var summary by remember { mutableStateOf<SharkWrappedSummary?>(null) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    val totalSlides = 8
    val slideProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        summary = SharkWrappedEngine.buildSummary(context)
    }

    // Smooth auto-advance on slides 0..6; pauses cleanly while pressed or on finale slide
    LaunchedEffect(slideIndex, summary != null, isPaused) {
        if (summary == null) return@LaunchedEffect
        if (slideIndex >= totalSlides - 1) {
            slideProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (isPaused) return@LaunchedEffect
        val remaining = (1f - slideProgress.value).coerceIn(0f, 1f)
        val durationMs = (remaining * 6500f).toInt().coerceAtLeast(300)
        slideProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
        if (!isPaused && slideIndex < totalSlides - 1) {
            slideIndex++
            slideProgress.snapTo(0f)
        }
    }

    val slideArtworks = remember {
        listOf(
            R.drawable.wrapped_bg_1,
            R.drawable.wrapped_bg_2,
            R.drawable.wrapped_bg_3,
            R.drawable.wrapped_bg_4,
            R.drawable.wrapped_bg_2,
            R.drawable.wrapped_bg_4,
            R.drawable.wrapped_bg_5,
            R.drawable.wrapped_bg_6,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06111F))
            .pointerInput(totalSlides) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downTime = System.currentTimeMillis()
                    isPaused = true
                    val up = waitForUpOrCancellation()
                    isPaused = false
                    if (up != null && System.currentTimeMillis() - downTime < 260L) {
                        val tapX = up.position.x
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        if (tapX < width * 0.30f) {
                            if (slideIndex > 0) {
                                slideIndex--
                                scope.launch { slideProgress.snapTo(0f) }
                            } else {
                                scope.launch { slideProgress.snapTo(0f) }
                            }
                        } else if (slideIndex < totalSlides - 1) {
                            slideIndex++
                            scope.launch { slideProgress.snapTo(0f) }
                        }
                    }
                }
            },
    ) {
        Crossfade(
            targetState = slideIndex,
            animationSpec = tween(durationMillis = 380),
            label = "wrapped_bg_crossfade",
        ) { idx ->
            Image(
                painter = painterResource(id = slideArtworks[idx % slideArtworks.size]),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Apple editorial scrim for crisp contrast on every frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.56f),
                            Color.Black.copy(alpha = 0.28f),
                            Color.Black.copy(alpha = 0.74f),
                        ),
                    ),
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp),
        ) {
            // Top Animated Story Progress Bars + Header
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.28f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fillFraction)
                                    .clip(CircleShape)
                                    .background(Color.White),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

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
                            color = Color.White.copy(alpha = 0.90f),
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                            fontWeight = FontWeight.Bold,
                        )
                        if (summary?.isCloudSynced == true) {
                            Surface(
                                shape = SharkDesignTokens.PillShape,
                                color = WrappedTeal.copy(alpha = 0.16f),
                                border = BorderStroke(0.5.dp, WrappedTeal.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "Lig Senkron",
                                    color = WrappedTeal,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White)
                    }
                }
            }

            val data = summary
            if (data == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = WrappedTeal, strokeWidth = 2.5.dp)
                    Text(
                        text = "Yıllık verilerin hazırlanıyor",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(),
                ) {
                    when (slideIndex) {
                        0 -> SlideTotalFocus(data)
                        1 -> SlideMonthlyRhythm(data)
                        2 -> SlideTopSubjects(data)
                        3 -> SlideTimeAndPersona(data)
                        4 -> SlideLeagueAndDiscipline(data)
                        5 -> SlideExamsAndErrors(data)
                        6 -> SlideSharkTwin(data)
                        else -> SlideShareFinale(
                            data = data,
                            onShare = {
                                scope.launch {
                                    runCatching {
                                        val file = withContext(Dispatchers.IO) {
                                            SharkWrappedEngine.generateStoryPng(context, data)
                                        }
                                        SharkWrappedEngine.shareStoryPng(context, file)
                                    }.onFailure {
                                        Toast.makeText(context, "Kart oluşturulamadı", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        )
                    }
                }

                // Bottom Minimal Hint
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (slideIndex > 0) "‹ Geri" else "",
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Text(
                        text = "${slideIndex + 1} / $totalSlides",
                        color = Color.White.copy(alpha = 0.62f),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = if (slideIndex < totalSlides - 1) "İleri ›" else "",
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun SlideTotalFocus(data: SharkWrappedSummary) {
    val animatedMinutes by animateIntAsState(
        targetValue = data.totalFocusMinutes,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "wrapped_total_mins",
    )
    val h = animatedMinutes / 60
    val m = animatedMinutes % 60

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "${data.year} Yılında Toplam Odak",
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "${h}s ${m}dk",
            color = WrappedTeal,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 56.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
        )
        WrappedGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WrappedMetricCell(label = "Aktif Gün", value = "${data.activeStudyDays}")
                WrappedMetricCell(label = "Oturum", value = "${data.totalSessions}")
                WrappedMetricCell(
                    label = "Gün Ort.",
                    value = formatShortDuration(data.avgActiveDayMinutes),
                )
            }
        }
    }
}

@Composable
private fun SlideMonthlyRhythm(data: SharkWrappedSummary) {
    val maxVal = (data.monthlyMinutes.maxOrNull() ?: 1).coerceAtLeast(1)
    val peakIdx = data.monthlyMinutes.indices.maxByOrNull { data.monthlyMinutes[it] } ?: -1

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "12 Aylık Ritim",
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.titleMedium,
        )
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
            color = WrappedTeal,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )

        WrappedGlassCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                data.monthlyMinutes.forEachIndexed { idx, mins ->
                    val fraction = (mins.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val isPeak = idx == peakIdx && mins > 0
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(((112f * fraction).coerceAtLeast(if (mins > 0) 8f else 3f)).dp)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(
                                    if (isPeak) WrappedTeal
                                    else Color.White.copy(alpha = if (mins > 0) 0.55f else 0.16f)
                                ),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = SharkWrappedEngine.MONTH_SHORT_TR[idx].take(1),
                            color = if (isPeak) WrappedTeal else Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideTopSubjects(data: SharkWrappedSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Ders Hakimiyeti",
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = data.topSubject,
            color = WrappedTeal,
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
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    color = if (idx == 0) WrappedTeal else Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth((item.minutes.toFloat() / topMax.toFloat()).coerceIn(0.08f, 1f))
                                        .clip(CircleShape)
                                        .background(if (idx == 0) WrappedTeal else Color.White.copy(alpha = 0.72f)),
                                )
                            }
                        }
                    }
                    if (data.longestSessionMinutes > 0) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "En uzun kesintisiz blok: ${formatShortDuration(data.longestSessionMinutes)}",
                            color = Color.White.copy(alpha = 0.74f),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideTimeAndPersona(data: SharkWrappedSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Çalışma Kişiliğin",
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = data.persona.title,
            color = Color.White,
            fontSize = 42.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = data.persona.tagline,
            color = WrappedTeal,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
        )

        WrappedGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WrappedMetricCell(label = "Zirve Saat", value = data.peakHourWindowLabel)
                WrappedMetricCell(label = "Hafta Sonu", value = "%${data.weekendSharePercent}")
            }
        }
    }
}

@Composable
private fun SlideLeagueAndDiscipline(data: SharkWrappedSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Shark Ligi & İstikrar",
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = data.leagueTierTitle,
            color = WrappedGold,
            fontSize = 42.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        WrappedGlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WrappedMetricCell(label = "En Uzun Seri", value = "${data.bestStreakDays} gün")
                    WrappedMetricCell(
                        label = "Haftalık Rekor",
                        value = formatShortDuration(data.weeklyRecordMinutes),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WrappedMetricCell(label = "Mentor Puanı", value = "${data.mentorPoints}")
                    WrappedMetricCell(label = "Rozet", value = "${data.unlockedBadgesCount}")
                }
            }
        }
    }
}

@Composable
private fun SlideExamsAndErrors(data: SharkWrappedSummary) {
    val deltaLabel = data.examNetDelta?.let {
        val sign = if (it >= 0) "+" else ""
        "$sign${String.format(Locale.US, "%.1f", it)} Net"
    } ?: if (data.examCount > 0) "${data.examCount} Deneme" else "${data.conqueredErrorCount} Hata"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Deneme & Hata Gücün",
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = deltaLabel,
            color = Color.White,
            fontSize = 46.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        WrappedGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WrappedMetricCell(
                    label = "En Yüksek Net",
                    value = data.bestExamNet?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                )
                WrappedMetricCell(
                    label = "Çözülen Hata",
                    value = "${data.conqueredErrorCount}",
                )
                WrappedMetricCell(
                    label = "Deneme",
                    value = "${data.examCount}",
                )
            }
        }
    }
}

@Composable
private fun SlideSharkTwin(data: SharkWrappedSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Köpekbalığı İkizin",
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = data.twinMatch.codename,
            color = WrappedTeal,
            fontSize = 38.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        WrappedGlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "%${data.twinMatch.compatibilityPercent} Çalışma Uyumu",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                )
                Text(
                    text = "Ortak odak: ${data.twinMatch.sharedSubjects.joinToString(" · ")}",
                    color = Color.White.copy(alpha = 0.90f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Anonim eşleşme · Kişisel veri paylaşılmaz",
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun SlideShareFinale(
    data: SharkWrappedSummary,
    onShare: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "${data.year} Özetin Hazır",
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = formatShortDuration(data.totalFocusMinutes),
            color = WrappedTeal,
            fontSize = 48.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        WrappedGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WrappedMetricCell(label = "Lig", value = data.leagueTierTitle)
                WrappedMetricCell(label = "Seri", value = "${data.bestStreakDays} gün")
                WrappedMetricCell(label = "Zirve Ay", value = data.peakMonthName)
            }
        }
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = onShare,
            shape = SharkDesignTokens.ButtonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = WrappedTeal,
                contentColor = Color(0xFF06111F),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("9:16 Hikâye Kartını Paylaş", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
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
