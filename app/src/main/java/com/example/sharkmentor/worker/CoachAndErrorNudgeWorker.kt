package com.example.sharkmentor.worker

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.sharkmentor.MainActivity
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.core.fsrs.FsrsEngine
import com.example.sharkmentor.core.notification.SharkNotificationEngine
import com.example.sharkmentor.core.util.AppIconManager
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.domain.engine.DailyFocusEngine
import com.example.sharkmentor.ui.navigation.SmartNavigationResolver
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

data class NudgeNotificationSpec(
    val slotKey: String,
    val title: String,
    val body: String,
    val targetRoute: String,
    val channelId: String,
    val notificationId: Int
)

/**
 * Pure JVM-testable persistent reminder decision policy for:
 * 1. Error Bank 1-3-7 SRS reminders (always active whenever due questions exist).
 * 2. AI Coach persistent nudges — STRICTLY gated behind [comprehensiveSupportEnabled] == true
 *    so students who turned off Coaching Path are NEVER disturbed!
 */
object CoachAndErrorNudgePolicy {

    const val NOTIFICATION_ID_ERROR_BANK = 2101
    const val NOTIFICATION_ID_AI_COACH = 2102

    fun evaluateErrorBankNudge(
        hourOfDay: Int,
        dueCount: Int,
        topDueSubject: String?,
        topDueTopic: String?
    ): NudgeNotificationSpec? {
        if (dueCount <= 0) return null
        val slot = when (hourOfDay) {
            in 10..12 -> "err_morning"
            in 15..17 -> "err_afternoon"
            in 19..21 -> "err_evening"
            else -> return null
        }
        val focusLabel = buildString {
            if (!topDueSubject.isNullOrBlank()) append(topDueSubject.trim())
            if (!topDueTopic.isNullOrBlank()) {
                if (isNotEmpty()) append(" • ")
                append(topDueTopic.trim())
            }
        }
        val title = when (slot) {
            "err_morning" -> "1-3-7 Tekrar Vakti: $dueCount Hata Sorusu Bekliyor"
            "err_afternoon" -> "Unutma Eğrisi İşliyor! $dueCount Soru Tekrarda"
            else -> "Günü Kapatmadan $dueCount Hata Sorusunu Pekiştir"
        }
        val body = if (focusLabel.isNotBlank()) {
            "$focusLabel başta olmak üzere $dueCount soru 1-3-7 döngüsünde seni bekliyor. 5 dakikada tazele!"
        } else {
            "$dueCount hata sorusunun 1-3-7 tekrar zamanı geldi. Hemen hızlı antrenmana geç!"
        }
        return NudgeNotificationSpec(
            slotKey = slot,
            title = title,
            body = body,
            targetRoute = "error_bank",
            channelId = SharkNotificationEngine.CHANNEL_ERROR_BANK_SRS,
            notificationId = NOTIFICATION_ID_ERROR_BANK
        )
    }

