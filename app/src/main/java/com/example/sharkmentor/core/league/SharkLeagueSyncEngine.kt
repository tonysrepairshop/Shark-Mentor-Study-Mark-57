package com.example.sharkmentor.core.league

import android.content.Context
import android.util.Log
import com.example.sharkmentor.core.badges.SharkBadgeCatalog
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.timer.FocusSessionRecorder
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.util.AvatarHelper
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.example.sharkmentor.data.repository.StreakRepository
import com.example.sharkmentor.service.sync.SyncWorker
import com.example.sharkmentor.ui.viewmodel.GLOBAL_LEAGUE_BUCKET
import com.example.sharkmentor.ui.viewmodel.LeagueEntry
import com.example.sharkmentor.ui.viewmodel.MAX_WEEKLY_BONUS_SECONDS
import com.example.sharkmentor.ui.viewmodel.SharkTier
import com.example.sharkmentor.ui.viewmodel.toTier
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class LocalWeeklyLeagueStats(
    val weeklyFocusSeconds: Long,
    val streakDays: Int
)

/**
 * Mark 85 Authoritative Timer → Shark League Cloud Sync Engine.
 *
 * Root-cause fix for timer sessions not appearing on Shark League:
 * Previously, `FocusSessionRecorder` and `SyncWorker` only wrote raw session documents to
 * `students/{uid}/sessions` and `totalFocusSeconds` — they NEVER updated
 * `institutions/GLOBAL_INDIVIDUAL/weeklyLeague/{uid}` or `students/{uid}.weeklyFocusSeconds` / `streakDays`.
 * That meant any student studying via the Dashboard Live Timer widget (or SyncWorker) without opening
 * `SharkLeagueScreen` — or hitting SharkLeagueViewModel's 3-min/5-min stale caches — never synced their
 * study hours or streak to friends on Shark League.
 *
 * This engine runs automatically after every session pause checkpoint, 60-min cloud checkpoint,
 * session finalization, external tool recording, and SyncWorker session batch.
 */
object SharkLeagueSyncEngine {

    private const val TAG = "SharkLeagueSyncEngine"
    private const val PREFS_NAME = "shark_league_sync_engine_prefs"
    private const val KEY_LAST_SEEN_WEEK = "last_seen_week_key"
    private const val KEY_LAST_WEEK_TIER = "last_week_tier"
    private const val KEY_LAST_WEEK_RANK = "last_week_rank"
    private const val KEY_LAST_WEEK_TOTAL = "last_week_total"
    private const val KEY_LAST_WEEK_SECONDS = "last_week_focus_seconds"
    private const val KEY_LAST_SETTLED_WEEK = "last_settled_week_key"
    private const val KEY_LAST_SETTLED_OUTCOME = "last_settled_outcome"
    private const val KEY_LAST_SETTLED_TIER = "last_settled_tier"
    private const val KEY_LAST_SETTLED_FROM_TIER = "last_settled_from_tier"
    private const val KEY_LAST_SETTLED_BONUS_POINTS = "last_settled_bonus_points"

    private const val PUSH_DEBOUNCE_MS = 10_000L
    private const val FIRESTORE_OP_TIMEOUT_MS = 10_000L
    private const val MIN_DAILY_STREAK_SECONDS = 600L // 10 minutes cumulative in a calendar day
    internal const val PAUSE_PUSH_MIN_DELTA_SECONDS = 300L // 5 min delta before pushing on pause
    private const val REMOTE_PEEK_CACHE_TTL_MS = 30L * 60L * 1000L // 30 minutes

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pushMutex = Mutex()

    /** Monotonic mutation timestamp incremented whenever local focus Room rows change. */
    private val lastMutationMillisAtomic = AtomicLong(0L)
    private val _localMutationFlow = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val localMutationFlow: kotlinx.coroutines.flow.StateFlow<Long> = _localMutationFlow
    private val lastPushCompletedAtAtomic = AtomicLong(0L)
    private val lastPushedWeeklySecondsAtomic = AtomicLong(-1L)
    private val lastPushedIsStudyingAtomic = java.util.concurrent.atomic.AtomicBoolean(false)

