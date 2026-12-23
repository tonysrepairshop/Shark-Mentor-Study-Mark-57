package com.example.sharkmentor.core.league

import com.example.sharkmentor.ui.viewmodel.LeagueEntry
import com.example.sharkmentor.ui.viewmodel.SharkTier

/**
 * Pure-JVM deterministic rules for Shark League's Bell-Curve ("Çan Eğrisi") system:
 * - **Top 3 (`TOP_1`, `TOP_2`, `TOP_3`):** Protected podium, advance 1 league up + earn rank-based bonus Mentor Points (+150 / +100 / +60).
 * - **Middle Group (`SAFE`):** Advance 1 league up (no extra podium points) as long as they stay above the weakest bottom 3.
 * - **Weakest Bottom 3 (`RELEGATION_DROP` / `RELEGATION_REPEAT`):** Drop 1 league down (or repeat Camgöz if already at entry tier).
 *
 * Because cutoffs depend directly on the cohort's weekly effort inside the league,
 * when everyone studies harder the safe bell-curve cutoff automatically rises too.
 */
enum class LeagueRankZone {
    TOP_1,
    TOP_2,
    TOP_3,
    SAFE,
    RELEGATION_DROP,
    RELEGATION_REPEAT;

    val isTopThree: Boolean
        get() = this == TOP_1 || this == TOP_2 || this == TOP_3

    val isRelegationZone: Boolean
        get() = this == RELEGATION_DROP || this == RELEGATION_REPEAT

    val isMiddleAdvance: Boolean
        get() = this == SAFE

    val advancesLeague: Boolean
        get() = isTopThree || this == SAFE
}

data class LeagueBellCurveStats(
    val tier: SharkTier,
    val totalInTier: Int,
    val tierAverageSeconds: Long,
    val safeCutoffSeconds: Long,
    val highestDropSeconds: Long,
    val podiumCutoffSeconds: Long,
    val relegationStartRank: Int?,
    val myRank: Int = 0,
    val myZone: LeagueRankZone = LeagueRankZone.SAFE,
    val gapToSafetySeconds: Long = 0L,
    val marginAboveDropSeconds: Long = 0L,
    val gapToPodiumSeconds: Long = 0L
)

data class WeeklyLeagueSettlementOutcome(
    val previousTier: SharkTier,
    val nextTier: SharkTier,
    val rank: Int,
    val totalInTier: Int,
    val zone: LeagueRankZone,
    val outcomeCode: String,
    val bonusMentorPoints: Int
)

object SharkLeagueRules {
    const val TOP_HIGHLIGHT_COUNT = 3
    const val RELEGATION_BOTTOM_COUNT = 3

    const val TOP_1_BONUS_POINTS = 150
    const val TOP_2_BONUS_POINTS = 100
    const val TOP_3_BONUS_POINTS = 60

    /** Total number of Shark League tiers (Camgöz -> Megalodon). */
    val TOTAL_LEAGUES: Int = SharkTier.entries.size

    /** Ordered from highest prestige (Megalodon) to entry league (Camgöz). */
    val LADDER_HIGH_TO_LOW: List<SharkTier> = SharkTier.entries.reversed()

    fun lowerTier(tier: SharkTier): SharkTier? {
        val idx = tier.ordinal
        return if (idx > 0) SharkTier.entries[idx - 1] else null
    }

    fun higherTier(tier: SharkTier): SharkTier? {
        val idx = tier.ordinal
        return if (idx < SharkTier.entries.lastIndex) SharkTier.entries[idx + 1] else null
    }

    /**
     * Target tier when relegated from [tier]:
     * drops one level if a lower tier exists, otherwise repeats [SharkTier.CAMGOZ].
     */
    fun relegatedTargetTier(tier: SharkTier): SharkTier = lowerTier(tier) ?: SharkTier.CAMGOZ

    /**
     * Target tier when advancing from [tier]:
     * promotes one level up if a higher tier exists, otherwise defends [SharkTier.MEGALODON].
     */
    fun promotedTargetTier(tier: SharkTier): SharkTier = higherTier(tier) ?: SharkTier.MEGALODON

