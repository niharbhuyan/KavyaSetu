package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

data class GharanaPost(
    val id: String = UUID.randomUUID().toString(),
    val authorName: String,
    val lines: String,
    val language: String,
    val likes: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class GharanaClub(
    val id: String,
    val name: String,
    val region: String,
    val primaryLanguage: String,
    val weeklyPrompt: String,
    val memberCount: Int,
    val emoji: String,
    val isJoined: Boolean = false,
    val posts: List<GharanaPost> = emptyList()
)

/**
 * Regional Poetry Clubs ("Gharana" / Sahitya Sabha) with weekly auto-rotated themes.
 */
object GharanaClubManager {
    private const val PREFS_NAME = "kavya_gharana_clubs_prefs"
    private const val KEY_CLUBS_JSON = "gharana_clubs_json"
    private const val KEY_LAST_WEEK_INDEX = "last_rotated_week_index"

    private val weeklyPrompts = listOf(
        "Monsoon Rain & Quiet Windows (सावन / ବର୍ଷା / Rain)",
        "Unspoken Letters at Midnight (ख़त / ଚିଠି / Letters)",
        "Courage Against the Tide (हौसला / ସାହସ / Courage)",
        "Riverbanks of Memory (किनारे / ନଦୀ କୂଳ / Rivers)"
    )

    private val _clubs = MutableStateFlow<List<GharanaClub>>(emptyList())
    val clubs: StateFlow<List<GharanaClub>> = _clubs.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CLUBS_JSON, null)
        val loaded = if (raw.isNullOrBlank()) seedDefaultClubs() else parseClubs(raw)
        _clubs.value = loaded
        if (raw.isNullOrBlank()) persist(context, loaded)
        refreshWeeklyPromptRotation(context)
    }

    fun toggleJoin(context: Context, clubId: String) {
        val updated = _clubs.value.map { club ->
            if (club.id == clubId) {
                val nowJoined = !club.isJoined
                club.copy(
                    isJoined = nowJoined,
                    memberCount = (club.memberCount + if (nowJoined) 1 else -1).coerceAtLeast(1)
                )
            } else club
        }
        _clubs.value = updated
        persist(context, updated)
    }

    fun postToClub(context: Context, clubId: String, authorName: String, lines: String, language: String) {
        val clean = lines.trim()
        if (clean.isBlank()) return
        val updated = _clubs.value.map { club ->
            if (club.id == clubId) {
                val newPost = GharanaPost(
                    authorName = authorName.trim().ifBlank { "Sukhanwar" },
                    lines = clean,
                    language = language
                )
                club.copy(isJoined = true, posts = listOf(newPost) + club.posts)
            } else club
        }
        _clubs.value = updated
        persist(context, updated)
    }

    fun createClub(context: Context, name: String, region: String, language: String, prompt: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val newClub = GharanaClub(
            id = "club_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            region = region.trim().ifBlank { "Community Circle" },
            primaryLanguage = language,
            weeklyPrompt = prompt.trim().ifBlank { currentWeekPrompt() },
            memberCount = 1,
            emoji = "🏮",
            isJoined = true,
            posts = emptyList()
        )
        val updated = listOf(newClub) + _clubs.value
        _clubs.value = updated
        persist(context, updated)
    }

    fun likeClubPost(context: Context, clubId: String, postId: String) {
        val updated = _clubs.value.map { club ->
            if (club.id == clubId) {
                club.copy(
                    posts = club.posts.map { p ->
                        if (p.id == postId) p.copy(likes = p.likes + 1) else p
                    }
                )
            } else club
        }
        _clubs.value = updated
        persist(context, updated)
    }

    /**
     * Auto-rotates weekly anthology prompts automatically across calendar weeks.
     */
    fun refreshWeeklyPromptRotation(context: Context) {
        val weekOfYear = Calendar.getInstance().get(Calendar.WEEK_OF_YEAR)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastWeek = prefs.getInt(KEY_LAST_WEEK_INDEX, -1)
        if (lastWeek == weekOfYear) return

        val prompt = weeklyPrompts[weekOfYear % weeklyPrompts.size]
        val updated = _clubs.value.mapIndexed { index, club ->
            if (index < 4) club.copy(weeklyPrompt = prompt) else club
        }
        _clubs.value = updated
        persist(context, updated)
        prefs.edit().putInt(KEY_LAST_WEEK_INDEX, weekOfYear).apply()
    }

    private fun currentWeekPrompt(): String {
        val weekOfYear = Calendar.getInstance().get(Calendar.WEEK_OF_YEAR)
        return weeklyPrompts[weekOfYear % weeklyPrompts.size]
    }

    private fun seedDefaultClubs(): List<GharanaClub> = listOf(
        GharanaClub(
            id = "club_odia_cuttack",
            name = "Utkala Kabita Sabha",
            region = "Cuttack & Puri, Odisha",
            primaryLanguage = "odia",
            weeklyPrompt = currentWeekPrompt(),
            memberCount = 418,
            emoji = "🌺",
            isJoined = true,
            posts = listOf(
                GharanaPost(
                    authorName = "Madhusudan Das Circle",
                    lines = "ସମୟର ସ୍ରୋତରେ ବହିଯାଏ କଥା,\nକିନ୍ତୁ କବିତାରେ ରହିଯାଏ ମନର ବ୍ୟଥା ଓ ଗାଥା।",
                    language = "odia",
                    likes = 42
                )
            )
        ),
        GharanaClub(
            id = "club_lucknow_ghazal",
            name = "Lucknow Ghazal Gharana",
            region = "Awadh Literary Circle",
            primaryLanguage = "hindi",
            weeklyPrompt = currentWeekPrompt(),
            memberCount = 724,
            emoji = "🌙",
            isJoined = false,
            posts = listOf(
                GharanaPost(
                    authorName = "Mirza Mehfil",
                    lines = "लबों पे बात आने से पहले ही ठहर गई,\nशाम-ए-अवध की हवा दिल में उतर गई।",
                    language = "hindi",
                    likes = 68
                )
            )
        ),
        GharanaClub(
            id = "club_bhopal_hindi",
            name = "Bharat Bhavan Kavya Manch",
            region = "Bhopal & Varanasi",
            primaryLanguage = "hindi",
            weeklyPrompt = currentWeekPrompt(),
            memberCount = 512,
            emoji = "🪔",
            isJoined = false,
            posts = listOf(
                GharanaPost(
                    authorName = "Nirala Pathshala",
                    lines = "जो टूट कर भी मुस्कुराना जानती है,\nवही ज़िंदगी नया सवेरा बुनती है।",
                    language = "hindi",
                    likes = 39
                )
            )
        ),
        GharanaClub(
            id = "club_english_global",
            name = "Global Couplet Guild",
            region = "Worldwide • English",
            primaryLanguage = "english",
            weeklyPrompt = currentWeekPrompt(),
            memberCount = 390,
            emoji = "🖋️",
            isJoined = false,
            posts = listOf(
                GharanaPost(
                    authorName = "Rumi & Tagore Readers",
                    lines = "Where words grow quiet at the edge of night,\nA single couplet turns the dark to light.",
                    language = "english",
                    likes = 54
                )
            )
        )
    )

    private fun persist(context: Context, list: List<GharanaClub>) {
        val arr = JSONArray()
        list.forEach { club ->
            val postsArr = JSONArray()
            club.posts.take(25).forEach { p ->
                postsArr.put(JSONObject().apply {
                    put("id", p.id)
                    put("authorName", p.authorName)
                    put("lines", p.lines)
                    put("language", p.language)
                    put("likes", p.likes)
                    put("createdAtMillis", p.createdAtMillis)
                })
            }
            arr.put(JSONObject().apply {
                put("id", club.id)
                put("name", club.name)
                put("region", club.region)
                put("primaryLanguage", club.primaryLanguage)
                put("weeklyPrompt", club.weeklyPrompt)
                put("memberCount", club.memberCount)
                put("emoji", club.emoji)
                put("isJoined", club.isJoined)
                put("posts", postsArr)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CLUBS_JSON, arr.toString())
            .apply()
    }

    private fun parseClubs(raw: String): List<GharanaClub> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val postsArr = o.optJSONArray("posts") ?: JSONArray()
                    val posts = buildList {
                        for (j in 0 until postsArr.length()) {
                            val po = postsArr.getJSONObject(j)
                            add(
                                GharanaPost(
                                    id = po.optString("id"),
                                    authorName = po.optString("authorName"),
                                    lines = po.optString("lines"),
                                    language = po.optString("language", "hindi"),
                                    likes = po.optInt("likes", 1),
                                    createdAtMillis = po.optLong("createdAtMillis")
                                )
                            )
                        }
                    }
                    add(
                        GharanaClub(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            region = o.optString("region"),
                            primaryLanguage = o.optString("primaryLanguage", "hindi"),
                            weeklyPrompt = o.optString("weeklyPrompt"),
                            memberCount = o.optInt("memberCount", 1),
                            emoji = o.optString("emoji", "🏮"),
                            isJoined = o.optBoolean("isJoined", false),
                            posts = posts
                        )
                    )
                }
            }
        }.getOrElse { seedDefaultClubs() }
    }
}
