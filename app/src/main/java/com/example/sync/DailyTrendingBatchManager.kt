package com.example.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.ShayariDao
import com.example.data.local.ShayariEntity
import com.example.data.model.Emotion
import com.example.data.model.Shayari
import com.example.data.remote.FirebaseService
import com.example.data.repository.ShayariRepository
import com.example.notification.DailyNotificationManager
import com.example.notification.ShayariFirebaseMessagingService
import com.example.util.AppLocaleManager
import com.example.util.UiLocale
import com.example.widget.ShayariDailyWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Represents the persisted state of today's automated Morning Trending Shayari Batch.
 */
data class DailyTrendingBatchState(
    val batchDate: String = "",
    val lastUpdatedMillis: Long = 0L,
    val deliveryHour: Int = 8,
    val deliveryMinute: Int = 0,
    val autoMorningUpdateEnabled: Boolean = true,
    val fcmDailyPushEnabled: Boolean = true,
    val topTrendingId: String = "",
    val topTrendingByLanguage: Map<String, String> = emptyMap(),
    val batchShayariIds: List<String> = emptyList(),
    val batchSize: Int = 0,
    val sourceLabel: String = "Curated Daily Batch",
    val isRefreshing: Boolean = false,
    val lastDeliveryStatus: String = "Scheduled for morning",
    val fcmTopicSubscribed: String = UiLocale.ENGLISH.fcmTopicName,
    val lastNotifiedDate: String = "",
    val lastWorkerRunMillis: Long = 0L,
    val lastWorkerStatus: String = ""
) {
    val formattedDeliveryTime: String
        get() {
            val h12 = when {
                deliveryHour == 0 -> 12
                deliveryHour > 12 -> deliveryHour - 12
                else -> deliveryHour
            }
            val amPm = if (deliveryHour < 12) "AM" else "PM"
            return String.format(Locale.US, "%d:%02d %s", h12, deliveryMinute, amPm)
        }
}

/**
 * Re-arms the daily morning trending sync worker, FCM topic subscription, and morning alarm
 * automatically after a device reboot or app update.
 */
class DailyTrendingBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            runCatching {
                AppLocaleManager.initialize(context)
                DailyTrendingBatchManager.initialize(context)
                DailyTrendingBatchManager.scheduleMorningUpdate(context)
                HourlySyncManager.scheduleHourlySync(context)
                AutoFeaturesSyncManager.initialize(context)
                com.example.data.local.PoeticStreakManager.initialize(context)
                if (ShayariFirebaseMessagingService.isDailyRemindersEnabled(context) &&
                    com.example.data.local.PoeticStreakManager.isReminderEnabled(context)
                ) {
                    com.example.notification.StreakReminderScheduler.scheduleDailyReminder(context)
                }
                com.example.notification.CommunityUpdateScheduler.scheduleCommunityDigest(context)
                ShayariFirebaseMessagingService.syncAllTopicSubscriptions(context)
            }
        }
    }
}

/**
 * WorkManager worker that runs automatically every morning to fetch trending shayari,
 * build a fresh batch, update the Room cache & homescreen widget, and dispatch the
 * daily Top Trending Shayari push notification.
 */
class DailyTrendingBatchWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            AppLocaleManager.initialize(applicationContext)
            DailyTrendingBatchManager.initialize(applicationContext)

            val state = DailyTrendingBatchManager.batchState.value
            val isManualTrigger = inputData.getBoolean(INPUT_MANUAL_TRIGGER, false)
            if (!isManualTrigger && !state.autoMorningUpdateEnabled) {
                Log.d(TAG, "Automated morning update disabled by user; skipping.")
                return Result.success()
            }

            val triggerPush = if (isManualTrigger) {
                inputData.getBoolean(INPUT_TRIGGER_PUSH, false)
            } else {
                state.fcmDailyPushEnabled
            }
            val bypassDedupe = inputData.getBoolean(INPUT_BYPASS_DEDUPE, false)

            val syncedBatch = DailyTrendingBatchManager.refreshMorningTrendingBatch(
                context = applicationContext,
                triggerPushNotification = triggerPush,
                forceRefresh = true,
                bypassDailyNotificationDedupe = bypassDedupe
            )
            DailyTrendingBatchManager.recordWorkerExecution(
                context = applicationContext,
                status = "Worker synced ${syncedBatch.size} trending verses"
            )
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Morning trending batch worker error: ${e.message}", e)
            runCatching {
                DailyTrendingBatchManager.recordWorkerExecution(
                    context = applicationContext,
                    status = "Worker retry scheduled: ${e.message ?: "error"}"
                )
            }
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "DailyTrendingWorker"
        const val INPUT_MANUAL_TRIGGER = "manual_trigger"
        const val INPUT_TRIGGER_PUSH = "trigger_push"
        const val INPUT_BYPASS_DEDUPE = "bypass_dedupe"
    }
}

