package com.example.sync

import android.content.Context
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.GharanaClubManager
import com.example.data.local.KhatLetterManager
import com.example.data.local.MoodCheckInManager
import com.example.data.local.UtsavCalendarManager
import com.example.data.local.VoiceDuetManager
import com.example.data.local.YaadMemorizerManager
import com.example.data.model.Shayari
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AutoFeatureSyncStatus(
    val lastSyncedMillis: Long = 0L,
    val autoUpdateAllEnabled: Boolean = true,
    val activeUtsavTitle: String = "",
    val unlockedKhatCount: Int = 0,
    val yaadDueCardsCount: Int = 0,
    val activeQuickTileAuthor: String = "",
    val syncedModulesCount: Int = 20,
    val lastSummary: String = "Auto-updates active"
) {
    val formattedLastSynced: String
        get() = if (lastSyncedMillis <= 0L) "Pending first sync" else SimpleDateFormat(
            "dd MMM, hh:mm a",
            Locale.getDefault()
        ).format(Date(lastSyncedMillis))
}

/**
 * Unified Auto-Update Coordinator for all 10 Kavya Setu companion, retention,
 * community, and cultural features. Invoked automatically on startup, hourly sync,
 * daily morning batch worker, and device boot/app-update.
 */
object AutoFeaturesSyncManager {
    private const val TAG = "AutoFeaturesSync"
    private const val PREFS_NAME = "kavya_auto_features_sync_prefs"
    private const val KEY_AUTO_ENABLED = "auto_update_all_features_enabled"
    private const val KEY_LAST_SYNCED = "last_synced_millis"
    private const val KEY_LAST_SUMMARY = "last_sync_summary"
    private const val KEY_QUICK_TILE_ID = "quick_tile_shayari_id"
    private const val KEY_QUICK_TILE_AUTHOR = "quick_tile_author"
    private const val KEY_QUICK_TILE_LINES = "quick_tile_lines"
    private const val KEY_QUICK_TILE_LANG = "quick_tile_lang"

    private val _status = MutableStateFlow(AutoFeatureSyncStatus())
    val status: StateFlow<AutoFeatureSyncStatus> = _status.asStateFlow()

    fun initialize(context: Context) {
        KhatLetterManager.initialize(context)
        YaadMemorizerManager.initialize(context)
        MoodCheckInManager.initialize(context)
        GharanaClubManager.initialize(context)
        UtsavCalendarManager.initialize(context)
        VoiceDuetManager.initialize(context)
        com.example.data.local.QafiyaChakraManager.initialize(context)
        com.example.data.local.JawabNamaManager.initialize(context)
        com.example.audio.RadioMehfilManager.initialize(context)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _status.value = AutoFeatureSyncStatus(
            lastSyncedMillis = prefs.getLong(KEY_LAST_SYNCED, 0L),
            autoUpdateAllEnabled = prefs.getBoolean(KEY_AUTO_ENABLED, true),
            activeUtsavTitle = UtsavCalendarManager.activeDrop.value.title,
            unlockedKhatCount = KhatLetterManager.newlyUnlockedCount.value,
            yaadDueCardsCount = YaadMemorizerManager.deckStats.value.dueNowCount,
            activeQuickTileAuthor = prefs.getString(KEY_QUICK_TILE_AUTHOR, "") ?: "",
            syncedModulesCount = 20,
            lastSummary = prefs.getString(KEY_LAST_SUMMARY, "All 20 feature modules ready") ?: "Auto-updates active"
        )
    }

