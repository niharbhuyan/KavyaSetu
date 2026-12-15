package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DailyMoodTone(
    val id: String,
    val label: String,
    val labelHi: String,
    val labelOr: String,
    val emoji: String,
    val colorHex: Long,
    val emotionCodes: List<String>
) {
    PEACE("peace", "Sukoon • Peace", "सुकून • शांति", "ଶାନ୍ତି • ସୁକୁନ୍", "🕊️", 0xFF26A69A, listOf("mystic", "nature", "life")),
    LONGING("longing", "Ishq • Longing", "इश्क़ • तड़प", "ପ୍ରେମ • ଆବେଗ", "🌹", 0xFFE91E63, listOf("love")),
    HEARTBREAK("heartbreak", "Dard • Reflection", "दर्द • एहसास", "ବେଦନା • ଅନୁଭବ", "🌧️", 0xFF5C6BC0, listOf("sorrow")),
    MOTIVATION("motivation", "Junoon • Courage", "जुनून • हौसला", "ଉତ୍ସାହ • ସାହସ", "🔥", 0xFFFF9800, listOf("inspiration", "philosophy")),
    GRATITUDE("gratitude", "Shukr • Gratitude", "शुक्र • आभार", "କୃତଜ୍ଞତା • ଭକ୍ତି", "✨", 0xFFD4AF37, listOf("friendship", "mystic"))
}

data class MoodLogEntry(
    val dateKey: String,
    val mood: DailyMoodTone,
    val note: String = "",
    val loggedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Tracks daily emotional check-ins ("Dil Ka Aaina") and maps them to recommended EN/HI/OR couplets.
 */
object MoodCheckInManager {
    private const val PREFS_NAME = "kavya_mood_checkin_prefs"
    private const val KEY_ENTRIES_JSON = "mood_entries_json"

    private val _entries = MutableStateFlow<List<MoodLogEntry>>(emptyList())
    val entries: StateFlow<List<MoodLogEntry>> = _entries.asStateFlow()

    private val _todayMood = MutableStateFlow<DailyMoodTone?>(null)
    val todayMood: StateFlow<DailyMoodTone?> = _todayMood.asStateFlow()

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ENTRIES_JSON, null)
        val parsed = if (raw.isNullOrBlank()) seedInitialEntries() else parseEntries(raw)
        _entries.value = parsed
        _todayMood.value = parsed.firstOrNull { it.dateKey == todayKey() }?.mood
        if (raw.isNullOrBlank()) {
            persist(context, parsed)
        }
    }

    fun logMood(context: Context, mood: DailyMoodTone, note: String = "") {
        val key = todayKey()
        val filtered = _entries.value.filterNot { it.dateKey == key }
        val newEntry = MoodLogEntry(dateKey = key, mood = mood, note = note.trim())
        val updated = (listOf(newEntry) + filtered).take(45)
        _entries.value = updated
        _todayMood.value = mood
        persist(context, updated)
    }

    fun dominantMood(): DailyMoodTone {
        val counts = _entries.value.groupingBy { it.mood }.eachCount()
        return counts.maxByOrNull { it.value }?.key ?: DailyMoodTone.PEACE
    }

    fun moodBreakdown(): Map<DailyMoodTone, Int> {
        val counts = _entries.value.groupingBy { it.mood }.eachCount()
        return DailyMoodTone.entries.associateWith { counts[it] ?: 0 }
    }

    private fun seedInitialEntries(): List<MoodLogEntry> {
        val now = System.currentTimeMillis()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val tones = listOf(
            DailyMoodTone.PEACE,
            DailyMoodTone.LONGING,
            DailyMoodTone.MOTIVATION,
            DailyMoodTone.GRATITUDE,
            DailyMoodTone.HEARTBREAK
        )
        return tones.mapIndexed { idx, tone ->
            val ts = now - ((idx + 1) * 24 * 60 * 60 * 1000L)
            MoodLogEntry(dateKey = fmt.format(Date(ts)), mood = tone, loggedAtMillis = ts)
        }
    }

    private fun persist(context: Context, list: List<MoodLogEntry>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("dateKey", item.dateKey)
                put("moodId", item.mood.id)
                put("note", item.note)
                put("loggedAtMillis", item.loggedAtMillis)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENTRIES_JSON, arr.toString())
            .apply()
    }

    private fun parseEntries(raw: String): List<MoodLogEntry> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tone = DailyMoodTone.entries.firstOrNull { it.id == o.optString("moodId") }
                        ?: DailyMoodTone.PEACE
                    add(
                        MoodLogEntry(
                            dateKey = o.optString("dateKey"),
                            mood = tone,
                            note = o.optString("note", ""),
                            loggedAtMillis = o.optLong("loggedAtMillis")
                        )
                    )
                }
            }
        }.getOrElse { seedInitialEntries() }
    }
}
