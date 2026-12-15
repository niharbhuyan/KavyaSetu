package com.example.data.local

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.data.model.Shayari
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class JawabExchange(
    val id: String = UUID.randomUUID().toString(),
    val roomCode: String,
    val senderName: String,
    val lines: String,
    val language: String = "hindi",
    val timestampMillis: Long = System.currentTimeMillis(),
    val isFromPartner: Boolean = false
)

data class JawabRoomState(
    val roomCode: String = "KAVYA7",
    val partnerName: String = "Mehfil Friend",
    val exchanges: List<JawabExchange> = emptyList(),
    val lastSyncedMillis: Long = 0L
) {
    val latestExchange: JawabExchange? get() = exchanges.firstOrNull()
}

/**
 * Manages the paired Friend/Couple "Jawab-Nama" exchange board & Home-Screen Widget data.
 * Auto-updates daily partner prompts and refreshes home-screen Jawab-Nama widgets.
 */
object JawabNamaManager {
    private const val PREFS_NAME = "kavya_jawab_nama_prefs"
    private const val KEY_ROOM_CODE = "room_code"
    private const val KEY_PARTNER_NAME = "partner_name"
    private const val KEY_EXCHANGES_JSON = "exchanges_json"
    private const val KEY_LAST_SYNCED = "last_synced_millis"

