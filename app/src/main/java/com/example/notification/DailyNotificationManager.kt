package com.example.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.sync.DailyTrendingBatchManager
import com.example.util.AppLocaleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class DailyNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AppLocaleManager.initialize(context)
                DailyTrendingBatchManager.initialize(context)
                val state = DailyTrendingBatchManager.batchState.value

                if (state.autoMorningUpdateEnabled || state.fcmDailyPushEnabled) {
                    DailyTrendingBatchManager.refreshMorningTrendingBatch(
                        context = context,
                        triggerPushNotification = state.fcmDailyPushEnabled,
                        forceRefresh = true
                    )
                }

                // Re-schedule for next morning at user's chosen time
                if (state.fcmDailyPushEnabled) {
                    DailyNotificationManager.scheduleDailyMorningAlarm(
                        context = context,
                        hourOfDay = state.deliveryHour,
                        minute = state.deliveryMinute
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

object DailyNotificationManager {
    const val CHANNEL_ID = "daily_shayari_channel"
    const val FCM_BACKEND_CHANNEL_ID = "shayari_daily_channel"
    const val CHANNEL_COMMUNITY_ID = "kavya_community_updates_channel"
    const val CHANNEL_REMINDERS_ID = "kavya_daily_reminders_channel"
    private const val NOTIFICATION_ID = 1001
    private const val NOTIFICATION_ID_COMMUNITY = 2003
    private const val NOTIFICATION_ID_REMINDER = 2004

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val activeLocale = AppLocaleManager.currentLocale.value
            val name = AppLocaleManager.getString(
                context,
                R.string.daily_notification_channel_name,
                activeLocale
            )
            val descriptionText = AppLocaleManager.getString(
                context,
                R.string.daily_notification_channel_desc,
                activeLocale
            )
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            listOf(FCM_BACKEND_CHANNEL_ID, CHANNEL_ID).distinct().forEach { channelId ->
                val channel = NotificationChannel(
                    channelId,
                    name,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = descriptionText
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val communityChannel = NotificationChannel(
                CHANNEL_COMMUNITY_ID,
                context.getString(R.string.community_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.community_notification_channel_desc)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(communityChannel)

            val remindersChannel = NotificationChannel(
                CHANNEL_REMINDERS_ID,
                context.getString(R.string.reminder_notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.reminder_notification_channel_desc)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(remindersChannel)
        }
    }

    fun scheduleDailyMorningAlarm(
        context: Context,
        hourOfDay: Int = 8,
        minute: Int = 0
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        } catch (e: SecurityException) {
            // Alarm permission handling
        }
    }

    fun cancelDailyMorningAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { alarmManager.cancel(pendingIntent) }
    }

    fun showNotification(context: Context, title: String, content: String, shayariId: String? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        createNotificationChannel(context)
        val activeLocale = AppLocaleManager.currentLocale.value
        val readActionLabel = AppLocaleManager.getString(
            context,
            R.string.notif_morning_trending_action,
            activeLocale
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            if (!shayariId.isNullOrBlank()) {
                data = android.net.Uri.parse("shayari://detail?id=$shayariId")
                putExtra(ShayariFirebaseMessagingService.EXTRA_SHAYARI_ID, shayariId)
                putExtra(ShayariFirebaseMessagingService.EXTRA_DEEP_LINK, "shayari://detail?id=$shayariId")
            }
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (shayariId ?: "default").hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content.lines().firstOrNull() ?: content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .apply {
                if (!shayariId.isNullOrBlank()) {
                    addAction(
                        android.R.drawable.ic_menu_view,
                        readActionLabel,
                        pendingIntent
                    )
                }
            }
            .build()

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    fun showUpdateNotification(context: Context, updateInfo: com.example.update.AppUpdateInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra("open_update_dialog", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            9922,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("✨ Kavya Setu Update: ${updateInfo.latestVersionName}")
            .setContentText("New poetry studio features & AMOLED wallpapers ready!")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Version ${updateInfo.latestVersionName} is available.\n• Daily Morning Trending Batch & FCM\n• Multilingual Devanagari & Odia Scripts\n• Tarannum Audio Reels & Wallpapers"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1002, notification)
    }

    fun showCommunityNotification(
        context: Context,
        title: String,
        body: String,
        routeTarget: String = "community",
        notificationId: Int = NOTIFICATION_ID_COMMUNITY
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

        createNotificationChannel(context)
        val activeLocale = AppLocaleManager.currentLocale.value
        val openLabel = AppLocaleManager.getString(
            context,
            R.string.notif_community_action,
            activeLocale
        )
        val summaryText = AppLocaleManager.getString(
            context,
            R.string.notif_community_summary,
            activeLocale
        )

        val safeTarget = routeTarget.ifBlank { "community" }
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = android.net.Uri.parse("shayari://community?target=$safeTarget")
            putExtra(ShayariFirebaseMessagingService.EXTRA_COMMUNITY_ROUTE, safeTarget)
            putExtra(ShayariFirebaseMessagingService.EXTRA_DEEP_LINK, "shayari://community?target=$safeTarget")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("community_$safeTarget").hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_COMMUNITY_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body.lines().firstOrNull() ?: body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body)
                    .setSummaryText(summaryText)
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_menu_compass,
                openLabel,
                pendingIntent
            )
            .build()

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, notification)
    }

    fun showDailyReminderNotification(
        context: Context,
        title: String,
        body: String,
        shayariId: String? = null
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

        createNotificationChannel(context)
        val activeLocale = AppLocaleManager.currentLocale.value
        val openLabel = AppLocaleManager.getString(
            context,
            R.string.notif_reminder_action,
            activeLocale
        )
        val summaryText = AppLocaleManager.getString(
            context,
            R.string.notif_reminder_summary,
            activeLocale
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(ShayariFirebaseMessagingService.EXTRA_COMMUNITY_ROUTE, "streak")
            putExtra(DailyPoeticStreakReminderWorker.EXTRA_OPEN_STREAK, true)
            if (!shayariId.isNullOrBlank()) {
                data = android.net.Uri.parse("shayari://detail?id=$shayariId")
                putExtra(ShayariFirebaseMessagingService.EXTRA_SHAYARI_ID, shayariId)
                putExtra(ShayariFirebaseMessagingService.EXTRA_DEEP_LINK, "shayari://detail?id=$shayariId")
            } else {
                data = android.net.Uri.parse("shayari://community?target=streak")
            }
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("reminder_${shayariId ?: "streak"}").hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body.lines().firstOrNull() ?: body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body)
                    .setSummaryText(summaryText)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_menu_view,
                openLabel,
                pendingIntent
            )
            .build()

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID_REMINDER, notification)
    }
}
