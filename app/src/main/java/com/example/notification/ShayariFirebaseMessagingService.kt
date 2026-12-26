package com.example.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ads.AdMobManager
import com.example.data.local.AppDatabase
import com.example.data.model.Shayari
import com.example.sync.DailyTrendingBatchManager
import com.example.util.AppLocaleManager
import com.example.util.UiLocale
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Firebase Cloud Messaging Service for daily morning Top Trending Shayari push notifications.
 * Supports:
 * - Language-scoped FCM topics (`daily_trending_en`, `daily_trending_hi`, `daily_trending_or`) + `daily_morning_shayari`
 * - Incoming trending batch payloads that upsert fresh verses into Room & refresh today's Morning Batch
 * - Localized notifications with deep-link routing straight to the Shayari Detail dialog.
 */
class ShayariFirebaseMessagingService : FirebaseMessagingService() {

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM Registration Token: $token")
        saveTokenToPreferences(this, token)

        AppLocaleManager.initialize(this)
        DailyTrendingBatchManager.initialize(this)
        syncAllTopicSubscriptions(this)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM received from: ${remoteMessage.from}")
        AppLocaleManager.initialize(this)
        DailyTrendingBatchManager.initialize(this)

        val activeLocale = AppLocaleManager.currentLocale.value
        val data = remoteMessage.data
        val messageType = data[KEY_TYPE] ?: TYPE_DAILY_TRENDING

        val defaultTitle = when (messageType.trim().lowercase()) {
            TYPE_COMMUNITY_UPDATE -> "🏮 " + AppLocaleManager.getString(
                this,
                R.string.notif_community_default_title,
                activeLocale
            )
            TYPE_DAILY_REMINDER -> "🔥 " + AppLocaleManager.getString(
                this,
                R.string.notif_reminder_default_title,
                activeLocale
            )
            else -> "🌅 " + AppLocaleManager.getString(
                this,
                R.string.notif_morning_trending_title,
                activeLocale
            )
        }

        val parsed = parseFcmPayloadAction(
            data = data,
            notificationTitle = remoteMessage.notification?.title,
            notificationBody = remoteMessage.notification?.body,
            fallbackTitle = defaultTitle,
            activeLocale = activeLocale
        )

