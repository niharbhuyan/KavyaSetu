package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.JawabNamaManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JawabNamaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        JawabNamaManager.initialize(context)
        val room = JawabNamaManager.state.value
        val latest = room.latestExchange

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_jawab_nama)
            views.setTextViewText(R.id.jawab_widget_header, "💌 Jawab-Nama • ${room.roomCode}")
            val timeStr = if (latest != null) {
                SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(latest.timestampMillis))
            } else {
                "Ready"
            }
            views.setTextViewText(R.id.jawab_widget_time, timeStr)
            views.setTextViewText(
                R.id.jawab_widget_verse,
                latest?.lines ?: "Send a couplet with your pair code to appear here."
            )
            views.setTextViewText(
                R.id.jawab_widget_sender,
                "— ${latest?.senderName ?: room.partnerName}"
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_JAWAB_NAMA, true)
            }
            val openPending = PendingIntent.getActivity(
                context,
                9400 + appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.jawab_widget_root, openPending)
            views.setOnClickPendingIntent(R.id.jawab_widget_reply_pill, openPending)

            val refreshIntent = Intent(context, JawabNamaWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_JAWAB
            }
            views.setOnClickPendingIntent(
                R.id.jawab_widget_btn_refresh,
                PendingIntent.getBroadcast(
                    context,
                    9500 + appWidgetId,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_JAWAB) {
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_JAWAB = "com.example.widget.ACTION_REFRESH_JAWAB"
        const val EXTRA_OPEN_JAWAB_NAMA = "extra_open_jawab_nama"

        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val comp = ComponentName(context, JawabNamaWidgetProvider::class.java)
            val ids = mgr.getAppWidgetIds(comp)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, JawabNamaWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }

        fun pinWidgetToHomeScreen(context: Context, onResult: (Boolean) -> Unit = {}) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
                val provider = ComponentName(context, JawabNamaWidgetProvider::class.java)
                if (appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
                    val pending = PendingIntent.getBroadcast(
                        context,
                        9601,
                        Intent(context, JawabNamaWidgetProvider::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    appWidgetManager.requestPinAppWidget(provider, null, pending)
                    onResult(true)
                    return
                }
            }
            onResult(false)
        }
    }
}