    private data class RemoteLeaguePeekCache(
        val uid: String,
        val weekKey: String,
        val fetchedAtMs: Long,
        val weeklyFocusSeconds: Long,
        val completedWeeklyFocusSeconds: Long,
        val streakDays: Int,
        val bonusSeconds: Long,
        val mentorPoints: Int,
        val assignedTier: SharkTier?,
        val relegationWeekKey: String?,
        val lastWeekOutcome: String?,
        val displayName: String?
    )

    @Volatile
    private var remotePeekCache: RemoteLeaguePeekCache? = null

    val lastLocalMutationMillis: Long
        get() = lastMutationMillisAtomic.get()

    fun markLocalFocusMutation() {
        val now = com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis()
        lastMutationMillisAtomic.set(now)
        _localMutationFlow.value = now
    }

    /**
     * Pure-JVM streak calculator that sums **all** study sessions per calendar day
     * (`completedAt` -> `yyyy-MM-dd`) so multiple shorter sessions totalling >= 10 minutes
     * count cleanly toward the student's active streak.
     */
    internal fun computeDailySummedStreakDays(
        sessionTimestampsAndDurations: List<Pair<Long, Long>>,
        nowMillis: Long = com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis()
    ): Int {
        if (sessionTimestampsAndDurations.isEmpty()) return 0
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val totalsByDay = HashMap<String, Long>()
        for ((completedAt, durationSec) in sessionTimestampsAndDurations) {
            if (completedAt <= 0L || durationSec <= 0L) continue
            val dayKey = dateFmt.format(Date(completedAt))
            totalsByDay[dayKey] = (totalsByDay[dayKey] ?: 0L) + durationSec
        }
        val activeDays = totalsByDay.filterValues { it >= MIN_DAILY_STREAK_SECONDS }.keys
        if (activeDays.isEmpty()) return 0

        var streak = 0
        val dayMs = 24L * 3600L * 1000L
        for (offset in 0..30) {
            val dayKey = dateFmt.format(Date(nowMillis - offset * dayMs))
            if (activeDays.contains(dayKey)) {
                streak++
            } else if (offset == 0) {
                // Today may not have reached 10 min yet; allow streak from yesterday to continue
                continue
            } else {
                break
            }
        }
        return streak
    }

