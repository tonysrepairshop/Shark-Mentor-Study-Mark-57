package com.example.sharkmentor.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharkmentor.data.weather.WeatherSettings
import com.example.sharkmentor.data.weather.WeatherUiState
import com.example.sharkmentor.data.weather.formatTemp
import com.example.sharkmentor.data.weather.weatherConditionLabel
import com.example.sharkmentor.ui.navigation.Screen
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class JarvisQuickAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String
)

data class JarvisBriefing(
    val greeting: String,
    val statusBadge: String,
    val recommendation: String,
    val navigationPrompt: String,
    val actions: List<JarvisQuickAction>
)

/**
 * Pure-Kotlin briefing & time-of-day recommendation engine for the personal J.A.R.V.I.S. launch HUD.
 * Runs cleanly on the JVM for deterministic unit tests.
 */
object JarvisBriefingEngine {

    fun buildGreeting(hour: Int): String {
        val safeHour = ((hour % 24) + 24) % 24
        return when (safeHour) {
            in 5..11 -> "Günaydın efendim."
            in 12..17 -> "İyi günler efendim."
            in 18..21 -> "İyi akşamlar efendim."
            else -> "İyi geceler efendim."
        }
    }

    fun buildStatusBadge(hour: Int): String {
        val safeHour = ((hour % 24) + 24) % 24
        return when (safeHour) {
            in 5..11 -> "SABAH PROTOKOLÜ • ÇEVRİMİÇİ"
            in 12..17 -> "AKTİF OPERASYON • ÇEVRİMİÇİ"
            in 18..21 -> "AKŞAM ANALİZİ • ÇEVRİMİÇİ"
            else -> "GECE PROTOKOLÜ • ÇEVRİMİÇİ"
        }
    }

