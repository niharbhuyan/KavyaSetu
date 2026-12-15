package com.example.data.local

import android.content.Context
import com.example.data.model.Shayari
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

data class YaadCardProgress(
    val shayariId: String,
    val intervalDays: Int = 1,
    val repetitions: Int = 0,
    val nextDueAtMillis: Long = 0L,
    val mastered: Boolean = false
)

data class YaadDeckStats(
    val totalCards: Int = 0,
    val dueNowCount: Int = 0,
    val masteredCount: Int = 0,
    val lastRefreshedMillis: Long = 0L
)

enum class YaadReviewGrade(val label: String, val multiplierDays: Int) {
    AGAIN("Again (Today)", 0),
    HARD("Hard (+1d)", 1),
    GOOD("Good (+3d)", 3),
    MASTERED("Mastered (+7d)", 7)
}

data class YaadQuizPrompt(
    val shayari: Shayari,
    val maskedVerse: String,
    val missingWord: String,
    val options: List<String>,
    val progress: YaadCardProgress
)

/**
 * Spaced-Repetition Couplet Memorizer ("Yaad-e-Sukhan").
 * Builds fill-in-the-blank Qafiya/last-word recall decks from saved, downloaded, and top verses.
 */
object YaadMemorizerManager {
    private const val PREFS_NAME = "kavya_yaad_memorizer_prefs"
    private const val KEY_PROGRESS_MAP = "yaad_progress_json"
    private const val KEY_LAST_REFRESH = "yaad_last_refresh_millis"

    private val _progressMap = MutableStateFlow<Map<String, YaadCardProgress>>(emptyMap())
    val progressMap: StateFlow<Map<String, YaadCardProgress>> = _progressMap.asStateFlow()

    private val _deckStats = MutableStateFlow(YaadDeckStats())
    val deckStats: StateFlow<YaadDeckStats> = _deckStats.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PROGRESS_MAP, null)
        val map = parseProgress(raw)
        _progressMap.value = map
        val last = prefs.getLong(KEY_LAST_REFRESH, 0L)
        recomputeStats(emptyList(), last)
    }

    fun buildDueQuizzes(pool: List<Shayari>): List<YaadQuizPrompt> {
        val now = System.currentTimeMillis()
        val map = _progressMap.value
        val ordered = pool
            .filter { it.lines.trim().length >= 12 }
            .distinctBy { it.id }
            .sortedWith(
                compareBy<Shayari> {
                    val p = map[it.id]
                    when {
                        p == null -> 0
                        p.nextDueAtMillis <= now -> 1
                        else -> 2
                    }
                }.thenByDescending { it.isSaved }
                    .thenByDescending { it.likesCount }
            )

        val fallbackWords = listOf(
            "दिल", "सफ़र", "चाँद", "ख़्वाब", "मोहब्बत", "सुकून",
            "ମନ", "ଆକାଶ", "ସ୍ବପ୍ନ", "ପ୍ରେମ",
            "heart", "silence", "moon", "journey", "grace", "light"
        )

        return ordered.take(16).map { shayari ->
            val words = shayari.lines
                .replace("\n", " ")
                .split(Regex("\\s+"))
                .map { it.trim(',', '.', '।', '!', '?', ';', ':', '‘', '’', '"') }
                .filter { it.length >= 2 }

            val targetWord = words.lastOrNull { it.length >= 3 }
                ?: words.lastOrNull()
                ?: "दिल"

            val lastIdx = shayari.lines.lastIndexOf(targetWord)
            val masked = if (lastIdx >= 0) {
                shayari.lines.substring(0, lastIdx) + "______" +
                    shayari.lines.substring(lastIdx + targetWord.length)
            } else {
                "${shayari.lines}\n[ ______ ]"
            }

            val distractors = (words.filter { it != targetWord && it.length >= 2 } + fallbackWords)
                .distinct()
                .filter { !it.equals(targetWord, ignoreCase = true) }
                .take(3)

            val options = (listOf(targetWord) + distractors).shuffled()
            val prog = map[shayari.id] ?: YaadCardProgress(shayariId = shayari.id)
            YaadQuizPrompt(
                shayari = shayari,
                maskedVerse = masked,
                missingWord = targetWord,
                options = options,
                progress = prog
            )
        }
    }

    fun recordGrade(context: Context, shayariId: String, grade: YaadReviewGrade, pool: List<Shayari>) {
        val now = System.currentTimeMillis()
        val prev = _progressMap.value[shayariId] ?: YaadCardProgress(shayariId = shayariId)
        val newInterval = when (grade) {
            YaadReviewGrade.AGAIN -> 0
            YaadReviewGrade.HARD -> maxOf(1, prev.intervalDays)
            YaadReviewGrade.GOOD -> maxOf(3, prev.intervalDays * 2)
            YaadReviewGrade.MASTERED -> maxOf(7, prev.intervalDays * 3)
        }
        val nextDue = if (newInterval == 0) {
            now + 10 * 60 * 1000L
        } else {
            now + newInterval * 24 * 60 * 60 * 1000L
        }
        val updatedEntry = prev.copy(
            intervalDays = maxOf(1, newInterval),
            repetitions = if (grade == YaadReviewGrade.AGAIN) 0 else prev.repetitions + 1,
            nextDueAtMillis = nextDue,
            mastered = grade == YaadReviewGrade.MASTERED || prev.repetitions >= 3
        )
        val updatedMap = _progressMap.value + (shayariId to updatedEntry)
        _progressMap.value = updatedMap
        persist(context, updatedMap, now)
        recomputeStats(pool, now)
    }

    fun refreshDueDeck(context: Context, pool: List<Shayari>): YaadDeckStats {
        val now = System.currentTimeMillis()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_REFRESH, now)
            .apply()
        return recomputeStats(pool, now)
    }

    private fun recomputeStats(pool: List<Shayari>, lastRefresh: Long): YaadDeckStats {
        val now = System.currentTimeMillis()
        val map = _progressMap.value
        val activePool = pool.distinctBy { it.id }
        val total = maxOf(activePool.size, map.size)
        val due = if (activePool.isNotEmpty()) {
            activePool.count { item ->
                val p = map[item.id]
                p == null || p.nextDueAtMillis <= now
            }
        } else {
            map.values.count { it.nextDueAtMillis <= now }
        }
        val mastered = map.values.count { it.mastered }
        val stats = YaadDeckStats(
            totalCards = total,
            dueNowCount = due,
            masteredCount = mastered,
            lastRefreshedMillis = lastRefresh
        )
        _deckStats.value = stats
        return stats
    }

    private fun persist(context: Context, map: Map<String, YaadCardProgress>, now: Long) {
        val root = JSONObject()
        map.forEach { (id, p) ->
            root.put(id, JSONObject().apply {
                put("intervalDays", p.intervalDays)
                put("repetitions", p.repetitions)
                put("nextDueAtMillis", p.nextDueAtMillis)
                put("mastered", p.mastered)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROGRESS_MAP, root.toString())
            .putLong(KEY_LAST_REFRESH, now)
            .apply()
    }

    private fun parseProgress(raw: String?): Map<String, YaadCardProgress> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.getJSONObject(key)
                    put(
                        key,
                        YaadCardProgress(
                            shayariId = key,
                            intervalDays = obj.optInt("intervalDays", 1),
                            repetitions = obj.optInt("repetitions", 0),
                            nextDueAtMillis = obj.optLong("nextDueAtMillis", 0L),
                            mastered = obj.optBoolean("mastered", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }
}
