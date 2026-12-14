package com.example.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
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
        if (DailyTrendingBatchManager.batchState.value.fcmDailyPushEnabled) {
            subscribeToDailyTopics(this, AppLocaleManager.currentLocale.value)
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM received from: ${remoteMessage.from}")
        AppLocaleManager.initialize(this)
        DailyTrendingBatchManager.initialize(this)

        val activeLocale = AppLocaleManager.currentLocale.value
        val data = remoteMessage.data
        val messageType = data[KEY_TYPE] ?: TYPE_DAILY_TRENDING
        val shayariId = data[KEY_SHAYARI_ID]
            ?: data["id"]
            ?: "fcm_${System.currentTimeMillis()}"

        val localizedDefaultTitle = "🌅 " + AppLocaleManager.getString(
            this,
            R.string.notif_morning_trending_title,
            activeLocale
        )

        val title = resolveLocalizedFcmContent(
            data = data,
            notificationTitle = remoteMessage.notification?.title,
            notificationBody = remoteMessage.notification?.body,
            fallbackTitle = localizedDefaultTitle,
            activeLocale = activeLocale
        ).first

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
            ?: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले"

        val adaptedBody = resolveLocalizedFcmContent(
            data = data,
            notificationTitle = remoteMessage.notification?.title,
            notificationBody = remoteMessage.notification?.body,
            fallbackTitle = localizedDefaultTitle,
            activeLocale = activeLocale
        ).second

        val batchDate = data[KEY_BATCH_DATE].orEmpty()
        val pushSignature = if (batchDate.isNotBlank()) "${batchDate}_$shayariId" else ""
        if (pushSignature.isNotBlank() && isDuplicateBatchPush(this, pushSignature)) {
            Log.d(TAG, "Skipping duplicate morning FCM batch push: $pushSignature")
            return
        }
        if (pushSignature.isNotBlank()) {
            markBatchPushDelivered(this, pushSignature)
        }

        val deepLinkUri = data[KEY_DEEP_LINK] ?: "shayari://detail?id=$shayariId"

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
            title = title,
            body = adaptedBody,
            shayariId = shayariId,
            deepLinkUri = deepLinkUri,
            author = author,
            language = activeLocale.nativeLabel
        )
    }

    companion object {
        private const val TAG = "ShayariFCM"
        const val TOPIC_DAILY_SHAYARI = "daily_morning_shayari"
        const val PREFS_NAME = "shayari_fcm_prefs"
        const val PREF_KEY_TOKEN = "fcm_device_token"
        const val PREF_KEY_ACTIVE_LANG_TOPIC = "fcm_active_lang_topic"
        const val PREF_KEY_LAST_BATCH_PUSH = "fcm_last_batch_push_signature"

        const val EXTRA_SHAYARI_ID = "com.example.shayari.EXTRA_SHAYARI_ID"
        const val EXTRA_DEEP_LINK = "com.example.shayari.EXTRA_DEEP_LINK"

        const val KEY_TYPE = "type"
        const val KEY_BATCH_DATE = "batch_date"
        const val TYPE_DAILY_TRENDING = "daily_trending"
        const val TYPE_MORNING_BATCH = "daily_trending_batch"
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

            runCatching {
                val fcm = FirebaseMessaging.getInstance()
                UiLocale.entries.forEach { entry ->
                    if (entry == locale) {
                        fcm.subscribeToTopic(entry.fcmTopicName)
                            .addOnSuccessListener {
                                Log.i(TAG, "Subscribed to language FCM topic: ${entry.fcmTopicName}")
                            }
                    } else {
                        fcm.unsubscribeFromTopic(entry.fcmTopicName)
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "syncLanguageTopic note: ${e.message}")
            }
        }

        fun setDailyPushSubscription(context: Context, enabled: Boolean) {
            val activeLocale = AppLocaleManager.currentLocale.value
            runCatching {
                val fcm = FirebaseMessaging.getInstance()
                if (enabled) {
                    subscribeToDailyTopics(context, activeLocale)
                } else {
                    fcm.unsubscribeFromTopic(TOPIC_DAILY_SHAYARI)
                    UiLocale.entries.forEach { fcm.unsubscribeFromTopic(it.fcmTopicName) }
                    Log.i(TAG, "Unsubscribed from daily FCM topics")
                }
            }.onFailure { e ->
                Log.w(TAG, "setDailyPushSubscription note: ${e.message}")
            }
        }

        private fun subscribeToDailyTopics(context: Context, locale: UiLocale) {
            runCatching {
                val fcm = FirebaseMessaging.getInstance()
                fcm.subscribeToTopic(TOPIC_DAILY_SHAYARI)
                    .addOnSuccessListener {
                        Log.i(TAG, "Subscribed to FCM topic: $TOPIC_DAILY_SHAYARI")
                    }
                syncLanguageTopic(context, locale)
            }.onFailure { e ->
                Log.w(TAG, "subscribeToDailyTopics note: ${e.message}")
            }
        }

        /**
         * Initialize FCM on app startup: ensures notification channel exists,
         * registers general + language-scoped topic subscriptions, and retrieves the device token.
         */
        fun initialize(context: Context, onTokenRetrieved: ((String) -> Unit)? = null) {
            DailyNotificationManager.createNotificationChannel(context)
            AppLocaleManager.initialize(context)
            DailyTrendingBatchManager.initialize(context)

            try {
                FirebaseMessaging.getInstance().token
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val token = task.result
                            Log.d(TAG, "Retrieved FCM Token: $token")
                            saveTokenToPreferences(context, token)
                            onTokenRetrieved?.invoke(token)
                        } else {
                            Log.w(TAG, "Fetching FCM registration token failed", task.exception)
                        }
                    }

                if (DailyTrendingBatchManager.batchState.value.fcmDailyPushEnabled) {
                    subscribeToDailyTopics(context, AppLocaleManager.currentLocale.value)
                }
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
    }
}