    /** Rank-based podium bonus Mentor Points for the Top 3 students in a league. */
    fun podiumBonusPointsForRank(rank: Int): Int = when (rank) {
        1 -> TOP_1_BONUS_POINTS
        2 -> TOP_2_BONUS_POINTS
        3 -> TOP_3_BONUS_POINTS
        else -> 0
    }

    fun podiumBonusPointsForZone(zone: LeagueRankZone): Int = when (zone) {
        LeagueRankZone.TOP_1 -> TOP_1_BONUS_POINTS
        LeagueRankZone.TOP_2 -> TOP_2_BONUS_POINTS
        LeagueRankZone.TOP_3 -> TOP_3_BONUS_POINTS
        else -> 0
    }

    fun weeklyRequirementLabel(tier: SharkTier): String = when (tier) {
        SharkTier.CAMGOZ -> "Giriş • Çan (Son 3 tekrar)"
        SharkTier.MAKO -> "Ref. 28+ sa • Çan (Son 3 düşer)"
        SharkTier.CEKICBAS -> "Ref. 49+ sa • Çan (Son 3 düşer)"
        SharkTier.KAPLAN -> "Ref. 70+ sa • Çan (Son 3 düşer)"
        SharkTier.BUYUK_BEYAZ -> "Ref. 84+ sa • Çan (Son 3 düşer)"
        SharkTier.MEGALODON -> "Zirve 105+ sa • Çan (Son 3 düşer)"
    }

    fun parseTierOrNull(raw: String?): SharkTier? {
        val clean = raw?.trim()?.uppercase().orEmpty()
        if (clean.isBlank()) return null
        return SharkTier.entries.firstOrNull { it.name == clean }
    }

    /**
     * Returns the 1-based rank where the Bottom-3 relegation zone begins for a league of size [totalInTier].
     *
     * Rules:
     * - Top 3 ([TOP_HIGHLIGHT_COUNT]) students are ALWAYS protected on the podium and never relegated.
     * - If `totalInTier <= 3`, returns `null` (no relegation zone).
     * - Otherwise returns `maxOf(4, totalInTier - 2)`, covering strictly the weakest bottom 3 students
     *   (or ranks `4..totalInTier` when `totalInTier` is 4 or 5).
     */
    fun relegationStartRank(totalInTier: Int): Int? {
        if (totalInTier <= TOP_HIGHLIGHT_COUNT) return null
        return maxOf(TOP_HIGHLIGHT_COUNT + 1, totalInTier - RELEGATION_BOTTOM_COUNT + 1)
    }

    fun resolveZoneForRank(rank: Int, totalInTier: Int, tier: SharkTier): LeagueRankZone {
        if (rank <= 0 || totalInTier <= 0) return LeagueRankZone.SAFE
        return when (rank) {
            1 -> LeagueRankZone.TOP_1
            2 -> LeagueRankZone.TOP_2
            3 -> LeagueRankZone.TOP_3
            else -> {
                val startRank = relegationStartRank(totalInTier)
                if (startRank != null && rank >= startRank) {
                    if (lowerTier(tier) != null) LeagueRankZone.RELEGATION_DROP
                    else LeagueRankZone.RELEGATION_REPEAT
                } else {
                    LeagueRankZone.SAFE
                }
            }
        }
    }

    /**
     * Mark 92: weeks the student never opened the app (no standing snapshot) are settled
     * deterministically: every fully missed week with ZERO focus drops one tier (Camgöz stays).
     * Weeks with focus but no rank info keep the tier unchanged. Returns final tier and drop count.
     */
    fun applyMissedWeeks(startTier: SharkTier, missedWeekSeconds: List<Long>): Pair<SharkTier, Int> {
        var tier = startTier
        var drops = 0
        for (secs in missedWeekSeconds) {
            if (secs <= 0L) {
                val lower = lowerTier(tier)
                if (lower != null) tier = lower
                drops++
            }
        }
        return tier to drops
    }

