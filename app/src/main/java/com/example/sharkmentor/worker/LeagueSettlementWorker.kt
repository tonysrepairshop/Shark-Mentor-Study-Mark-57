package com.example.sharkmentor.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.sharkmentor.core.badges.SharkBadgeCatalog
import com.example.sharkmentor.core.league.SharkLeagueSyncEngine
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.data.local.preferences.UserPreferences
import java.util.concurrent.TimeUnit

/**
 * Mark 92: settles the weekly Bell-Curve league outcome (promotion / relegation) in the background
 * so a student who stopped studying (and no longer opens the League screen) is still dropped when
 * the ISO week rolls over. [SharkLeagueSyncEngine.settlePreviousWeekIfRolledOver] is idempotent per week.
 */
class LeagueSettlementWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val uid = GoogleServicesHelper.getCurrentUser(context = applicationContext)?.uid
            if (uid.isNullOrBlank()) return Result.success()
            val branch = UserPreferences.getInstance(applicationContext).institutionId
                ?.takeIf { it.isNotBlank() && it != "INDIVIDUAL" }
                .orEmpty()
            SharkLeagueSyncEngine.settlePreviousWeekIfRolledOver(
                context = applicationContext,
                uid = uid,
                currentWeekKey = SharkBadgeCatalog.currentIsoWeekKey(),
                branchCode = branch
            )
            Result.success()
        } catch (e: Throwable) {
            Log.w("LeagueSettlementWorker", "Settlement bypassed: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "LeagueWeeklySettlement"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<LeagueSettlementWorker>(6L, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
