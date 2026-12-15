package com.example.notification

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Schedules periodic community poetry digest notifications via WorkManager
 * (Gharana prompts, Daily Challenge updates, Utsav drops, and Jawab-Nama activity).
 */
object CommunityUpdateScheduler {
    private const val TAG = "CommunityScheduler"
    const val UNIQUE_COMMUNITY_WORK_NAME = "kavya_community_digest_work"
    const val UNIQUE_INSTANT_COMMUNITY_WORK_NAME = "kavya_instant_community_digest_work"

    fun scheduleCommunityDigest(
        context: Context,
        hourOfDay: Int = 18,
        minute: Int = 0,
        forceReschedule: Boolean = false
    ) {
        if (!ShayariFirebaseMessagingService.isCommunityUpdatesEnabled(context)) {
            cancelCommunityDigest(context)
            return
        }

        val currentCal = Calendar.getInstance()
        val targetCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(currentCal)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val initialDelayMs = (targetCal.timeInMillis - currentCal.timeInMillis).coerceAtLeast(60_000L)

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()

        val request = PeriodicWorkRequestBuilder<CommunityUpdateWorker>(
            12, TimeUnit.HOURS,
            1, TimeUnit.HOURS
        )
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .addTag("community_digest")
            .build()

        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_COMMUNITY_WORK_NAME,
                if (forceReschedule) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            Log.d(TAG, "Scheduled 12h Community Digest worker (initial delay=${initialDelayMs / 60000}m)")
        }.onFailure { e ->
            Log.w(TAG, "Failed scheduling community digest: ${e.message}")
        }
    }

    fun triggerInstantCommunityDigest(context: Context) {
        val request = OneTimeWorkRequestBuilder<CommunityUpdateWorker>()
            .setInputData(workDataOf(CommunityUpdateWorker.INPUT_MANUAL_TRIGGER to true))
            .addTag("instant_community_digest")
            .build()

        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_INSTANT_COMMUNITY_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }.onFailure { e ->
            Log.w(TAG, "Failed triggering instant community digest: ${e.message}")
        }
    }

    fun cancelCommunityDigest(context: Context) {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_COMMUNITY_WORK_NAME)
            Log.d(TAG, "Cancelled scheduled Community Digest worker.")
        }
    }
}