    /**
     * Evaluates end-of-week Bell-Curve settlement for a student at 1-based [rank] out of [totalInTier]
     * in [currentTier]:
     * - Top 1..3: promote 1 tier + earn +150 / +100 / +60 Mentor Points.
     * - Middle (`SAFE`): promote 1 tier only (+0 bonus points).
     * - Weakest Bottom 3: drop 1 tier (or repeat Camgöz).
     */
    fun evaluateWeeklySettlement(
        currentTier: SharkTier,
        rank: Int,
        totalInTier: Int,
        focusSecondsThatWeek: Long? = null
    ): WeeklyLeagueSettlementOutcome {
        // Mark 92 fix: a student with ZERO focus time that week is never "protected" by rank.
        // Without this, small tiers (<= 3 students: relegationStartRank == null) or stale/podium
        // snapshots let inactive students be promoted/kept instead of dropping.
        val inactive = focusSecondsThatWeek != null && focusSecondsThatWeek <= 0L
        val zone = if (inactive) {
            if (lowerTier(currentTier) != null) LeagueRankZone.RELEGATION_DROP else LeagueRankZone.RELEGATION_REPEAT
        } else {
            resolveZoneForRank(rank, totalInTier, currentTier)
        }
        val bonus = podiumBonusPointsForZone(zone)
        return when {
            zone.isTopThree -> WeeklyLeagueSettlementOutcome(
                previousTier = currentTier,
                nextTier = promotedTargetTier(currentTier),
                rank = rank,
                totalInTier = totalInTier,
                zone = zone,
                outcomeCode = "TOP_3",
                bonusMentorPoints = bonus
            )
            zone.isRelegationZone -> WeeklyLeagueSettlementOutcome(
                previousTier = currentTier,
                nextTier = relegatedTargetTier(currentTier),
                rank = rank,
                totalInTier = totalInTier,
                zone = zone,
                outcomeCode = if (zone == LeagueRankZone.RELEGATION_REPEAT) "REPEATED_CAMGOZ" else "RELEGATED",
                bonusMentorPoints = 0
            )
            else -> WeeklyLeagueSettlementOutcome(
                previousTier = currentTier,
                nextTier = promotedTargetTier(currentTier),
                rank = rank,
                totalInTier = totalInTier,
                zone = zone,
                outcomeCode = "PROMOTED",
                bonusMentorPoints = 0
            )
        }
    }

    /**
     * Computes live Bell-Curve ("Çan Eğrisi") statistics for a tier so every student sees
     * how the cohort's effort shifts the safe cutoff and podium bar dynamically.
     */
    fun computeBellCurveStats(
        tierEntries: List<LeagueEntry>,
        tier: SharkTier,
        myStudentId: String? = null
    ): LeagueBellCurveStats {
        val sorted = sortLeagueEntries(tierEntries)
        val total = sorted.size
        if (total == 0) {
            return LeagueBellCurveStats(
                tier = tier,
                totalInTier = 0,
                tierAverageSeconds = 0L,
                safeCutoffSeconds = 0L,
                highestDropSeconds = 0L,
                podiumCutoffSeconds = 0L,
                relegationStartRank = null
            )
        }
        val avgSecs = sorted.sumOf { it.effectiveLeagueSeconds } / total
        val relStart = relegationStartRank(total)
        val safeCutoffSecs = if (relStart != null && relStart >= 2) {
            sorted.getOrNull(relStart - 2)?.effectiveLeagueSeconds ?: 0L
        } else {
            sorted.last().effectiveLeagueSeconds
        }
        val highestDropSecs = if (relStart != null) {
            sorted.getOrNull(relStart - 1)?.effectiveLeagueSeconds ?: 0L
        } else {
            0L
        }
        val podiumCutoffSecs = sorted.getOrNull(minOf(TOP_HIGHLIGHT_COUNT - 1, total - 1))?.effectiveLeagueSeconds ?: 0L

        val myIdx = if (!myStudentId.isNullOrBlank()) {
            sorted.indexOfFirst { it.studentId == myStudentId || it.isCurrentUser }
        } else {
            sorted.indexOfFirst { it.isCurrentUser }
        }
        val myRank = if (myIdx >= 0) myIdx + 1 else 0
        val myZone = if (myRank > 0) resolveZoneForRank(myRank, total, tier) else LeagueRankZone.SAFE
        val mySecs = if (myIdx >= 0) sorted[myIdx].effectiveLeagueSeconds else 0L

        val gapToSafety = if (myZone.isRelegationZone && safeCutoffSecs >= mySecs) {
            (safeCutoffSecs - mySecs) + 60L
        } else {
            0L
        }
        val marginAboveDrop = if (!myZone.isRelegationZone && relStart != null) {
            (mySecs - highestDropSecs).coerceAtLeast(0L)
        } else {
            0L
        }
        val gapToPodium = if (myRank > TOP_HIGHLIGHT_COUNT && podiumCutoffSecs >= mySecs) {
            (podiumCutoffSecs - mySecs) + 60L
        } else {
            0L
        }

        return LeagueBellCurveStats(
            tier = tier,
            totalInTier = total,
            tierAverageSeconds = avgSecs,
            safeCutoffSeconds = safeCutoffSecs,
            highestDropSeconds = highestDropSecs,
            podiumCutoffSeconds = podiumCutoffSecs,
            relegationStartRank = relStart,
            myRank = myRank,
            myZone = myZone,
            gapToSafetySeconds = gapToSafety,
            marginAboveDropSeconds = marginAboveDrop,
            gapToPodiumSeconds = gapToPodium
        )
    }

