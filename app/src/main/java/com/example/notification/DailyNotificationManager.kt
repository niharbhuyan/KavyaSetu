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
    private const val NOTIFICATION_ID = 1001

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
}