    fun buildBriefing(
        hour: Int,
        dueErrorQuestions: Int = 0,
        weatherTempC: Double? = null,
        weatherCode: Int? = null
    ): JarvisBriefing {
        val safeHour = ((hour % 24) + 24) % 24
        val greeting = buildGreeting(safeHour)
        val statusBadge = buildStatusBadge(safeHour)

        val weatherNote = buildWeatherContextNote(weatherTempC, weatherCode)

        val coreAdvice = when {
            dueErrorQuestions >= 5 ->
                "Hata Bankanızda zamanı gelen $dueErrorQuestions tekrar sorusu birikmiş efendim. Önce bunları temizleyip ardından odak seansına geçmemizi öneririm."
            dueErrorQuestions in 1..4 ->
                "Hata Bankanızda $dueErrorQuestions tekrar sorusu hazır bekliyor efendim. Hızlı bir ısınma tekrarı ile günün verimini yükseltebiliriz."
            safeHour in 5..11 ->
                "Zihninizin en berrak olduğu sabah saatlerindeyiz efendim. En zorlayıcı dersten 45 dakikalık bir derin odak bloğuyla başlayalım mı?"
            safeHour in 12..17 ->
                "Günün en verimli çalışma penceresindeyiz efendim. Kaynak kitaplarınızdaki ilerlemeyi sürdürelim ya da takıldığınız bir soruyu görselli çözelim."
            safeHour in 18..21 ->
                "Akşam etüt saatlerine girdik efendim. Bugünkü notları gözden geçirip kısa bir soru tekrar bloğuyla günü güçlü kapatabiliriz."
            else ->
                "Gece sessizliği derin odak için ideal efendim. Gözlerinizi yormadan sakin bir tekrar ya da Zen nefes molası başlatmak ister misiniz?"
        }

        val fullRecommendation = if (weatherNote.isNotBlank()) {
            "$coreAdvice $weatherNote"
        } else {
            coreAdvice
        }

        val actions = buildList {
            if (dueErrorQuestions > 0) {
                add(
                    JarvisQuickAction(
                        id = "error_bank",
                        title = "Hata Bankasına Git",
                        subtitle = "$dueErrorQuestions tekrar sorusu bekliyor",
                        route = Screen.ErrorBank.route
                    )
                )
            }
            when (safeHour) {
                in 5..11 -> {
                    add(
                        JarvisQuickAction(
                            id = "focus",
                            title = "Odak Masasını Aç",
                            subtitle = "Sabah derin odak seansı başlat",
                            route = Screen.Focus.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "plans",
                            title = "Günlük Planı Gör",
                            subtitle = "Bugünün etüt bloklarını kontrol et",
                            route = Screen.Dashboard.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "jarvis_ai",
                            title = "J.A.R.V.I.S. ile Sohbet",
                            subtitle = "Soru, grafik veya strateji iste",
                            route = Screen.Shark.route
                        )
                    )
                }
                in 12..17 -> {
                    add(
                        JarvisQuickAction(
                            id = "books",
                            title = "Kitaplarımı Aç",
                            subtitle = "Kaynak ve konu ilerlemesine devam et",
                            route = Screen.Resources.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "jarvis_ai",
                            title = "J.A.R.V.I.S. Görselli Çözüm",
                            subtitle = "Takıldığınız soruyu grafikli çözelim",
                            route = Screen.Shark.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "focus",
                            title = "Odak Masasına Geç",
                            subtitle = "Kesintisiz etüt sayacını başlat",
                            route = Screen.Focus.route
                        )
                    )
                }
                in 18..21 -> {
                    add(
                        JarvisQuickAction(
                            id = "notes",
                            title = "Notlar & PDF'leri Aç",
                            subtitle = "Akşam konu tekrarı ve özetler",
                            route = Screen.Notes.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "jarvis_ai",
                            title = "J.A.R.V.I.S. Analiz",
                            subtitle = "Günü özetle veya soru çöz",
                            route = Screen.Shark.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "error_bank_evening",
                            title = "Hata Bankasını İncele",
                            subtitle = "Yanlış soruların üstünden geç",
                            route = Screen.ErrorBank.route
                        )
                    )
                }
                else -> {
                    add(
                        JarvisQuickAction(
                            id = "zen_room",
                            title = "Zen Odasına Geç",
                            subtitle = "Gece için sakin zihin protokolü",
                            route = "zen_room"
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "focus",
                            title = "Gece Odak Seansı",
                            subtitle = "Sessiz ve kısa bir çalışma bloğu",
                            route = Screen.Focus.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "jarvis_ai",
                            title = "J.A.R.V.I.S. ile Konuş",
                            subtitle = "Yarının planını birlikte hazırlayalım",
                            route = Screen.Shark.route
                        )
                    )
                }
            }
        }.distinctBy { it.route }.take(3)

        return JarvisBriefing(
            greeting = greeting,
            statusBadge = statusBadge,
            recommendation = fullRecommendation,
            navigationPrompt = "Nereden başlamak istersiniz efendim?",
            actions = actions
        )
    }

    fun buildStarkGreeting(hour: Int, persona: com.example.sharkmentor.core.ai.StarkAssistantPersona): String {
        val safeHour = ((hour % 24) + 24) % 24
        if (persona == com.example.sharkmentor.core.ai.StarkAssistantPersona.FRIDAY) {
            return when (safeHour) {
                in 5..11 -> "Günaydın patron."
                in 12..17 -> "Hazırız patron."
                in 18..22 -> "İyi akşamlar patron."
                else -> "Gece mesaisi patron."
            }
        }
        return buildGreeting(safeHour)
    }

