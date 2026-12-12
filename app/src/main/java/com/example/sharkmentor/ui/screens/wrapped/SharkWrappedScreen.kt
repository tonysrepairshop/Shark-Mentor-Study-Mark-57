package com.example.sharkmentor.ui.screens.wrapped

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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

/**
 * Mark 90 Spotify-style 6-slide Shark Wrapped Story Viewer
 * featuring 6 Nano Banana 9:16 editorial artworks, privacy-safe anonymous Köpekbalığı İkizi,
 * and 9:16 PNG story share.
 */
@Composable
fun SharkWrappedScreen(
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var summary by remember { mutableStateOf<SharkWrappedSummary?>(null) }
    var slideIndex by remember { mutableIntStateOf(0) }
    val totalSlides = 6

    LaunchedEffect(Unit) {
        summary = SharkWrappedEngine.buildSummary(context)
    }

    val slideArtworks = remember {
        listOf(
            R.drawable.wrapped_bg_1,
            R.drawable.wrapped_bg_2,
            R.drawable.wrapped_bg_3,
            R.drawable.wrapped_bg_4,
            R.drawable.wrapped_bg_5,
            R.drawable.wrapped_bg_6,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06111F))
            .clickable {
                if (slideIndex < totalSlides - 1) slideIndex++ else onClose()
            },
    ) {
        // Full-bleed Nano Banana editorial artwork with smooth crossfade
        Crossfade(
            targetState = slideIndex,
            animationSpec = tween(durationMillis = 360),
            label = "wrapped_bg_crossfade",
        ) { idx ->
            Image(
                painter = painterResource(id = slideArtworks[idx % slideArtworks.size]),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Subtle atmospheric readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.42f),
                            Color.Black.copy(alpha = 0.18f),
                            Color.Black.copy(alpha = 0.56f),
                        ),
                    ),
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
        ) {
            // Top Story Progress Bars + Close
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(totalSlides) { i ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .background(
                                    color = if (i <= slideIndex) Color.White else Color.White.copy(alpha = 0.30f),
                                    shape = RoundedCornerShape(99.dp),
                                ),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "SHARK ÖZETİ ${summary?.year ?: ""}",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White)
                    }
                }
            }

            val data = summary
            if (data == null) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color(0xFF2EC4B6),
                )
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (slideIndex) {
                        0 -> {
                            val h = data.totalFocusMinutes / 60
                            val m = data.totalFocusMinutes % 60
                            Text("Toplam Odak", color = Color.White.copy(alpha = 0.82f), fontSize = 18.sp)
                            Text("${h}s ${m}dk", color = Color(0xFF5EEAD4), fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
                            Text("${data.totalSessions} gerçek odak oturumu tamamladın.", color = Color.White, fontSize = 18.sp)
                        }
                        1 -> {
                            Text("Çalışma Kişiliğin", color = Color.White.copy(alpha = 0.82f), fontSize = 18.sp)
                            Text(data.persona.title, color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
                            Text(data.persona.tagline, color = Color(0xFF5EEAD4), fontSize = 18.sp)
                        }
                        2 -> {
                            Text("En Çok Emek Verdiğin", color = Color.White.copy(alpha = 0.82f), fontSize = 18.sp)
                            Text(data.topSubject, color = Color(0xFF5EEAD4), fontSize = 46.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "2. sırada: ${data.secondSubject} · En uzun blok: ${data.longestSessionMinutes} dk",
                                color = Color.White,
                                fontSize = 17.sp,
                            )
                        }
                        3 -> {
                            Text("Deneme & Hata Gücün", color = Color.White.copy(alpha = 0.82f), fontSize = 18.sp)
                            val deltaLabel = data.examNetDelta?.let {
                                val sign = if (it >= 0) "+" else ""
                                "$sign${String.format(Locale.US, "%.1f", it)} Net"
                            } ?: "${data.examCount} Deneme"
                            Text(deltaLabel, color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Hata Kumbarasında ${data.conqueredErrorCount} soru işlendi.", color = Color(0xFFFDE68A), fontSize = 18.sp)
                        }
                        4 -> {
                            // Privacy-Safe Anonymous Shark Twin Slide
                            Text("Köpekbalığı İkizin", color = Color.White.copy(alpha = 0.82f), fontSize = 18.sp)
                            Text(data.twinMatch.codename, color = Color(0xFF5EEAD4), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                            Surface(
                                shape = SharkDesignTokens.CardShape,
                                color = Color(0xFF071426).copy(alpha = 0.58f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "%${data.twinMatch.compatibilityPercent} Çalışma Uyumu",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                    )
                                    Text(
                                        text = "Ortak dersler: ${data.twinMatch.sharedSubjects.joinToString(" & ")}",
                                        color = Color.White.copy(alpha = 0.92f),
                                        fontSize = 15.sp,
                                    )
                                    Text(
                                        text = "Tamamen anonim · İsim veya kişisel veri paylaşılmaz",
                                        color = Color.White.copy(alpha = 0.70f),
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                        else -> {
                            Text("${data.year} Özetin Hazır", color = Color.White.copy(alpha = 0.82f), fontSize = 18.sp)
                            Text("Hikâyende Paylaş", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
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
                                shape = SharkDesignTokens.ButtonShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2EC4B6),
                                    contentColor = Color(0xFF071426),
                                ),
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("9:16 Story Kartını Paylaş", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Text(
                    text = if (slideIndex < totalSlides - 1) "Devam etmek için dokun" else "Kapatmak için dokun",
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
