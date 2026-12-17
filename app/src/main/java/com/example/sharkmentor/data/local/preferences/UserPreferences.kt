package com.example.sharkmentor.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UserPreferences private constructor(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _studentNameFlow = MutableStateFlow(prefs.getString(KEY_STUDENT_NAME, null))
    val studentNameFlow: StateFlow<String?> = _studentNameFlow.asStateFlow()

    private val _studentGradeFlow = MutableStateFlow(prefs.getString(KEY_STUDENT_GRADE, null))
    val studentGradeFlow: StateFlow<String?> = _studentGradeFlow.asStateFlow()

    private val _studentTargetExamFlow = MutableStateFlow(prefs.getString(KEY_STUDENT_TARGET_EXAM, null))
    val studentTargetExamFlow: StateFlow<String?> = _studentTargetExamFlow.asStateFlow()

    private val _isProDashboardModeFlow = MutableStateFlow(prefs.getBoolean(KEY_PRO_DASHBOARD_MODE, false))
    val isProDashboardModeFlow: StateFlow<Boolean> = _isProDashboardModeFlow.asStateFlow()

    private val _dailyGoalMinutesFlow = MutableStateFlow(prefs.getInt(KEY_DAILY_GOAL_MINUTES, 180))
    val dailyGoalMinutesFlow: StateFlow<Int> = _dailyGoalMinutesFlow.asStateFlow()

    // ── Mark 92 Experience Toggles (all toggleable in Settings except timer sync animations) ──
    private val _showHourlyNextActivityFlow = MutableStateFlow(prefs.getBoolean(KEY_SHOW_HOURLY_NEXT_ACTIVITY, true))
    val showHourlyNextActivityFlow: StateFlow<Boolean> = _showHourlyNextActivityFlow.asStateFlow()

    private val _showLiveClockFlow = MutableStateFlow(prefs.getBoolean(KEY_SHOW_LIVE_CLOCK, true))
    val showLiveClockFlow: StateFlow<Boolean> = _showLiveClockFlow.asStateFlow()

    private val _showFocusQuarterNudgesFlow = MutableStateFlow(prefs.getBoolean(KEY_SHOW_FOCUS_QUARTER_NUDGES, true))
    val showFocusQuarterNudgesFlow: StateFlow<Boolean> = _showFocusQuarterNudgesFlow.asStateFlow()

    private val _showBreakInterestSuggestionsFlow = MutableStateFlow(prefs.getBoolean(KEY_SHOW_BREAK_INTEREST_SUGGESTIONS, true))
    val showBreakInterestSuggestionsFlow: StateFlow<Boolean> = _showBreakInterestSuggestionsFlow.asStateFlow()

    private val _showDailyBulletinFlow = MutableStateFlow(prefs.getBoolean(KEY_SHOW_DAILY_BULLETIN, true))
    val showDailyBulletinFlow: StateFlow<Boolean> = _showDailyBulletinFlow.asStateFlow()

    private val _autoFullscreenOnFocusFlow = MutableStateFlow(prefs.getBoolean(KEY_AUTO_FULLSCREEN_ON_FOCUS, true))
    val autoFullscreenOnFocusFlow: StateFlow<Boolean> = _autoFullscreenOnFocusFlow.asStateFlow()

    private val prefsChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
        when (key) {
            KEY_STUDENT_NAME -> _studentNameFlow.value = shared.getString(KEY_STUDENT_NAME, null)
            KEY_STUDENT_GRADE -> _studentGradeFlow.value = shared.getString(KEY_STUDENT_GRADE, null)
            KEY_STUDENT_TARGET_EXAM -> _studentTargetExamFlow.value = shared.getString(KEY_STUDENT_TARGET_EXAM, null)
            KEY_PRO_DASHBOARD_MODE -> _isProDashboardModeFlow.value = shared.getBoolean(KEY_PRO_DASHBOARD_MODE, false)
            KEY_DAILY_GOAL_MINUTES -> _dailyGoalMinutesFlow.value = shared.getInt(KEY_DAILY_GOAL_MINUTES, 180)
            KEY_SHOW_HOURLY_NEXT_ACTIVITY -> _showHourlyNextActivityFlow.value = shared.getBoolean(KEY_SHOW_HOURLY_NEXT_ACTIVITY, true)
            KEY_SHOW_LIVE_CLOCK -> _showLiveClockFlow.value = shared.getBoolean(KEY_SHOW_LIVE_CLOCK, true)
            KEY_SHOW_FOCUS_QUARTER_NUDGES -> _showFocusQuarterNudgesFlow.value = shared.getBoolean(KEY_SHOW_FOCUS_QUARTER_NUDGES, true)
            KEY_SHOW_BREAK_INTEREST_SUGGESTIONS -> _showBreakInterestSuggestionsFlow.value = shared.getBoolean(KEY_SHOW_BREAK_INTEREST_SUGGESTIONS, true)
            KEY_SHOW_DAILY_BULLETIN -> _showDailyBulletinFlow.value = shared.getBoolean(KEY_SHOW_DAILY_BULLETIN, true)
            KEY_AUTO_FULLSCREEN_ON_FOCUS -> _autoFullscreenOnFocusFlow.value = shared.getBoolean(KEY_AUTO_FULLSCREEN_ON_FOCUS, true)
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(prefsChangeListener)
    }

    var isOnboarded: Boolean
        get() = prefs.getBoolean(KEY_IS_ONBOARDED, false)
        private set(value) = prefs.edit().putBoolean(KEY_IS_ONBOARDED, value).apply()

    var studentName: String?
        get() = prefs.getString(KEY_STUDENT_NAME, null)
        private set(value) {
            prefs.edit().putString(KEY_STUDENT_NAME, value).apply()
            _studentNameFlow.value = value
        }

    var studentGrade: String?
        get() = prefs.getString(KEY_STUDENT_GRADE, null)
        private set(value) {
            prefs.edit().putString(KEY_STUDENT_GRADE, value).apply()
            _studentGradeFlow.value = value
        }

    var studentTargetExam: String?
        get() = prefs.getString(KEY_STUDENT_TARGET_EXAM, null)
        set(value) {
            prefs.edit().putString(KEY_STUDENT_TARGET_EXAM, value).apply()
            _studentTargetExamFlow.value = value
        }

    var institutionId: String?
        get() = prefs.getString(KEY_INSTITUTION_ID, null)
        private set(value) = prefs.edit().putString(KEY_INSTITUTION_ID, value).apply()

    var isIndividual: Boolean
        get() = prefs.getBoolean(KEY_IS_INDIVIDUAL, true)
        private set(value) = prefs.edit().putBoolean(KEY_IS_INDIVIDUAL, value).apply()

    var blockedApps: Set<String>
        get() = prefs.getStringSet(KEY_BLOCKED_APPS, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_BLOCKED_APPS, value).apply()

    var countdownTargetDateMillis: Long
        get() = prefs.getLong(KEY_COUNTDOWN_TARGET_DATE, 0L)
        set(value) = prefs.edit().putLong(KEY_COUNTDOWN_TARGET_DATE, value).apply()

    var countdownExamTitle: String?
        get() = prefs.getString(KEY_COUNTDOWN_EXAM_TITLE, null)
        set(value) = prefs.edit().putString(KEY_COUNTDOWN_EXAM_TITLE, value).apply()

    var countdownUpdatedAt: Long
        get() = prefs.getLong(KEY_COUNTDOWN_UPDATED_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_COUNTDOWN_UPDATED_AT, value).apply()

    /** Mark 89: false = clean Basit Mod landing on Masa; true = 14-widget Pro Study OS Panel. */
    var isProDashboardMode: Boolean
        get() = prefs.getBoolean(KEY_PRO_DASHBOARD_MODE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_PRO_DASHBOARD_MODE, value).apply()
            _isProDashboardModeFlow.value = value
        }

    /** Mark 89: 60-second smart onboarding completion flag. */
    var hasCompletedQuickSetup: Boolean
        get() = prefs.getBoolean(KEY_QUICK_SETUP_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_QUICK_SETUP_DONE, value).apply()

    /** Mark 89: Student daily study goal in minutes (default 180 = 3h). */
    var dailyGoalMinutes: Int
        get() = prefs.getInt(KEY_DAILY_GOAL_MINUTES, 180)
        set(value) {
            val clamped = value.coerceIn(30, 840)
            prefs.edit().putInt(KEY_DAILY_GOAL_MINUTES, clamped).apply()
            _dailyGoalMinutesFlow.value = clamped
        }

    /** Mark 89: Primary focus subject picked during 60s quick setup. */
    var primaryFocusSubject: String
        get() = prefs.getString(KEY_PRIMARY_FOCUS_SUBJECT, "Matematik") ?: "Matematik"
        set(value) = prefs.edit().putString(KEY_PRIMARY_FOCUS_SUBJECT, value.trim().ifBlank { "Matematik" }).apply()

    /** Mark 91: Last selected focus timer mode (STOPWATCH / BLOCK_90 / POMODORO) restored on launch. */
    var lastFocusTimerMode: String
        get() = prefs.getString(KEY_LAST_FOCUS_TIMER_MODE, "STOPWATCH") ?: "STOPWATCH"
        set(value) {
            val clean = value.trim().uppercase()
            if (clean == "STOPWATCH" || clean == "BLOCK_90" || clean == "POMODORO") {
                prefs.edit().putString(KEY_LAST_FOCUS_TIMER_MODE, clean).apply()
            }
        }

    /** Mark 92: Show single upcoming hourly task text at top-left during active focus. */
    var showHourlyNextActivity: Boolean
        get() = prefs.getBoolean(KEY_SHOW_HOURLY_NEXT_ACTIVITY, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_HOURLY_NEXT_ACTIVITY, value).apply()
            _showHourlyNextActivityFlow.value = value
        }

    /** Mark 92: Show subtle borderless HH:mm live clock on the left during active focus. */
    var showLiveClock: Boolean
        get() = prefs.getBoolean(KEY_SHOW_LIVE_CLOCK, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_LIVE_CLOCK, value).apply()
            _showLiveClockFlow.value = value
        }

    /** Mark 92: Show 4-quarter progress dots & remaining-time motivational phrases in Pomodoro/Deep Focus. */
    var showFocusQuarterNudges: Boolean
        get() = prefs.getBoolean(KEY_SHOW_FOCUS_QUARTER_NUDGES, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_FOCUS_QUARTER_NUDGES, value).apply()
            _showFocusQuarterNudgesFlow.value = value
        }

    /** Mark 92: Show AI-powered interest-based suggestion card when tapping Break. */
    var showBreakInterestSuggestions: Boolean
        get() = prefs.getBoolean(KEY_SHOW_BREAK_INTEREST_SUGGESTIONS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_BREAK_INTEREST_SUGGESTIONS, value).apply()
            _showBreakInterestSuggestionsFlow.value = value
        }

    /** Mark 92: Show once-daily Daily Bulletin card on first app open each day. */
    var showDailyBulletin: Boolean
        get() = prefs.getBoolean(KEY_SHOW_DAILY_BULLETIN, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_DAILY_BULLETIN, value).apply()
            _showDailyBulletinFlow.value = value
        }

    /** Mark 92: Enter immersive fullscreen mode (hiding system bars + Dynamic Island) when focus starts. */
    var autoFullscreenOnFocus: Boolean
        get() = prefs.getBoolean(KEY_AUTO_FULLSCREEN_ON_FOCUS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_FULLSCREEN_ON_FOCUS, value).apply()
            _autoFullscreenOnFocusFlow.value = value
        }

    /** Mark 92: yyyy-MM-dd date string of the last Daily Bulletin shown. */
    var lastDailyBulletinDate: String
        get() = prefs.getString(KEY_LAST_DAILY_BULLETIN_DATE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_DAILY_BULLETIN_DATE, value.trim()).apply()

    fun updateStudentName(name: String?) {
        val clean = name?.trim()?.takeIf { it.isNotBlank() }
        if (clean == studentName) return
        studentName = clean
    }

    fun updateStudentGrade(grade: String?) {
        val clean = grade?.trim()?.takeIf { it.isNotBlank() }
        if (clean == studentGrade) return
        studentGrade = clean
    }

    fun updateStudentTargetExam(exam: String?) {
        val clean = exam?.trim()?.takeIf { it.isNotBlank() }
        if (clean == studentTargetExam) return
        studentTargetExam = clean
    }

    fun updateProfileDetails(
        name: String? = null,
        grade: String? = null,
        targetExam: String? = null
    ) {
        val editor = prefs.edit()
        var changed = false
        name?.trim()?.takeIf { it.isNotBlank() }?.let { clean ->
            if (clean != _studentNameFlow.value) {
                editor.putString(KEY_STUDENT_NAME, clean)
                _studentNameFlow.value = clean
                changed = true
            }
        }
        grade?.trim()?.takeIf { it.isNotBlank() }?.let { clean ->
            if (clean != _studentGradeFlow.value) {
                editor.putString(KEY_STUDENT_GRADE, clean)
                _studentGradeFlow.value = clean
                changed = true
            }
        }
        targetExam?.trim()?.takeIf { it.isNotBlank() }?.let { clean ->
            if (clean != _studentTargetExamFlow.value) {
                editor.putString(KEY_STUDENT_TARGET_EXAM, clean)
                _studentTargetExamFlow.value = clean
                changed = true
            }
        }
        if (changed) editor.apply()
    }

    fun clearSessionProfile() {
        prefs.edit()
            .remove(KEY_STUDENT_NAME)
            .remove(KEY_STUDENT_GRADE)
            .remove(KEY_STUDENT_TARGET_EXAM)
            .remove(KEY_INSTITUTION_ID)
            .putBoolean(KEY_IS_INDIVIDUAL, true)
            .apply()
        _studentNameFlow.value = null
        _studentGradeFlow.value = null
        _studentTargetExamFlow.value = null
    }

    fun completeOnboardingAsIndividual(name: String) {
        studentName = name
        isIndividual = true
        institutionId = null
        isOnboarded = true
    }

    fun completeOnboardingWithInstitution(name: String, code: String) {
        studentName = name
        isIndividual = false
        institutionId = code
        isOnboarded = true
    }

    var friendCode: String?
        get() = prefs.getString(KEY_FRIEND_CODE, null)
        set(value) = prefs.edit().putString(KEY_FRIEND_CODE, value).apply()

    var joinedGroupCodes: Set<String>
        get() = prefs.getStringSet(KEY_JOINED_GROUP_CODES, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_JOINED_GROUP_CODES, value).apply()

    var addedFriendIds: Set<String>
        get() = prefs.getStringSet(KEY_ADDED_FRIEND_IDS, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_ADDED_FRIEND_IDS, value).apply()

    fun getOrCreateFriendCode(uidHint: String? = null): String {
        val existing = friendCode
        if (!existing.isNullOrBlank() && existing.startsWith("SHK-") && existing.length == 8) {
            return existing
        }
        val alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
        val seedSource = if (!uidHint.isNullOrBlank() && uidHint != "student_default") {
            uidHint.hashCode().toLong() xor System.nanoTime()
        } else {
            System.currentTimeMillis() xor System.nanoTime()
        }
        var v = kotlin.math.abs(seedSource)
        val sb = StringBuilder("SHK-")
        repeat(4) { idx ->
            val charIdx = ((v + idx * 17) % alphabet.length).toInt()
            sb.append(alphabet[charIdx])
            v /= alphabet.length.coerceAtLeast(2)
            if (v == 0L) v = kotlin.math.abs(System.nanoTime() + idx * 31)
        }
        val generated = sb.toString()
        friendCode = generated
        return generated
    }

    fun getLastNudgeMillis(targetStudentId: String): Long {
        if (targetStudentId.isBlank()) return 0L
        return prefs.getLong("${KEY_NUDGE_PREFIX}${targetStudentId}", 0L)
    }

    fun recordNudgeSent(targetStudentId: String, timestampMillis: Long = System.currentTimeMillis()) {
        if (targetStudentId.isBlank()) return
        prefs.edit().putLong("${KEY_NUDGE_PREFIX}${targetStudentId}", timestampMillis).apply()
    }

    companion object {
        private const val PREFS_NAME = "user_preferences"
        private const val KEY_IS_ONBOARDED = "is_onboarded"
        private const val KEY_STUDENT_NAME = "student_name"
        private const val KEY_STUDENT_GRADE = "student_grade"
        private const val KEY_STUDENT_TARGET_EXAM = "student_target_exam"
        private const val KEY_INSTITUTION_ID = "institution_id"
        private const val KEY_IS_INDIVIDUAL = "is_individual"
        private const val KEY_BLOCKED_APPS = "blocked_apps"
        private const val KEY_COUNTDOWN_TARGET_DATE = "countdown_target_date"
        private const val KEY_COUNTDOWN_EXAM_TITLE = "countdown_exam_title"
        private const val KEY_PRO_DASHBOARD_MODE = "mark89_pro_dashboard_mode"
        private const val KEY_QUICK_SETUP_DONE = "mark89_quick_setup_done"
        private const val KEY_DAILY_GOAL_MINUTES = "mark89_daily_goal_minutes"
        private const val KEY_PRIMARY_FOCUS_SUBJECT = "mark89_primary_focus_subject"
        private const val KEY_LAST_FOCUS_TIMER_MODE = "mark91_last_focus_timer_mode"
        private const val KEY_SHOW_HOURLY_NEXT_ACTIVITY = "mark92_show_hourly_next_activity"
        private const val KEY_SHOW_LIVE_CLOCK = "mark92_show_live_clock"
        private const val KEY_SHOW_FOCUS_QUARTER_NUDGES = "mark92_show_focus_quarter_nudges"
        private const val KEY_SHOW_BREAK_INTEREST_SUGGESTIONS = "mark92_show_break_interest_suggestions"
        private const val KEY_SHOW_DAILY_BULLETIN = "mark92_show_daily_bulletin"
        private const val KEY_AUTO_FULLSCREEN_ON_FOCUS = "mark92_auto_fullscreen_on_focus"
        private const val KEY_LAST_DAILY_BULLETIN_DATE = "mark92_last_daily_bulletin_date"
        private const val KEY_COUNTDOWN_UPDATED_AT = "countdown_updated_at"
        private const val KEY_FRIEND_CODE = "shark_friend_code"
        private const val KEY_JOINED_GROUP_CODES = "shark_joined_group_codes"
        private const val KEY_ADDED_FRIEND_IDS = "shark_added_friend_ids"
        private const val KEY_NUDGE_PREFIX = "shark_nudge_last_ms_"

        @Volatile
        private var INSTANCE: UserPreferences? = null

        fun getInstance(context: Context): UserPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
