package com.example.sharkmentor.ui.screens.wrapped

import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharkmentor.core.wrapped.SharkWrappedEngine
import com.example.sharkmentor.core.wrapped.SharkWrappedSummary
import com.example.sharkmentor.ui.theme.SharkDesignTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Mark 90 Spotify-style 6-slide Shark Wrapped Story Viewer
 * featuring the privacy-safe anonymous Köpekbalığı İkizi slide and 9:16 PNG share.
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

    val slideGradients = listOf(
        listOf(Color(0xFF071426), Color(0xFF0D3B46)),
        listOf(Color(0xFF0F172A), Color(0xFF1E3A5F)),
        listOf(Color(0xFF111827), Color(0xFF065F46)),
        listOf(Color(0xFF18181B), Color(0xFF312E81)),
        listOf(Color(0xFF0A192F), Color(0xFF0D9488)),
        listOf(Color(0xFF071426), Color(0xFF134E4A)),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(slideGradients[slideIndex % slideGradients.size]))
            .statusBarsPadding()
            .clickable {
                if (slideIndex < totalSlides - 1) slideIndex++ else onClose()
            }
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
                                color = if (i <= slideIndex) Color.White else Color.White.copy(alpha = 0.28f),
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
                    color = Color.White.copy(alpha = 0.78f),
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
                        Text("Toplam Odak", color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp)
                        Text("${h}s ${m}dk", color = Color(0xFF2EC4B6), fontSize = 54.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${data.totalSessions} oturum tamamladın.", color = Color.White, fontSize = 18.sp)
                    }
                    1 -> {
                        Text("Çalışma Kişiliğin", color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp)
                        Text(data.persona.title, color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.ExtraBold)
                        Text(data.persona.tagline, color = Color(0xFF2EC4B6), fontSize = 18.sp)
                    }
                    2 -> {
                        Text("En Çok Emek Verdiğin", color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp)
                        Text(data.topSubject, color = Color(0xFF2EC4B6), fontSize = 46.sp, fontWeight = FontWeight.ExtraBold)
                        Text("2. sırada: ${data.secondSubject} · En uzun blok: ${data.longestSessionMinutes} dk", color = Color.White, fontSize = 17.sp)
                    }
                    3 -> {
                        Text("Deneme & Hata Gücün", color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp)
                        val deltaLabel = data.examNetDelta?.let {
                            val sign = if (it >= 0) "+" else ""
                            "$sign${String.format(Locale.US, "%.1f", it)} Net"
                        } ?: "${data.examCount} Deneme"
                        Text(deltaLabel, color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Hata Kumbarasında ${data.conqueredErrorCount} soru işlendi.", color = Color(0xFF2EC4B6), fontSize = 18.sp)
                    }
                    4 -> {
                        // Privacy-Safe Anonymous Shark Twin Slide
                        Text("Köpekbalığı İkizin", color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp)
                        Text(data.twinMatch.codename, color = Color(0xFF2EC4B6), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                        Surface(
                            shape = SharkDesignTokens.CardShape,
                            color = Color.White.copy(alpha = 0.10f),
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
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "Tamamen anonim · İsim veya kişisel veri paylaşılmaz",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                    else -> {
                        Text("${data.year} Özetin Hazır", color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp)
                        Text("Hikâyende Paylaş", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EC4B6), contentColor = Color(0xFF071426)),
                            modifier = Modifier.fillMaxWidth(),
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
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