/**
 * Coordinates the Daily Automated Morning Content Update system:
 * - Fetches trending shayaris from Firestore (when available) + Room catalog.
 * - Curates a fresh, multilingual morning batch (5 trending shayaris) with a #1 Top Trending pick.
 * - Schedules recurring morning WorkManager jobs & Backup AlarmManager triggers.
 * - Dispatches localized FCM/morning notifications featuring the top trending shayari of the day.
 */
object DailyTrendingBatchManager {
    private const val TAG = "DailyTrendingBatch"
    private const val WORK_NAME = "kavya_daily_morning_trending_batch"
    private const val IMMEDIATE_WORK_NAME = "kavya_immediate_morning_trending_sync"
    private const val PREFS_NAME = "kavya_daily_trending_batch_prefs"

    private const val KEY_BATCH_DATE = "batch_date"
    private const val KEY_LAST_UPDATED = "last_updated_millis"
    private const val KEY_DELIVERY_HOUR = "delivery_hour"
    private const val KEY_DELIVERY_MINUTE = "delivery_minute"
    private const val KEY_AUTO_MORNING_ENABLED = "auto_morning_update_enabled"
    private const val KEY_FCM_DAILY_PUSH_ENABLED = "fcm_daily_push_enabled"
    private const val KEY_TOP_TRENDING_ID = "top_trending_id"
    private const val KEY_TOP_TRENDING_EN = "top_trending_en"
    private const val KEY_TOP_TRENDING_HI = "top_trending_hi"
    private const val KEY_TOP_TRENDING_OR = "top_trending_or"
    private const val KEY_BATCH_IDS = "batch_shayari_ids"
    private const val KEY_SOURCE_LABEL = "source_label"
    private const val KEY_LAST_STATUS = "last_delivery_status"
    private const val KEY_LAST_NOTIFIED_DATE = "last_notified_date"
    private const val KEY_LAST_WORKER_RUN_MILLIS = "last_worker_run_millis"
    private const val KEY_LAST_WORKER_STATUS = "last_worker_status"
    private const val BATCH_TARGET_SIZE = 5

    private val _batchState = MutableStateFlow(DailyTrendingBatchState())
    val batchState: StateFlow<DailyTrendingBatchState> = _batchState.asStateFlow()

    fun resolvePeriodicWorkPolicy(forceReschedule: Boolean): ExistingPeriodicWorkPolicy =
        if (forceReschedule) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP

    /**
     * Prevents duplicate automatic morning push notifications when both WorkManager and
     * AlarmManager wake up on the same calendar day, while allowing manual test pushes.
     */
    fun shouldDispatchDailyNotification(
        lastNotifiedDate: String,
        todayDate: String,
        bypassDedupe: Boolean = false
    ): Boolean = bypassDedupe || lastNotifiedDate != todayDate

