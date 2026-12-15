package com.example.data.local

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class KhatSealStyle(val title: String, val hexColor: Long, val emoji: String) {
    CRIMSON_WAX("Crimson Mohar", 0xFF9E1B32, "🌺"),
    ANTIQUE_GOLD("Royal Gold", 0xFFD4AF37, "👑"),
    INDIGO_INK("Midnight Ink", 0xFF3949AB, "🪶"),
    EMERALD_LEAF("Palm Emerald", 0xFF2E7D32, "🌿")
}

data class KhatLetter(
    val id: String = UUID.randomUUID().toString(),
    val recipientName: String,
    val senderName: String,
    val occasion: String,
    val coupletLines: String,
    val language: String = "hindi",
    val sealStyle: KhatSealStyle = KhatSealStyle.CRIMSON_WAX,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val unlockAtMillis: Long = System.currentTimeMillis(),
    val isOpened: Boolean = false,
    val isIncoming: Boolean = false
) {
    fun isUnlocked(nowMillis: Long = System.currentTimeMillis()): Boolean = nowMillis >= unlockAtMillis

    fun remainingTimeLabel(nowMillis: Long = System.currentTimeMillis()): String {
        val diff = unlockAtMillis - nowMillis
        if (diff <= 0L) return "Unlocked • Ready to open"
        val days = diff / (24 * 60 * 60 * 1000L)
        val hours = (diff % (24 * 60 * 60 * 1000L)) / (60 * 60 * 1000L)
        val mins = (diff % (60 * 60 * 1000L)) / (60 * 1000L)
        return when {
            days > 0 -> "Unlocks in ${days}d ${hours}h"
            hours > 0 -> "Unlocks in ${hours}h ${mins}m"
            else -> "Unlocks in ${maxOf(1L, mins)}m"
        }
    }

    fun formattedUnlockDate(): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(unlockAtMillis))
}

object KhatLetterManager {
    private const val PREFS_NAME = "kavya_khat_letters_prefs"
    private const val KEY_LETTERS_JSON = "khat_letters_json"
    private const val KEY_LAST_UNLOCKED_NOTIFIED_COUNT = "last_unlocked_count"

    private val _letters = MutableStateFlow<List<KhatLetter>>(emptyList())
    val letters: StateFlow<List<KhatLetter>> = _letters.asStateFlow()

