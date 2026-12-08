package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ChainCoupletContribution(
    val id: String = UUID.randomUUID().toString(),
    val authorName: String,
    val lines: String,
    val isAiGuest: Boolean = false
)

data class MushairaChainThread(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val radif: String,
    val language: String,
    val creatorName: String,
    val couplets: List<ChainCoupletContribution>
)

/**
 * Co-Authored Chain Ghazals (Mushaira Thread):
 * Lets poets launch a Matla opening couplet with a shared Radif & language and invite
 * community members or AI Ustād guests to append sequential couplets into a shared Diwan.
 */
object MushairaThreadManager {
    private const val PREFS_NAME = "kavya_mushaira_threads_prefs"
    private const val KEY_THREADS_JSON = "threads_json"

    private val seedThreads = listOf(
        MushairaChainThread(
            id = "thread_chirag",
            title = "शहर-ए-चिराग़ (City of Lamps)",
            radif = "जलाए रखना",
            language = "hindi",
            creatorName = "Nihar 'Sukhanwar'",
            couplets = listOf(
                ChainCoupletContribution(
                    id = "c1",
                    authorName = "Nihar 'Sukhanwar'",
                    lines = "हवाएँ लाख तेज़ हों मगर दिल का चिराग़ जलाए रखना,\nअँधेरी रातों में भी उम्मीदों का एक बाग़ सजाए रखना।"
                ),
                ChainCoupletContribution(
                    id = "c2",
                    authorName = "Zoya Siddiqui",
                    lines = "जो रूठ जाए ज़माना तो भी मुस्कुराहट बचाए रखना,\nसफ़र के मोड़ पर यादों का इक समाँ बनाए रखना।"
                )
            )
        ),
        MushairaChainThread(
            id = "thread_mahanadi",
            title = "ମହାନଦୀ ସନ୍ଧ୍ୟା (Mahanadi Dusk)",
            radif = "ମନ",
            language = "odia",
            creatorName = "Ananya Panda",
            couplets = listOf(
                ChainCoupletContribution(
                    id = "c3",
                    authorName = "Ananya Panda",
                    lines = "ସନ୍ଧ୍ୟା ଆକାଶେ ସୁରଭି ଭାସେ ଝୁରେ ମୋ ଅଶାନ୍ତ ମନ,\nମହାନଦୀ କୂଳେ ଦୀପ ଜଳୁଛି ଶୁଣେ କି ଅଦୃଶ୍ୟ ସ୍ୱନ।"
                )
            )
        )
    )

    private val _threads = MutableStateFlow(seedThreads)
    val threads: StateFlow<List<MushairaChainThread>> = _threads.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_THREADS_JSON, null) ?: return
        try {
            val arr = JSONArray(raw)
            val parsed = mutableListOf<MushairaChainThread>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val cArr = obj.optJSONArray("couplets") ?: JSONArray()
                val contribs = mutableListOf<ChainCoupletContribution>()
                for (j in 0 until cArr.length()) {
                    val cObj = cArr.optJSONObject(j) ?: continue
                    contribs.add(
                        ChainCoupletContribution(
                            id = cObj.optString("id", UUID.randomUUID().toString()),
                            authorName = cObj.optString("authorName", "Poet"),
                            lines = cObj.optString("lines", ""),
                            isAiGuest = cObj.optBoolean("isAiGuest", false)
                        )
                    )
                }
                parsed.add(
                    MushairaChainThread(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        title = obj.optString("title", "Ghazal Thread"),
                        radif = obj.optString("radif", ""),
                        language = obj.optString("language", "hindi"),
                        creatorName = obj.optString("creatorName", "Poet"),
                        couplets = contribs
                    )
                )
            }
            if (parsed.isNotEmpty()) {
                _threads.value = parsed
            }
        } catch (_: Exception) {
            // Keep default threads on malformed storage
        }
    }

    fun startNewThread(
        context: Context,
        title: String,
        radif: String,
        language: String,
        creatorName: String,
        openingMatla: String
    ): MushairaChainThread {
        val thread = MushairaChainThread(
            title = title.trim(),
            radif = radif.trim(),
            language = language,
            creatorName = creatorName.ifBlank { "Poet" },
            couplets = listOf(
                ChainCoupletContribution(
                    authorName = creatorName.ifBlank { "Poet" },
                    lines = openingMatla.trim()
                )
            )
        )
        val updated = listOf(thread) + _threads.value
        _threads.value = updated
        persist(context, updated)
        return thread
    }

    fun appendCouplet(
        context: Context,
        threadId: String,
        authorName: String,
        lines: String,
        isAiGuest: Boolean = false
    ) {
        val clean = lines.trim()
        if (clean.isBlank()) return
        val updated = _threads.value.map { thread ->
            if (thread.id == threadId) {
                thread.copy(
                    couplets = thread.couplets + ChainCoupletContribution(
                        authorName = authorName,
                        lines = clean,
                        isAiGuest = isAiGuest
                    )
                )
            } else {
                thread
            }
        }
        _threads.value = updated
        persist(context, updated)
    }

    private fun persist(context: Context, threads: List<MushairaChainThread>) {
        val arr = JSONArray()
        threads.forEach { t ->
            val cArr = JSONArray()
            t.couplets.forEach { c ->
                cArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("authorName", c.authorName)
                        put("lines", c.lines)
                        put("isAiGuest", c.isAiGuest)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("radif", t.radif)
                    put("language", t.language)
                    put("creatorName", t.creatorName)
                    put("couplets", cArr)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THREADS_JSON, arr.toString())
            .apply()
    }
}