    /**
     * Returns epoch-millis for Monday 00:00:00.000 of the current ISO calendar week in [zoneId].
     * Replaces the 168-hour rolling window so accumulated weekly hours never drop mid-week.
     */
    fun currentIsoWeekStartMillis(
        nowMillis: Long = com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis(),
        zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault()
    ): Long {
        val mondayDate = java.time.Instant.ofEpochMilli(nowMillis)
            .atZone(zoneId)
            .toLocalDate()
            .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        return mondayDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    /**
     * Total focus seconds of the previous full ISO week (Mon 00:00 → this Mon 00:00), offline-first
     * from Room. Shown as a small "Geçen hafta" hint since the weekly counter resets every Monday.
     */
    fun computeLastWeekFocusSeconds(context: Context): Long {
        return try {
            val roomDb = SharkMentorDatabase.getDatabase(context.applicationContext)
            val thisWeekStart = currentIsoWeekStartMillis()
            val prevWeekStart = currentIsoWeekStartMillis(thisWeekStart - 1L)
            roomDb.sessionDao().getSessionsSince(prevWeekStart)
                .filter { it.completedAt < thisWeekStart }
                .sumOf { it.durationSeconds.coerceAtLeast(0L) }
        } catch (e: Throwable) {
            Log.w(TAG, "computeLastWeekFocusSeconds warning: ${e.message}")
            0L
        }
    }

    fun computeAuthoritativeLocalWeeklyStats(
        context: Context,
        excludeActiveSessionUuid: String? = null
    ): LocalWeeklyLeagueStats {
        return try {
            val appCtx = context.applicationContext
            val roomDb = SharkMentorDatabase.getDatabase(appCtx)
            val now = com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis()
            val weekStart = currentIsoWeekStartMillis(now)
            val sessions = roomDb.sessionDao().getSessionsSince(weekStart)
            val weeklySeconds = sessions
                .filter { excludeActiveSessionUuid.isNullOrBlank() || it.cloudId != excludeActiveSessionUuid }
                .sumOf { it.durationSeconds.coerceAtLeast(0L) }

            val allRecent = roomDb.sessionDao().getSessionsSince(now - 30L * 24L * 3600L * 1000L)
            val roomStreak = computeDailySummedStreakDays(
                sessionTimestampsAndDurations = allRecent.map { it.completedAt to it.durationSeconds },
                nowMillis = now
            )
            val waterStreak = runCatching {
                StreakRepository(appCtx).streakState.value.streakCount
            }.getOrDefault(0)

            LocalWeeklyLeagueStats(
                weeklyFocusSeconds = weeklySeconds,
                streakDays = maxOf(roomStreak, waterStreak)
            )
        } catch (e: Throwable) {
            Log.w(TAG, "computeAuthoritativeLocalWeeklyStats warning: ${e.message}")
            LocalWeeklyLeagueStats(0L, 0)
        }
    }

    /**
     * Fire-and-forget wrapper safe to invoke from FocusSessionRecorder, FocusTimerService, or UI.
     */
    fun pushWeeklyLeagueSnapshotAsync(
        context: Context,
        isStudyingNow: Boolean = false,
        activeSubject: String? = null,
        force: Boolean = false,
        minDeltaSeconds: Long = 0L
    ) {
        val appCtx = context.applicationContext
        syncScope.launch {
            pushWeeklyLeagueSnapshot(
                context = appCtx,
                isStudyingNow = isStudyingNow,
                activeSubject = activeSubject,
                force = force,
                minDeltaSeconds = minDeltaSeconds
            )
        }
    }

    /**
     * Immediately computes the student's current 7-day focus seconds, streak, bonus seconds,
     * and effective league tier, and upserts them independently to:
     * 1. `institutions/GLOBAL_INDIVIDUAL/weeklyLeague/{uid}`
     * 2. `institutions/{branchCode}/weeklyLeague/{uid}` (if enrolled in an institution)
     * 3. `students/{uid}` summary mirror fields
     */
    suspend fun pushWeeklyLeagueSnapshot(
        context: Context,
        isStudyingNow: Boolean = false,
        activeSubject: String? = null,
        force: Boolean = false,
        minDeltaSeconds: Long = 0L
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val nowMs = com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis()
        if (!force && (nowMs - lastPushCompletedAtAtomic.get()) < PUSH_DEBOUNCE_MS) {
            return@withContext true
        }

        pushMutex.withLock {
            val uid = GoogleServicesHelper.getCurrentUser(context = appCtx)?.uid
            if (uid.isNullOrBlank() || uid == "local_student" || uid == "student_default") {
                return@withLock false
            }
            val database = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return@withLock false
            val userPrefs = UserPreferences.getInstance(appCtx)
            val currentWeekKey = SharkBadgeCatalog.currentIsoWeekKey()

            val timerState = FocusTimerService.timerStateFlow.value
            val isLiveActive = timerState.timerPhase == TimerPhase.FOCUSING ||
                (timerState.timerPhase == TimerPhase.PAUSED && timerState.currentMode != TimerMode.BREAK)
            val activeUuid = if (isLiveActive) FocusSessionRecorder.getActiveSessionId() else null
            val liveExtraSecs = if (isLiveActive) {
                (FocusSessionRecorder.getActiveSegmentElapsedMillis(timerState.timeElapsedMillis) / 1000L)
                    .coerceAtLeast(0L)
            } else 0L

            val localStats = computeAuthoritativeLocalWeeklyStats(
                context = appCtx,
                excludeActiveSessionUuid = activeUuid
            )
            val localTotalWeeklySecs = localStats.weeklyFocusSeconds + liveExtraSecs

            val prevPushedSecs = lastPushedWeeklySecondsAtomic.get()
            val studyingStateChanged = lastPushedIsStudyingAtomic.get() != isStudyingNow
            if (!force &&
                !studyingStateChanged &&
                minDeltaSeconds > 0L &&
                prevPushedSecs >= 0L &&
                (localTotalWeeklySecs - prevPushedSecs) < minDeltaSeconds
            ) {
                return@withLock true
            }

            // Quota guard: reuse in-memory 30-min remote peek cache instead of burning 1 read per push
            val weekStartMs = currentIsoWeekStartMillis(nowMs)
            val cachedPeek = remotePeekCache?.takeIf {
                it.uid == uid && it.weekKey == currentWeekKey && (nowMs - it.fetchedAtMs) < REMOTE_PEEK_CACHE_TTL_MS
            }
            val resolvedPeek = cachedPeek ?: run {
                val snap = runCatching {
                    withTimeoutOrNull(5_000L) {
                        database.collection("institutions").document(GLOBAL_LEAGUE_BUCKET)
                            .collection("weeklyLeague").document(uid)
                            .get()
                            .await()
                    }
                }.getOrNull()
                val docWeekKey = snap?.getString("weeklyBonusWeekKey")
                val docUpdatedAt = snap?.getLong("updatedAtMillis") ?: 0L
                val remoteWeekly = SharkLeagueTimeSyncHelper.resolveWeekScopedFocusSeconds(
                    docWeekKey = docWeekKey,
                    currentWeekKey = currentWeekKey,
                    rawSeconds = snap?.getLong("weeklyFocusSeconds") ?: 0L,
                    updatedAtMillis = docUpdatedAt,
                    currentWeekStartMillis = weekStartMs
                )
                val remoteCompleted = SharkLeagueTimeSyncHelper.resolveWeekScopedFocusSeconds(
                    docWeekKey = docWeekKey,
                    currentWeekKey = currentWeekKey,
                    rawSeconds = snap?.getLong("completedWeeklyFocusSeconds") ?: 0L,
                    updatedAtMillis = docUpdatedAt,
                    currentWeekStartMillis = weekStartMs
                )
                RemoteLeaguePeekCache(
                    uid = uid,
                    weekKey = currentWeekKey,
                    fetchedAtMs = com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis(),
                    weeklyFocusSeconds = remoteWeekly,
                    completedWeeklyFocusSeconds = remoteCompleted,
                    streakDays = (snap?.getLong("streakDays")?.toInt() ?: 0).coerceAtLeast(0),
                    bonusSeconds = SharkBadgeCatalog.parseWeeklyBonusForWeek(snap?.get("weeklyBonusByWeek"), currentWeekKey).coerceAtLeast(0L),
                    mentorPoints = (snap?.getLong("mentorPoints")?.toInt() ?: 0).coerceAtLeast(0),
                    assignedTier = SharkLeagueRules.parseTierOrNull(snap?.getString("assignedLeagueTier")),
                    relegationWeekKey = snap?.getString("relegationWeekKey")?.takeIf { it.isNotBlank() },
                    lastWeekOutcome = snap?.getString("lastWeekOutcome")?.takeIf { it.isNotBlank() },
                    displayName = snap?.getString("displayName")?.takeIf { it.isNotBlank() }
                ).also { remotePeekCache = it }
            }

            val reconciled = SharkLeagueTimeSyncHelper.reconcileWeeklyFocusSeconds(
                localCompletedSeconds = localStats.weeklyFocusSeconds,
                cloudSessionsSeconds = 0L,
                remoteCompletedSeconds = resolvedPeek.completedWeeklyFocusSeconds,
                remoteTotalWeeklySeconds = resolvedPeek.weeklyFocusSeconds,
                liveSegmentElapsedSeconds = liveExtraSecs
            )
            val authoritativeCompletedSecs = reconciled.completedBaseSeconds
            val authoritativeWeeklySecs = reconciled.totalWeeklySeconds
            val authoritativeStreak = maxOf(localStats.streakDays, resolvedPeek.streakDays)

            val localBonusSecs = SharkBadgeCatalog.getWeeklyBonusSeconds(appCtx, currentWeekKey).coerceAtLeast(0L)
            val mergedBonusSecs = maxOf(localBonusSecs, resolvedPeek.bonusSeconds)
            val cappedBonusSecs = minOf(mergedBonusSecs, MAX_WEEKLY_BONUS_SECONDS)
            val effectiveSeconds = authoritativeWeeklySecs + cappedBonusSecs
            val dailyAverageMinutes = ((authoritativeWeeklySecs / 60L) / 7L).toInt()

            val settledPrefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val assignedTier = resolvedPeek.assignedTier
                ?: SharkLeagueRules.parseTierOrNull(settledPrefs.getString(KEY_LAST_SETTLED_TIER, null))
            val relegationWeekKey = resolvedPeek.relegationWeekKey
                ?: settledPrefs.getString(KEY_LAST_SETTLED_WEEK, null)
            val lastWeekOutcome = resolvedPeek.lastWeekOutcome
                ?: settledPrefs.getString(KEY_LAST_SETTLED_OUTCOME, null)

            val resolvedTier = SharkLeagueRules.resolveEffectiveTier(
                earnedTier = effectiveSeconds.toTier(),
                assignedTier = assignedTier,
                relegationWeekKey = relegationWeekKey,
                currentWeekKey = currentWeekKey,
                lastWeekOutcome = lastWeekOutcome
            )

            val displayName = SyncWorker.sanitizeTurkishText(
                userPrefs.studentName?.takeIf { it.isNotBlank() }
                    ?: resolvedPeek.displayName
                    ?: GoogleServicesHelper.getCurrentUser(context = appCtx)?.displayName
                    ?: "Öğrenci"
            ).ifBlank { "Öğrenci" }

            val friendCode = userPrefs.getOrCreateFriendCode(uid)
            val branchCode = userPrefs.institutionId
                ?.takeIf { it.isNotBlank() && it != "INDIVIDUAL" && it != GLOBAL_LEAGUE_BUCKET }
                ?: ""
            val mentorPoints = maxOf(
                SharkBadgeCatalog.getMentorPoints(appCtx),
                resolvedPeek.mentorPoints
            )
            val showcaseBadges = SharkBadgeCatalog.getShowcaseBadgeIds(appCtx)
            val badgeProgress = SharkBadgeCatalog.getBadgeProgressCounts(appCtx)
            val avatarBase64 = AvatarHelper.getSavedAvatarBase64(appCtx)
            val avatarPresetId = if (avatarBase64.isNotBlank()) "" else AvatarHelper.getSavedAvatarPresetId(appCtx)
            val cleanSubject = CoachingEngine.formatCleanLeagueSubject(activeSubject.orEmpty())

            val leaguePayload = hashMapOf<String, Any>(
                "studentId" to uid,
                "displayName" to displayName,
                "friendCode" to friendCode,
                "weeklyFocusSeconds" to authoritativeWeeklySecs,
                "completedWeeklyFocusSeconds" to authoritativeCompletedSecs,
                "weeklyBonusSeconds" to cappedBonusSecs,
                "weeklyBonusWeekKey" to currentWeekKey,
                "weeklyBonusByWeek" to mapOf(currentWeekKey to mergedBonusSecs),
                "effectiveLeagueSeconds" to effectiveSeconds,
                "dailyAverageMinutes" to dailyAverageMinutes,
                "streakDays" to authoritativeStreak,
                "tier" to resolvedTier.name,
                "isStudying" to isStudyingNow,
                "activeSubject" to cleanSubject,
                "avatarBase64" to avatarBase64,
                "avatarPresetId" to avatarPresetId,
                "mentorPoints" to mentorPoints,
                "showcaseBadges" to showcaseBadges,
                "badgeProgress" to badgeProgress,
                "lastSessionAt" to FieldValue.serverTimestamp(),
                "updatedAtMillis" to com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis()
            )

            val studentSummaryPayload = hashMapOf<String, Any>(
                "id" to uid,
                "friendCode" to friendCode,
                "weeklyFocusSeconds" to authoritativeWeeklySecs,
                "completedWeeklyFocusSeconds" to authoritativeCompletedSecs,
                "weeklyBonusSeconds" to cappedBonusSecs,
                "weeklyBonusWeekKey" to currentWeekKey,
                "weeklyBonusByWeek" to mapOf(currentWeekKey to mergedBonusSecs),
                "effectiveLeagueSeconds" to effectiveSeconds,
                "streakDays" to authoritativeStreak,
                "streakCount" to authoritativeStreak,
                "mentorPoints" to mentorPoints,
                "updatedAtMillis" to com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis(),
                "lastActiveAt" to FieldValue.serverTimestamp()
            )

            var globalSuccess = false
            coroutineScope {
                val globalJob = async {
                    runCatching {
                        withTimeoutOrNull(FIRESTORE_OP_TIMEOUT_MS) {
                            database.collection("institutions").document(GLOBAL_LEAGUE_BUCKET)
                                .collection("weeklyLeague").document(uid)
                                .set(leaguePayload, SetOptions.merge())
                                .await()
                            true
                        } ?: false
                    }.onFailure {
                        Log.w(TAG, "GLOBAL_INDIVIDUAL weeklyLeague write failed: ${it.message}")
                    }.getOrDefault(false)
                }

                val branchJob = if (branchCode.isNotBlank()) {
                    async {
                        runCatching {
                            withTimeoutOrNull(FIRESTORE_OP_TIMEOUT_MS) {
                                database.collection("institutions").document(branchCode)
                                    .collection("weeklyLeague").document(uid)
                                    .set(leaguePayload, SetOptions.merge())
                                    .await()
                                true
                            } ?: false
                        }.onFailure {
                            Log.w(TAG, "Institution weeklyLeague write failed ($branchCode): ${it.message}")
                        }.getOrDefault(false)
                    }
                } else null

                val studentJob = async {
                    runCatching {
                        withTimeoutOrNull(FIRESTORE_OP_TIMEOUT_MS) {
                            database.collection("students").document(uid)
                                .set(studentSummaryPayload, SetOptions.merge())
                                .await()
                            true
                        } ?: false
                    }.onFailure {
                        Log.w(TAG, "students/$uid weekly summary write failed: ${it.message}")
                    }.getOrDefault(false)
                }

                globalSuccess = globalJob.await()
                branchJob?.await()
                studentJob.await()
            }

            if (globalSuccess) {
                lastPushCompletedAtAtomic.set(com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis())
                lastPushedWeeklySecondsAtomic.set(authoritativeWeeklySecs)
                lastPushedIsStudyingAtomic.set(isStudyingNow)
                remotePeekCache = resolvedPeek.copy(
                    fetchedAtMs = com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis(),
                    weeklyFocusSeconds = authoritativeWeeklySecs,
                    completedWeeklyFocusSeconds = authoritativeCompletedSecs,
                    streakDays = authoritativeStreak,
                    bonusSeconds = mergedBonusSecs,
                    mentorPoints = mentorPoints,
                    displayName = displayName
                )
                Log.i(
                    TAG,
                    "Synced Shark League snapshot: uid=$uid, weeklySec=$authoritativeWeeklySecs, streak=$authoritativeStreak, tier=${resolvedTier.name}"
                )
            }
            globalSuccess
        }
    }

    /**
     * Records the student's live position during the active ISO week so when the ISO week rolls over,
     * [settlePreviousWeekIfRolledOver] can deterministically apply the Bell-Curve outcome:
     * - Top 1/2/3 -> promote 1 tier + award +150 / +100 / +60 Mentor Points (idempotent per week)
     * - Middle (`SAFE`) -> promote 1 tier (+0 bonus points)
     * - Weakest Bottom 3 -> drop 1 tier (or repeat Camgöz)
     */
    fun recordCurrentWeekStandingSnapshot(
        context: Context,
        currentWeekKey: String,
        myTier: SharkTier,
        myTierRank: Int,
        myTierTotal: Int,
        myWeeklyFocusSeconds: Long = 0L
    ) {
        if (currentWeekKey.isBlank() || myTierRank <= 0 || myTierTotal <= 0) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_LAST_SEEN_WEEK, currentWeekKey)
            .putString(KEY_LAST_WEEK_TIER, myTier.name)
            .putInt(KEY_LAST_WEEK_RANK, myTierRank)
            .putInt(KEY_LAST_WEEK_TOTAL, myTierTotal)
            .putLong(KEY_LAST_WEEK_SECONDS, myWeeklyFocusSeconds.coerceAtLeast(0L))
            .apply()
    }