    fun buildStarkStatusBadge(
        hour: Int,
        persona: com.example.sharkmentor.core.ai.StarkAssistantPersona,
        dueErrorQuestions: Int = 0,
        streakDays: Int = 0,
        todayFocusMinutes: Int = 0
    ): String {
        val safeHour = ((hour % 24) + 24) % 24
        val isFriday = persona == com.example.sharkmentor.core.ai.StarkAssistantPersona.FRIDAY
        return when {
            safeHour in 0..4 ->
                if (isFriday) "GECE RADARI • TAKTİK MOD" else "ATÖLYE GECE PROTOKOLÜ • ÇEVRİMİÇİ"
            dueErrorQuestions >= 5 ->
                if (isFriday) "HATA BANKASI ALARMI • TAKTİK" else "KRİTİK TEKRAR TARAMASI • ÇEVRİMİÇİ"
            todayFocusMinutes >= 240 ->
                if (isFriday) "UÇUŞ TESTİ REKORU • TAM GÜÇ" else "YÜKSEK İRTİFA TELEMETRİSİ • ÇEVRİMİÇİ"
            streakDays >= 7 ->
                if (isFriday) "${streakDays}G SERİ KALKANI • AKTİF" else "${streakDays}G İSTİKRAR PROTOKOLÜ • ÇEVRİMİÇİ"
            safeHour in 5..11 ->
                if (isFriday) "SABAH TAARRUZU • ÇEVRİMİÇİ" else "SABAH PROTOKOLÜ • ÇEVRİMİÇİ"
            safeHour in 12..17 ->
                if (isFriday) "SAHA OPERASYONU • ÇEVRİMİÇİ" else "AKTİF OPERASYON • ÇEVRİMİÇİ"
            else ->
                if (isFriday) "AKŞAM FİNALİ • ÇEVRİMİÇİ" else "AKŞAM ANALİZİ • ÇEVRİMİÇİ"
        }
    }

    fun buildStarkBriefing(
        persona: com.example.sharkmentor.core.ai.StarkAssistantPersona,
        hour: Int,
        recommendationOverride: String,
        dueErrorQuestions: Int = 0,
        streakDays: Int = 0,
        todayFocusMinutes: Int = 0
    ): JarvisBriefing {
        val safeHour = ((hour % 24) + 24) % 24
        val isFriday = persona == com.example.sharkmentor.core.ai.StarkAssistantPersona.FRIDAY
        val assistantTitle = if (isFriday) "F.R.I.D.A.Y." else "J.A.R.V.I.S."
        val greeting = buildStarkGreeting(safeHour, persona)
        val statusBadge = buildStarkStatusBadge(
            hour = safeHour,
            persona = persona,
            dueErrorQuestions = dueErrorQuestions,
            streakDays = streakDays,
            todayFocusMinutes = todayFocusMinutes
        )

        val actions = buildList {
            if (dueErrorQuestions > 0) {
                add(
                    JarvisQuickAction(
                        id = "error_bank",
                        title = "Hata Bankasına Git",
                        subtitle = "$dueErrorQuestions tekrar sorusu bekliyor",
                        route = Screen.ErrorBank.route
                    )
                )
            }
            when (safeHour) {
                in 5..11 -> {
                    add(
                        JarvisQuickAction(
                            id = "focus",
                            title = "Odak Masasını Aç",
                            subtitle = if (isFriday) "İlk derin sprint bloğunu başlat" else "Sabah derin odak seansı başlat",
                            route = Screen.Focus.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "plans",
                            title = "Günlük Planı Gör",
                            subtitle = "Bugünün etüt bloklarını kontrol et",
                            route = Screen.Dashboard.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "jarvis_ai",
                            title = "$assistantTitle ile Sohbet",
                            subtitle = "Soru, grafik veya strateji iste",
                            route = Screen.Shark.route
                        )
                    )
                }
                in 12..17 -> {
                    add(
                        JarvisQuickAction(
                            id = "books",
                            title = "Kitaplarımı Aç",
                            subtitle = "Kaynak ve konu ilerlemesine devam et",
                            route = Screen.Resources.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "jarvis_ai",
                            title = "$assistantTitle Görselli Çözüm",
                            subtitle = if (isFriday) "Takıldığın soruyu anında çözelim" else "Takıldığınız soruyu grafikli çözelim",
                            route = Screen.Shark.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "focus",
                            title = "Odak Masasına Geç",
                            subtitle = "Kesintisiz etüt sayacını başlat",
                            route = Screen.Focus.route
                        )
                    )
                }
                in 18..22 -> {
                    add(
                        JarvisQuickAction(
                            id = "notes",
                            title = "Notlar & PDF'leri Aç",
                            subtitle = "Akşam konu tekrarı ve özetler",
                            route = Screen.Notes.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "jarvis_ai",
                            title = "$assistantTitle Analiz",
                            subtitle = "Günü özetle veya soru çöz",
                            route = Screen.Shark.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "error_bank_evening",
                            title = "Hata Bankasını İncele",
                            subtitle = "Yanlış soruların üstünden geç",
                            route = Screen.ErrorBank.route
                        )
                    )
                }
                else -> {
                    add(
                        JarvisQuickAction(
                            id = "zen_room",
                            title = "Zen Odasına Geç",
                            subtitle = "Gece için sakin zihin protokolü",
                            route = "zen_room"
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "focus",
                            title = "Gece Odak Seansı",
                            subtitle = "Sessiz ve kısa bir çalışma bloğu",
                            route = Screen.Focus.route
                        )
                    )
                    add(
                        JarvisQuickAction(
                            id = "jarvis_ai",
                            title = "$assistantTitle ile Konuş",
                            subtitle = "Yarının planını birlikte hazırlayalım",
                            route = Screen.Shark.route
                        )
                    )
                }
            }
        }.distinctBy { it.route }.take(3)

        return JarvisBriefing(
            greeting = greeting,
            statusBadge = statusBadge,
            recommendation = recommendationOverride,
            navigationPrompt = if (isFriday) "İlk hedef hangisi patron?" else "Nereden başlamak istersiniz efendim?",
            actions = actions
        )
    }