    private val _newlyUnlockedCount = MutableStateFlow(0)
    val newlyUnlockedCount: StateFlow<Int> = _newlyUnlockedCount.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LETTERS_JSON, null)
        val loaded = if (raw.isNullOrBlank()) seedDefaultKhats() else parseLetters(raw)
        _letters.value = loaded
        if (raw.isNullOrBlank()) {
            persist(context, loaded)
        }
        refreshUnlockedStatus(context)
    }

    fun createKhat(
        context: Context,
        recipientName: String,
        senderName: String,
        occasion: String,
        coupletLines: String,
        language: String,
        sealStyle: KhatSealStyle,
        unlockAtMillis: Long
    ): KhatLetter {
        val khat = KhatLetter(
            recipientName = recipientName.trim().ifBlank { "Dear Friend" },
            senderName = senderName.trim().ifBlank { "Sukhanwar" },
            occasion = occasion.trim().ifBlank { "From the Heart" },
            coupletLines = coupletLines.trim(),
            language = language,
            sealStyle = sealStyle,
            unlockAtMillis = unlockAtMillis,
            isOpened = false,
            isIncoming = false
        )
        val updated = listOf(khat) + _letters.value
        _letters.value = updated
        persist(context, updated)
        refreshUnlockedStatus(context)
        return khat
    }

    fun markKhatOpened(context: Context, khatId: String) {
        val updated = _letters.value.map { item ->
            if (item.id == khatId && item.isUnlocked()) item.copy(isOpened = true) else item
        }
        _letters.value = updated
        persist(context, updated)
        refreshUnlockedStatus(context)
    }

    fun deleteKhat(context: Context, khatId: String) {
        val updated = _letters.value.filterNot { it.id == khatId }
        _letters.value = updated
        persist(context, updated)
        refreshUnlockedStatus(context)
    }

    fun importSharedKhatFromPayload(context: Context, encodedPayload: String): KhatLetter? {
        val decoded = decodeKhatPayload(encodedPayload) ?: return null
        val existing = _letters.value.firstOrNull { it.id == decoded.id }
        if (existing != null) return existing
        val updated = listOf(decoded.copy(isIncoming = true)) + _letters.value
        _letters.value = updated
        persist(context, updated)
        refreshUnlockedStatus(context)
        return decoded
    }

    fun encodeKhatDeepLink(khat: KhatLetter): String {
        val json = JSONObject().apply {
            put("id", khat.id)
            put("r", khat.recipientName)
            put("s", khat.senderName)
            put("o", khat.occasion)
            put("c", khat.coupletLines)
            put("l", khat.language)
            put("st", khat.sealStyle.name)
            put("u", khat.unlockAtMillis)
        }.toString()
        val encoded = Base64.encodeToString(
            json.toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return "https://kavyasetu.app/poem?khat=${Uri.encode(encoded)}"
    }

    fun decodeKhatPayload(encoded: String): KhatLetter? {
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val obj = JSONObject(String(bytes, StandardCharsets.UTF_8))
            val seal = runCatching { KhatSealStyle.valueOf(obj.optString("st")) }
                .getOrDefault(KhatSealStyle.CRIMSON_WAX)
            KhatLetter(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                recipientName = obj.optString("r", "Beloved Reader"),
                senderName = obj.optString("s", "Kavya Friend"),
                occasion = obj.optString("o", "Poetic Letter"),
                coupletLines = obj.optString("c", ""),
                language = obj.optString("l", "hindi"),
                sealStyle = seal,
                unlockAtMillis = obj.optLong("u", System.currentTimeMillis()),
                isOpened = false,
                isIncoming = true
            ).takeIf { it.coupletLines.isNotBlank() }
        }.getOrNull()
    }

    /**
     * Auto-update hook called periodically by HourlySyncManager & DailyTrendingBatchManager.
     * Returns newly unlocked sealed letters count that became ready since last check.
     */
    fun refreshUnlockedStatus(context: Context): Int {
        val now = System.currentTimeMillis()
        val readyUnopened = _letters.value.count { it.isUnlocked(now) && !it.isOpened }
        _newlyUnlockedCount.value = readyUnopened
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prev = prefs.getInt(KEY_LAST_UNLOCKED_NOTIFIED_COUNT, 0)
        prefs.edit().putInt(KEY_LAST_UNLOCKED_NOTIFIED_COUNT, readyUnopened).apply()
        return (readyUnopened - prev).coerceAtLeast(0)
    }

    private fun seedDefaultKhats(): List<KhatLetter> {
        val now = System.currentTimeMillis()
        val tomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
        }.timeInMillis

        return listOf(
            KhatLetter(
                id = "khat_welcome_01",
                recipientName = "Fellow Lover of Verse",
                senderName = "Kavya Setu Mehfil",
                occasion = "Morning Sanctuary Greeting",
                coupletLines = "सितारों से आगे जहाँ और भी हैं,\nअभी इश्क़ के इम्तिहाँ और भी हैं।\n(Beyond the stars, new worlds await the seeking heart.)",
                language = "hindi",
                sealStyle = KhatSealStyle.ANTIQUE_GOLD,
                createdAtMillis = now - 3600_000L,
                unlockAtMillis = now - 60_000L,
                isOpened = false,
                isIncoming = true
            ),
            KhatLetter(
                id = "khat_odia_future_02",
                recipientName = "Utkala Kavya Friend",
                senderName = "Cuttack Sabha",
                occasion = "Tomorrow's Dawn Blessing",
                coupletLines = "ଆକାଶର ତାରା ଗଣିବା ସହଜ ନୁହେଁ,\nମନର ଭାଷାକୁ ଶବ୍ଦରେ ବାନ୍ଧିବା ବି ସେମିତି ଗଭୀର।",
                language = "odia",
                sealStyle = KhatSealStyle.EMERALD_LEAF,
                createdAtMillis = now,
                unlockAtMillis = tomorrow,
                isOpened = false,
                isIncoming = false
            )
        )
    }

    private fun persist(context: Context, list: List<KhatLetter>) {
        val arr = JSONArray()
        list.take(60).forEach { k ->
            arr.put(JSONObject().apply {
                put("id", k.id)
                put("recipientName", k.recipientName)
                put("senderName", k.senderName)
                put("occasion", k.occasion)
                put("coupletLines", k.coupletLines)
                put("language", k.language)
                put("sealStyle", k.sealStyle.name)
                put("createdAtMillis", k.createdAtMillis)
                put("unlockAtMillis", k.unlockAtMillis)
                put("isOpened", k.isOpened)
                put("isIncoming", k.isIncoming)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LETTERS_JSON, arr.toString())
            .apply()
    }

    private fun parseLetters(raw: String): List<KhatLetter> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val seal = runCatching { KhatSealStyle.valueOf(o.optString("sealStyle")) }
                        .getOrDefault(KhatSealStyle.CRIMSON_WAX)
                    add(
                        KhatLetter(
                            id = o.optString("id"),
                            recipientName = o.optString("recipientName"),
                            senderName = o.optString("senderName"),
                            occasion = o.optString("occasion"),
                            coupletLines = o.optString("coupletLines"),
                            language = o.optString("language", "hindi"),
                            sealStyle = seal,
                            createdAtMillis = o.optLong("createdAtMillis"),
                            unlockAtMillis = o.optLong("unlockAtMillis"),
                            isOpened = o.optBoolean("isOpened"),
                            isIncoming = o.optBoolean("isIncoming")
                        )
                    )
                }
            }
        }.getOrElse { seedDefaultKhats() }
    }
}