    private val _state = MutableStateFlow(JawabRoomState())
    val state: StateFlow<JawabRoomState> = _state.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val roomCode = prefs.getString(KEY_ROOM_CODE, "KAVYA7") ?: "KAVYA7"
        val partner = prefs.getString(KEY_PARTNER_NAME, "Mehfil Friend") ?: "Mehfil Friend"
        val raw = prefs.getString(KEY_EXCHANGES_JSON, null)
        val list = if (raw.isNullOrBlank()) seedExchanges(roomCode, partner) else parseExchanges(raw)
        val next = JawabRoomState(
            roomCode = roomCode,
            partnerName = partner,
            exchanges = list,
            lastSyncedMillis = prefs.getLong(KEY_LAST_SYNCED, System.currentTimeMillis())
        )
        _state.value = next
        if (raw.isNullOrBlank()) persist(context, next)
    }

    fun updatePairing(context: Context, roomCode: String, partnerName: String) {
        val cleanCode = roomCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(8).ifBlank { "KAVYA7" }
        val cleanPartner = partnerName.trim().ifBlank { "Mehfil Friend" }
        val next = _state.value.copy(
            roomCode = cleanCode,
            partnerName = cleanPartner,
            lastSyncedMillis = System.currentTimeMillis()
        )
        _state.value = next
        persist(context, next)
        runCatching { com.example.widget.JawabNamaWidgetProvider.updateAllWidgets(context) }
    }

    fun sendJawab(context: Context, senderName: String, lines: String, language: String, fromPartner: Boolean = false) {
        if (lines.isBlank()) return
        val current = _state.value
        val item = JawabExchange(
            roomCode = current.roomCode,
            senderName = senderName.trim().ifBlank { "You" },
            lines = lines.trim(),
            language = language,
            timestampMillis = System.currentTimeMillis(),
            isFromPartner = fromPartner
        )
        val next = current.copy(
            exchanges = (listOf(item) + current.exchanges).take(30),
            lastSyncedMillis = System.currentTimeMillis()
        )
        _state.value = next
        persist(context, next)
        runCatching { com.example.widget.JawabNamaWidgetProvider.updateAllWidgets(context) }
    }

    fun encodeShareLink(exchange: JawabExchange): String {
        val json = JSONObject().apply {
            put("rc", exchange.roomCode)
            put("sn", exchange.senderName)
            put("ln", exchange.lines)
            put("lg", exchange.language)
        }.toString()
        val encoded = Base64.encodeToString(
            json.toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return "https://kavyasetu.app/poem?jawab=${Uri.encode(encoded)}"
    }

    fun importFromPayload(context: Context, encoded: String): JawabExchange? {
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val obj = JSONObject(String(bytes, StandardCharsets.UTF_8))
            val rc = obj.optString("rc", _state.value.roomCode)
            val sn = obj.optString("sn", "Partner")
            val ln = obj.optString("ln", "")
            val lg = obj.optString("lg", "hindi")
            if (ln.isBlank()) return null
            updatePairing(context, rc, sn)
            sendJawab(context, sn, ln, lg, fromPartner = true)
            _state.value.latestExchange
        }.getOrNull()
    }

    fun refreshDailyAutoPrompt(context: Context, pool: List<Shayari>) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString("last_auto_jawab_date", "") == today) return
        val current = _state.value
        val candidate = if (pool.isNotEmpty()) {
            pool[abs(today.hashCode()) % pool.size]
        } else null
        if (candidate != null) {
            val autoItem = JawabExchange(
                roomCode = current.roomCode,
                senderName = "${current.partnerName} • Daily Prompt",
                lines = candidate.lines.trim(),
                language = candidate.language,
                timestampMillis = System.currentTimeMillis(),
                isFromPartner = true
            )
            val next = current.copy(
                exchanges = (listOf(autoItem) + current.exchanges).take(30),
                lastSyncedMillis = System.currentTimeMillis()
            )
            _state.value = next
            persist(context, next)
            prefs.edit().putString("last_auto_jawab_date", today).apply()
            runCatching { com.example.widget.JawabNamaWidgetProvider.updateAllWidgets(context) }
        }
    }

    private fun seedExchanges(roomCode: String, partnerName: String): List<JawabExchange> = listOf(
        JawabExchange(
            id = "jawab_seed_1",
            roomCode = roomCode,
            senderName = partnerName,
            lines = "चाँद भी हैरान है आज हमारी गुफ़्तगू सुनकर,\nएक तेरा शेर और एक मेरा जवाब काफी है।",
            language = "hindi",
            timestampMillis = System.currentTimeMillis() - 1800_000L,
            isFromPartner = true
        ),
        JawabExchange(
            id = "jawab_seed_2",
            roomCode = roomCode,
            senderName = "You",
            lines = "ସମୟର ବାଲିରେ ନାଁ ଲେଖିଲେ ମିଟିଯାଏ,\nକିନ୍ତୁ ମନର କବିତା ସବୁବେଳେ ସତେଜ ରହେ।",
            language = "odia",
            timestampMillis = System.currentTimeMillis() - 7200_000L,
            isFromPartner = false
        )
    )

    private fun persist(context: Context, state: JawabRoomState) {
        val arr = JSONArray()
        state.exchanges.forEach { ex ->
            arr.put(JSONObject().apply {
                put("id", ex.id)
                put("roomCode", ex.roomCode)
                put("senderName", ex.senderName)
                put("lines", ex.lines)
                put("language", ex.language)
                put("timestampMillis", ex.timestampMillis)
                put("isFromPartner", ex.isFromPartner)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ROOM_CODE, state.roomCode)
            .putString(KEY_PARTNER_NAME, state.partnerName)
            .putString(KEY_EXCHANGES_JSON, arr.toString())
            .putLong(KEY_LAST_SYNCED, state.lastSyncedMillis)
            .apply()
    }

    private fun parseExchanges(raw: String): List<JawabExchange> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    JawabExchange(
                        id = o.optString("id"),
                        roomCode = o.optString("roomCode", "KAVYA7"),
                        senderName = o.optString("senderName", "Friend"),
                        lines = o.optString("lines"),
                        language = o.optString("language", "hindi"),
                        timestampMillis = o.optLong("timestampMillis"),
                        isFromPartner = o.optBoolean("isFromPartner")
                    )
                )
            }
        }
    }.getOrElse { emptyList() }
}