    /**
     * Strictly returns `null` whenever [comprehensiveSupportEnabled] is `false`.
     */
    fun evaluateAiCoachNudge(
        comprehensiveSupportEnabled: Boolean,
        hourOfDay: Int,
        todayFocusMinutes: Int,
        todayTargetMinutes: Int,
        unfinishedTasksToday: Int,
        nextTaskTitle: String?
    ): NudgeNotificationSpec? {
        if (!comprehensiveSupportEnabled) return null
        val safeTarget = todayTargetMinutes.coerceAtLeast(30)
        val remainingMinutes = (safeTarget - todayFocusMinutes).coerceAtLeast(0)
        val nextTaskClean = nextTaskTitle?.trim().orEmpty()

        return when (hourOfDay) {
            in 9..11 -> {
                if (todayFocusMinutes >= 20) return null
                val body = if (nextTaskClean.isNotBlank()) {
                    "Bugünkü ilk hedefin hazır: $nextTaskClean. Masaya oturup ilk bloğu hemen başlat!"
                } else {
                    "Koçun seni bekliyor! Günlük ${CoachingEngine.formatMinutesShort(safeTarget)} hedefin için ilk odak bloğuna başla."
                }
                NudgeNotificationSpec(
                    slotKey = "coach_morning",
                    title = "AI Koç: Güne Güçlü Başla",
                    body = body,
                    targetRoute = SmartNavigationResolver.ROUTE_COACHING_ROADMAP,
                    channelId = SharkNotificationEngine.CHANNEL_AI_COACH_NUDGE,
                    notificationId = NOTIFICATION_ID_AI_COACH
                )
            }
            in 14..16 -> {
                val threshold = (safeTarget * 0.45f).toInt().coerceAtLeast(25)
                if (todayFocusMinutes >= threshold && unfinishedTasksToday == 0) return null
                val body = buildString {
                    append("Gün ortası koç kontrolü: Şu ana kadar ${CoachingEngine.formatMinutesShort(todayFocusMinutes)} çalıştın.")
                    if (unfinishedTasksToday > 0 && nextTaskClean.isNotBlank()) {
                        append(" Sırada $nextTaskClean var ($unfinishedTasksToday blok kaldı).")
                    } else if (remainingMinutes > 0) {
                        append(" Hedefe ${CoachingEngine.formatMinutesShort(remainingMinutes)} kaldı — tempoyu bırakma!")
                    }
                }
                NudgeNotificationSpec(
                    slotKey = "coach_midday",
                    title = "AI Koç: Tempoyu Bırakmıyoruz",
                    body = body,
                    targetRoute = SmartNavigationResolver.ROUTE_COACHING_ROADMAP,
                    channelId = SharkNotificationEngine.CHANNEL_AI_COACH_NUDGE,
                    notificationId = NOTIFICATION_ID_AI_COACH
                )
            }
            in 19..21 -> {
                val threshold = (safeTarget * 0.85f).toInt().coerceAtLeast(30)
                if (todayFocusMinutes >= threshold && unfinishedTasksToday == 0) return null
                val body = if (remainingMinutes > 0) {
                    "Günlük hedefine ${CoachingEngine.formatMinutesShort(remainingMinutes)} kaldı" +
                        (if (unfinishedTasksToday > 0) " ve $unfinishedTasksToday plan görevin bekliyor" else "") +
                        ". Koçun burada — son bir odak bloğuyla günü kapat!"
                } else {
                    "Bugünkü $unfinishedTasksToday kalan görevini tamamlayıp Koçluk Yolunda bir adım daha öne geç!"
                }
                NudgeNotificationSpec(
                    slotKey = "coach_evening",
                    title = "AI Koç: Hedefi Tamamlamadan Kapatma",
                    body = body,
                    targetRoute = SmartNavigationResolver.ROUTE_COACHING_ROADMAP,
                    channelId = SharkNotificationEngine.CHANNEL_AI_COACH_NUDGE,
                    notificationId = NOTIFICATION_ID_AI_COACH
                )
            }
            else -> null
        }
    }
}

/**
 * Periodic background worker driving:
 * - Persistent 1-3-7 Error Bank reminders whenever questions become due.
 * - Persistent AI Coach accountability nudges ONLY when `CoachingEngine.comprehensiveSupportEnabled == true`.
 */
class CoachAndErrorNudgeWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val appCtx = context.applicationContext
        SharkNotificationEngine.init(appCtx)
        CoachingEngine.ensureInitialized(appCtx)

        val nowMs = System.currentTimeMillis()
        val nowLocal = LocalDateTime.now()
        val hour = nowLocal.hour
        val todayStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val notifPrefs = appCtx.getSharedPreferences(NOTIF_PREFS, Context.MODE_PRIVATE)
        val db = SharkMentorDatabase.getDatabase(appCtx)

        // 1. Error Bank 1-3-7 Persistent Reminders
        runCatching {
            val allErrors = db.errorQuestionDao().getAllQuestionsDirect()
            val dueErrors = allErrors.filter { FsrsEngine.isDueNow(it, nowMs) }
            if (dueErrors.isNotEmpty()) {
                val topDue = dueErrors.minByOrNull { it.dueDateMillis }
                val spec = CoachAndErrorNudgePolicy.evaluateErrorBankNudge(
                    hourOfDay = hour,
                    dueCount = dueErrors.size,
                    topDueSubject = topDue?.subject,
                    topDueTopic = topDue?.aiTopic?.takeIf { it.isNotBlank() } ?: topDue?.topic
                )
                if (spec != null) {
                    dispatchIfNotSentToday(appCtx, notifPrefs, todayStr, spec)
                }
            }
        }.onFailure { e ->
            Log.w(TAG, "Error bank nudge check failed: ${e.message}")
        }

        // 2. AI Coach Persistent Nudges (STRICTLY gated by comprehensiveSupportEnabled)
        runCatching {
            val coachingEnabled = CoachingEngine.comprehensiveSupportEnabled.value
            if (coachingEnabled) {
                val bounds = DailyFocusEngine.getTodayTimeBounds()
                val sessions = db.sessionDao().getAllSessionsRaw()
                val todayMins = sessions
                    .filter { it.completedAt in bounds.first..bounds.second }
                    .sumOf { (it.durationSeconds / 60L).toInt() }
                val targetMins = CoachingEngine.getTodayTargetMinutes(CoachingEngine.targetContext.value)
                val todayDayIdx = LocalDate.now().dayOfWeek.value - 1
                val allTasks = runCatching {
                    db.studyPlanDao().observeAllTasks().firstOrNull().orEmpty()
                }.getOrDefault(emptyList())
                val todayUnfinished = allTasks.filter { it.dayIndex == todayDayIdx && !it.isCompleted }
                val nextTask = todayUnfinished.firstOrNull()
                val nextLabel = nextTask?.let {
                    buildString {
                        append(it.subject.ifBlank { "Etüt" })
                        if (it.topic.isNotBlank()) append(" • ${it.topic}")
                    }
                }
                val spec = CoachAndErrorNudgePolicy.evaluateAiCoachNudge(
                    comprehensiveSupportEnabled = true,
                    hourOfDay = hour,
                    todayFocusMinutes = todayMins,
                    todayTargetMinutes = targetMins,
                    unfinishedTasksToday = todayUnfinished.size,
                    nextTaskTitle = nextLabel
                )
                if (spec != null) {
                    dispatchIfNotSentToday(appCtx, notifPrefs, todayStr, spec)
                }
            }
        }.onFailure { e ->
            Log.w(TAG, "AI coach nudge check failed: ${e.message}")
        }

        return Result.success()
    }

    private fun dispatchIfNotSentToday(
        appCtx: Context,
        prefs: android.content.SharedPreferences,
        todayStr: String,
        spec: NudgeNotificationSpec
    ) {
        val sentKey = "sent_${todayStr}_${spec.slotKey}"
        if (prefs.getBoolean(sentKey, false)) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launchIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_TARGET_ROUTE", spec.targetRoute)
        }
        val pendingIntent = PendingIntent.getActivity(
            appCtx,
            spec.notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val smallIconRes = runCatching {
            AppIconManager.getActiveIcon(appCtx).notificationSmallIconRes
        }.getOrDefault(com.example.sharkmentor.R.drawable.ic_notification_original)

        val aiCoachIcon = if (spec.channelId == SharkNotificationEngine.CHANNEL_AI_COACH_NUDGE) {
            com.example.sharkmentor.core.notification.SharkAiCoachIconProvider.getLargeIcon(appCtx)
        } else null

        val notification = NotificationCompat.Builder(appCtx, spec.channelId)
            .setSmallIcon(smallIconRes)
            .apply { if (aiCoachIcon != null) setLargeIcon(aiCoachIcon) }
            .setContentTitle(spec.title)
            .setContentText(spec.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(spec.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(spec.notificationId, notification)

        val editor = prefs.edit()
        prefs.all.keys
            .filter { it.startsWith("sent_") && !it.startsWith("sent_$todayStr") }
            .forEach { editor.remove(it) }
        editor.putBoolean(sentKey, true).apply()
    }

    companion object {
        private const val TAG = "CoachAndErrorNudgeWorker"
        private const val WORK_NAME = "shark_coach_and_error_nudge_worker"
        private const val NOTIF_PREFS = "shark_coach_error_nudge_prefs"

        fun schedule(context: Context) {
            val appCtx = context.applicationContext
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(false)
                .build()
            val request = PeriodicWorkRequestBuilder<CoachAndErrorNudgeWorker>(
                2,
                TimeUnit.HOURS,
                30,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            runCatching {
                WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
            }.onFailure { e ->
                Log.w(TAG, "Failed to schedule CoachAndErrorNudgeWorker: ${e.message}")
            }
        }
    }
}
