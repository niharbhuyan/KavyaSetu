package com.example.sync

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import com.example.data.local.AppDatabase
import com.example.data.remote.FirebaseService
import com.example.data.repository.ShayariOfTheDayManager
import com.example.data.repository.ShayariRepository
import com.example.widget.ShayariDailyWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hourly Auto-Update & Auto-Sync Engine for Kavya Setu.
 * Periodically updates trending metrics, rotates curated verses,
 * synchronizes remote Firestore updates, and pushes fresh state to the homescreen widget.
 */
class HourlySyncReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        Log.d(TAG, "Hourly sync triggered: auto-refreshing poetry, trending picks, and widget")
        val goAsync = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                HourlySyncManager.performSync(context)
            } catch (e: Exception) {
                Log.e(TAG, "Error during hourly background refresh: ${e.message}", e)
            } finally {
                goAsync.finish()
            }
        }
    }

    companion object {
        private const val TAG = "HourlySyncReceiver"
    }
}

object HourlySyncManager {
    private const val TAG = "HourlySyncManager"
    private const val REQUEST_CODE = 4488
    const val ACTION_HOURLY_SYNC = "com.example.sync.ACTION_HOURLY_SYNC"

    /**
     * Schedules inexact hourly repeating background sync.
     * Respects Android battery optimization and Doze mode.
     */
    fun scheduleHourlySync(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, HourlySyncReceiver::class.java).apply {
            action = ACTION_HOURLY_SYNC
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = SystemClock.elapsedRealtime() + AlarmManager.INTERVAL_HOUR

        try {
            alarmManager.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtMillis,
                AlarmManager.INTERVAL_HOUR,
                pendingIntent
            )
            Log.d(TAG, "Successfully scheduled hourly auto-refresh alarm")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to schedule hourly alarm: ${e.message}")
        }
    }

    /**
     * Executes the full auto-update and refresh pipeline:
     * 1. Fetches latest Firestore remote community submissions.
     * 2. Recalculates trending poetry based on user likes, reading activity, and time decay.
     * 3. Resolves and updates the daily pick / homescreen widget.
     */
    suspend fun performSync(context: Context) {
        val database = AppDatabase.getDatabase(context)
        val firebaseService = FirebaseService(context)
        val repository = ShayariRepository(database.shayariDao(), firebaseService)
        val isAuthenticated = firebaseService.currentUser != null

        // 1. Sync remote shayaris & language-categorized buckets from Firestore (only when signed in with Google)
        if (isAuthenticated) {
            try {
                val activeLocale = com.example.util.AppLocaleManager.currentLocale.value
                val remoteCount = repository.syncLanguageCategorizedCatalog(
                    preferredLang = activeLocale.contentLanguage.code,
                    category = "all"
                )
                val remoteList = firebaseService.fetchRemoteShayaris()
                if (remoteList.isNotEmpty()) {
                    val entities = remoteList.map { com.example.data.local.ShayariEntity.fromDomain(it) }
                    database.shayariDao().insertShayaris(entities)
                    repository.seedMultiLanguageTranslationsTable(remoteList)
                    Log.d(TAG, "Synced ${remoteList.size} remote poems and $remoteCount language-bucket items to local database")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Remote Firestore sync skipped/offline: ${e.message}")
            }
        }

        // 2. Refresh daily morning trending batch & pre-warm English/Hindi/Odia translation schema rows
        try {
            val daily = repository.checkAndUpdateDailyTrending(forceRefresh = false)
            if (daily != null) {
                repository.seedMultiLanguageTranslationsTable(listOf(daily))
            }
            DailyTrendingBatchManager.initialize(context)
            DailyTrendingBatchManager.refreshMorningTrendingBatch(
                context = context,
                triggerPushNotification = false,
                forceRefresh = false
            )
        } catch (e: Exception) {
            Log.w(TAG, "Daily trending refresh error: ${e.message}")
        }

        // 3. Update Homescreen Widget
        try {
            ShayariOfTheDayManager.resolveDailyPick(context, database)
            ShayariDailyWidgetProvider.updateAllWidgets(context)
        } catch (e: Exception) {
            Log.w(TAG, "Widget refresh error: ${e.message}")
        }

        // 4. Update Tarhi Mushaira, Raat Mehfil, Bait-Bazi daily opener, Ritu-Chakra, Circadian Theme, Daily Challenge & 4K Wallpaper Scheduler
        try {
            com.example.data.local.TarhiMushairaManager.resolveCurrentChallenge()
            com.example.data.local.RaatMehfilManager.refreshMidnightStatus()
            com.example.ui.components.BaitBaziManager.rotateDailyOpener(context)
            com.example.data.local.CircadianThemeManager.refreshCurrentPhase()
            com.example.data.local.PoeticChallengeManager.refreshDailyPrompt()
            val currentRitu = com.example.ui.components.RituChakraManager.resolveCurrentSeason()
            val wallpaperSet = com.example.util.WallpaperSchedulerManager.runScheduledWallpaperUpdate(
                context = context,
                database = database,
                force = false
            )
            com.example.sync.AutoFeaturesSyncManager.initialize(context)
            com.example.sync.AutoFeaturesSyncManager.syncAll(context, database, force = false)
            Log.d(TAG, "Feature state refreshed (ritu=${currentRitu.id}, autoWallpaperSet=$wallpaperSet)")
        } catch (e: Exception) {
            Log.w(TAG, "Feature state refresh error: ${e.message}")
        }

        // 5. Synchronize Offline Vault with Cloud Database (only when signed in with Google)
        if (isAuthenticated) {
            try {
                val syncResult = repository.syncOfflineVaultWithCloud()
                syncResult.onSuccess { count ->
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context.applicationContext,
                            "Offline vault successfully synchronized with the cloud database! ☁️✨ ($count verses verified)",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    Log.d(TAG, "Offline vault successfully synchronized with cloud database ($count verses)")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Vault cloud sync note: ${e.message}")
            }
        }

        // 6. Automated Background In-App Updates Check
        try {
            com.example.update.AppUpdateManager.performSilentBackgroundUpdateCheck(context)
            Log.d(TAG, "Hourly auto-update check executed")
        } catch (e: Exception) {
            Log.w(TAG, "Hourly auto-update check error: ${e.message}")
        }
    }
}