    private fun buildWeatherContextNote(tempC: Double?, code: Int?): String {
        if (tempC == null || code == null) return ""
        return when {
            code in setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) ->
                "Dışarıda yağış var, içeride sakin bir odak atmosferi kurmak için elverişli bir an."
            code in setOf(71, 73, 75, 77, 85, 86) ->
                "Dışarıda kar yağışı hakim, masanızda kesintisiz ilerlemek için ideal bir atmosfer."
            tempC <= 5.0 ->
                "Dışarısı hayli serin; odak ivmesini masada korumak için rasyonel bir gün."
            tempC >= 30.0 ->
                "Hava oldukça sıcak, çalışma aralarında su tüketiminizi aksatmamanızı öneririm."
            else -> ""
        }
    }
}

private fun iconForJarvisRoute(route: String): ImageVector = when (route) {
    Screen.ErrorBank.route -> Icons.Default.FitnessCenter
    Screen.Focus.route -> Icons.Default.Timer
    Screen.Dashboard.route -> Icons.Default.CalendarMonth
    Screen.Resources.route -> Icons.Default.LibraryBooks
    Screen.Notes.route -> Icons.Default.StickyNote2
    Screen.Shark.route -> Icons.Default.AutoAwesome
    "zen_room" -> Icons.Default.SelfImprovement
    else -> Icons.Default.AutoAwesome
}

/**
 * Animated 60fps Iron Man-inspired holographic core emblem supporting BOTH:
 * - J.A.R.V.I.S. (golden-amber & ice-blue Arc Reactor telemetry rings)
 * - F.R.I.D.A.Y. (electric cyan-teal & tactical crimson HUD telemetry rings)
 */