data class KavyaWrappedSummary(
    val periodLabel: String = "Annual & Monthly Edition",
    val totalVersesRead: Int = 0,
    val currentStreakDays: Int = 1,
    val longestStreakDays: Int = 1,
    val topEmotionTitle: String = "Ishq & Serenity",
    val topEmotionEmoji: String = "💖",
    val topLanguageTitle: String = "Hindi • हिन्दी",
    val favoritePoet: String = "Mirza Ghalib",
    val memorizerMasteredCount: Int = 0,
    val moodEntriesCount: Int = 0,
    val readerArchetype: String = "Midnight Sukhanwar",
    val poeticFortune: String = "Your heart seeks luminous metaphors wrapped in quiet music.",
    val generatedAtMillis: Long = System.currentTimeMillis()
)

object KavyaWrappedManager {
    private const val PREFS_NAME = "kavya_wrapped_prefs"
    private val _summary = MutableStateFlow(KavyaWrappedSummary())
    val summary: StateFlow<KavyaWrappedSummary> = _summary.asStateFlow()

    fun refreshSummary(context: Context, corpusPool: List<Shayari>) {
        val readState = ReadingProgressManager.readingState.value
        val streakState = PoeticStreakManager.streakState.value
        val yaadStats = YaadMemorizerManager.deckStats.value
        val moodCounts = MoodCheckInManager.moodBreakdown()

        val topMood = moodCounts.maxByOrNull { it.value }?.key
        val likedPool = corpusPool.filter { it.isLiked || it.isSaved }.ifEmpty { corpusPool }

        val topLangRaw = likedPool.groupingBy { it.language.lowercase() }.eachCount().maxByOrNull { it.value }?.key
            ?: readState.lastReadLanguage?.lowercase() ?: "hindi"
        val topLangTitle = when (topLangRaw) {
            "odia" -> "Odia • ଓଡ଼ିଆ"
            "english" -> "English • Literary"
            "urdu" -> "Urdu • اردو"
            else -> "Hindi • हिन्दी"
        }

        val favPoet = likedPool.groupingBy { it.author }.eachCount().maxByOrNull { it.value }?.key
            ?: readState.lastReadAuthor
            ?: "Mirza Ghalib"

        val totalRead = maxOf(readState.totalVersesRead, likedPool.size, 12)
        val archetype = when {
            yaadStats.masteredCount >= 5 -> "Hafiz-e-Ghazal (Master Memorizer)"
            streakState.longestStreak >= 7 -> "Dawn Mehfil Guardian"
            topMood == DailyMoodTone.LONGING -> "Ishq & Gazal Connoisseur"
            topMood == DailyMoodTone.PEACE -> "Sufi Sanctuary Seeker"
            else -> "Trilingual Kavya Explorer"
        }

        val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())
        val computed = KavyaWrappedSummary(
            periodLabel = "$monthName Keepsake",
            totalVersesRead = totalRead,
            currentStreakDays = streakState.currentStreak,
            longestStreakDays = streakState.longestStreak,
            topEmotionTitle = topMood?.label ?: "Ishq & Wonder",
            topEmotionEmoji = topMood?.emoji ?: "✨",
            topLanguageTitle = topLangTitle,
            favoritePoet = favPoet,
            memorizerMasteredCount = yaadStats.masteredCount,
            moodEntriesCount = MoodCheckInManager.entries.value.size,
            readerArchetype = archetype,
            poeticFortune = when (topMood) {
                DailyMoodTone.MOTIVATION -> "Your words carry the spark of fearless change and dawn momentum."
                DailyMoodTone.HEARTBREAK -> "You find beauty and healing inside honest, unguarded longing."
                DailyMoodTone.PEACE -> "Calm rivers and starlit stillness echo through your reading choices."
                else -> "Luminous romance and timeless melody define your poetic compass."
            },
            generatedAtMillis = System.currentTimeMillis()
        )
        _summary.value = computed
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong("last_refreshed", computed.generatedAtMillis)
            .apply()
    }
}
