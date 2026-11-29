package com.example.sharkmentor.ui.navigation

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Lightweight in-memory intent buses for clean cross-tab navigation without
 * stacking duplicate pages on top of another tab's back stack.
 */
object PendingPlansModuleBus {
    /** Target [com.example.sharkmentor.ui.screens.NavModule] name ("PLANS", "GOALS_ROUTE", "TOPIC_MASTERY", "LIBRARY"). */
    val pendingModuleName = MutableStateFlow<String?>(null)

    fun request(moduleName: String) {
        pendingModuleName.value = moduleName
    }

    fun consume(): String? {
        val current = pendingModuleName.value
        pendingModuleName.value = null
        return current
    }
}

object PendingFocusModeBus {
    /** When true, HomeScreen (Masa) switches straight to Koçluk Yolu (DuolingoCoachingPathView). */
    val openCoachingPathRequested = MutableStateFlow(false)

    fun requestCoachingPath() {
        openCoachingPathRequested.value = true
    }

    fun consumeCoachingPath(): Boolean {
        val flag = openCoachingPathRequested.value
        openCoachingPathRequested.value = false
        return flag
    }
}

object PendingStudioTabBus {
    /** Target NotesLibraryTab name ("NOTES", "PDFS", "CARDS", "ERRORS"). */
    val pendingTabName = MutableStateFlow<String?>(null)

    fun request(tabName: String) {
        pendingTabName.value = tabName
    }

    fun consume(): String? {
        val current = pendingTabName.value
        pendingTabName.value = null
        return current
    }
}

/**
 * Pure-JVM route classification & smart tab mapping so cross-tab jumps (e.g. Dashboard -> Kütüphane,
 * Dashboard -> Koçluk Yol Haritası, Shark AI -> Planlar) always land cleanly on the target bottom-bar tab
 * instead of pushing on top of the caller's tab stack.
 */
data class ResolvedNavigationTarget(
    val route: String,
    val isPrimaryTab: Boolean,
    val plansModuleName: String? = null,
    val studioTabName: String? = null,
    val openCoachingPath: Boolean = false
)

object SmartNavigationResolver {
    const val ROUTE_COACHING_ROADMAP = "coaching_roadmap"
    const val ROUTE_PLANS_LIBRARY = "resources"
    const val ROUTE_PLANS_TARGETS = "plans_targets"
    const val ROUTE_STUDIO_DISCOVER = "studio_discover"

    private val primaryTabRoutes: Set<String>
        get() = Screen.bottomBarItems.map { it.route }.toSet()

    fun resolve(rawRoute: String): ResolvedNavigationTarget {
        val clean = rawRoute.trim()
        return when (clean) {
            ROUTE_PLANS_LIBRARY -> ResolvedNavigationTarget(
                route = Screen.Dashboard.route,
                isPrimaryTab = true,
                plansModuleName = "LIBRARY"
            )
            ROUTE_PLANS_TARGETS -> ResolvedNavigationTarget(
                route = Screen.Dashboard.route,
                isPrimaryTab = true,
                plansModuleName = "GOALS_ROUTE"
            )
            ROUTE_COACHING_ROADMAP -> ResolvedNavigationTarget(
                route = Screen.Focus.route,
                isPrimaryTab = true,
                openCoachingPath = true
            )
            ROUTE_STUDIO_DISCOVER -> ResolvedNavigationTarget(
                route = Screen.Notes.route,
                isPrimaryTab = true,
                studioTabName = "DISCOVER"
            )
            Screen.ErrorBank.route -> ResolvedNavigationTarget(
                route = Screen.Notes.route,
                isPrimaryTab = true,
                studioTabName = "ERRORS"
            )
            Screen.Dashboard.route -> ResolvedNavigationTarget(
                route = Screen.Dashboard.route,
                isPrimaryTab = true,
                plansModuleName = "PLANS"
            )
            else -> ResolvedNavigationTarget(
                route = clean,
                isPrimaryTab = clean in primaryTabRoutes
            )
        }
    }
}
