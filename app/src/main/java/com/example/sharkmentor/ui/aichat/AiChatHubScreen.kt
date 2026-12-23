package com.example.sharkmentor.ui.aichat

import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharkmentor.ui.screens.SharkAiScreen
import java.time.LocalTime

@Composable
fun AiChatHubScreen(
    modifier: Modifier = Modifier,
    viewModel: AiChatHubViewModel = viewModel(),
    onNavigateToPlans: (String) -> Unit = {}
) {
    SharkAiScreen(
        modifier = modifier,
        viewModel = viewModel,
        onNavigateToPlans = onNavigateToPlans
    )
}

@Composable
fun ActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SuggestionChip(
        onClick = onClick,
        label = { Text(label, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium) },
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary) },
        colors = SuggestionChipDefaults.suggestionChipColors(
            containerColor = com.example.sharkmentor.ui.theme.SharkDesignTokens.groupedSurfaceColor()
        ),
        border = com.example.sharkmentor.ui.theme.SharkDesignTokens.cardBorder(),
        shape = com.example.sharkmentor.ui.theme.SharkDesignTokens.PillShape,
        modifier = modifier
    )
}

@Composable
fun PersonalizedGreetingHeader(
    userName: String,
    selectedMode: AiPersona,
    modifier: Modifier = Modifier
) {
    val firstName = remember(userName) {
        userName.trim().split(" ").firstOrNull()?.takeIf { it.isNotBlank() && !it.equals("Şampiyon", ignoreCase = true) }?.replaceFirstChar { it.uppercase() }
    }

    val currentHour = remember { LocalTime.now().hour }
    val (timeGreeting, invitationText) = remember(currentHour, firstName, selectedMode) {
        val namePart = if (firstName != null) " $firstName" else ""
        when (currentHour) {
            in 6..11 -> {
                "Günaydın$namePart" to when (selectedMode) {
                    AiPersona.STUDY_PLANNER -> "Bugünün çalışma programını kuralım."
                    AiPersona.GOAL_SETTER -> "Net ve sıralama hedeflerine bakalım."
                    AiPersona.DOPAMINE_COACH -> "İlk odak bloğunu şimdi başlatalım."
                    AiPersona.ZEN_CALM -> "Sakin ve berrak bir zihinle başlayalım."
                    else -> "Bugün hangi konuyu çalışalım?"
                }
            }
            in 12..17 -> {
                "Merhaba$namePart" to when (selectedMode) {
                    AiPersona.STUDY_PLANNER -> "Akşam etütlerini ve hedeflerini planlayalım."
                    AiPersona.GOAL_SETTER -> "Deneme netlerini ve sıralamanı güncelleyelim."
                    AiPersona.DOPAMINE_COACH -> "Öğleden sonra odak serini koruyalım."
                    AiPersona.ZEN_CALM -> "Kısa bir zihinsel mola verelim mi?"
                    else -> "Soru paylaş veya konu sor, adım adım çözelim."
                }
            }
            in 18..22 -> {
                "İyi akşamlar$namePart" to when (selectedMode) {
                    AiPersona.STUDY_PLANNER -> "Akşam etüdünü ve yarının planını hazırlayalım."
                    AiPersona.GOAL_SETTER -> "Bugünkü ilerlemeni değerlendirelim."
                    AiPersona.DOPAMINE_COACH -> "Günü güçlü bir odak bloğuyla bitirelim."
                    AiPersona.ZEN_CALM -> "Yorgunluğu bırakıp sakin odaklanalım."
                    else -> "Takıldığın bir soru varsa birlikte bakalım."
                }
            }
            else -> {
                "İyi çalışmalar$namePart" to when (selectedMode) {
                    AiPersona.STUDY_PLANNER -> "Yarın için net bir program çıkaralım."
                    AiPersona.GOAL_SETTER -> "Sıralama simülasyonunu inceleyelim."
                    AiPersona.DOPAMINE_COACH -> "Kısa ve derin bir odak bloğu yapalım."
                    AiPersona.ZEN_CALM -> "Uykudan önce zihnini rahatlatalım."
                    else -> "Sessiz çalışma vaktinde nasıl yardımcı olayım?"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        com.example.sharkmentor.ui.components.SharkAiCoachAvatar(
            size = 76.dp,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = timeGreeting,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = invitationText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
        if (selectedMode == AiPersona.SHARK_COACH) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.hig_komutlar_plan_soru_benzer_31dd),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}

fun getFlashCardsForPersona(persona: AiPersona): List<QuickActionCard> {
    return when (persona) {
        AiPersona.STUDY_PLANNER -> listOf(
            QuickActionCard("p1", "Hızlı Plan Oluştur", "Ders programımı tara ve bu haftaya dengeli bir plan çıkar.", "Ders programımı tara ve bu haftaya hemen dengeli bir plan çıkar.", Icons.Default.PlayArrow, persona),
            QuickActionCard("p2", "Etüt Programı", "Ders bitimi sonrası için akşam saatlerine etüt ve soru çözümü planla.", "Ders bitimi 13:00 sonrası için akşam 22:30'a kadar yoğun etüt ve soru kampı planla.", Icons.Default.DateRange, persona),
            QuickActionCard("p3", "Hafta Sonu Planı", "Cumartesi ve Pazar günlerine eksik kapatma ve deneme odaklı soru hedefi dağıt.", "Cumartesi ve Pazar günlerine eksik kapatma ve deneme odaklı 300 soru hedefi dağıt.", Icons.Default.Star, persona),
            QuickActionCard("p4", "Eksik Kapatma Planı", "En çok hata yaptığım ilk 2 branşa odaklanan 4 günlük çalışma programı yaz.", "En çok hata yaptığım ilk 2 branşa odaklanan 4 günlük mikro çalışma programı yaz.", Icons.Default.Refresh, persona)
        )
        AiPersona.ZEN_CALM -> listOf(
            QuickActionCard("z1", "Stres Yönetimi", "Deneme öncesi stresi azaltacak zihin kontrol adımları ver.", "Deneme öncesi stresimi ve panik hissimi yatıştıracak zihin kontrol adımları ver.", Icons.Default.Star, persona),
            QuickActionCard("z2", "Odaklanma Teknikleri", "Ders çalışırken dikkatin dağılmasını önleyecek 3 pratik teknik öner.", "Ders çalışırken dikkatimin dağılmasını önleyecek 3 pratik teknik öner.", Icons.Default.PlayArrow, persona),
            QuickActionCard("z3", "Kısa Mola Rutini", "Etüt blokları arasına koyabileceğim 5 dakikalık dinlenme rutini sun.", "Zorlu etüt blokları arasına koyabileceğim 5 dakikalık zihin açıcı rutin sun.", Icons.Default.Refresh, persona),
            QuickActionCard("z4", "Süre Yönetimi", "Soruları yetiştirememe durumunda uygulanabilecek turlama tekniği nedir?", "Soruları yetiştiremeyeceğimi hissettiğim anda uygulayabileceğim taktik nedir?", Icons.Default.DateRange, persona)
        )
        AiPersona.GOAL_SETTER -> listOf(
            QuickActionCard("t1", "Sıralama Simülasyonu", "Hedeflediğim bölüm için mevcut netlerime göre gereken net dağılımını hesapla.", "Hedeflediğim üniversite ve bölüm için mevcut netlerime göre gereken net dağılımını hesapla.", Icons.Default.Star, persona),
            QuickActionCard("t2", "TYT-AYT Dengesi", "Mevcut netlerime göre TYT ile AYT arasındaki dengesizlikleri raporla.", "Mevcut netlerime göre TYT ile AYT arasındaki dengesizlikleri ve riskli dersleri raporla.", Icons.Default.DateRange, persona),
            QuickActionCard("t3", "Öncelikli Konular", "Sınava kalan süreye göre soru çıkma olasılığı en yüksek 3 kritik konuyu listele.", "Sınava kalan süreye göre soru çıkma olasılığı en yüksek 3 kritik konuyu listele.", Icons.Default.PlayArrow, persona),
            QuickActionCard("t4", "Net Açığı Analizi", "Son deneme verilerime göre hedefe ulaşmam için kapatmam gereken net açığını çıkar.", "Son deneme verilerime göre hedefe ulaşmam için kapatmam gereken net açığını çıkar.", Icons.Default.Refresh, persona)
        )
        AiPersona.DOPAMINE_COACH -> listOf(
            QuickActionCard("d1", "Hızlı Başlangıç", "Derse başlamayı kolaylaştıracak 5 dakikalık başlangıç görevi ver.", "İçimden ders çalışmak gelmiyor, 5 dakika kuralıyla beni derse başlat.", Icons.Default.PlayArrow, persona),
            QuickActionCard("d2", "Çalışma Serisi Takibi", "Bugünkü soru hedefimi tamamlamam için çalışma planı kurgula.", "Bugünkü soru hedefimi tamamlamam için beni motive et ve bir ödül kurgula.", Icons.Default.Star, persona),
            QuickActionCard("d3", "Dikkat Yönetimi", "Ders çalışırken sosyal medya ve bildirim dikkat dağınıklığını nasıl önlerim?", "Ders çalışırken sosyal medya dürtüsünü nasıl kırabilirim? Taktik ver.", Icons.Default.Refresh, persona),
            QuickActionCard("d4", "Günlük Öncelikler", "Bugünü verimli kapatmam için tamamlamam gereken en kritik 3 görevi belirle.", "Bugünü başarıyla kapatmam için yapmam gereken en kritik 3 görevi belirle.", Icons.Default.DateRange, persona)
        )
        else -> listOf(
            QuickActionCard("c1", "Kavram Kontrolü", "Zorlandığım bir branştan konuyu ölçecek 3 kritik soru sor.", "Zorlandığım bir branştan mantığımı ölçecek 3 kritik ve eleyici soru sor.", Icons.Default.Star, persona),
            QuickActionCard("c2", "Haftalık Değerlendirme", "Bu haftaki çalışma süremi analiz edip durum değerlendirmesi yap.", "Bu haftaki çalışma süremi ve lig puanımı analiz edip durum değerlendirmesi yap.", Icons.Default.DateRange, persona),
            QuickActionCard("c3", "Zaman Yönetimi", "Denemelerde zaman yönetimini nasıl optimize edebilirim?", "Denemelerde zaman yönetimini nasıl optimize edebilirim?", Icons.Default.PlayArrow, persona),
            QuickActionCard("c4", "Haftalık Strateji", "Kalan günler için en verimli çalışma stratejisini özetle.", "Kalan günler için en verimli çalışma stratejisini özetle.", Icons.Default.Refresh, persona)
        )
    }
}