    /**
     * Applies weekly Bell-Curve settlement ONCE when transitioning into a new ISO week,
     * awarding Top-3 rank Mentor Points and persisting the settled tier to Firestore.
     */
    suspend fun settlePreviousWeekIfRolledOver(
        context: Context,
        uid: String,
        currentWeekKey: String,
        branchCode: String = ""
    ): WeeklyLeagueSettlementOutcome? = withContext(Dispatchers.IO) {
        if (uid.isBlank() || uid == "local_student" || uid == "student_default") return@withContext null
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeenWeek = prefs.getString(KEY_LAST_SEEN_WEEK, null)
        val alreadySettledWeek = prefs.getString(KEY_LAST_SETTLED_WEEK, null)

        // Only settle when we have a recorded prior week that differs from currentWeekKey and isn't already settled
        if (lastSeenWeek.isNullOrBlank() || lastSeenWeek == currentWeekKey || alreadySettledWeek == currentWeekKey) {
            return@withContext null
        }

        val prevTier = SharkLeagueRules.parseTierOrNull(prefs.getString(KEY_LAST_WEEK_TIER, null))
            ?: SharkLeagueRules.parseTierOrNull(prefs.getString(KEY_LAST_SETTLED_TIER, null))
            ?: return@withContext null
        val prevRank = prefs.getInt(KEY_LAST_WEEK_RANK, 0)
        val prevTotal = prefs.getInt(KEY_LAST_WEEK_TOTAL, 0)

        // Week starts from the last-seen (snapshot) week up to the week that just ended (ascending).
        val zone = java.time.ZoneId.systemDefault()
        var cursor = java.time.Instant.ofEpochMilli(currentIsoWeekStartMillis()).atZone(zone).toLocalDate()
        val weekStarts = ArrayList<Long>()
        var foundLastSeen = false
        for (i in 1..52) {
            cursor = cursor.minusWeeks(1)
            val st = cursor.atStartOfDay(zone).toInstant().toEpochMilli()
            weekStarts.add(0, st)
            if (SharkBadgeCatalog.currentIsoWeekKey(st + 12L * 3600_000L) == lastSeenWeek) {
                foundLastSeen = true
                break
            }
        }
        if (!foundLastSeen) {
            val keep = weekStarts.takeLast(1)
            weekStarts.clear(); weekStarts.addAll(keep)
        }
        val boundaries = weekStarts + currentIsoWeekStartMillis()

        // Authoritative own focus seconds per week from Room (offline-first)
        val roomSessions = runCatching {
            SharkMentorDatabase.getDatabase(appCtx).sessionDao().getSessionsSince(weekStarts.first())
        }.getOrDefault(emptyList())
        val weekSecs = weekStarts.indices.map { idx ->
            roomSessions.filter { it.completedAt >= boundaries[idx] && it.completedAt < boundaries[idx + 1] }
                .sumOf { it.durationSeconds.coerceAtLeast(0L) }
        }.toMutableList()

        // Snapshot seconds are only valid for the snapshot week; cloud doc (other devices) only for
        // the week that just ended.
        val previousWeekKey = SharkBadgeCatalog.currentIsoWeekKey(currentIsoWeekStartMillis() - 1L)
        if (foundLastSeen) {
            weekSecs[0] = maxOf(weekSecs[0], prefs.getLong(KEY_LAST_WEEK_SECONDS, 0L))
        }
        val lastIdx = weekSecs.lastIndex
        if (weekSecs[lastIdx] <= 0L) {
            val cloudSecs = withTimeoutOrNull(6_000L) {
                runCatching {
                    GoogleServicesHelper.getFirebaseFirestore(appCtx)
                        ?.collection("students")?.document(uid)?.get()?.await()
                }.getOrNull()
            }?.let { doc ->
                if (doc.getString("weeklyBonusWeekKey") == previousWeekKey) {
                    (doc.getLong("weeklyFocusSeconds") ?: 0L).coerceAtLeast(0L)
                } else 0L
            } ?: 0L
            weekSecs[lastIdx] = maxOf(weekSecs[lastIdx], cloudSecs)
        }

        // Settle the snapshot week by rank (+ inactivity rule); later fully-missed weeks by inactivity only.
        val hasRank = prevRank > 0 && prevTotal > 0
        val firstWeekSecs = weekSecs[0]
        val baseOutcome: WeeklyLeagueSettlementOutcome? = when {
            hasRank || firstWeekSecs <= 0L -> SharkLeagueRules.evaluateWeeklySettlement(
                currentTier = prevTier,
                rank = if (hasRank) prevRank else 1,
                totalInTier = if (hasRank) prevTotal else 1,
                focusSecondsThatWeek = firstWeekSecs
            )
            else -> null
        }
        val tierAfterFirst = baseOutcome?.nextTier ?: prevTier
        val (finalTier, extraDrops) = SharkLeagueRules.applyMissedWeeks(
            tierAfterFirst,
            weekSecs.drop(1)
        )
        if (baseOutcome == null && extraDrops == 0) return@withContext null
        val outcome = (baseOutcome ?: WeeklyLeagueSettlementOutcome(
            previousTier = prevTier, nextTier = prevTier, rank = 0, totalInTier = 0,
            zone = LeagueRankZone.SAFE, outcomeCode = "SAFE", bonusMentorPoints = 0
        )).let { base ->
            if (extraDrops > 0) {
                base.copy(
                    nextTier = finalTier,
                    outcomeCode = if (finalTier == prevTier && SharkLeagueRules.lowerTier(prevTier) == null) {
                        "REPEATED_CAMGOZ"
                    } else "RELEGATED",
                    bonusMentorPoints = if (base.zone.isTopThree) base.bonusMentorPoints else 0
                )
            } else base
        }

        // Idempotently award Top-3 podium Mentor Points once per settled ISO week
        if (outcome.bonusMentorPoints > 0) {
            SharkBadgeCatalog.addMentorPoints(appCtx, outcome.bonusMentorPoints)
        }

        prefs.edit()
            .putString(KEY_LAST_SETTLED_WEEK, currentWeekKey)
            .putString(KEY_LAST_SETTLED_OUTCOME, outcome.outcomeCode)
            .putString(KEY_LAST_SETTLED_TIER, outcome.nextTier.name)
            .putString(KEY_LAST_SETTLED_FROM_TIER, outcome.previousTier.name)
            .putInt(KEY_LAST_SETTLED_BONUS_POINTS, outcome.bonusMentorPoints)
            .apply()

        val database = GoogleServicesHelper.getFirebaseFirestore(appCtx)
        if (database != null) {
            val settlementFields = hashMapOf<String, Any>(
                "assignedLeagueTier" to outcome.nextTier.name,
                "relegationWeekKey" to currentWeekKey,
                "lastWeekOutcome" to outcome.outcomeCode,
                "relegatedFromTier" to outcome.previousTier.name,
                "lastWeekRank" to outcome.rank,
                "lastWeekBonusPoints" to outcome.bonusMentorPoints,
                "mentorPoints" to SharkBadgeCatalog.getMentorPoints(appCtx),
                "updatedAtMillis" to com.example.sharkmentor.core.time.ServerTimeAuthority.nowMillis()
            )
            runCatching {
                database.collection("students").document(uid)
                    .set(settlementFields, SetOptions.merge())
                    .await()
            }
            runCatching {
                database.collection("institutions").document(GLOBAL_LEAGUE_BUCKET)
                    .collection("weeklyLeague").document(uid)
                    .set(settlementFields, SetOptions.merge())
                    .await()
            }
            if (branchCode.isNotBlank() && branchCode != GLOBAL_LEAGUE_BUCKET) {
                runCatching {
                    database.collection("institutions").document(branchCode)
                        .collection("weeklyLeague").document(uid)
                        .set(settlementFields, SetOptions.merge())
                        .await()
                }
            }
        }
        outcome
    }

    fun getLastSettledBonusPointsForWeek(context: Context, currentWeekKey: String): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return if (prefs.getString(KEY_LAST_SETTLED_WEEK, null) == currentWeekKey) {
            prefs.getInt(KEY_LAST_SETTLED_BONUS_POINTS, 0)
        } else {
            0
        }
    }
}
