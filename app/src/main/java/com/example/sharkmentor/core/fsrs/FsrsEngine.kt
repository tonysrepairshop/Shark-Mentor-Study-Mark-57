package com.example.sharkmentor.core.fsrs

import com.example.sharkmentor.data.local.entity.ErrorQuestionEntity

enum class FsrsRating(val value: Int) {
    AGAIN(1), // Total recall lapse: reset to 10-minute immediate relearning & back to 1-3-7 start
    HARD(2),  // Recalled with effort: hold current 1-3-7 rung (min 1 day)
    GOOD(3),  // Standard active recall: advance deterministically along 1 -> 3 -> 7 -> 14 -> 30 days
    EASY(4)   // Instant effortless recall: leap ahead one rung (min 3 days)
}

/**
 * Deterministic 1-3-7 -> 14 -> 30 Day Spaced Repetition Engine for SharkMentor Error Bank.
 *
 * Schedule ladder:
 * - Step 0 (New / Relearning) -> GOOD = **1 gün**, EASY = **3 gün**
 * - Step 1 (1. Gün tamamlandı) -> GOOD = **3 gün**, EASY = **7 gün**
 * - Step 2 (3. Gün tamamlandı) -> GOOD = **7 gün**, EASY = **14 gün**
 * - Step 3 (7. Gün tamamlandı) -> GOOD = **14 gün**, EASY = **30 gün**
 * - Step 4+ (Usta)            -> GOOD = **30 gün**, EASY = **30 gün**
 * - AGAIN at any step         -> resets to Step 0 (`state = 3`, due in 10 minutes, `lapses + 1`).
 */
object FsrsEngine {

    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val TEN_MINUTES_MS = 10L * 60L * 1000L

    /** Canonical 1-3-7 -> 14 -> 30 day review ladder. */
    val LADDER_DAYS: List<Int> = listOf(1, 3, 7, 14, 30)

    fun currentLadderIndex(entity: ErrorQuestionEntity): Int {
        if (entity.state == 0 || entity.state == 3 || entity.reps <= 0) return -1
        val days = entity.stability
        return when {
            days < 2.0 -> 0   // Currently at 1-day rung
            days < 5.0 -> 1   // Currently at 3-day rung
            days < 11.0 -> 2  // Currently at 7-day rung
            days < 22.0 -> 3  // Currently at 14-day rung
            else -> 4         // Mastered (30-day rung)
        }
    }

    fun stageLabelFor(entity: ErrorQuestionEntity): String = when {
        entity.state == 0 -> "Yeni • 1-3-7"
        entity.state == 3 -> "Tekrar (10dk)"
        entity.stability < 2.0 -> "1. Gün Aşaması"
        entity.stability < 5.0 -> "3. Gün Aşaması"
        entity.stability < 11.0 -> "7. Gün Aşaması"
        entity.stability < 22.0 -> "14. Gün Aşaması"
        else -> "Usta (30g)"
    }

    fun isDueNow(entity: ErrorQuestionEntity, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return entity.state == 0 || entity.dueDateMillis <= nowMillis
    }

    fun calculateNextReview(
        entity: ErrorQuestionEntity,
        rating: FsrsRating,
        reviewTimeMillis: Long = System.currentTimeMillis()
    ): ErrorQuestionEntity {
        val currentIdx = currentLadderIndex(entity)
        val nextDays: Double
        val lapses: Int
        val difficulty: Double
        val state: Int
        val intervalMillis: Long

        when (rating) {
            FsrsRating.AGAIN -> {
                lapses = entity.lapses + 1
                nextDays = 0.0
                difficulty = (entity.difficulty + 0.8).coerceAtMost(10.0)
                state = 3 // Relearning
                intervalMillis = TEN_MINUTES_MS
            }
            FsrsRating.HARD -> {
                lapses = entity.lapses
                val targetIdx = currentIdx.coerceAtLeast(0)
                nextDays = LADDER_DAYS[targetIdx].toDouble()
                difficulty = (entity.difficulty + 0.25).coerceAtMost(10.0)
                state = 2 // Review
                intervalMillis = LADDER_DAYS[targetIdx] * DAY_MS
            }
            FsrsRating.GOOD -> {
                lapses = entity.lapses
                val nextIdx = (currentIdx + 1).coerceIn(0, LADDER_DAYS.lastIndex)
                nextDays = LADDER_DAYS[nextIdx].toDouble()
                difficulty = entity.difficulty
                state = 2 // Review
                intervalMillis = LADDER_DAYS[nextIdx] * DAY_MS
            }
            FsrsRating.EASY -> {
                lapses = entity.lapses
                val nextIdx = (currentIdx + 2).coerceIn(1, LADDER_DAYS.lastIndex)
                nextDays = LADDER_DAYS[nextIdx].toDouble()
                difficulty = (entity.difficulty - 0.5).coerceAtLeast(1.0)
                state = 2 // Review
                intervalMillis = LADDER_DAYS[nextIdx] * DAY_MS
            }
        }

        return entity.copy(
            reps = entity.reps + 1,
            lapses = lapses,
            stability = nextDays,
            difficulty = difficulty,
            state = state,
            lastReviewMillis = reviewTimeMillis,
            dueDateMillis = reviewTimeMillis + intervalMillis
        )
    }
}