@Composable
fun JarvisHolographicCoreEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 124.dp,
    isFridayMode: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_holo_core")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isFridayMode) 13000 else 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jarvis_outer_ring"
    )
    val midAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isFridayMode) 8500 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jarvis_mid_ring"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isFridayMode) 5500 else 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jarvis_inner_hex"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isFridayMode) 1450 else 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jarvis_core_pulse"
    )

    val primaryCore = if (isFridayMode) Color(0xFF00E5FF) else Color(0xFFFFB703)
    val primaryBright = if (isFridayMode) Color(0xFFA5F3FC) else Color(0xFFFFDDA1)
    val primaryDeep = if (isFridayMode) Color(0xFF0284C7) else Color(0xFFFB8500)
    val secondaryAccent = if (isFridayMode) Color(0xFFFF3B5C) else Color(0xFF38BDF8)
    val centerWhite = if (isFridayMode) Color(0xFFECFEFF) else Color(0xFFFFFBEB)

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val center = Offset(cx, cy)
        val radius = this.size.minDimension / 2f

        // 1. Ambient Holographic Aura Glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryCore.copy(alpha = 0.34f * (pulse / 1.12f)),
                    primaryDeep.copy(alpha = 0.14f),
                    secondaryAccent.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 1.04f
            ),
            radius = radius * 1.04f,
            center = center
        )

        // 2. Outer Rotating Telemetry Tick Ring (36 radial ticks)
        val outerR = radius * 0.92f
        val tickCount = 36
        for (i in 0 until tickCount) {
            val deg = outerAngle + i * (360f / tickCount)
            val rad = deg * (PI / 180.0)
            val isMajor = i % 3 == 0
            val innerTickR = if (isMajor) outerR * 0.88f else outerR * 0.93f
            val start = Offset(
                cx + (cos(rad) * innerTickR).toFloat(),
                cy + (sin(rad) * innerTickR).toFloat()
            )
            val end = Offset(
                cx + (cos(rad) * outerR).toFloat(),
                cy + (sin(rad) * outerR).toFloat()
            )
            drawLine(
                color = if (isMajor) primaryCore.copy(alpha = 0.85f) else secondaryAccent.copy(alpha = 0.45f),
                start = start,
                end = end,
                strokeWidth = if (isMajor) 2.2f else 1.2f,
                cap = StrokeCap.Round
            )
        }

        // 3. Outer Dashed HUD Arc Ring
        val arcR1 = radius * 0.80f
        drawCircle(
            color = secondaryAccent.copy(alpha = 0.28f),
            radius = arcR1,
            center = center,
            style = Stroke(
                width = 1.6f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), outerAngle)
            )
        )
        for (seg in 0 until 3) {
            drawArc(
                color = primaryCore.copy(alpha = 0.88f),
                startAngle = outerAngle + seg * 120f,
                sweepAngle = if (isFridayMode) 64f else 52f,
                useCenter = false,
                topLeft = Offset(cx - arcR1, cy - arcR1),
                size = Size(arcR1 * 2f, arcR1 * 2f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )
        }

        // 4. Counter-Rotating Mid Hologram Segments
        val arcR2 = radius * 0.64f
        for (seg in 0 until 4) {
            drawArc(
                color = if (seg % 2 == 0) primaryBright.copy(alpha = 0.85f) else secondaryAccent.copy(alpha = 0.78f),
                startAngle = midAngle + seg * 90f,
                sweepAngle = 44f,
                useCenter = false,
                topLeft = Offset(cx - arcR2, cy - arcR2),
                size = Size(arcR2 * 2f, arcR2 * 2f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
        }

        // 5. Orbiting Telemetry Nodes on Mid Ring
        for (node in 0 until 3) {
            val deg = midAngle * 1.4f + node * 120f
            val rad = deg * (PI / 180.0)
            val nodePos = Offset(
                cx + (cos(rad) * arcR2).toFloat(),
                cy + (sin(rad) * arcR2).toFloat()
            )
            drawCircle(
                color = if (node == 0) secondaryAccent else primaryBright,
                radius = 3.6f,
                center = nodePos
            )
        }

        // 6. Inner Rotating Lattice (Hexagon for J.A.R.V.I.S., Tactical Diamond-Octagon for F.R.I.D.A.Y.)
        val sides = if (isFridayMode) 4 else 6
        val hexR = radius * 0.44f
        val polyPath = Path()
        val vertices = Array(sides) { i ->
            val rad = (innerAngle + i * (360f / sides)) * (PI / 180.0)
            Offset(
                cx + (cos(rad) * hexR).toFloat(),
                cy + (sin(rad) * hexR).toFloat()
            )
        }
        polyPath.moveTo(vertices[0].x, vertices[0].y)
        for (i in 1 until sides) polyPath.lineTo(vertices[i].x, vertices[i].y)
        polyPath.close()

        drawPath(
            path = polyPath,
            color = primaryCore.copy(alpha = 0.80f),
            style = Stroke(width = 2.1f)
        )
        for (i in 0 until sides / 2) {
            drawLine(
                color = primaryBright.copy(alpha = 0.34f),
                start = vertices[i],
                end = vertices[i + sides / 2],
                strokeWidth = 1.2f
            )
        }

        // 7. Pulsing Central Energy Core
        val coreR = radius * 0.25f * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    centerWhite,
                    primaryBright,
                    primaryCore,
                    primaryDeep.copy(alpha = 0.15f)
                ),
                center = center,
                radius = coreR * 1.35f
            ),
            radius = coreR * 1.35f,
            center = center
        )
        drawCircle(
            color = centerWhite.copy(alpha = 0.92f),
            radius = radius * 0.10f,
            center = center
        )
    }
}

