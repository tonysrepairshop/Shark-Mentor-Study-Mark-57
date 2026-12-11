package com.example.sharkmentor.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Sealed class representing every top-level destination in the app.
 *
 * Each entry carries the [route] string used by [NavHost], a human-readable
 * [label] displayed in the bottom bar, and the [icon] rendered as its tab icon.
 */
sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    /** Full-page customizable Study OS Dashboard landing screen. */
    data object DashboardHome : Screen(
        route  = "dashboard_home",
        label  = "Panel",
        icon   = Icons.Rounded.Dashboard,
    )

    /** Dashboard Hub (PlansScreen) */
    data object Dashboard : Screen(
        route  = "plans",
        label  = "Plan",
        icon   = Icons.Rounded.CalendarMonth,
    )

    /** Timer-based home / daily focus view. */
    data object Focus : Screen(
        route  = "home",
        label  = "Masa",
        icon   = Icons.Rounded.Timer,
    )

    /** Resources & Topic Mastery (GoalsScreen) */
    data object Resources : Screen(
        route  = "resources",
        label  = "Kaynaklar",
        icon   = Icons.Default.LibraryBooks,
    )

    /** Shark AI & Mastery Arena */
    data object Shark : Screen(
        route  = "analytics",
        label  = "Shark",
        icon   = Icons.Rounded.AutoAwesome,
    )

    /** Chronological focus-session history log. */
    data object History : Screen(
        route  = "history",
        label  = "Geçmiş",
        icon   = Icons.Default.History,
    )

    data object DetailedAnalytics : Screen(
        route = "detailed_analytics",
        label = "Detaylı Analiz",
        icon = Icons.Default.BarChart,
    )

    /** Hata Kumbarası / Smart Error Bank (accessible directly & unified inside Stüdyo) */
    data object ErrorBank : Screen(
        route  = "error_bank",
        label  = "Hata",
        icon   = Icons.Default.FitnessCenter,
    )

    /** Flashcard Training Mode (Not in bottom bar) */
    data object ErrorTraining : Screen(
        route  = "error_training",
        label  = "Çalışma Modu",
        icon   = Icons.Default.FolderSpecial,
    )

    data object CoachNotes : Screen(
        route = "coach_notes",
        label = "Koç Mesajları & Notlar",
        icon = Icons.Default.FolderSpecial,
    )

    /** Student ↔ Coach in-app messaging chat */
    data object CoachChat : Screen(
        route = "coach_chat",
        label = "Koçunla Mesajlaş",
        icon = Icons.Default.FolderSpecial,
    )

    data object InstitutionInfo : Screen(
        route = "institution_info",
        label = "Kurum Bilgisi",
        icon = Icons.Default.FolderSpecial,
    )

    /** Institutional Shark Micro-League */
    data object SharkLeague : Screen(
        route = "shark_league",
        label = "Lig",
        icon = Icons.Default.AutoGraph,
    )

    data object Login : Screen(
        route = "login",
        label = "Giriş Yap",
        icon = Icons.Default.FolderSpecial,
    )

    data object Profile : Screen(
        route = "profile",
        label = "Profil",
        icon = Icons.Default.Person,
    )

    data object Schedule : Screen(
        route = "schedule_screen",
        label = "Program",
        icon = Icons.Default.Event,
    )

    data object Notes : Screen(
        route = "notes_screen",
        label = "Stüdyo",
        icon = Icons.Rounded.Draw,
    )

    data object PaceKeep : Screen(
        route = "pace_keep",
        label = "PACE / KEEP",
        icon = Icons.Rounded.Timer,
    )

    /** Deneme Sınavı Analizi & Okulizyon Köprüsü */
    data object ExamAnalytics : Screen(
        route = "exam_analytics",
        label = "Deneme",
        icon  = Icons.Default.AutoGraph,
    )

    /** Aralık–Ocak Yıllık Shark Özeti & Anonim Köpekbalığı İkizi */
    data object SharkWrapped : Screen(
        route = "shark_wrapped",
        label = "Özet",
        icon  = Icons.Rounded.AutoAwesome,
    )

    companion object {
        /** Ordered 4+1 Material 3 / Apple HIG bottom navigation bar: Masa, Plan, Shark (center), Stüdyo, Lig. */
        val bottomBarItems: List<Screen>
            get() = listOf(Focus, Dashboard, Shark, Notes, SharkLeague)
    }
}
