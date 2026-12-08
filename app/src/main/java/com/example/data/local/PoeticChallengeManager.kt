package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

data class DailyChallengePrompt(
    val id: String,
    val title: String,
    val themeDescription: String,
    val targetRadif: String,
    val targetLanguage: String,
    val emoji: String
)

data class ChallengeSubmissionEntry(
    val id: String = UUID.randomUUID().toString(),
    val poetName: String,
    val penName: String,
    val couplet: String,
    val upvotes: Int,
    val isUpvotedByMe: Boolean = false,
    val badge: String = "Rising Shayar",
    val timestampMillis: Long = System.currentTimeMillis()
)

data class PoeticChallengeState(
    val currentPrompt: DailyChallengePrompt,
    val leaderboard: List<ChallengeSubmissionEntry>
)

object PoeticChallengeManager {
    private const val PREFS_NAME = "kavya_daily_challenge_prefs"
    private const val KEY_SUBMISSIONS_JSON = "submissions_json"

    private val promptRotation = listOf(
        DailyChallengePrompt(
            id = "monsoon_barish",
            title = "Monsoon Matla Challenge",
            themeDescription = "Write a 2-line Sher on twilight rain and remembrance ending with the Radif below.",
            targetRadif = "बारिश",
            targetLanguage = "hindi",
            emoji = "🌧️"
        ),
        DailyChallengePrompt(
            id = "dawn_saher",
            title = "Subah-e-Noor Couplet",
            themeDescription = "Celebrate first light overcoming night's silence with hopeful imagery.",
            targetRadif = "सहर",
            targetLanguage = "urdu",
            emoji = "🌅"
        ),
        DailyChallengePrompt(
            id = "sufi_noor",
            title = "Mystic Noor Mehfil",
            themeDescription = "Compose a Sufi-inspired couplet reflecting inner light beyond outward noise.",
            targetRadif = "light",
            targetLanguage = "english",
            emoji = "🕌"
        ),
        DailyChallengePrompt(
            id = "odia_sharad",
            title = "Sharad Chandrika Padya",
            themeDescription = "Craft a lyrical 2-line verse inspired by autumn moonlight over Mahanadi shores.",
            targetRadif = "ଜ୍ୟୋତ୍ସ୍ନା",
            targetLanguage = "odia",
            emoji = "🌕"
        )
    )

    private val defaultEntries = listOf(
        ChallengeSubmissionEntry(
            id = "seed_1",
            poetName = "Meera Niharika",
            penName = "Nihar",
            couplet = "काग़ज़ की कश्ती में भी उम्मीद का दिया जलाती है बारिश,\nहर बिछड़े हुए मौसम का पता आज भी बताती है बारिश।",
            upvotes = 42,
            badge = "Gold Qalam"
        ),
        ChallengeSubmissionEntry(
            id = "seed_2",
            poetName = "Zoya Siddiqui",
            penName = "Zoya",
            couplet = "चुपचाप छतों पर आ कर पुराने ख़्वाब जगाती है बारिश,\nदिल के वीरान आँगन में फिर ग़ज़ल सुनाती है बारिश।",
            upvotes = 31,
            badge = "Ustaad Pick"
        ),
        ChallengeSubmissionEntry(
            id = "seed_3",
            poetName = "Arjun Senapati",
            penName = "Arjun",
            couplet = "मिट्टी की ख़ुशबू में लिपटा हर अनकहा पैग़ाम लाती है बारिश,\nतपते हुए सहराओं को भी सुकून-ए-दिल दे जाती है बारिश।",
            upvotes = 24,
            badge = "Mehfil Star"
        )
    )

    private val _state = MutableStateFlow(
        PoeticChallengeState(
            currentPrompt = resolveTodayPrompt(),
            leaderboard = defaultEntries.sortedByDescending { it.upvotes }
        )
    )
    val state: StateFlow<PoeticChallengeState> = _state.asStateFlow()

    fun resolveTodayPrompt(): DailyChallengePrompt {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return promptRotation[dayOfYear % promptRotation.size]
    }

    fun hoursUntilReset(): Int {
        val cal = Calendar.getInstance()
        return (23 - cal.get(Calendar.HOUR_OF_DAY)).coerceAtLeast(1)
    }

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SUBMISSIONS_JSON, null)
        val loaded = if (!raw.isNullOrBlank()) parseEntries(raw) else defaultEntries
        _state.value = PoeticChallengeState(
            currentPrompt = resolveTodayPrompt(),
            leaderboard = loaded.sortedByDescending { it.upvotes }
        )
    }

    fun refreshDailyPrompt() {
        _state.value = _state.value.copy(currentPrompt = resolveTodayPrompt())
    }

    fun submitCouplet(
        context: Context,
        poetName: String,
        penName: String,
        couplet: String
    ) {
        val cleanCouplet = couplet.trim()
        if (cleanCouplet.isBlank()) return
        val newEntry = ChallengeSubmissionEntry(
            poetName = poetName.ifBlank { "Poet" },
            penName = penName.ifBlank { "Sukhanwar" },
            couplet = cleanCouplet,
            upvotes = 1,
            isUpvotedByMe = true,
            badge = "Challenger"
        )
        val updated = (_state.value.leaderboard + newEntry).sortedByDescending { it.upvotes }
        _state.value = _state.value.copy(leaderboard = updated)
        persist(context, updated)
    }

    fun toggleUpvote(context: Context, entryId: String) {
        val updated = _state.value.leaderboard.map { entry ->
            if (entry.id == entryId) {
                val nowLiked = !entry.isUpvotedByMe
                entry.copy(
                    isUpvotedByMe = nowLiked,
                    upvotes = (entry.upvotes + if (nowLiked) 1 else -1).coerceAtLeast(0)
                )
            } else {
                entry
            }
        }.sortedByDescending { it.upvotes }
        _state.value = _state.value.copy(leaderboard = updated)
        persist(context, updated)
    }

    private fun parseEntries(raw: String): List<ChallengeSubmissionEntry> {
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ChallengeSubmissionEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    ChallengeSubmissionEntry(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        poetName = obj.optString("poetName", "Poet"),
                        penName = obj.optString("penName", "Sukhanwar"),
                        couplet = obj.optString("couplet", ""),
                        upvotes = obj.optInt("upvotes", 1),
                        isUpvotedByMe = obj.optBoolean("isUpvotedByMe", false),
                        badge = obj.optString("badge", "Rising Shayar"),
                        timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis())
                    )
                )
            }
            list.ifEmpty { defaultEntries }
        } catch (_: Exception) {
            defaultEntries
        }
    }

    private fun persist(context: Context, entries: List<ChallengeSubmissionEntry>) {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("poetName", entry.poetName)
                    put("penName", entry.penName)
                    put("couplet", entry.couplet)
                    put("upvotes", entry.upvotes)
                    put("isUpvotedByMe", entry.isUpvotedByMe)
                    put("badge", entry.badge)
                    put("timestampMillis", entry.timestampMillis)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SUBMISSIONS_JSON, arr.toString())
            .apply()
    }
}