/**
 * Full-screen translucent holographic launch briefing shown ONCE per app launch
 * exclusively when the personal `JARVIS` or `FRIDAY` code is unlocked (reverted completely by `ULTRON`).
 */
@Composable
fun JarvisLaunchBriefingOverlay(
    weatherState: WeatherUiState,
    weatherSettings: WeatherSettings,
    dueQuestionsCount: Int,
    onNavigate: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    persona: com.example.sharkmentor.core.ai.StarkAssistantPersona = com.example.sharkmentor.core.ai.StarkAssistantPersona.JARVIS,
    streakDays: Int = 0,
    todayFocusMinutes: Int = 0
) {
    BackHandler { onDismiss() }

    val context = androidx.compose.ui.platform.LocalContext.current
    val isFriday = persona == com.example.sharkmentor.core.ai.StarkAssistantPersona.FRIDAY

    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var nowDate by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowTime = LocalTime.now()
            nowDate = LocalDate.now()
            delay(1000L)
        }
    }

    val turkishLocale = remember { Locale("tr", "TR") }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", turkishLocale) }
    val secondsFormatter = remember { DateTimeFormatter.ofPattern("ss", turkishLocale) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMMM EEEE", turkishLocale) }

    val formattedTime = remember(nowTime.hour, nowTime.minute) { nowTime.format(timeFormatter) }
    val formattedSeconds = remember(nowTime.second) { nowTime.format(secondsFormatter) }
    val formattedDate = remember(nowDate) {
        nowDate.format(dateFormatter).replaceFirstChar { it.titlecase(turkishLocale) }
    }

    // Consume a fresh, non-repeating AI or contextual recommendation ONCE per HUD mount!
    val recommendationText = remember(persona) {
        com.example.sharkmentor.core.ai.StarkWitAndSuggestionEngine.nextBriefingRecommendation(
            context = context,
            persona = persona,
            ctx = com.example.sharkmentor.core.ai.WitContext(
                hour = LocalTime.now().hour,
                dayOfWeek = LocalDate.now().dayOfWeek.value,
                dueErrorQuestions = dueQuestionsCount,
                streakDays = streakDays,
                todayFocusMinutes = todayFocusMinutes,
                weatherTempC = weatherState.currentTempCelsius,
                weatherCode = weatherState.currentWeatherCode
            )
        )
    }

    val briefing = remember(
        persona,
        nowTime.hour,
        dueQuestionsCount,
        streakDays,
        todayFocusMinutes,
        recommendationText
    ) {
        JarvisBriefingEngine.buildStarkBriefing(
            persona = persona,
            hour = nowTime.hour,
            recommendationOverride = recommendationText,
            dueErrorQuestions = dueQuestionsCount,
            streakDays = streakDays,
            todayFocusMinutes = todayFocusMinutes
        )
    }

    val hudBgTop = if (isFriday) Color(0xFF040D16) else Color(0xFF060C17)
    val hudBgMid = if (isFriday) Color(0xFF071625) else Color(0xFF0A1424)
    val hudPrimary = if (isFriday) Color(0xFF00E5FF) else Color(0xFFFFB703)
    val hudPrimarySoft = if (isFriday) Color(0xFFA5F3FC) else Color(0xFFFFDDA1)
    val hudSecondary = if (isFriday) Color(0xFFFF3B5C) else Color(0xFF38BDF8)
    val hudTextPrimary = Color(0xFFF8FAFC)
    val hudTextMuted = Color(0xFF94A3B8)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        hudBgTop.copy(alpha = 0.94f),
                        hudBgMid.copy(alpha = 0.96f),
                        Color(0xFF040811).copy(alpha = 0.97f)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(28.dp),
            color = if (isFriday) Color(0xFF081726).copy(alpha = 0.93f) else Color(0xFF0B1628).copy(alpha = 0.92f),
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        hudPrimary.copy(alpha = 0.62f),
                        hudSecondary.copy(alpha = 0.42f),
                        hudPrimary.copy(alpha = 0.48f)
                    )
                )
            ),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top HUD Status Bar + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = hudPrimary.copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, hudPrimary.copy(alpha = 0.44f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(if (isFriday) hudSecondary else hudPrimary, CircleShape)
                            )
                            Text(
                                text = briefing.statusBadge,
                                color = hudPrimarySoft,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = hudTextMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Animated Rotating Holographic Core Emblem (J.A.R.V.I.S. or F.R.I.D.A.Y.)
                JarvisHolographicCoreEmblem(size = 122.dp, isFridayMode = isFriday)

                Text(
                    text = if (isFriday) "F.R.I.D.A.Y." else "J.A.R.V.I.S.",
                    color = hudPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Live Clock + Date
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = formattedTime,
                        color = hudTextPrimary,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Light,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = ":$formattedSeconds",
                        color = hudSecondary.copy(alpha = 0.88f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 7.dp)
                    )
                }

                Text(
                    text = formattedDate,
                    color = hudTextMuted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Live Weather Pill Directly Underneath the Clock
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = hudPrimary.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, hudPrimary.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = weatherIconForCode(weatherState.currentWeatherCode),
                            contentDescription = null,
                            tint = hudPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        val weatherLabel = remember(weatherState, weatherSettings.useFahrenheit) {
                            val city = weatherState.city.ifBlank { "Konum" }
                            val temp = weatherState.currentTempCelsius
                            if (temp != null) {
                                val tempStr = formatTemp(temp, weatherSettings.useFahrenheit)
                                val cond = weatherConditionLabel(weatherState.currentWeatherCode)
                                "$city • $tempStr • $cond"
                            } else {
                                "$city • Hava durumu güncelleniyor..."
                            }
                        }
                        Text(
                            text = weatherLabel,
                            color = hudTextPrimary.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Living Scene Greeting & Anti-Repeat AI / Contextual Recommendation Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isFriday) Color(0xFF0C2236).copy(alpha = 0.78f) else Color(0xFF102038).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, hudPrimary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = briefing.greeting,
                            color = hudPrimarySoft,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = briefing.recommendation,
                            color = hudTextPrimary.copy(alpha = 0.90f),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Interactive In-App Navigation Prompt
                Text(
                    text = briefing.navigationPrompt,
                    color = hudPrimarySoft.copy(alpha = 0.94f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    textAlign = TextAlign.Start
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    briefing.actions.forEachIndexed { index, action ->
                        val accent = if (index == 0) hudPrimary else hudSecondary
                        Surface(
                            onClick = {
                                onDismiss()
                                onNavigate(action.route)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.36f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accent.copy(alpha = 0.18f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = iconForJarvisRoute(action.route),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = action.title,
                                        color = hudTextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = action.subtitle,
                                        color = hudTextMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Dismiss / Proceed Button
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = hudPrimary,
                        contentColor = Color(0xFF06101B)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isFriday) "Sahaya Geç" else "Ana Ekrana Geç",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}

/**
 * Brief, non-intrusive holographic Stark mini HUD toast strip shown at the top of the screen
 * for ~4.5 seconds when the student starts a focus timer while `JARVIS` or `FRIDAY` is active.
 */
@Composable
fun StarkFocusProtocolBanner(
    persona: com.example.sharkmentor.core.ai.StarkAssistantPersona,
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFriday = persona == com.example.sharkmentor.core.ai.StarkAssistantPersona.FRIDAY
    val accent = if (isFriday) Color(0xFF00E5FF) else Color(0xFFFFB703)
    val secondary = if (isFriday) Color(0xFFFF3B5C) else Color(0xFF38BDF8)

    Surface(
        onClick = onDismiss,
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .widthIn(max = 460.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF081424).copy(alpha = 0.94f),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.72f), secondary.copy(alpha = 0.45f)))
        ),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(accent, CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isFriday) "F.R.I.D.A.Y. • PROTOKOL DEVREDE" else "J.A.R.V.I.S. • PROTOKOL DEVREDE",
                    color = accent,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message,
                    color = Color(0xFFF8FAFC),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
