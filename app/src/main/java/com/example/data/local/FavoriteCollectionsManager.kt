package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class FavoriteCollection(
    val id: String,
    val name: String,
    val shayariIds: Set<String> = emptySet(),
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Reactive, locally persisted manager for user-authored bookmark folders/collections.
 * Backed by SharedPreferences JSON so state auto-updates across tabs without schema migrations.
 */
object FavoriteCollectionsManager {
    private const val PREFS_NAME = "kavya_favorite_collections_prefs"
    private const val KEY_COLLECTIONS_JSON = "collections_json_v1"

    private val _collections = MutableStateFlow<List<FavoriteCollection>>(emptyList())
    val collections: StateFlow<List<FavoriteCollection>> = _collections.asStateFlow()

    @Volatile
    private var isInitialized = false

    fun initialize(context: Context) {
        if (isInitialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_COLLECTIONS_JSON, null)
        _collections.value = deserialize(raw)
        isInitialized = true
    }

    fun createCollection(context: Context, name: String): FavoriteCollection? {
        val cleaned = name.trim().take(36)
        if (cleaned.isEmpty()) return null
        val updated = addCollectionToList(_collections.value, cleaned)
        _collections.value = updated
        persist(context, updated)
        return updated.lastOrNull()
    }

    fun deleteCollection(context: Context, collectionId: String) {
        val updated = _collections.value.filterNot { it.id == collectionId }
        _collections.value = updated
        persist(context, updated)
    }

    fun togglePoemInCollection(context: Context, collectionId: String, shayariId: String) {
        val updated = togglePoemInCollectionList(_collections.value, collectionId, shayariId)
        _collections.value = updated
        persist(context, updated)
    }

    fun getCollectionsForPoem(shayariId: String): List<FavoriteCollection> =
        _collections.value.filter { shayariId in it.shayariIds }

    // Pure testable helpers
    fun addCollectionToList(
        current: List<FavoriteCollection>,
        name: String,
        idProvider: () -> String = { UUID.randomUUID().toString().take(8) }
    ): List<FavoriteCollection> {
        val cleaned = name.trim().take(36)
        if (cleaned.isEmpty()) return current
        if (current.any { it.name.equals(cleaned, ignoreCase = true) }) return current
        return current + FavoriteCollection(id = idProvider(), name = cleaned)
    }

    fun togglePoemInCollectionList(
        current: List<FavoriteCollection>,
        collectionId: String,
        shayariId: String
    ): List<FavoriteCollection> = current.map { collection ->
        if (collection.id != collectionId) {
            collection
        } else {
            val nextIds = if (shayariId in collection.shayariIds) {
                collection.shayariIds - shayariId
            } else {
                collection.shayariIds + shayariId
            }
            collection.copy(shayariIds = nextIds)
        }
    }

    fun serialize(list: List<FavoriteCollection>): String {
        val array = JSONArray()
        list.forEach { collection ->
            val obj = JSONObject().apply {
                put("id", collection.id)
                put("name", collection.name)
                put("createdAt", collection.createdAt)
                put("ids", JSONArray(collection.shayariIds.toList()))
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun deserialize(raw: String?): List<FavoriteCollection> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    val idsArr = obj.optJSONArray("ids")
                    val ids = buildSet {
                        if (idsArr != null) {
                            for (j in 0 until idsArr.length()) {
                                val pid = idsArr.optString(j)
                                if (pid.isNotBlank()) add(pid)
                            }
                        }
                    }
                    add(FavoriteCollection(id = id, name = name, shayariIds = ids, createdAt = createdAt))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persist(context: Context, list: List<FavoriteCollection>) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_COLLECTIONS_JSON, serialize(list))
            .apply()
    }
}
