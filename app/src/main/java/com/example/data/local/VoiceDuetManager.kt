package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.UUID

data class VoiceDuetStitch(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val misraOneText: String,
    val misraOnePoet: String,
    val misraOneAudioPath: String? = null,
    val misraTwoText: String = "",
    val misraTwoPoet: String = "",
    val misraTwoAudioPath: String? = null,
    val language: String = "hindi",
    val stitchCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val isCompleted: Boolean
        get() = misraTwoText.isNotBlank() || !misraTwoAudioPath.isNullOrBlank()
}

/**
 * Manages Async Voice Duet Stitches (Misra-e-Ula + Misra-e-Sani audio & verse collaboration).
 */
object VoiceDuetManager {
    private const val PREFS_NAME = "kavya_voice_duet_prefs"
    private const val KEY_DUETS_JSON = "voice_duets_json"
    private const val KEY_DAILY_PROMPT_DAY = "daily_duet_prompt_day"

    private val _duets = MutableStateFlow<List<VoiceDuetStitch>>(emptyList())
    val duets: StateFlow<List<VoiceDuetStitch>> = _duets.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_DUETS_JSON, null)
        val loaded = if (raw.isNullOrBlank()) seedDefaultDuets() else parseDuets(raw)
        _duets.value = loaded
        if (raw.isNullOrBlank()) persist(context, loaded)
        rotateDailyDuetPromptIfNeeded(context)
    }

    fun getAudioDirectory(context: Context): File {
        val dir = File(context.filesDir, "voice_duets")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun createMisraOnePrompt(
        context: Context,
        title: String,
        misraOneText: String,
        poetName: String,
        language: String,
        audioPath: String?
    ): VoiceDuetStitch {
        val stitch = VoiceDuetStitch(
            title = title.trim().ifBlank { "Open Misra Duet" },
            misraOneText = misraOneText.trim(),
            misraOnePoet = poetName.trim().ifBlank { "Sukhanwar" },
            misraOneAudioPath = audioPath,
            language = language
        )
        val updated = listOf(stitch) + _duets.value
        _duets.value = updated
        persist(context, updated)
        return stitch
    }

    fun completeMisraTwoStitch(
        context: Context,
        duetId: String,
        misraTwoText: String,
        poetName: String,
        audioPath: String?
    ) {
        val updated = _duets.value.map { d ->
            if (d.id == duetId) {
                d.copy(
                    misraTwoText = misraTwoText.trim(),
                    misraTwoPoet = poetName.trim().ifBlank { "Guest Shayar" },
                    misraTwoAudioPath = audioPath ?: d.misraTwoAudioPath,
                    stitchCount = d.stitchCount + 1
                )
            } else d
        }
        _duets.value = updated
        persist(context, updated)
    }

    fun rotateDailyDuetPromptIfNeeded(context: Context) {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_DAILY_PROMPT_DAY, -1) == day) return
        prefs.edit().putInt(KEY_DAILY_PROMPT_DAY, day).apply()
    }

    private fun seedDefaultDuets(): List<VoiceDuetStitch> = listOf(
        VoiceDuetStitch(
            id = "duet_seed_hi",
            title = "Shaam-e-Intezar Duet",
            misraOneText = "हम ने सोचा था कि अब दिल को सुकूँ मिल जाएगा,",
            misraOnePoet = "Ustaad Aahil",
            misraTwoText = "पर तुम्हारी याद का मौसम फिर शाम में उतर आएगा।",
            misraTwoPoet = "Meera Kavya",
            language = "hindi",
            stitchCount = 14
        ),
        VoiceDuetStitch(
            id = "duet_seed_or",
            title = "Utkala Sandhya Duet",
            misraOneText = "ସନ୍ଧ୍ୟା ଆକାଶରେ ଭାସେ ଗୋଟିଏ ନୀଳ ମେଘ,",
            misraOnePoet = "Satyajit Das",
            language = "odia",
            stitchCount = 6
        ),
        VoiceDuetStitch(
            id = "duet_seed_en",
            title = "Lantern & Harbor Duet",
            misraOneText = "Tell the restless tide that the lantern still remembers,",
            misraOnePoet = "Aarav Sen",
            language = "english",
            stitchCount = 9
        )
    )

    private fun persist(context: Context, list: List<VoiceDuetStitch>) {
        val arr = JSONArray()
        list.take(40).forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("title", d.title)
                put("misraOneText", d.misraOneText)
                put("misraOnePoet", d.misraOnePoet)
                put("misraOneAudioPath", d.misraOneAudioPath ?: "")
                put("misraTwoText", d.misraTwoText)
                put("misraTwoPoet", d.misraTwoPoet)
                put("misraTwoAudioPath", d.misraTwoAudioPath ?: "")
                put("language", d.language)
                put("stitchCount", d.stitchCount)
                put("createdAtMillis", d.createdAtMillis)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DUETS_JSON, arr.toString())
            .apply()
    }

    private fun parseDuets(raw: String): List<VoiceDuetStitch> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        VoiceDuetStitch(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            misraOneText = o.optString("misraOneText"),
                            misraOnePoet = o.optString("misraOnePoet"),
                            misraOneAudioPath = o.optString("misraOneAudioPath").takeIf { it.isNotBlank() },
                            misraTwoText = o.optString("misraTwoText", ""),
                            misraTwoPoet = o.optString("misraTwoPoet", ""),
                            misraTwoAudioPath = o.optString("misraTwoAudioPath").takeIf { it.isNotBlank() },
                            language = o.optString("language", "hindi"),
                            stitchCount = o.optInt("stitchCount", 0),
                            createdAtMillis = o.optLong("createdAtMillis")
                        )
                    )
                }
            }
        }.getOrElse { seedDefaultDuets() }
    }
}
