package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.PoeticStreakManager
import com.example.data.local.PoeticStreakState
import com.example.data.model.Emotion
import com.example.data.model.Language
import com.example.data.model.PoemCategory
import com.example.data.model.Shayari
import com.example.data.repository.ShayariOfTheDayManager
import com.example.notification.ShayariFirebaseMessagingService
import com.example.sync.DailyTrendingBatchManager
import com.example.util.AppLocaleManager
import com.example.util.UiLocale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ShayariDailyWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"
        const val ACTION_PREV_WIDGET_SHAYARI = "com.example.widget.ACTION_PREV_WIDGET_SHAYARI"
        const val ACTION_NEXT_WIDGET_SHAYARI = "com.example.widget.ACTION_NEXT_WIDGET_SHAYARI"
        const val ACTION_SET_WIDGET_MOOD = "com.example.widget.ACTION_SET_WIDGET_MOOD"
        const val ACTION_CYCLE_WIDGET_LANGUAGE = "com.example.widget.ACTION_CYCLE_WIDGET_LANGUAGE"
        const val EXTRA_WIDGET_MOOD = "extra_widget_mood"
        const val EXTRA_AUTO_RECITE = "extra_auto_recite"
        const val PREFS_NAME = "kavya_setu_daily_widget_prefs"
        const val PREF_KEY_LAST_DATE = "pref_widget_last_date"
        const val PREF_KEY_OFFSET = "pref_widget_offset"
        const val PREF_KEY_MOOD = "pref_widget_mood_filter"
        const val PREF_KEY_WIDGET_LANG_OVERRIDE = "pref_widget_lang_override"
        private const val WIDGET_ALARM_REQUEST_CODE = 9988

        /**
         * Formats the localized Daily Poetry Streak label shown on the Home screen widget.
         */
        fun formatWidgetStreakLabel(streakDays: Int, locale: UiLocale): String = when (locale) {
            UiLocale.HINDI -> "🔥 $streakDays दिन की लड़ी"
            UiLocale.ODIA -> "🔥 $streakDays ଦିନର ଧାରା"
            UiLocale.ENGLISH -> "🔥 $streakDays-Day Streak"
        }

        /**
         * Formats the localized Featured Shayari Picker position counter (1-indexed).
         */
        fun formatWidgetPickerCounter(currentPosition: Int, totalCount: Int, locale: UiLocale): String {
            val safeTotal = totalCount.coerceAtLeast(1)
            val safePos = currentPosition.coerceIn(1, safeTotal)
            return when (locale) {
                UiLocale.HINDI -> "☀️ आज का शेर #$safePos/$safeTotal"
                UiLocale.ODIA -> "☀️ ଆଜିର କବିତା #$safePos/$safeTotal"
                UiLocale.ENGLISH -> "☀️ Featured Pick #$safePos/$safeTotal"
            }
        }

        /**
         * Resolves the 1-indexed picker position for a given date key, offset, and collection size.
         */
        fun resolvePickerPosition(
            totalCount: Int,
            dateKey: String,
            offset: Int
        ): Int {
            if (totalCount <= 0) return 1
            val baseIndex = (dateKey.hashCode() and 0x7FFFFFFF) % totalCount
            val selectedIndex = ((baseIndex + offset) % totalCount + totalCount) % totalCount
            return selectedIndex + 1
        }

        /**
         * Steps the Featured Shayari Picker offset forward (+1) or backward (-1) and refreshes all widgets.
         */
        fun stepFeaturedShayariOffset(context: Context, delta: Int) {
            val todayStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastDate = prefs.getString(PREF_KEY_LAST_DATE, null)
            val currentOffset = if (lastDate == todayStr) prefs.getInt(PREF_KEY_OFFSET, 0) else 0
            prefs.edit()
                .putString(PREF_KEY_LAST_DATE, todayStr)
                .putInt(PREF_KEY_OFFSET, currentOffset + delta)
                .apply()
            updateAllWidgets(context)
        }

        fun setWidgetMoodFilter(context: Context, moodCode: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(PREF_KEY_MOOD, moodCode)
                .putInt(PREF_KEY_OFFSET, 0)
                .apply()
            updateAllWidgets(context)
        }

        fun getActiveWidgetMoodFilter(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(PREF_KEY_MOOD, "all") ?: "all"
        }

        fun getActiveWidgetOffset(context: Context): Int {
            val todayStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastDate = prefs.getString(PREF_KEY_LAST_DATE, null)
            return if (lastDate == todayStr) prefs.getInt(PREF_KEY_OFFSET, 0) else 0
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, ShayariDailyWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (appWidgetIds.isNotEmpty()) {
                val intent = Intent(context, ShayariDailyWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
                }
                context.sendBroadcast(intent)
            }
        }

        fun schedule24HourUpdate(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, ShayariDailyWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                WIDGET_ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                alarmManager.setInexactRepeating(
                    AlarmManager.ELAPSED_REALTIME,
                    android.os.SystemClock.elapsedRealtime() + AlarmManager.INTERVAL_HOUR,
                    AlarmManager.INTERVAL_HOUR,
                    pendingIntent
                )
            } catch (_: Exception) {
                // Ignore security or permission restrictions gracefully
            }
        }

        fun cancel24HourUpdate(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, ShayariDailyWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                WIDGET_ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
            }
        }

        fun pinWidgetToHomeScreen(context: Context, onResult: (Boolean) -> Unit = {}) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
                val provider = ComponentName(context, ShayariDailyWidgetProvider::class.java)
                if (appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
                    val pinnedIntent = Intent(context, ShayariDailyWidgetProvider::class.java)
                    val successCallback = PendingIntent.getBroadcast(
                        context,
                        0,
                        pinnedIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    appWidgetManager.requestPinAppWidget(provider, null, successCallback)
                    onResult(true)
                    return
                }
            }
            onResult(false)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        schedule24HourUpdate(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancel24HourUpdate(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        schedule24HourUpdate(context)

        val goAsync = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AppLocaleManager.initialize(context)
                PoeticStreakManager.initialize(context)
                val streakState = PoeticStreakManager.streakState.value
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val widgetLangOverride = prefs.getString(PREF_KEY_WIDGET_LANG_OVERRIDE, null)
                val activeLocale = if (!widgetLangOverride.isNullOrBlank()) {
                    UiLocale.fromCode(widgetLangOverride)
                } else {
                    AppLocaleManager.currentLocale.value
                }
                val autoAdapt = AppLocaleManager.autoAdaptContentToLocale.value || !widgetLangOverride.isNullOrBlank()
                val database = AppDatabase.getDatabase(context)
                val todayStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                val lastDate = prefs.getString(PREF_KEY_LAST_DATE, null)
                val activeMood = prefs.getString(PREF_KEY_MOOD, "all") ?: "all"
                val offset = if (lastDate == todayStr) {
                    prefs.getInt(PREF_KEY_OFFSET, 0)
                } else {
                    prefs.edit().putString(PREF_KEY_LAST_DATE, todayStr).putInt(PREF_KEY_OFFSET, 0).apply()
                    0
                }

                val collection = database.shayariDao().getAllApprovedShayaris().firstOrNull() ?: emptyList()
                val domainList = collection.map { it.toDomain() }
                val moodFiltered = if (activeMood == "all") {
                    domainList
                } else {
                    val targetEmotion = Emotion.fromCode(activeMood)
                    domainList.filter { Emotion.fromCode(it.emotion) == targetEmotion }.ifEmpty { domainList }
                }

                val featuredPoem = ShayariOfTheDayManager.selectDailyShayari(moodFiltered, todayStr, offset)
                    ?: database.shayariDao().getDailyPick().firstOrNull()?.toDomain()
                    ?: moodFiltered.firstOrNull()

                val pickerPosition = resolvePickerPosition(moodFiltered.size, todayStr, offset)
                val pickerTotal = moodFiltered.size.coerceAtLeast(1)

                if (featuredPoem != null) {
                    database.shayariDao().clearDailyPicks()
                    database.shayariDao().setDailyPick(featuredPoem.id)
                }

                val localizedLines = if (featuredPoem != null && autoAdapt) {
                    DailyTrendingBatchManager.resolveLocalizedLinesForShayari(
                        dao = database.shayariDao(),
                        shayari = featuredPoem,
                        locale = activeLocale
                    )
                } else {
                    featuredPoem?.lines
                }

                for (appWidgetId in appWidgetIds) {
                    updateWidgetInstance(
                        context = context,
                        appWidgetManager = appWidgetManager,
                        appWidgetId = appWidgetId,
                        shayari = featuredPoem,
                        localizedLines = localizedLines,
                        activeMood = activeMood,
                        activeLocale = activeLocale,
                        streakState = streakState,
                        pickerPosition = pickerPosition,
                        pickerTotal = pickerTotal
                    )
                }
            } finally {
                goAsync.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val todayStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        var shouldUpdate = false

        when (intent.action) {
            ACTION_REFRESH_WIDGET, ACTION_NEXT_WIDGET_SHAYARI -> {
                val lastDate = prefs.getString(PREF_KEY_LAST_DATE, null)
                val currentOffset = if (lastDate == todayStr) prefs.getInt(PREF_KEY_OFFSET, 0) else 0
                prefs.edit()
                    .putString(PREF_KEY_LAST_DATE, todayStr)
                    .putInt(PREF_KEY_OFFSET, currentOffset + 1)
                    .apply()
                shouldUpdate = true
            }
            ACTION_PREV_WIDGET_SHAYARI -> {
                val lastDate = prefs.getString(PREF_KEY_LAST_DATE, null)
                val currentOffset = if (lastDate == todayStr) prefs.getInt(PREF_KEY_OFFSET, 0) else 0
                prefs.edit()
                    .putString(PREF_KEY_LAST_DATE, todayStr)
                    .putInt(PREF_KEY_OFFSET, currentOffset - 1)
                    .apply()
                shouldUpdate = true
            }
            ACTION_SET_WIDGET_MOOD -> {
                val requestedMood = intent.getStringExtra(EXTRA_WIDGET_MOOD) ?: "all"
                prefs.edit()
                    .putString(PREF_KEY_LAST_DATE, todayStr)
                    .putString(PREF_KEY_MOOD, requestedMood)
                    .putInt(PREF_KEY_OFFSET, 0)
                    .apply()
                shouldUpdate = true
            }
            ACTION_CYCLE_WIDGET_LANGUAGE -> {
                AppLocaleManager.initialize(context)
                val currentOverride = prefs.getString(PREF_KEY_WIDGET_LANG_OVERRIDE, null)
                val currentLocale = if (!currentOverride.isNullOrBlank()) {
                    UiLocale.fromCode(currentOverride)
                } else {
                    AppLocaleManager.currentLocale.value
                }
                val nextLocale = when (currentLocale) {
                    UiLocale.ENGLISH -> UiLocale.HINDI
                    UiLocale.HINDI -> UiLocale.ODIA
                    UiLocale.ODIA -> UiLocale.ENGLISH
                }
                prefs.edit().putString(PREF_KEY_WIDGET_LANG_OVERRIDE, nextLocale.code).apply()
                AppLocaleManager.setUiLocale(context, nextLocale)
                shouldUpdate = true
            }
        }

        if (shouldUpdate) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, ShayariDailyWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(componentName)
            if (ids.isNotEmpty()) {
                onUpdate(context, appWidgetManager, ids)
            }
        }
    }

    private fun updateWidgetInstance(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        shayari: Shayari?,
        localizedLines: String?,
        activeMood: String,
        activeLocale: UiLocale,
        streakState: PoeticStreakState,
        pickerPosition: Int,
        pickerTotal: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_shayari_daily)

        val displayLocale = Locale.forLanguageTag(activeLocale.code)
        val dateStr = SimpleDateFormat("EEE, MMM d", displayLocale).format(Date())
        views.setTextViewText(R.id.widget_date, dateStr)

        // 1. Daily Poetry Streak Badge
        views.setTextViewText(
            R.id.widget_streak_text,
            formatWidgetStreakLabel(streakState.currentStreak, activeLocale)
        )
        views.setTextViewText(
            R.id.widget_streak_status,
            if (streakState.isCompletedToday) "• ✓" else "• ✨"
        )
        views.setTextColor(
            R.id.widget_streak_status,
            if (streakState.isCompletedToday) Color.parseColor("#FF81C784") else Color.parseColor("#FFFFD54F")
        )
        val streakIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_SOURCE", "WIDGET_DAILY_STREAK")
            putExtra("open_streak_dialog", true)
        }
        val streakPendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId + 8000,
            streakIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_streak_pill, streakPendingIntent)

        // 2. Today's Featured Shayari Picker Controls (Prev / Counter / Next / Language Switcher)
        views.setTextViewText(
            R.id.widget_btn_prev_pick,
            when (activeLocale) {
                UiLocale.HINDI -> "◀ पिछला"
                UiLocale.ODIA -> "◀ ପୂର୍ବ"
                UiLocale.ENGLISH -> "◀ Prev"
            }
        )
        views.setTextViewText(
            R.id.widget_btn_next_pick,
            when (activeLocale) {
                UiLocale.HINDI -> "अगला ▶"
                UiLocale.ODIA -> "ପରବର୍ତ୍ତୀ ▶"
                UiLocale.ENGLISH -> "Next ▶"
            }
        )
        views.setTextViewText(
            R.id.widget_picker_counter,
            formatWidgetPickerCounter(pickerPosition, pickerTotal, activeLocale)
        )
        views.setTextViewText(
            R.id.widget_btn_lang_cycle,
            when (activeLocale) {
                UiLocale.HINDI -> "🌐 हि"
                UiLocale.ODIA -> "🌐 ଓ"
                UiLocale.ENGLISH -> "🌐 EN"
            }
        )

        val prevIntent = Intent(context, ShayariDailyWidgetProvider::class.java).apply {
            action = ACTION_PREV_WIDGET_SHAYARI
        }
        views.setOnClickPendingIntent(
            R.id.widget_btn_prev_pick,
            PendingIntent.getBroadcast(
                context,
                appWidgetId + 2100,
                prevIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val nextIntent = Intent(context, ShayariDailyWidgetProvider::class.java).apply {
            action = ACTION_NEXT_WIDGET_SHAYARI
        }
        views.setOnClickPendingIntent(
            R.id.widget_btn_next_pick,
            PendingIntent.getBroadcast(
                context,
                appWidgetId + 2200,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val langCycleIntent = Intent(context, ShayariDailyWidgetProvider::class.java).apply {
            action = ACTION_CYCLE_WIDGET_LANGUAGE
        }
        views.setOnClickPendingIntent(
            R.id.widget_btn_lang_cycle,
            PendingIntent.getBroadcast(
                context,
                appWidgetId + 2300,
                langCycleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        // 3. Featured Shayari Verse & Poet Signature
        if (shayari != null) {
            views.setTextViewText(R.id.widget_text_lines, localizedLines?.takeIf { it.isNotBlank() } ?: shayari.lines)
            val authorSignature = if (shayari.penName.isNotBlank()) {
                "— ${shayari.author} '${shayari.penName}'"
            } else {
                "— ${shayari.author}"
            }
            views.setTextViewText(R.id.widget_text_author, authorSignature)

            val emotion = Emotion.fromCode(shayari.emotion)
            val lang = Language.fromCode(shayari.language)
            val categoryPart = if (shayari.category.isNotBlank()) {
                " • ${PoemCategory.fromId(shayari.category).getLocalizedName(activeLocale)}"
            } else {
                ""
            }
            views.setTextViewText(
                R.id.widget_text_tag,
                "${emotion.emoji} ${emotion.getLocalizedName(activeLocale)} • ${lang.getLocalizedName(activeLocale)}$categoryPart"
            )
        } else {
            val fallbackLines = when (activeLocale) {
                UiLocale.ENGLISH -> "A thousand desires, each worth dying for...\nMany of my longings came true, yet still too few."
                UiLocale.ODIA -> "ହଜାରେ ଇଚ୍ଛା ଏମିତି ଯେ ପ୍ରତି ଇଚ୍ଛାରେ ପ୍ରାଣ ଯାଏ...\nଅନେକ ଆଶା ପୂରଣ ହେଲା, ତଥାପି ମନ ଅତୃପ୍ତ ରହିଲା।"
                UiLocale.HINDI -> "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले...\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले"
            }
            views.setTextViewText(R.id.widget_text_lines, fallbackLines)
            views.setTextViewText(R.id.widget_text_author, "— Mirza Ghalib")
            views.setTextViewText(
                R.id.widget_text_tag,
                "${Emotion.ISHQ.emoji} ${Emotion.ISHQ.getLocalizedName(activeLocale)} • ${activeLocale.contentLanguage.getLocalizedName(activeLocale)} • ${PoemCategory.LOVE.getLocalizedName(activeLocale)}"
            )
        }

        // 4. Highlight active mood chip and wire mood click intents
        val moodMappings = listOf(
            Triple(R.id.widget_mood_all, "all", 101),
            Triple(R.id.widget_mood_ishq, "ishq", 102),
            Triple(R.id.widget_mood_sufi, "sufi", 103),
            Triple(R.id.widget_mood_dard, "dard", 104),
            Triple(R.id.widget_mood_prerna, "hausla", 105)
        )
        views.setTextViewText(R.id.widget_mood_all, Language.ALL.getLocalizedName(activeLocale))
        views.setTextViewText(R.id.widget_mood_ishq, "${Emotion.ISHQ.emoji} ${Emotion.ISHQ.getLocalizedName(activeLocale)}")
        views.setTextViewText(R.id.widget_mood_sufi, "🕌 ${Emotion.SUFI.getLocalizedName(activeLocale)}")
        views.setTextViewText(R.id.widget_mood_dard, "💔 ${Emotion.DARD.getLocalizedName(activeLocale)}")
        views.setTextViewText(R.id.widget_mood_prerna, "✨ ${Emotion.HAUSLA.getLocalizedName(activeLocale)}")

        moodMappings.forEach { (viewId, moodCode, reqOffset) ->
            val isSelected = activeMood.equals(moodCode, ignoreCase = true)
            views.setTextColor(
                viewId,
                if (isSelected) Color.parseColor("#FFD4AF37") else Color.parseColor("#CCFFFFFF")
            )
            val moodIntent = Intent(context, ShayariDailyWidgetProvider::class.java).apply {
                action = ACTION_SET_WIDGET_MOOD
                putExtra(EXTRA_WIDGET_MOOD, moodCode)
            }
            val moodPending = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + reqOffset,
                moodIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(viewId, moodPending)
        }

        // 5. Tap on widget opens MainActivity with deep link directly to the featured poem
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_SOURCE", "WIDGET_DAILY_PICK")
            if (shayari != null) {
                data = Uri.parse("shayari://detail?id=${shayari.id}")
                putExtra(ShayariFirebaseMessagingService.EXTRA_SHAYARI_ID, shayari.id)
                putExtra("id", shayari.id)
            }
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)

        // 6. One-tap Listen button launches MainActivity and immediately recites the widget verse
        val listenIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_SOURCE", "WIDGET_LISTEN")
            putExtra(EXTRA_AUTO_RECITE, true)
            if (shayari != null) {
                data = Uri.parse("shayari://detail?id=${shayari.id}")
                putExtra(ShayariFirebaseMessagingService.EXTRA_SHAYARI_ID, shayari.id)
                putExtra("id", shayari.id)
            }
        }
        val listenPendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId + 5000,
            listenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_listen, listenPendingIntent)

        // 7. Refresh button click to cycle through the featured collection
        val refreshIntent = Intent(context, ShayariDailyWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_WIDGET
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