        when (parsed.kind) {
            FcmPayloadKind.COMMUNITY_UPDATE -> {
                if (!isCommunityUpdatesEnabled(this)) {
                    Log.d(TAG, "Community updates muted by user; skipping notification.")
                    return
                }
                recordLastCommunityMessage(this, "${parsed.title}: ${parsed.body.lines().firstOrNull().orEmpty()}")
                DailyNotificationManager.showCommunityNotification(
                    context = this,
                    title = parsed.title,
                    body = parsed.body,
                    routeTarget = parsed.routeTarget
                )
                return
            }

            FcmPayloadKind.DAILY_REMINDER -> {
                if (!isDailyRemindersEnabled(this)) {
                    Log.d(TAG, "Daily poetry reminders muted by user; skipping notification.")
                    return
                }
                DailyNotificationManager.showDailyReminderNotification(
                    context = this,
                    title = parsed.title,
                    body = parsed.body,
                    shayariId = parsed.shayariId.takeIf { it.isNotBlank() }
                )
                return
            }

            FcmPayloadKind.DAILY_TRENDING -> {
                val shayariId = parsed.shayariId.ifBlank { "fcm_${System.currentTimeMillis()}" }
                val author = data[KEY_AUTHOR] ?: "Classical Master"
                val language = data[KEY_LANGUAGE] ?: activeLocale.contentLanguage.code
                val category = data[KEY_CATEGORY] ?: "love"
                val emotion = data[KEY_EMOTION] ?: "ishq"
                val bodyEn = data[KEY_TRANSLATION_EN].orEmpty()
                val bodyHi = data[KEY_TRANSLATION_HI].orEmpty()
                val bodyOr = data[KEY_TRANSLATION_OR].orEmpty()
                val rawBody = data[KEY_BODY]
                    ?: data[KEY_LINES]
                    ?: remoteMessage.notification?.body
                    ?: parsed.body

                val batchDate = data[KEY_BATCH_DATE].orEmpty()
                val pushSignature = if (batchDate.isNotBlank()) "${batchDate}_$shayariId" else ""
                if (pushSignature.isNotBlank() && isDuplicateBatchPush(this, pushSignature)) {
                    Log.d(TAG, "Skipping duplicate morning FCM batch push: $pushSignature")
                    return
                }
                if (pushSignature.isNotBlank()) {
                    markBatchPushDelivered(this, pushSignature)
                }

                // If the payload carries a fresh trending shayari or daily batch refresh signal, persist it to Room
                if (messageType == TYPE_DAILY_TRENDING || messageType == TYPE_MORNING_BATCH) {
                    val incomingShayari = Shayari(
                        id = shayariId,
                        lines = rawBody,
                        author = author,
                        language = language,
                        emotion = emotion,
                        category = category,
                        translationEnglish = bodyEn,
                        translationHindi = bodyHi,
                        translationOdia = bodyOr,
                        isTrending = true,
                        isDailyPick = true,
                        likesCount = data["likes"]?.toIntOrNull() ?: 120,
                        timestamp = System.currentTimeMillis()
                    )
                    runBlocking(Dispatchers.IO) {
                        withTimeoutOrNull(4500L) {
                            runCatching {
                                DailyTrendingBatchManager.recordIncomingFcmTrendingShayari(
                                    context = applicationContext,
                                    incoming = incomingShayari
                                )
                            }.onFailure { e ->
                                Log.w(TAG, "Failed persisting incoming FCM shayari: ${e.message}")
                            }
                        }
                    }
                }

                showPushNotification(
                    context = this,
                    title = parsed.title,
                    body = parsed.body,
                    shayariId = shayariId,
                    deepLinkUri = parsed.deepLinkUri,
                    author = author,
                    language = activeLocale.nativeLabel
                )
            }
        }
    }

    enum class FcmPayloadKind {
        DAILY_TRENDING,
        COMMUNITY_UPDATE,
        DAILY_REMINDER
    }

    data class ParsedFcmAction(
        val kind: FcmPayloadKind,
        val title: String,
        val body: String,
        val shayariId: String,
        val routeTarget: String,
        val deepLinkUri: String
    )

    companion object {
        private const val TAG = "ShayariFCM"
        const val TOPIC_DAILY_SHAYARI = "daily_morning_shayari"
        const val TOPIC_COMMUNITY_UPDATES = "kavya_community_updates"
        const val TOPIC_DAILY_REMINDERS = "kavya_daily_reminders"

        const val PREFS_NAME = "shayari_fcm_prefs"
        const val PREF_KEY_TOKEN = "fcm_device_token"
        const val PREF_KEY_ACTIVE_LANG_TOPIC = "fcm_active_lang_topic"
        const val PREF_KEY_ACTIVE_MOOD_TOPIC = "fcm_active_mood_topic"
        const val MOOD_TOPIC_PREFIX = "daily_mood_"
        const val PREF_KEY_LAST_BATCH_PUSH = "fcm_last_batch_push_signature"
        const val PREF_KEY_COMMUNITY_UPDATES_ENABLED = "fcm_community_updates_enabled"
        const val PREF_KEY_DAILY_REMINDERS_ENABLED = "fcm_daily_reminders_enabled"
        const val PREF_KEY_LAST_COMMUNITY_MSG = "fcm_last_community_msg"

        const val EXTRA_SHAYARI_ID = "com.example.shayari.EXTRA_SHAYARI_ID"
        const val EXTRA_DEEP_LINK = "com.example.shayari.EXTRA_DEEP_LINK"
        const val EXTRA_COMMUNITY_ROUTE = "com.example.shayari.EXTRA_COMMUNITY_ROUTE"

        const val KEY_TYPE = "type"
        const val KEY_BATCH_DATE = "batch_date"
        const val TYPE_DAILY_TRENDING = "daily_trending"
        const val TYPE_MORNING_BATCH = "daily_trending_batch"
        const val TYPE_COMMUNITY_UPDATE = "community_update"
        const val TYPE_DAILY_REMINDER = "daily_reminder"
        const val KEY_ROUTE_TARGET = "route_target"
        const val KEY_SHAYARI_ID = "shayari_id"
        const val KEY_TITLE = "title"
        const val KEY_TITLE_EN = "title_en"
        const val KEY_TITLE_HI = "title_hi"
        const val KEY_TITLE_OR = "title_or"
        const val KEY_BODY = "body"
        const val KEY_LINES = "lines"
        const val KEY_AUTHOR = "author"
        const val KEY_LANGUAGE = "language"
        const val KEY_CATEGORY = "category"
        const val KEY_EMOTION = "emotion"
        const val KEY_TRANSLATION_EN = "translation_en"
        const val KEY_TRANSLATION_HI = "translation_hi"
        const val KEY_TRANSLATION_OR = "translation_or"
        const val KEY_DEEP_LINK = "deep_link"

        private const val NOTIFICATION_ID_FCM = 2002

        /**
         * Pure helper that classifies an incoming FCM data payload into [FcmPayloadKind]
         * and resolves localized title/body and deep-link routing targets.
         */
        fun parseFcmPayloadAction(
            data: Map<String, String>,
            notificationTitle: String?,
            notificationBody: String?,
            fallbackTitle: String,
            activeLocale: UiLocale
        ): ParsedFcmAction {
            val rawType = data[KEY_TYPE]?.trim()?.lowercase().orEmpty()
            val kind = when (rawType) {
                TYPE_COMMUNITY_UPDATE, "community", "gharana", "challenge" -> FcmPayloadKind.COMMUNITY_UPDATE
                TYPE_DAILY_REMINDER, "reminder", "streak_reminder" -> FcmPayloadKind.DAILY_REMINDER
                else -> FcmPayloadKind.DAILY_TRENDING
            }

            val (title, body) = resolveLocalizedFcmContent(
                data = data,
                notificationTitle = notificationTitle,
                notificationBody = notificationBody,
                fallbackTitle = fallbackTitle,
                activeLocale = activeLocale
            )

            val shayariId = data[KEY_SHAYARI_ID]?.takeIf { it.isNotBlank() }
                ?: data["id"]?.takeIf { it.isNotBlank() }
                ?: ""

            val routeTarget = data[KEY_ROUTE_TARGET]?.takeIf { it.isNotBlank() }
                ?: when (kind) {
                    FcmPayloadKind.COMMUNITY_UPDATE -> "gharana"
                    FcmPayloadKind.DAILY_REMINDER -> "streak"
                    FcmPayloadKind.DAILY_TRENDING -> "detail"
                }

            val defaultUri = when (kind) {
                FcmPayloadKind.COMMUNITY_UPDATE -> "shayari://community?target=$routeTarget"
                FcmPayloadKind.DAILY_REMINDER -> if (shayariId.isNotBlank()) "shayari://detail?id=$shayariId" else "shayari://community?target=streak"
                FcmPayloadKind.DAILY_TRENDING -> "shayari://detail?id=${shayariId.ifBlank { "daily_pick" }}"
            }
            val deepLinkUri = data[KEY_DEEP_LINK]?.takeIf { it.isNotBlank() } ?: defaultUri

            return ParsedFcmAction(
                kind = kind,
                title = title,
                body = body,
                shayariId = shayariId,
                routeTarget = routeTarget,
                deepLinkUri = deepLinkUri
            )
        }

        /**
         * Resolves the localized (title, body) pair from a trilingual backend cron FCM payload
         * for English, Hindi (Devanagari), or Odia scripts.
         */
        fun resolveLocalizedFcmContent(
            data: Map<String, String>,
            notificationTitle: String?,
            notificationBody: String?,
            fallbackTitle: String,
            activeLocale: UiLocale
        ): Pair<String, String> {
            val localizedTitle = when (activeLocale) {
                UiLocale.HINDI -> data[KEY_TITLE_HI]?.takeIf { it.isNotBlank() }
                UiLocale.ODIA -> data[KEY_TITLE_OR]?.takeIf { it.isNotBlank() }
                UiLocale.ENGLISH -> data[KEY_TITLE_EN]?.takeIf { it.isNotBlank() }
            } ?: data[KEY_TITLE]?.takeIf { it.isNotBlank() }
                ?: notificationTitle?.takeIf { it.isNotBlank() }
                ?: fallbackTitle

            val rawBody = data[KEY_BODY]?.takeIf { it.isNotBlank() }
                ?: data[KEY_LINES]?.takeIf { it.isNotBlank() }
                ?: notificationBody?.takeIf { it.isNotBlank() }
                ?: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले"

            val localizedBody = when (activeLocale) {
                UiLocale.HINDI -> data[KEY_TRANSLATION_HI]?.takeIf { it.isNotBlank() } ?: rawBody
                UiLocale.ODIA -> data[KEY_TRANSLATION_OR]?.takeIf { it.isNotBlank() } ?: rawBody
                UiLocale.ENGLISH -> data[KEY_TRANSLATION_EN]?.takeIf { it.isNotBlank() } ?: rawBody
            }
            return localizedTitle to localizedBody
        }

        private fun isDuplicateBatchPush(context: Context, signature: String): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(PREF_KEY_LAST_BATCH_PUSH, null) == signature
        }

        private fun markBatchPushDelivered(context: Context, signature: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(PREF_KEY_LAST_BATCH_PUSH, signature).apply()
        }

        fun saveTokenToPreferences(context: Context, token: String) {
            val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(PREF_KEY_TOKEN, token).apply()
        }

        fun getSavedToken(context: Context): String? {
            val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(PREF_KEY_TOKEN, null)
        }

        fun getActiveLanguageTopic(locale: UiLocale = AppLocaleManager.currentLocale.value): String {
            return locale.fcmTopicName
        }

        /**
         * Pure helper mapping a reader's preferred poetic mood/emotion to a sanitized FCM topic name
         * (e.g., `"ishq"` -> `"daily_mood_ishq"`) for personalized morning trending broadcasts.
         */
        fun resolveMoodTopic(emotionCode: String?): String {
            val cleaned = emotionCode
                ?.trim()
                ?.lowercase()
                ?.replace(Regex("[^a-z0-9_]"), "")
                .orEmpty()
                .ifBlank { "ishq" }
            return "$MOOD_TOPIC_PREFIX$cleaned"
        }

        fun getActiveMoodTopic(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(PREF_KEY_ACTIVE_MOOD_TOPIC, null) ?: resolveMoodTopic("ishq")
        }

        /**
         * Persists and syncs the reader's preferred poetic mood topic (`daily_mood_<emotion>`),
         * unsubscribing the previously active mood topic when it changes.
         */
        fun syncMoodTopic(context: Context, emotionCode: String?) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val previousTopic = prefs.getString(PREF_KEY_ACTIVE_MOOD_TOPIC, null)
            val targetTopic = resolveMoodTopic(emotionCode)
            prefs.edit().putString(PREF_KEY_ACTIVE_MOOD_TOPIC, targetTopic).apply()

            if (!DailyTrendingBatchManager.batchState.value.fcmDailyPushEnabled || !canSyncFcm(context)) {
                return
            }

            runCatching {
                val fcm = FirebaseMessaging.getInstance()
                if (!previousTopic.isNullOrBlank() && previousTopic != targetTopic) {
                    fcm.unsubscribeFromTopic(previousTopic)
                        .addOnFailureListener { e ->
                            Log.d(TAG, "Mood topic unsubscribe deferred ($previousTopic): ${e.message}")
                        }
                }
                fcm.subscribeToTopic(targetTopic)
                    .addOnSuccessListener {
                        Log.i(TAG, "Subscribed to personalized mood FCM topic: $targetTopic")
                    }
                    .addOnFailureListener { e ->
                        Log.d(TAG, "Mood topic subscribe deferred ($targetTopic): ${e.message}")
                    }
            }.onFailure { e ->
                Log.w(TAG, "syncMoodTopic note: ${e.message}")
            }
        }

        /**
         * Pure policy helper determining whether remote FCM/FIS network RPCs should execute.
         * Skips virtualized emulators, Robolectric JVM tests, and offline/unvalidated networks
         * so startup does not spam FirebaseInstallationsException when FIS is unreachable.
         */
        fun shouldSyncFcmWithServer(
            isEmulator: Boolean,
            isRobolectric: Boolean,
            hasValidatedNetwork: Boolean
        ): Boolean = !isEmulator && !isRobolectric && hasValidatedNetwork

        private fun hasValidatedNetwork(context: Context): Boolean {
            return runCatching {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return false
                val activeNetwork = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }.getOrDefault(false)
        }

        private fun canSyncFcm(context: Context): Boolean {
            val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
            return shouldSyncFcmWithServer(
                isEmulator = AdMobManager.isEmulatorDevice,
                isRobolectric = isRobolectric,
                hasValidatedNetwork = hasValidatedNetwork(context)
            )
        }

        /**
         * Subscribes the device to the primary daily topic plus the user's selected language topic
         * (`daily_trending_en`, `daily_trending_hi`, or `daily_trending_or`), unsubscribing other locales.
         */
        fun syncLanguageTopic(context: Context, locale: UiLocale) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val targetTopic = locale.fcmTopicName
            prefs.edit().putString(PREF_KEY_ACTIVE_LANG_TOPIC, targetTopic).apply()

            if (!DailyTrendingBatchManager.batchState.value.fcmDailyPushEnabled) {
                return
            }
            if (!canSyncFcm(context)) {
                return
            }

            runCatching {
                val fcm = FirebaseMessaging.getInstance()
                UiLocale.entries.forEach { entry ->
                    if (entry == locale) {
                        fcm.subscribeToTopic(entry.fcmTopicName)
                            .addOnSuccessListener {
                                Log.i(TAG, "Subscribed to language FCM topic: ${entry.fcmTopicName}")
                            }
                            .addOnFailureListener { e ->
                                Log.d(TAG, "Language topic subscribe deferred (${entry.fcmTopicName}): ${e.message}")
                            }
                    } else {
                        fcm.unsubscribeFromTopic(entry.fcmTopicName)
                            .addOnFailureListener { e ->
                                Log.d(TAG, "Language topic unsubscribe deferred (${entry.fcmTopicName}): ${e.message}")
                            }
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "syncLanguageTopic note: ${e.message}")
            }
        }

        fun setDailyPushSubscription(context: Context, enabled: Boolean) {
            val activeLocale = AppLocaleManager.currentLocale.value
            if (!canSyncFcm(context)) {
                return
            }
            runCatching {
                val fcm = FirebaseMessaging.getInstance()
                if (enabled) {
                    subscribeToDailyTopics(context, activeLocale)
                } else {
                    fcm.unsubscribeFromTopic(TOPIC_DAILY_SHAYARI)
                        .addOnFailureListener { e ->
                            Log.d(TAG, "Daily topic unsubscribe deferred: ${e.message}")
                        }
                    UiLocale.entries.forEach { entry ->
                        fcm.unsubscribeFromTopic(entry.fcmTopicName)
                            .addOnFailureListener { e ->
                                Log.d(TAG, "Language topic unsubscribe deferred (${entry.fcmTopicName}): ${e.message}")
                            }
                    }
                    Log.i(TAG, "Unsubscribed from daily FCM topics")
                }
            }.onFailure { e ->
                Log.w(TAG, "setDailyPushSubscription note: ${e.message}")
            }
        }

        private fun subscribeToDailyTopics(context: Context, locale: UiLocale) {
            if (!canSyncFcm(context)) {
                return
            }
            runCatching {
                val fcm = FirebaseMessaging.getInstance()
                fcm.subscribeToTopic(TOPIC_DAILY_SHAYARI)
                    .addOnSuccessListener {
                        Log.i(TAG, "Subscribed to FCM topic: $TOPIC_DAILY_SHAYARI")
                    }
                    .addOnFailureListener { e ->
                        Log.d(TAG, "Daily topic subscribe deferred: ${e.message}")
                    }
                syncLanguageTopic(context, locale)
            }.onFailure { e ->
                Log.w(TAG, "subscribeToDailyTopics note: ${e.message}")
            }
        }

        fun isCommunityUpdatesEnabled(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(PREF_KEY_COMMUNITY_UPDATES_ENABLED, true)
        }

        fun isDailyRemindersEnabled(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(PREF_KEY_DAILY_REMINDERS_ENABLED, true)
        }

        private fun recordLastCommunityMessage(context: Context, summary: String) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(PREF_KEY_LAST_COMMUNITY_MSG, summary)
                .apply()
        }

        fun setCommunityUpdatesEnabled(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_KEY_COMMUNITY_UPDATES_ENABLED, enabled)
                .apply()
            runCatching {
                if (enabled) {
                    CommunityUpdateScheduler.scheduleCommunityDigest(context)
                } else {
                    CommunityUpdateScheduler.cancelCommunityDigest(context)
                }
                if (canSyncFcm(context)) {
                    val fcm = FirebaseMessaging.getInstance()
                    if (enabled) {
                        fcm.subscribeToTopic(TOPIC_COMMUNITY_UPDATES)
                            .addOnFailureListener { e ->
                                Log.d(TAG, "Community topic subscribe deferred: ${e.message}")
                            }
                    } else {
                        fcm.unsubscribeFromTopic(TOPIC_COMMUNITY_UPDATES)
                            .addOnFailureListener { e ->
                                Log.d(TAG, "Community topic unsubscribe deferred: ${e.message}")
                            }
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "setCommunityUpdatesEnabled note: ${e.message}")
            }
        }

        fun setDailyRemindersEnabled(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_KEY_DAILY_REMINDERS_ENABLED, enabled)
                .apply()
            runCatching {
                if (enabled) {
                    StreakReminderScheduler.scheduleDailyReminder(context)
                } else {
                    StreakReminderScheduler.cancelDailyReminder(context)
                }
                if (canSyncFcm(context)) {
                    val fcm = FirebaseMessaging.getInstance()
                    if (enabled) {
                        fcm.subscribeToTopic(TOPIC_DAILY_REMINDERS)
                            .addOnFailureListener { e ->
                                Log.d(TAG, "Reminders topic subscribe deferred: ${e.message}")
                            }
                    } else {
                        fcm.unsubscribeFromTopic(TOPIC_DAILY_REMINDERS)
                            .addOnFailureListener { e ->
                                Log.d(TAG, "Reminders topic unsubscribe deferred: ${e.message}")
                            }
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "setDailyRemindersEnabled note: ${e.message}")
            }
        }

        fun syncAllTopicSubscriptions(context: Context) {
            if (!canSyncFcm(context)) {
                return
            }
            val activeLocale = AppLocaleManager.currentLocale.value
            if (DailyTrendingBatchManager.batchState.value.fcmDailyPushEnabled) {
                subscribeToDailyTopics(context, activeLocale)
            }
            runCatching {
                val fcm = FirebaseMessaging.getInstance()
                if (isCommunityUpdatesEnabled(context)) {
                    fcm.subscribeToTopic(TOPIC_COMMUNITY_UPDATES)
                        .addOnFailureListener { e ->
                            Log.d(TAG, "Community topic subscribe deferred: ${e.message}")
                        }
                } else {
                    fcm.unsubscribeFromTopic(TOPIC_COMMUNITY_UPDATES)
                        .addOnFailureListener { e ->
                            Log.d(TAG, "Community topic unsubscribe deferred: ${e.message}")
                        }
                }
                if (isDailyRemindersEnabled(context)) {
                    fcm.subscribeToTopic(TOPIC_DAILY_REMINDERS)
                        .addOnFailureListener { e ->
                            Log.d(TAG, "Reminders topic subscribe deferred: ${e.message}")
                        }
                } else {
                    fcm.unsubscribeFromTopic(TOPIC_DAILY_REMINDERS)
                        .addOnFailureListener { e ->
                            Log.d(TAG, "Reminders topic unsubscribe deferred: ${e.message}")
                        }
                }
            }.onFailure { e ->
                Log.w(TAG, "syncAllTopicSubscriptions note: ${e.message}")
            }
        }

        /**
         * Initialize FCM on app startup: ensures notification channels exist,
         * registers general + language-scoped + community/reminder topic subscriptions,
         * and retrieves the device token only when FIS/FCM is reachable on real devices.
         */
        fun initialize(context: Context, onTokenRetrieved: ((String) -> Unit)? = null) {
            DailyNotificationManager.createNotificationChannel(context)
            AppLocaleManager.initialize(context)
            DailyTrendingBatchManager.initialize(context)

            if (!canSyncFcm(context)) {
                Log.d(TAG, "Deferred remote FCM/FIS registration (emulator or offline network)")
                return
            }

            try {
                val fcm = FirebaseMessaging.getInstance()
                fcm.isAutoInitEnabled = true
                fcm.token
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val token = task.result
                            Log.d(TAG, "Retrieved FCM Token: $token")
                            saveTokenToPreferences(context, token)
                            onTokenRetrieved?.invoke(token)
                        } else {
                            Log.d(TAG, "FCM token fetch deferred: ${task.exception?.message}")
                        }
                    }

                syncAllTopicSubscriptions(context)
            } catch (e: Exception) {
                Log.w(TAG, "FirebaseMessaging initialization fallback: ${e.message}")
            }
        }

        /**
         * Shows a localized push notification that deep links straight to the Shayari Details View.
         */
        fun showPushNotification(
            context: Context,
            title: String,
            body: String,
            shayariId: String,
            deepLinkUri: String = "shayari://detail?id=$shayariId",
            author: String = "",
            language: String = ""
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return
                }
            }

            DailyNotificationManager.createNotificationChannel(context)
            val activeLocale = AppLocaleManager.currentLocale.value
            val summaryText = AppLocaleManager.getString(
                context,
                R.string.notif_morning_trending_summary,
                activeLocale
            )
            val readActionLabel = AppLocaleManager.getString(
                context,
                R.string.notif_morning_trending_action,
                activeLocale
            )

            val contentIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse(deepLinkUri)
                putExtra(EXTRA_SHAYARI_ID, shayariId)
                putExtra(EXTRA_DEEP_LINK, deepLinkUri)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                shayariId.hashCode(),
                contentIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val bigTextContent = if (author.isNotBlank()) {
                val langSuffix = if (language.isNotBlank()) " • $language" else ""
                "$body\n\n— $author$langSuffix"
            } else {
                body
            }

            val notification = NotificationCompat.Builder(
                context,
                DailyNotificationManager.FCM_BACKEND_CHANNEL_ID
            )
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body.lines().firstOrNull() ?: body)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(title)
                        .bigText(bigTextContent)
                        .setSummaryText(summaryText)
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .addAction(
                    android.R.drawable.ic_menu_view,
                    readActionLabel,
                    pendingIntent
                )
                .build()

            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(NOTIFICATION_ID_FCM, notification)
        }

        /**
         * Dispatches a localized FCM-style push notification featuring today's #1 Top Trending Shayari
         * from the Daily Morning Batch (adapted to the active English/Hindi/Odia locale).
         */
        fun simulateDailyMorningFcmPush(context: Context, customShayari: Shayari? = null) {
            CoroutineScope(Dispatchers.IO).launch {
                AppLocaleManager.initialize(context)
                DailyTrendingBatchManager.initialize(context)
                val database = AppDatabase.getDatabase(context)
                val dao = database.shayariDao()

                val batchTopId = DailyTrendingBatchManager.batchState.value.topTrendingId
                val allApproved = dao.getAllApprovedShayaris().firstOrNull().orEmpty().map { it.toDomain() }
                val targetShayari = customShayari
                    ?: allApproved.firstOrNull { it.id == batchTopId }
                    ?: dao.getDailyPick().firstOrNull()?.toDomain()
                    ?: allApproved.firstOrNull()

                if (targetShayari != null) {
                    DailyTrendingBatchManager.dispatchMorningTopTrendingNotification(
                        context = context,
                        dao = dao,
                        topTrending = targetShayari
                    )
                } else {
                    val activeLocale = AppLocaleManager.currentLocale.value
                    val title = "🌅 " + AppLocaleManager.getString(
                        context,
                        R.string.notif_morning_trending_title,
                        activeLocale
                    )
                    showPushNotification(
                        context = context,
                        title = title,
                        body = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले",
                        shayariId = "s1",
                        deepLinkUri = "shayari://detail?id=s1",
                        author = "Mirza Ghalib",
                        language = activeLocale.nativeLabel
                    )
                }
            }
        }

        /**
         * Simulates an incoming Community & Mehfil FCM push update localized for EN / HI / OR.
         */
        fun simulateCommunityUpdateFcmPush(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                AppLocaleManager.initialize(context)
                com.example.data.local.GharanaClubManager.initialize(context)
                com.example.data.local.PoeticChallengeManager.initialize(context)
                val activeLocale = AppLocaleManager.currentLocale.value
                val club = com.example.data.local.GharanaClubManager.clubs.value.firstOrNull()
                val challenge = com.example.data.local.PoeticChallengeManager.state.value.currentPrompt

                val payload = mapOf(
                    KEY_TYPE to TYPE_COMMUNITY_UPDATE,
                    KEY_ROUTE_TARGET to "gharana",
                    KEY_TITLE_EN to "🏮 Mehfil & Gharana Update",
                    KEY_TITLE_HI to "🏮 महफ़िल और घराना समुदाय अपडेट",
                    KEY_TITLE_OR to "🏮 ମେହଫିଲ୍ ଓ ଘରାନା ସମ୍ପ୍ରଦାୟ ଅପଡେଟ୍",
                    KEY_TRANSLATION_EN to "New prompt in ${club?.name ?: "Gharana Circle"}: ${challenge.title} (Radif: ${challenge.targetRadif}). Join fellow poets!",
                    KEY_TRANSLATION_HI to "${club?.name ?: "घराना मंडल"} में नया विषय: ${challenge.title} (रदीफ़: ${challenge.targetRadif})। आज की महफ़िल में शामिल हों!",
                    KEY_TRANSLATION_OR to "${club?.name ?: "ଘରାନା କ୍ଲବ୍"} ରେ ନୂଆ ବିଷୟ: ${challenge.title} (ରଦୀଫ୍: ${challenge.targetRadif})। ଆଜିର ମେହଫିଲରେ ଯୋଗ ଦିଅନ୍ତୁ!"
                )
                val parsed = parseFcmPayloadAction(
                    data = payload,
                    notificationTitle = null,
                    notificationBody = null,
                    fallbackTitle = "🏮 Kavya Community Update",
                    activeLocale = activeLocale
                )
                recordLastCommunityMessage(context, "${parsed.title}: ${parsed.body}")
                DailyNotificationManager.showCommunityNotification(
                    context = context,
                    title = parsed.title,
                    body = parsed.body,
                    routeTarget = parsed.routeTarget
                )
            }
        }

        /**
         * Simulates an incoming Daily Poetry Reminder FCM push localized for EN / HI / OR.
         */
        fun simulateDailyReminderFcmPush(context: Context, customShayari: Shayari? = null) {
            CoroutineScope(Dispatchers.IO).launch {
                AppLocaleManager.initialize(context)
                com.example.data.local.PoeticStreakManager.initialize(context)
                val activeLocale = AppLocaleManager.currentLocale.value
                val streak = com.example.data.local.PoeticStreakManager.streakState.value.currentStreak
                val database = AppDatabase.getDatabase(context)
                val dao = database.shayariDao()
                val target = customShayari
                    ?: dao.getDailyPick().firstOrNull()?.toDomain()
                    ?: dao.getAllApprovedShayaris().firstOrNull()?.firstOrNull()?.toDomain()

                val versePreview = if (target != null) {
                    DailyTrendingBatchManager.resolveLocalizedLinesForShayari(dao, target, activeLocale)
                        .lines().firstOrNull().orEmpty()
                } else {
                    "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले"
                }

                val payload = mapOf(
                    KEY_TYPE to TYPE_DAILY_REMINDER,
                    KEY_SHAYARI_ID to (target?.id ?: "daily_pick"),
                    KEY_ROUTE_TARGET to "streak",
                    KEY_TITLE_EN to "🔥 Daily Poetry Moment (${streak}-Day Streak)",
                    KEY_TITLE_HI to "🔥 आज का काव्य रिमाइंडर (${streak} दिन की स्ट्रीक)",
                    KEY_TITLE_OR to "🔥 ଦୈନିକ କବିତା ରିମାଇଣ୍ଡର (${streak} ଦିନର ଧାରା)",
                    KEY_TRANSLATION_EN to "Take a quiet minute for verse: \"$versePreview\"",
                    KEY_TRANSLATION_HI to "आज के शेर के लिए एक शांत पल निकालें: \"$versePreview\"",
                    KEY_TRANSLATION_OR to "ଆଜିର କବିତା ପାଇଁ କିଛି ସମୟ ଦିଅନ୍ତୁ: \"$versePreview\""
                )
                val parsed = parseFcmPayloadAction(
                    data = payload,
                    notificationTitle = null,
                    notificationBody = null,
                    fallbackTitle = "🔥 Daily Poetry Reminder",
                    activeLocale = activeLocale
                )
                DailyNotificationManager.showDailyReminderNotification(
                    context = context,
                    title = parsed.title,
                    body = parsed.body,
                    shayariId = parsed.shayariId.takeIf { it.isNotBlank() }
                )
            }
        }
    }
}