    private fun todayDateKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val idsRaw = prefs.getString(KEY_BATCH_IDS, "") ?: ""
        val ids = idsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val topByLang = buildMap {
            prefs.getString(KEY_TOP_TRENDING_EN, null)?.takeIf { it.isNotBlank() }?.let { put("en", it) }
            prefs.getString(KEY_TOP_TRENDING_HI, null)?.takeIf { it.isNotBlank() }?.let { put("hi", it) }
            prefs.getString(KEY_TOP_TRENDING_OR, null)?.takeIf { it.isNotBlank() }?.let { put("or", it) }
        }
        _batchState.value = DailyTrendingBatchState(
            batchDate = prefs.getString(KEY_BATCH_DATE, "") ?: "",
            lastUpdatedMillis = prefs.getLong(KEY_LAST_UPDATED, 0L),
            deliveryHour = prefs.getInt(KEY_DELIVERY_HOUR, 8),
            deliveryMinute = prefs.getInt(KEY_DELIVERY_MINUTE, 0),
            autoMorningUpdateEnabled = prefs.getBoolean(KEY_AUTO_MORNING_ENABLED, true),
            fcmDailyPushEnabled = prefs.getBoolean(KEY_FCM_DAILY_PUSH_ENABLED, true),
            topTrendingId = prefs.getString(KEY_TOP_TRENDING_ID, ids.firstOrNull().orEmpty()) ?: "",
            topTrendingByLanguage = topByLang,
            batchShayariIds = ids,
            batchSize = ids.size,
            sourceLabel = prefs.getString(KEY_SOURCE_LABEL, "Curated Daily Batch") ?: "Curated Daily Batch",
            isRefreshing = false,
            lastDeliveryStatus = prefs.getString(KEY_LAST_STATUS, "Ready for morning delivery") ?: "Ready for morning delivery",
            fcmTopicSubscribed = AppLocaleManager.currentLocale.value.fcmTopicName,
            lastNotifiedDate = prefs.getString(KEY_LAST_NOTIFIED_DATE, "") ?: "",
            lastWorkerRunMillis = prefs.getLong(KEY_LAST_WORKER_RUN_MILLIS, 0L),
            lastWorkerStatus = prefs.getString(KEY_LAST_WORKER_STATUS, "") ?: ""
        )
    }

    private fun persistState(context: Context, state: DailyTrendingBatchState) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BATCH_DATE, state.batchDate)
            .putLong(KEY_LAST_UPDATED, state.lastUpdatedMillis)
            .putInt(KEY_DELIVERY_HOUR, state.deliveryHour)
            .putInt(KEY_DELIVERY_MINUTE, state.deliveryMinute)
            .putBoolean(KEY_AUTO_MORNING_ENABLED, state.autoMorningUpdateEnabled)
            .putBoolean(KEY_FCM_DAILY_PUSH_ENABLED, state.fcmDailyPushEnabled)
            .putString(KEY_TOP_TRENDING_ID, state.topTrendingId)
            .putString(KEY_TOP_TRENDING_EN, state.topTrendingByLanguage["en"].orEmpty())
            .putString(KEY_TOP_TRENDING_HI, state.topTrendingByLanguage["hi"].orEmpty())
            .putString(KEY_TOP_TRENDING_OR, state.topTrendingByLanguage["or"].orEmpty())
            .putString(KEY_BATCH_IDS, state.batchShayariIds.joinToString(","))
            .putString(KEY_SOURCE_LABEL, state.sourceLabel)
            .putString(KEY_LAST_STATUS, state.lastDeliveryStatus)
            .putString(KEY_LAST_NOTIFIED_DATE, state.lastNotifiedDate)
            .putLong(KEY_LAST_WORKER_RUN_MILLIS, state.lastWorkerRunMillis)
            .putString(KEY_LAST_WORKER_STATUS, state.lastWorkerStatus)
            .apply()
    }

    fun recordWorkerExecution(context: Context, status: String) {
        val updated = _batchState.value.copy(
            lastWorkerRunMillis = System.currentTimeMillis(),
            lastWorkerStatus = status
        )
        _batchState.value = updated
        persistState(context, updated)
    }

    fun setDeliveryTime(context: Context, hour: Int, minute: Int) {
        val clampedHour = hour.coerceIn(5, 11)
        val clampedMinute = minute.coerceIn(0, 59)
        val updated = _batchState.value.copy(
            deliveryHour = clampedHour,
            deliveryMinute = clampedMinute,
            lastDeliveryStatus = "Scheduled daily at ${
                DailyTrendingBatchState(deliveryHour = clampedHour, deliveryMinute = clampedMinute).formattedDeliveryTime
            }"
        )
        _batchState.value = updated
        persistState(context, updated)
        if (updated.autoMorningUpdateEnabled) {
            scheduleMorningUpdate(context, forceReschedule = true)
        }
        if (updated.fcmDailyPushEnabled) {
            DailyNotificationManager.scheduleDailyMorningAlarm(context, clampedHour, clampedMinute)
        }
    }

    fun setAutoMorningUpdateEnabled(context: Context, enabled: Boolean) {
        val updated = _batchState.value.copy(
            autoMorningUpdateEnabled = enabled,
            lastDeliveryStatus = if (enabled) "Auto morning update active" else "Auto morning update paused"
        )
        _batchState.value = updated
        persistState(context, updated)
        if (enabled) {
            scheduleMorningUpdate(context, forceReschedule = true)
        } else {
            cancelMorningUpdate(context)
        }
    }

    fun setFcmDailyPushEnabled(context: Context, enabled: Boolean) {
        val updated = _batchState.value.copy(
            fcmDailyPushEnabled = enabled,
            lastDeliveryStatus = if (enabled) "FCM Daily Push active" else "FCM Daily Push paused"
        )
        _batchState.value = updated
        persistState(context, updated)
        ShayariFirebaseMessagingService.setDailyPushSubscription(context, enabled)
        if (enabled) {
            DailyNotificationManager.scheduleDailyMorningAlarm(
                context,
                updated.deliveryHour,
                updated.deliveryMinute
            )
        } else {
            DailyNotificationManager.cancelDailyMorningAlarm(context)
        }
    }

    /**
     * Schedules the daily morning WorkManager task targeting [DailyTrendingBatchState.deliveryHour]:[DailyTrendingBatchState.deliveryMinute].
     */
    fun scheduleMorningUpdate(context: Context, forceReschedule: Boolean = false) {
        val state = _batchState.value
        if (!state.autoMorningUpdateEnabled) {
            cancelMorningUpdate(context)
            return
        }

        val initialDelayMs = computeInitialDelayMillis(state.deliveryHour, state.deliveryMinute)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()

        val request = PeriodicWorkRequestBuilder<DailyTrendingBatchWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .addTag(WORK_NAME)
            .build()

        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                resolvePeriodicWorkPolicy(forceReschedule),
                request
            )
            DailyNotificationManager.scheduleDailyMorningAlarm(
                context,
                state.deliveryHour,
                state.deliveryMinute
            )
            Log.i(
                TAG,
                "Scheduled daily morning trending batch at ${state.formattedDeliveryTime} (delay=${initialDelayMs / 60000}m)"
            )
        }.onFailure { e ->
            Log.w(TAG, "WorkManager schedule warning: ${e.message}")
        }
    }

    fun cancelMorningUpdate(context: Context) {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    /**
     * Enqueues a one-off background WorkManager sync immediately (useful for manual refresh
     * or boot recovery without blocking the UI thread).
     */
    fun enqueueImmediateMorningSyncWork(
        context: Context,
        triggerPushNotification: Boolean = false
    ) {
        val request = OneTimeWorkRequestBuilder<DailyTrendingBatchWorker>()
            .setInputData(
                workDataOf(
                    DailyTrendingBatchWorker.INPUT_MANUAL_TRIGGER to true,
                    DailyTrendingBatchWorker.INPUT_TRIGGER_PUSH to triggerPushNotification,
                    DailyTrendingBatchWorker.INPUT_BYPASS_DEDUPE to triggerPushNotification
                )
            )
            .addTag(IMMEDIATE_WORK_NAME)
            .build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }.onFailure { e ->
            Log.w(TAG, "Immediate WorkManager enqueue note: ${e.message}")
        }
    }

    private fun computeInitialDelayMillis(targetHour: Int, targetMinute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, targetMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    /**
     * Executes the morning trending batch update:
     * 1. Pulls fresh remote shayaris from Firestore when online & signed in.
     * 2. Scores all approved local verses using daily rotation + engagement + locale affinity.
     * 3. Selects a 5-shayari Morning Trending Batch with #1 as Top Trending Shayari of the Day.
     * 4. Pre-warms Room translations (EN/HI/OR), updates daily pick + widget, and optionally triggers push notification.
     */
    suspend fun refreshMorningTrendingBatch(
        context: Context,
        triggerPushNotification: Boolean = false,
        forceRefresh: Boolean = false,
        bypassDailyNotificationDedupe: Boolean = false
    ): List<Shayari> = withContext(Dispatchers.IO) {
        val today = todayDateKey()
        val currentState = _batchState.value
        val database = AppDatabase.getDatabase(context)
        val dao = database.shayariDao()

        if (!forceRefresh && currentState.batchDate == today && currentState.batchShayariIds.isNotEmpty()) {
            val existingAll = dao.getAllApprovedShayaris().firstOrNull().orEmpty().map { it.toDomain() }
            val byId = existingAll.associateBy { it.id }
            val existingBatch = currentState.batchShayariIds.mapNotNull { byId[it] }
            if (existingBatch.isNotEmpty()) {
                if (triggerPushNotification &&
                    currentState.fcmDailyPushEnabled &&
                    shouldDispatchDailyNotification(currentState.lastNotifiedDate, today, bypassDailyNotificationDedupe)
                ) {
                    dispatchMorningTopTrendingNotification(context, dao, existingBatch.first())
                    val notifiedState = _batchState.value.copy(lastNotifiedDate = today)
                    _batchState.value = notifiedState
                    persistState(context, notifiedState)
                }
                return@withContext existingBatch
            }
        }

        _batchState.value = _batchState.value.copy(isRefreshing = true)

        var sourceLabel = "Curated Trending Pool"
        val firebaseService = FirebaseService(context)
        val repository = ShayariRepository(dao, firebaseService)

        try {
            // Ensure local seed data is available
            repository.initializeSeedDataIfNeeded()

            // Pull fresh remote shayaris for EACH language (English, Hindi, Odia) + nightly batch snapshot
            var nightlySnapshot: com.example.firebase.DailyTrendingBatchSnapshot? = null
            if (firebaseService.currentUser != null) {
                runCatching {
                    listOf("english", "hindi", "odia").forEach { langCode ->
                        repository.syncLanguageCategorizedCatalog(
                            preferredLang = langCode,
                            category = "all"
                        )
                    }
                    val remoteItems = firebaseService.fetchRemoteShayaris()
                    if (remoteItems.isNotEmpty()) {
                        dao.insertShayaris(remoteItems.map { ShayariEntity.fromDomain(it) })
                        repository.seedMultiLanguageTranslationsTable(remoteItems)
                        sourceLabel = "Firestore Cloud + Per-Language Trending"
                    }
                    nightlySnapshot = firebaseService.fetchLatestDailyTrendingBatch("latest")
                    nightlySnapshot?.let { snap ->
                        val backendTop = Shayari(
                            id = snap.topTrendingId,
                            lines = snap.topTrendingLines,
                            author = snap.topTrendingAuthor,
                            language = snap.topTrendingLanguage,
                            emotion = snap.topTrendingEmotion,
                            category = snap.topTrendingCategory,
                            likesCount = snap.likesCount,
                            timestamp = snap.refreshedAtMillis,
                            translationEnglish = snap.translationEnglish,
                            translationHindi = snap.translationHindi,
                            translationOdia = snap.translationOdia,
                            isTrending = true,
                            isDailyPick = true,
                            moderationStatus = "APPROVED"
                        )
                        dao.insertShayari(ShayariEntity.fromDomain(backendTop))
                        repository.seedMultiLanguageTranslationsTable(listOf(backendTop))
                        sourceLabel = "Nightly Cloud Refresh (${snap.batchDate})"
                    }
                }.onFailure { e ->
                    Log.w(TAG, "Remote trending fetch skipped (offline/auth): ${e.message}")
                }
            }

            val approvedEntities = dao.getAllApprovedShayaris().firstOrNull().orEmpty()
            val approved = approvedEntities.map { it.toDomain() }
            if (approved.isEmpty()) {
                _batchState.value = _batchState.value.copy(isRefreshing = false)
                return@withContext emptyList()
            }

            val activeLocale = AppLocaleManager.currentLocale.value
            val preferredEmotion = resolvePreferredEmotion(approved)
            val favoriteAuthors = resolveFavoriteAuthors(approved)
            val rotationSeed = if (forceRefresh) {
                "$today-${System.currentTimeMillis() / 1000L}"
            } else {
                today
            }

            runCatching {
                ShayariFirebaseMessagingService.syncMoodTopic(context, preferredEmotion)
            }

            val scored = approved.sortedByDescending { shayari ->
                computeTrendingScore(
                    shayari = shayari,
                    rotationSeed = rotationSeed,
                    activeLocale = activeLocale,
                    preferredEmotion = preferredEmotion,
                    favoriteAuthors = favoriteAuthors
                )
            }
            val approvedById = approved.associateBy { it.id }

            // Compute a dedicated #1 Top Trending Shayari for EACH language (EN, HI, OR)
            val backendBatch = nightlySnapshot
            fun resolveTopForLang(localeCode: String, languageName: String, backendId: String?): Shayari {
                val fromBackend = backendId?.let { approvedById[it] }
                if (fromBackend != null && fromBackend.language.equals(languageName, ignoreCase = true)) {
                    return fromBackend
                }
                return scored.firstOrNull {
                    it.language.equals(languageName, ignoreCase = true)
                } ?: fromBackend ?: scored.first()
            }

            val topEn = resolveTopForLang("en", "english", backendBatch?.topTrendingEnglishId)
            val topHi = resolveTopForLang("hi", "hindi", backendBatch?.topTrendingHindiId)
            val topOr = resolveTopForLang("or", "odia", backendBatch?.topTrendingOdiaId)
            val topByLangMap = mapOf(
                "en" to topEn.id,
                "hi" to topHi.id,
                "or" to topOr.id
            )

            // Build balanced 5-verse batch led by the active UI locale's dedicated #1 pick
            val selected = mutableListOf<Shayari>()
            val usedIds = mutableSetOf<String>()

            val activeLocaleTop = when (activeLocale) {
                UiLocale.HINDI -> topHi
                UiLocale.ODIA -> topOr
                UiLocale.ENGLISH -> topEn
            }
            selected.add(activeLocaleTop)
            usedIds.add(activeLocaleTop.id)

            // Include the other two languages' dedicated #1 picks right after Slot #1
            listOf(topHi, topOr, topEn).forEach { pick ->
                if (selected.size < BATCH_TARGET_SIZE && usedIds.add(pick.id)) {
                    selected.add(pick)
                }
            }

            // Include remaining backend nightly batch items if available
            if (backendBatch != null) {
                for (id in backendBatch.batchShayariIds) {
                    if (selected.size >= BATCH_TARGET_SIZE) break
                    val match = approvedById[id]
                    if (match != null && usedIds.add(match.id)) {
                        selected.add(match)
                    }
                }
            }

            // Fill remaining slots up to BATCH_TARGET_SIZE
            for (candidate in scored) {
                if (selected.size >= BATCH_TARGET_SIZE) break
                if (candidate.id !in usedIds) {
                    selected.add(candidate)
                    usedIds.add(candidate.id)
                }
            }

            val topTrending = selected.first()

            // Persist #1 Top Trending as today's active Daily Pick in Room
            dao.clearDailyPicks()
            dao.setDailyPick(topTrending.id)
            // Ensure multi-language translation rows exist for the batch
            repository.seedMultiLanguageTranslationsTable(selected)

            // Update homescreen widget and auto-update all 10 companion/cultural modules immediately
            runCatching { ShayariDailyWidgetProvider.updateAllWidgets(context) }
            runCatching {
                AutoFeaturesSyncManager.initialize(context)
                AutoFeaturesSyncManager.syncAll(context, database, force = true)
            }

            val now = System.currentTimeMillis()
            val formattedTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(now))
            val nextState = _batchState.value.copy(
                batchDate = today,
                lastUpdatedMillis = now,
                topTrendingId = topTrending.id,
                topTrendingByLanguage = topByLangMap,
                batchShayariIds = selected.map { it.id },
                batchSize = selected.size,
                sourceLabel = sourceLabel,
                isRefreshing = false,
                lastDeliveryStatus = "Delivered ${selected.size} EN/HI/OR verses at $formattedTime",
                fcmTopicSubscribed = activeLocale.fcmTopicName
            )
            val shouldNotify = triggerPushNotification &&
                nextState.fcmDailyPushEnabled &&
                shouldDispatchDailyNotification(currentState.lastNotifiedDate, today, bypassDailyNotificationDedupe)

            if (shouldNotify) {
                dispatchMorningTopTrendingNotification(context, dao, topTrending, preferredEmotion)
                val notifiedState = nextState.copy(lastNotifiedDate = today)
                _batchState.value = notifiedState
                persistState(context, notifiedState)
            } else {
                _batchState.value = nextState
                persistState(context, nextState)
            }

            selected
        } catch (e: Exception) {
            Log.e(TAG, "Error building morning trending batch: ${e.message}", e)
            _batchState.value = _batchState.value.copy(isRefreshing = false)
            emptyList()
        }
    }

    /**
     * Re-orders today's morning trending batch when the user switches app language so the
     * #1 Top Trending verse matches the newly chosen language's dedicated daily pick, and keeps
     * the FCM language topic in sync.
     */
    suspend fun prioritizeBatchForLocale(
        context: Context,
        locale: UiLocale
    ) = withContext(Dispatchers.IO) {
        val current = _batchState.value
        val database = AppDatabase.getDatabase(context)
        val dao = database.shayariDao()

        if (current.batchShayariIds.isEmpty()) {
            refreshMorningTrendingBatch(
                context = context,
                triggerPushNotification = false,
                forceRefresh = false
            )
            return@withContext
        }

        val approved = dao.getAllApprovedShayaris().firstOrNull().orEmpty().map { it.toDomain() }
        val byId = approved.associateBy { it.id }
        val preferredTopId = current.topTrendingByLanguage[locale.code]
        val batchItems = current.batchShayariIds.mapNotNull { byId[it] }
        if (batchItems.isEmpty()) return@withContext

        val reordered = batchItems.sortedByDescending { item ->
            when {
                preferredTopId != null && item.id == preferredTopId -> 4
                item.language.equals(locale.contentLanguage.code, ignoreCase = true) -> 2
                locale == UiLocale.ENGLISH && item.translationEnglish.isNotBlank() -> 1
                locale == UiLocale.HINDI && item.translationHindi.isNotBlank() -> 1
                locale == UiLocale.ODIA && item.translationOdia.isNotBlank() -> 1
                else -> 0
            }
        }

        val newTop = reordered.first()
        dao.clearDailyPicks()
        dao.setDailyPick(newTop.id)

        val updated = current.copy(
            topTrendingId = newTop.id,
            batchShayariIds = reordered.map { it.id },
            fcmTopicSubscribed = locale.fcmTopicName
        )
        _batchState.value = updated
        persistState(context, updated)
        runCatching { ShayariDailyWidgetProvider.updateAllWidgets(context) }
    }

    /**
     * Called when an incoming FCM payload delivers a new Top Trending Shayari directly from the server.
     */
    suspend fun recordIncomingFcmTrendingShayari(
        context: Context,
        incoming: Shayari
    ) = withContext(Dispatchers.IO) {
        val database = AppDatabase.getDatabase(context)
        val dao = database.shayariDao()
        val repository = ShayariRepository(dao, FirebaseService(context))
        val promoted = incoming.copy(isTrending = true, isDailyPick = true)
        dao.insertShayari(ShayariEntity.fromDomain(promoted))
        repository.seedMultiLanguageTranslationsTable(listOf(promoted))
        dao.clearDailyPicks()
        dao.setDailyPick(promoted.id)

        val langKey = when (promoted.language.trim().lowercase()) {
            "hi", "hindi" -> "hi"
            "or", "odia", "oriya" -> "or"
            "en", "english" -> "en"
            else -> AppLocaleManager.currentLocale.value.code
        }
        val updatedTopMap = _batchState.value.topTrendingByLanguage + (langKey to promoted.id)

        val existingIds = _batchState.value.batchShayariIds.filter { it != promoted.id }
        val mergedIds = (listOf(promoted.id) + existingIds).take(BATCH_TARGET_SIZE)
        val now = System.currentTimeMillis()
        val formattedTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(now))

        val updated = _batchState.value.copy(
            batchDate = todayDateKey(),
            lastUpdatedMillis = now,
            topTrendingId = promoted.id,
            topTrendingByLanguage = updatedTopMap,
            batchShayariIds = mergedIds,
            batchSize = mergedIds.size,
            sourceLabel = "FCM Live Morning Push",
            lastDeliveryStatus = "Received via FCM at $formattedTime"
        )
        _batchState.value = updated
        persistState(context, updated)
        runCatching { ShayariDailyWidgetProvider.updateAllWidgets(context) }
    }

    /**
     * Resolves the best localized verse lines for a shayari based on the user's selected [UiLocale].
     */
    suspend fun resolveLocalizedLinesForShayari(
        dao: ShayariDao,
        shayari: Shayari,
        locale: UiLocale
    ): String {
        val targetLang = locale.code.lowercase()
        val origLang = when (shayari.language.lowercase()) {
            "hindi", "hi" -> "hi"
            "odia", "oriya", "or" -> "or"
            "english", "en" -> "en"
            else -> shayari.language.lowercase()
        }
        if (origLang == targetLang) return shayari.lines

        val cached = runCatching { dao.getTranslationOnce(shayari.id, targetLang) }.getOrNull()
        if (cached != null && cached.body.isNotBlank()) {
            return cached.body
        }

        return when (targetLang) {
            "en" -> shayari.translationEnglish.takeIf { it.isNotBlank() } ?: shayari.lines
            "hi" -> shayari.translationHindi.takeIf { it.isNotBlank() } ?: shayari.lines
            "or" -> shayari.translationOdia.takeIf { it.isNotBlank() } ?: shayari.lines
            else -> shayari.lines
        }
    }

    /**
     * Infers the reader's favorite poetic emotion from liked and saved shayaris.
     */
    fun resolvePreferredEmotion(
        poems: List<Shayari>,
        fallbackEmotion: String = "ishq"
    ): String {
        val engaged = poems.filter { it.isLiked || it.isSaved }
        if (engaged.isEmpty()) return fallbackEmotion
        return engaged
            .groupingBy { it.emotion.trim().lowercase() }
            .eachCount()
            .filterKeys { it.isNotBlank() }
            .maxByOrNull { it.value }
            ?.key
            ?: fallbackEmotion
    }

    /**
     * Extracts authors the reader has liked or bookmarked for personalized morning curation.
     */
    fun resolveFavoriteAuthors(poems: List<Shayari>): Set<String> =
        poems
            .filter { it.isLiked || it.isSaved }
            .map { it.author.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()

    /**
     * Formats a localized, mood-personalized morning push title when the #1 pick matches the reader's taste.
     */
    fun buildPersonalizedMorningTitle(
        locale: UiLocale,
        baseTitle: String,
        matchedEmotionLabel: String?
    ): String {
        val mood = matchedEmotionLabel?.trim().orEmpty()
        if (mood.isEmpty()) return baseTitle
        return when (locale) {
            UiLocale.HINDI -> "$baseTitle • $mood"
            UiLocale.ODIA -> "$baseTitle • $mood"
            UiLocale.ENGLISH -> "$baseTitle • $mood"
        }
    }

    /**
     * Triggers a localized daily morning push notification highlighting the #1 Top Trending Shayari,
     * personalized with the reader's favorite mood when matched.
     */
    suspend fun dispatchMorningTopTrendingNotification(
        context: Context,
        dao: ShayariDao,
        topTrending: Shayari,
        preferredEmotion: String? = null
    ) {
        val activeLocale = AppLocaleManager.currentLocale.value
        val adaptedLines = resolveLocalizedLinesForShayari(dao, topTrending, activeLocale)
        val baseTitle = "🌅 " + AppLocaleManager.getString(
            context,
            R.string.notif_morning_trending_title,
            activeLocale
        )
        val matchedMoodLabel = if (
            !preferredEmotion.isNullOrBlank() &&
            topTrending.emotion.equals(preferredEmotion, ignoreCase = true)
        ) {
            Emotion.fromCode(topTrending.emotion).getLocalizedName(activeLocale)
        } else {
            null
        }
        val localizedTitle = buildPersonalizedMorningTitle(activeLocale, baseTitle, matchedMoodLabel)
        ShayariFirebaseMessagingService.showPushNotification(
            context = context,
            title = localizedTitle,
            body = adaptedLines,
            shayariId = topTrending.id,
            deepLinkUri = "shayari://detail?id=${topTrending.id}",
            author = topTrending.author,
            language = activeLocale.nativeLabel
        )
    }

    fun computeTrendingScore(
        shayari: Shayari,
        rotationSeed: String,
        activeLocale: UiLocale,
        preferredEmotion: String? = null,
        favoriteAuthors: Set<String> = emptySet()
    ): Int {
        var score = shayari.likesCount * 3
        if (shayari.isTrending) score += 28
        if (shayari.isDailyPick) score += 10
        if (shayari.language.equals(activeLocale.contentLanguage.code, ignoreCase = true)) {
            score += 24
        }
        if (!preferredEmotion.isNullOrBlank() && shayari.emotion.equals(preferredEmotion, ignoreCase = true)) {
            score += 20
        }
        if (favoriteAuthors.isNotEmpty() && shayari.author.trim().lowercase() in favoriteAuthors) {
            score += 16
        }
        if (shayari.translationEnglish.isNotBlank()) score += 6
        if (shayari.translationHindi.isNotBlank() || shayari.translationOdia.isNotBlank()) score += 6
        // Deterministic daily rotation jitter so each morning surfaces fresh trending shayari
        val dailyHash = abs((shayari.id + ":" + rotationSeed).hashCode() % 45)
        return score + dailyHash
    }
}
