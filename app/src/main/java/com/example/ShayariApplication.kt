package com.example

import android.app.Application
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.remote.FirebaseService
import com.example.data.repository.ShayariRepository
import com.example.notification.DailyNotificationManager
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ShayariApplication : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var firebaseService: FirebaseService
        private set
    lateinit var repository: ShayariRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }.onFailure { e ->
            Log.w(TAG, "FirebaseApp early init note: ${e.message}")
        }

        runCatching { com.example.util.AppLocaleManager.initialize(this) }
        runCatching { com.example.sync.DailyTrendingBatchManager.initialize(this) }
        runCatching { DailyNotificationManager.createNotificationChannel(this) }
        runCatching { com.example.sync.DailyTrendingBatchManager.scheduleMorningUpdate(this) }
        runCatching { com.example.widget.ShayariDailyWidgetProvider.schedule24HourUpdate(this) }
        runCatching { com.example.sync.HourlySyncManager.scheduleHourlySync(this) }
        runCatching { com.example.ads.AdMobManager.initialize(this) }
        runCatching { com.example.analytics.KavyaAnalytics.initialize(this) }
        runCatching { com.example.analytics.KavyaAnalytics.trackSessionStart(this) }

        // Initialize feature managers defensively
        runCatching { com.example.data.local.PoeticStreakManager.initialize(this) }
        runCatching {
            if (com.example.notification.ShayariFirebaseMessagingService.isDailyRemindersEnabled(this) &&
                com.example.data.local.PoeticStreakManager.isReminderEnabled(this)
            ) {
                com.example.notification.StreakReminderScheduler.scheduleDailyReminder(this)
            }
        }
        runCatching { com.example.notification.CommunityUpdateScheduler.scheduleCommunityDigest(this) }
        runCatching { com.example.data.local.TakhallusSealManager.initialize(this) }
        runCatching { com.example.data.local.TarhiMushairaManager.initialize(this) }
        runCatching { com.example.data.local.RiyazJournalManager.initialize(this) }
        runCatching { com.example.data.local.RaatMehfilManager.initialize(this) }
        runCatching { com.example.data.model.FollowedPoetsManager.initialize(this) }
        runCatching { com.example.data.local.FavoriteCollectionsManager.initialize(this) }
        runCatching { com.example.sync.AutoFeaturesSyncManager.initialize(this) }

        database = AppDatabase.getDatabase(this)
        firebaseService = FirebaseService(this)
        repository = ShayariRepository(database.shayariDao(), firebaseService)

        // Seed initial data and hydrate today's Morning Trending Batch asynchronously
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                repository.initializeSeedDataIfNeeded()
                repository.checkAndUpdateDailyTrending()
                com.example.sync.DailyTrendingBatchManager.refreshMorningTrendingBatch(
                    context = this@ShayariApplication,
                    triggerPushNotification = false,
                    forceRefresh = false
                )
                com.example.data.repository.ShayariOfTheDayManager.resolveDailyPick(this@ShayariApplication, database)
                com.example.sync.AutoFeaturesSyncManager.syncAll(
                    context = this@ShayariApplication,
                    database = database,
                    force = false
                )
            }.onFailure { e ->
                Log.w(TAG, "Background seed initialization note: ${e.message}")
            }
        }
    }

    companion object {
        private const val TAG = "ShayariApplication"
        lateinit var instance: ShayariApplication
            private set
    }
}

