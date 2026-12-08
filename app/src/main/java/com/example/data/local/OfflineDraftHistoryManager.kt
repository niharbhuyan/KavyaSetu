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
import java.util.UUID

/**
 * Conflict-Free Offline Draft Versioning:
 * Stores local revision snapshots of couplet drafts so poets can scrub through
 * earlier edits, compare word counts, and restore safely before cloud sync completes.
 */
data class DraftRevision(
    val id: String = UUID.randomUUID().toString(),
    val draftKey: String,
    val content: String,
    val language: String,
    val note: String,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    fun formattedTime(): String {
        val sdf = SimpleDateFormat("MMM d • HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestampMillis))
    }

    fun wordCount(): Int = content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
}

object OfflineDraftHistoryManager {
    private const val PREFS_NAME = "kavya_offline_draft_versions_prefs"
    private const val KEY_REVISIONS_JSON = "revisions_json"
    private const val MAX_REVISIONS_PER_DRAFT = 15

    private val _revisionsByDraft = MutableStateFlow<Map<String, List<DraftRevision>>>(emptyMap())
    val revisionsByDraft: StateFlow<Map<String, List<DraftRevision>>> = _revisionsByDraft.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_REVISIONS_JSON, null) ?: return
        try {
            val root = JSONObject(raw)
            val parsed = mutableMapOf<String, List<DraftRevision>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val draftKey = keys.next()
                val arr = root.optJSONArray(draftKey) ?: continue
                val list = mutableListOf<DraftRevision>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    list.add(
                        DraftRevision(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            draftKey = draftKey,
                            content = obj.optString("content", ""),
                            language = obj.optString("language", "hindi"),
                            note = obj.optString("note", "Snapshot"),
                            timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    parsed[draftKey] = list
                }
            }
            _revisionsByDraft.value = parsed
        } catch (_: Exception) {
            // Keep empty map if storage is corrupted
        }
    }

    fun recordRevision(
        context: Context,
        draftKey: String,
        content: String,
        language: String = "hindi",
        note: String = "Manual Snapshot"
    ): DraftRevision? {
        val normalized = content.trim()
        if (normalized.isBlank()) return null

        val currentMap = _revisionsByDraft.value.toMutableMap()
        val existingList = currentMap[draftKey].orEmpty()
        // Avoid duplicate consecutive identical revisions
        if (existingList.lastOrNull()?.content == normalized) {
            return existingList.last()
        }

        val newRevision = DraftRevision(
            draftKey = draftKey,
            content = normalized,
            language = language,
            note = note
        )
        val updatedList = (existingList + newRevision).takeLast(MAX_REVISIONS_PER_DRAFT)
        currentMap[draftKey] = updatedList
        _revisionsByDraft.value = currentMap
        persist(context, currentMap)
        return newRevision
    }

    fun clearRevisions(context: Context, draftKey: String) {
        val currentMap = _revisionsByDraft.value.toMutableMap()
        currentMap.remove(draftKey)
        _revisionsByDraft.value = currentMap
        persist(context, currentMap)
    }

    private fun persist(context: Context, data: Map<String, List<DraftRevision>>) {
        val root = JSONObject()
        data.forEach { (key, revisions) ->
            val arr = JSONArray()
            revisions.forEach { rev ->
                arr.put(
                    JSONObject().apply {
                        put("id", rev.id)
                        put("content", rev.content)
                        put("language", rev.language)
                        put("note", rev.note)
                        put("timestampMillis", rev.timestampMillis)
                    }
                )
            }
            root.put(key, arr)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REVISIONS_JSON, root.toString())
            .apply()
    }
}