    /**
     * Resolves the student's active league tier taking into account both weekly focus progress
     * ([earnedTier]) and any weekly Bell-Curve settlement placement ([assignedTier]) for [currentWeekKey].
     */
    fun resolveEffectiveTier(
        earnedTier: SharkTier,
        assignedTier: SharkTier?,
        relegationWeekKey: String?,
        currentWeekKey: String,
        lastWeekOutcome: String? = null
    ): SharkTier {
        if (assignedTier == null || relegationWeekKey.isNullOrBlank() || relegationWeekKey != currentWeekKey) {
            return earnedTier
        }
        return if (
            lastWeekOutcome.equals("RELEGATED", ignoreCase = true) ||
            lastWeekOutcome.equals("REPEATED_CAMGOZ", ignoreCase = true)
        ) {
            assignedTier
        } else {
            // PROMOTED, TOP_3, or SAFE keeps at least the bell-curve settled tier and allows climbing higher
            if (earnedTier.ordinal >= assignedTier.ordinal) earnedTier else assignedTier
        }
    }

    fun sortLeagueEntries(entries: List<LeagueEntry>): List<LeagueEntry> {
        return entries.sortedWith(
            compareByDescending<LeagueEntry> { it.effectiveLeagueSeconds }
                .thenByDescending { it.weeklyFocusSeconds }
                .thenByDescending { it.mentorPoints }
                .thenBy { it.studentId }
        )
    }

    fun groupEntriesByTier(entries: List<LeagueEntry>): Map<SharkTier, List<LeagueEntry>> {
        val grouped = entries.groupBy { it.tier }
        return buildMap {
            for (tier in SharkTier.entries) {
                put(tier, sortLeagueEntries(grouped[tier].orEmpty()))
            }
        }
    }

    fun formatDurationShort(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val mins = (safe % 3600L) / 60L
        return if (hours > 0L) "${hours}s ${mins}dk" else "${mins}dk"
    }

    fun relegationBannerText(tier: SharkTier?, safeCutoffSeconds: Long = 0L): String {
        val cutoffSuffix = if (safeCutoffSeconds > 0L) " • Güvenli Çan: ${formatDurationShort(safeCutoffSeconds)}" else ""
        if (tier == null) {
            return "ÇAN EĞRİSİ DÜŞME HATTI (Son 3) — Alt lige düşer$cutoffSuffix"
        }
        val lower = lowerTier(tier)
        return if (lower != null) {
            "DÜŞME HATTI (Son 3) — ${lower.label} ligine düşer$cutoffSuffix"
        } else {
            "TEKRAR HATTI (Son 3) — ${tier.label} ligini tekrar eder$cutoffSuffix"
        }
    }
}