    fun isAutoUpdateEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_ENABLED, true)
    }

    fun setAutoUpdateEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_ENABLED, enabled)
            .apply()
        _status.value = _status.value.copy(autoUpdateAllEnabled = enabled)
    }

    fun getQuickTileVerse(context: Context): QuickTileVerseSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return QuickTileVerseSnapshot(
            shayariId = prefs.getString(KEY_QUICK_TILE_ID, "") ?: "",
            author = prefs.getString(KEY_QUICK_TILE_AUTHOR, "Mirza Ghalib") ?: "Mirza Ghalib",
            lines = prefs.getString(
                KEY_QUICK_TILE_LINES,
                "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले"
            ) ?: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले",
            language = prefs.getString(KEY_QUICK_TILE_LANG, "hindi") ?: "hindi"
        )
    }

    suspend fun syncAll(
        context: Context,
        database: AppDatabase = AppDatabase.getDatabase(context),
        force: Boolean = false
    ): AutoFeatureSyncStatus = withContext(Dispatchers.IO) {
        if (!force && !isAutoUpdateEnabled(context)) {
            return@withContext _status.value
        }

        val now = System.currentTimeMillis()
        val allEntities = runCatching { database.shayariDao().getAllApprovedShayaris().firstOrNull() }
            .getOrNull()
            .orEmpty()
        val pool: List<Shayari> = allEntities.map { it.toDomain() }

        // 1. Cultural Calendar Auto-Drop ("Utsav Sangrah")
        val activeUtsav = UtsavCalendarManager.refreshTodayUtsav(context)

        // 2. Time-Locked Poetic Letters ("Khat") auto-unlock check
        KhatLetterManager.refreshUnlockedStatus(context)
        val unlockedCount = KhatLetterManager.newlyUnlockedCount.value

        // 3. Spaced-Repetition Memorizer ("Yaad-e-Sukhan") due-deck refresh
        val yaadStats = YaadMemorizerManager.refreshDueDeck(context, pool)

        // 4. Gharana Clubs weekly prompt & Voice Duet daily prompt rotation
        GharanaClubManager.refreshWeeklyPromptRotation(context)
        VoiceDuetManager.rotateDailyDuetPromptIfNeeded(context)

        // 5. New Studio Suite Auto-Updates: Radio Mehfil, Qafiya Wheel, Jawab-Nama, Kavya Wrapped & Widgets
        com.example.audio.RadioMehfilManager.refreshStations(context, pool)
        com.example.data.local.QafiyaChakraManager.rotateDailyCluster(context, pool)
        com.example.data.local.JawabNamaManager.refreshDailyAutoPrompt(context, pool)
        com.example.data.local.KavyaWrappedManager.refreshSummary(context, pool)

        // 6. Quick Settings Tile, Jawab Widget & Wear OS Companion JSON Snapshot
        val featuredVerse = pool.firstOrNull { it.isDailyPick }
            ?: pool.firstOrNull { it.isTrending }
            ?: pool.firstOrNull()

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (featuredVerse != null) {
            prefs.edit()
                .putString(KEY_QUICK_TILE_ID, featuredVerse.id)
                .putString(KEY_QUICK_TILE_AUTHOR, featuredVerse.author)
                .putString(KEY_QUICK_TILE_LINES, featuredVerse.lines)
                .putString(KEY_QUICK_TILE_LANG, featuredVerse.language)
                .apply()
            writeWearCompanionPayload(context, featuredVerse, activeUtsav.title)
        }

        runCatching {
            com.example.tile.KavyaQuickTileService.requestTileUpdate(context)
        }
        runCatching {
            com.example.widget.JawabNamaWidgetProvider.updateAllWidgets(context)
        }

        val summary = "${activeUtsav.emoji} ${activeUtsav.title.substringBefore(" &")} • ${yaadStats.dueNowCount} Yaad due"
        prefs.edit()
            .putLong(KEY_LAST_SYNCED, now)
            .putString(KEY_LAST_SUMMARY, summary)
            .apply()

        val updated = AutoFeatureSyncStatus(
            lastSyncedMillis = now,
            autoUpdateAllEnabled = isAutoUpdateEnabled(context),
            activeUtsavTitle = activeUtsav.title,
            unlockedKhatCount = unlockedCount,
            yaadDueCardsCount = yaadStats.dueNowCount,
            activeQuickTileAuthor = featuredVerse?.author ?: prefs.getString(KEY_QUICK_TILE_AUTHOR, "") ?: "",
            syncedModulesCount = 20,
            lastSummary = summary
        )
        _status.value = updated
        Log.d(TAG, "Auto-updated all 20 feature modules: $summary")
        updated
    }

    fun getWearCompanionPayloadJson(context: Context): String {
        val file = File(context.filesDir, "wear_companion_sync.json")
        if (file.exists()) return runCatching { file.readText() }.getOrDefault("{}")
        val snap = getQuickTileVerse(context)
        return JSONObject().apply {
            put("shayariId", snap.shayariId)
            put("author", snap.author)
            put("lines", snap.lines)
            put("language", snap.language)
            put("utsav", UtsavCalendarManager.activeDrop.value.title)
            put("updatedAtMillis", System.currentTimeMillis())
        }.toString(2)
    }

    private fun writeWearCompanionPayload(context: Context, verse: Shayari, utsavTitle: String) {
        runCatching {
            val payload = JSONObject().apply {
                put("shayariId", verse.id)
                put("author", verse.author)
                put("lines", verse.lines)
                put("language", verse.language)
                put("translationEn", verse.translationEnglish ?: "")
                put("utsav", utsavTitle)
                put("updatedAtMillis", System.currentTimeMillis())
            }.toString(2)
            File(context.filesDir, "wear_companion_sync.json").writeText(payload)
        }
    }
}

data class QuickTileVerseSnapshot(
    val shayariId: String,
    val author: String,
    val lines: String,
    val language: String
)
