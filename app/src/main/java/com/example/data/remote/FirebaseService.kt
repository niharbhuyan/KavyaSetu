package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.PoeticRubricResult
import com.example.data.model.Shayari
import com.example.data.model.UserProfile
import com.example.firebase.DailyTrendingBatchSnapshot
import com.example.firebase.FirestoreDailyTrendingBatch
import com.example.firebase.FirestoreMehfilRoom
import com.example.firebase.FirestorePoeticEvaluation
import com.example.firebase.FirestoreSemanticSearchLog
import com.example.firebase.FirestoreShayari
import com.example.firebase.FirestoreUserProfile
import com.example.firebase.MehfilRoom
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Authenticated Firestore repository service backed by the provisioned named database
 * (`R.string.firestore_database_id`) and Google Sign-In (`Firebase.auth`).
 */
class FirebaseService(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        firestore = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    val currentUser: FirebaseUser?
        get() = try {
            auth.currentUser
        } catch (_: Exception) {
            null
        }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    private fun normalizeLanguage(lang: String): String {
        return when (lang.lowercase().trim()) {
            "urdu", "hindi", "odia", "english" -> lang.lowercase().trim()
            else -> "hindi"
        }
    }

    suspend fun fetchOrInitializeUserProfile(): Result<UserProfile> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        val path = "users/$uid"
        try {
            val doc = firestore.collection("users").document(uid).get().await()
            val currUser = auth.currentUser
            if (doc.exists()) {
                val dto = doc.toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val profile = UserProfile(
                    uid = uid,
                    displayName = dto?.displayName?.ifBlank { null } ?: (currUser?.displayName ?: "Poet"),
                    penName = dto?.penName?.ifBlank { null } ?: (currUser?.displayName?.substringBefore(" ") ?: "Shayar"),
                    bio = dto?.bio ?: "Spreading poetic warmth.",
                    photoUrl = dto?.photoUrl ?: currUser?.photoUrl?.toString(),
                    email = dto?.email ?: currUser?.email,
                    isEmailVerified = currUser?.isEmailVerified ?: true,
                    authProvider = "google",
                    preferredLanguage = normalizeLanguage(dto?.preferredLanguage ?: "hindi"),
                    favoriteEmotion = dto?.favoriteEmotion ?: "ishq",
                    isGuest = false,
                    followers = (dto?.followers ?: 124L).toInt(),
                    following = (dto?.following ?: 48L).toInt(),
                    shayariCount = (dto?.shayariCount ?: 0L).toInt(),
                    streakDays = (dto?.streakDays ?: 5L).toInt()
                )
                return@withContext Result.success(profile)
            }

            val initialProfile = UserProfile(
                uid = uid,
                displayName = currUser?.displayName?.take(80)?.ifBlank { "Poet" } ?: "Poet",
                penName = (currUser?.displayName?.substringBefore(" ") ?: "Sukhanwar").take(60),
                bio = "Weaving verses across Hindi, Urdu, Odia, and English.",
                photoUrl = currUser?.photoUrl?.toString(),
                email = currUser?.email,
                isEmailVerified = currUser?.isEmailVerified ?: true,
                authProvider = "google",
                preferredLanguage = "hindi",
                favoriteEmotion = "ishq",
                isGuest = false,
                followers = 124,
                following = 48,
                shayariCount = 0,
                streakDays = 5
            )
            saveUserProfile(initialProfile)
            Result.success(initialProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        val docRef = firestore.collection("users").document(uid)
        val path = docRef.path
        try {
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = buildMap<String, Any> {
                    put("displayName", profile.displayName.trim().ifBlank { "Poet" }.take(80))
                    put("penName", profile.penName.trim().ifBlank { "Shayar" }.take(60))
                    put("bio", profile.bio.take(300))
                    profile.photoUrl?.take(500)?.let { put("photoUrl", it) }
                    profile.email?.take(120)?.let { put("email", it) }
                    put("preferredLanguage", normalizeLanguage(profile.preferredLanguage))
                    put("favoriteEmotion", profile.favoriteEmotion.ifBlank { "ishq" }.take(40))
                    put("followers", profile.followers.coerceAtLeast(0).toLong())
                    put("following", profile.following.coerceAtLeast(0).toLong())
                    put("shayariCount", profile.shayariCount.coerceAtLeast(0).toLong())
                    put("streakDays", profile.streakDays.coerceAtLeast(0).toLong())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", profile.displayName.trim().ifBlank { "Poet" }.take(80))
                    put("penName", profile.penName.trim().ifBlank { "Shayar" }.take(60))
                    put("bio", profile.bio.take(300))
                    profile.photoUrl?.take(500)?.let { put("photoUrl", it) }
                    profile.email?.take(120)?.let { put("email", it) }
                    put("preferredLanguage", normalizeLanguage(profile.preferredLanguage))
                    put("favoriteEmotion", profile.favoriteEmotion.ifBlank { "ishq" }.take(40))
                    put("followers", profile.followers.coerceAtLeast(0).toLong())
                    put("following", profile.following.coerceAtLeast(0).toLong())
                    put("shayariCount", profile.shayariCount.coerceAtLeast(0).toLong())
                    put("streakDays", profile.streakDays.coerceAtLeast(0).toLong())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Syncs an offline vault couplet into the authenticated user's private `/users/{uid}/vault_shayaris/{docId}` subcollection.
     */
    suspend fun syncVaultShayariToFirestore(shayari: Shayari): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Sign in with Google to sync vault"))
        }
        val docId = sanitizeDocId(shayari.id)
        val docRef = firestore.collection("users").document(uid)
            .collection("vault_shayaris").document(docId)
        val path = docRef.path
        try {
            val existingSnap = docRef.get().await()
            val commonFields = buildShayariFieldsMap(shayari)
            if (existingSnap.exists()) {
                val updatePayload = commonFields + ("updatedAt" to FieldValue.serverTimestamp())
                docRef.update(updatePayload).await()
            } else {
                val createPayload = commonFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Publishes an approved shayari to the community `/shayaris/{docId}` collection.
     */
    suspend fun syncShayariToFirestore(shayari: Shayari): Boolean {
        val vaultResult = syncVaultShayariToFirestore(shayari)
        if (shayari.moderationStatus != "APPROVED") {
            return vaultResult.isSuccess
        }
        return withContext(Dispatchers.IO) {
            val uid = auth.currentUser?.uid ?: return@withContext false
            val docId = sanitizeDocId(shayari.id)
            val docRef = firestore.collection("shayaris").document(docId)
            val path = docRef.path
            try {
                val existingSnap = docRef.get().await()
                if (!existingSnap.exists()) {
                    val createPayload = buildShayariFieldsMap(shayari) + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                } else if (existingSnap.getString("userId") == uid) {
                    val updatePayload = buildMap<String, Any> {
                        put("lines", shayari.lines.take(2000).ifBlank { "Verse" })
                        put("author", shayari.author.take(100).ifBlank { "Poet" })
                        put("penName", shayari.penName.take(80))
                        put("language", normalizeLanguage(shayari.language))
                        put("emotion", shayari.emotion.take(40).ifBlank { "ishq" })
                        put("category", shayari.category.take(40).ifBlank { "love" })
                        put("tags", shayari.tags.take(300))
                        put("translationEnglish", shayari.translationEnglish.take(2000))
                        put("translationHindi", shayari.translationHindi.take(2000))
                        put("translationOdia", shayari.translationOdia.take(2000))
                        put("poeticAnalysis", shayari.poeticAnalysis.take(2000))
                        shayari.cardBackgroundUrl?.take(500)?.let { put("cardBackgroundUrl", it) }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.update(updatePayload).await()
                }
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, path)
                vaultResult.isSuccess
            }
        }
    }

    private fun buildShayariFieldsMap(shayari: Shayari): Map<String, Any> {
        val status = when (shayari.moderationStatus.uppercase()) {
            "PENDING", "APPROVED", "REJECTED", "FLAGGED" -> shayari.moderationStatus.uppercase()
            else -> "APPROVED"
        }
        return buildMap {
            put("lines", shayari.lines.take(2000).ifBlank { "Verse" })
            put("author", shayari.author.take(100).ifBlank { "Poet" })
            put("penName", shayari.penName.take(80))
            put("language", normalizeLanguage(shayari.language))
            put("emotion", shayari.emotion.take(40).ifBlank { "ishq" })
            put("category", shayari.category.take(40).ifBlank { "love" })
            put("tags", shayari.tags.take(300))
            put("likesCount", shayari.likesCount.coerceAtLeast(0).toLong())
            put("translationEnglish", shayari.translationEnglish.take(2000))
            put("translationHindi", shayari.translationHindi.take(2000))
            put("translationOdia", shayari.translationOdia.take(2000))
            put("poeticAnalysis", shayari.poeticAnalysis.take(2000))
            put("trending", shayari.isTrending)
            put("dailyPick", shayari.isDailyPick)
            shayari.cardBackgroundUrl?.take(500)?.let { put("cardBackgroundUrl", it) }
            put("moderationStatus", status)
        }
    }

    /**
     * Fetches approved community shayaris using the rule-aligned `moderationStatus == APPROVED` filter.
     */
    suspend fun fetchRemoteShayaris(): List<Shayari> = withContext(Dispatchers.IO) {
        if (auth.currentUser?.uid.isNullOrBlank()) return@withContext emptyList()
        val path = "shayaris"
        try {
            val snapshot = firestore.collection(path)
                .whereEqualTo("moderationStatus", "APPROVED")
                .limit(40)
                .get()
                .await()

            snapshot.documents.mapNotNull { doc ->
                val dto = doc.toObject(
                    FirestoreShayari::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                if (dto.lines.isBlank()) return@mapNotNull null
                Shayari(
                    id = dto.id.ifBlank { doc.id },
                    lines = dto.lines,
                    author = dto.author.ifBlank { "Poet" },
                    penName = dto.penName,
                    language = dto.language,
                    emotion = dto.emotion,
                    category = dto.category,
                    tags = dto.tags,
                    likesCount = dto.likesCount.toInt(),
                    timestamp = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    translationEnglish = dto.translationEnglish,
                    translationHindi = dto.translationHindi,
                    translationOdia = dto.translationOdia,
                    poeticAnalysis = dto.poeticAnalysis,
                    isTrending = dto.trending,
                    isDailyPick = dto.dailyPick,
                    cardBackgroundUrl = dto.cardBackgroundUrl,
                    moderationStatus = dto.moderationStatus
                )
            }.sortedByDescending { it.timestamp }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    /**
     * Fetches approved community shayaris categorized by language (`english`, `hindi`, `odia`, `urdu`)
     * and canonical category (`love`, `nature`, `sorrow`, `inspiration`, `mystic`, etc.).
     */
    suspend fun fetchRemoteShayarisByLanguage(
        languageCode: String,
        category: String = "all"
    ): List<Shayari> = withContext(Dispatchers.IO) {
        if (auth.currentUser?.uid.isNullOrBlank()) return@withContext emptyList()
        val path = "shayaris"
        val normalizedLang = when (languageCode.trim().lowercase()) {
            "en", "english" -> "english"
            "hi", "hindi" -> "hindi"
            "or", "odia" -> "odia"
            "ur", "urdu" -> "urdu"
            else -> "all"
        }
        try {
            var query = firestore.collection(path)
                .whereEqualTo("moderationStatus", "APPROVED")
            if (normalizedLang != "all") {
                query = query.whereEqualTo("language", normalizedLang)
            }
            if (category.isNotBlank() && !category.equals("all", ignoreCase = true)) {
                query = query.whereEqualTo("category", category.lowercase())
            }
            val snapshot = query.limit(40).get().await()

            snapshot.documents.mapNotNull { doc ->
                val dto = doc.toObject(
                    FirestoreShayari::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                if (dto.lines.isBlank()) return@mapNotNull null
                Shayari(
                    id = dto.id.ifBlank { doc.id },
                    lines = dto.lines,
                    author = dto.author.ifBlank { "Poet" },
                    penName = dto.penName,
                    language = dto.language,
                    emotion = dto.emotion,
                    category = dto.category,
                    tags = dto.tags,
                    likesCount = dto.likesCount.toInt(),
                    timestamp = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    translationEnglish = dto.translationEnglish,
                    translationHindi = dto.translationHindi,
                    translationOdia = dto.translationOdia,
                    poeticAnalysis = dto.poeticAnalysis,
                    isTrending = dto.trending,
                    isDailyPick = dto.dailyPick,
                    cardBackgroundUrl = dto.cardBackgroundUrl,
                    moderationStatus = dto.moderationStatus
                )
            }.sortedByDescending { it.timestamp }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    /**
     * Fetches the nightly-refreshed daily trending batch snapshot written by the backend
     * scheduler at `/daily_trending_batches/{docId}` (default `latest`).
     */
    suspend fun fetchLatestDailyTrendingBatch(
        docId: String = "latest"
    ): DailyTrendingBatchSnapshot? = withContext(Dispatchers.IO) {
        if (auth.currentUser?.uid.isNullOrBlank()) return@withContext null
        val safeDocId = sanitizeDocId(docId)
        val docRef = firestore.collection("daily_trending_batches").document(safeDocId)
        val path = docRef.path
        try {
            val snap = docRef.get().await()
            if (!snap.exists()) return@withContext null
            val dto = snap.toObject(
                FirestoreDailyTrendingBatch::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return@withContext null
            if (dto.topTrendingId.isBlank() || dto.topTrendingLines.isBlank()) return@withContext null

            DailyTrendingBatchSnapshot(
                batchDate = dto.batchDate,
                topTrendingId = dto.topTrendingId,
                topTrendingEnglishId = dto.topTrendingEnglishId.ifBlank { dto.topTrendingId },
                topTrendingHindiId = dto.topTrendingHindiId.ifBlank { dto.topTrendingId },
                topTrendingOdiaId = dto.topTrendingOdiaId.ifBlank { dto.topTrendingId },
                topTrendingAuthor = dto.topTrendingAuthor.ifBlank { "Classical Master" },
                topTrendingLanguage = normalizeLanguage(dto.topTrendingLanguage),
                topTrendingEmotion = dto.topTrendingEmotion.ifBlank { "ishq" },
                topTrendingCategory = dto.topTrendingCategory.ifBlank { "love" },
                topTrendingLines = dto.topTrendingLines,
                translationEnglish = dto.translationEnglish,
                translationHindi = dto.translationHindi,
                translationOdia = dto.translationOdia,
                likesCount = dto.likesCount.toInt().coerceAtLeast(0),
                batchShayariIds = dto.batchShayariIds.filter { it.isNotBlank() },
                morningPushSent = dto.morningPushSent,
                refreshedAtMillis = dto.refreshedAt?.toDate()?.time ?: System.currentTimeMillis()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    suspend fun updateLikeCount(shayariId: String, delta: Int): Result<Unit> = withContext(Dispatchers.IO) {
        if (auth.currentUser?.uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        val docId = sanitizeDocId(shayariId)
        val docRef = firestore.collection("shayaris").document(docId)
        val path = docRef.path
        try {
            val boundedDelta = if (delta >= 0) 1L else -1L
            firestore.runTransaction { tx ->
                val snapshot = tx.get(docRef)
                if (!snapshot.exists()) return@runTransaction
                val current = snapshot.getLong("likesCount") ?: 0L
                val nextCount = maxOf(0L, current + boundedDelta)
                if (nextCount != current) {
                    tx.update(
                        docRef,
                        mapOf(
                            "likesCount" to nextCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Persists a Sort, Score & Decide AI Rubric Evaluation into `/users/{uid}/evaluations/{evalId}`.
     */
    suspend fun savePoeticEvaluation(
        evalId: String,
        shayariId: String,
        excerpt: String,
        language: String,
        result: PoeticRubricResult
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        val docId = sanitizeDocId(evalId)
        val docRef = firestore.collection("users").document(uid)
            .collection("evaluations").document(docId)
        val path = docRef.path
        try {
            val verdict = when (result.verdict.uppercase()) {
                "FEATURE", "APPROVE", "REVISE", "FLAG" -> result.verdict.uppercase()
                else -> "APPROVE"
            }
            val payload = mapOf(
                "userId" to uid,
                "shayariId" to sanitizeDocId(shayariId),
                "excerpt" to excerpt.take(400).ifBlank { "Verse excerpt" },
                "language" to normalizeLanguage(language),
                "publishReady" to result.publishReady,
                "meterValid" to result.meterValid,
                "category" to result.category.take(40).ifBlank { "love" },
                "mood" to result.mood.take(40).ifBlank { "ishq" },
                "imageryScore" to result.imageryScore.coerceIn(0, 100).toLong(),
                "rhythmScore" to result.rhythmScore.coerceIn(0, 100).toLong(),
                "depthScore" to result.emotionalDepthScore.coerceIn(0, 100).toLong(),
                "originalityScore" to result.originalityScore.coerceIn(0, 100).toLong(),
                "overallScore" to result.overallScore.coerceIn(0, 100).toLong(),
                "verdict" to verdict,
                "rationale" to result.rationale.take(1000).ifBlank { "Evaluated by Gemini AI." },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Persists a Smart Semantic Search query & top match log into `/users/{uid}/semantic_searches/{searchId}`.
     */
    suspend fun saveSemanticSearchLog(
        searchId: String,
        query: String,
        matchCount: Int,
        topMatchId: String,
        topMatchScore: Int,
        summary: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        val docId = sanitizeDocId(searchId)
        val docRef = firestore.collection("users").document(uid)
            .collection("semantic_searches").document(docId)
        val path = docRef.path
        try {
            val payload = mapOf(
                "userId" to uid,
                "query" to query.take(300).ifBlank { "poetic query" },
                "matchCount" to matchCount.coerceIn(0, 100).toLong(),
                "topMatchId" to topMatchId.take(128),
                "topMatchScore" to topMatchScore.coerceIn(0, 100).toLong(),
                "summary" to summary.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        val user = auth.currentUser
            ?: return@withContext Result.failure(IllegalStateException("No active session to delete"))
        val uid = user.uid
        val path = "users/$uid"
        try {
            try {
                firestore.collection("users").document(uid).delete().await()
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, path)
            }
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("FirebaseService", "Delete account error", e)
            Result.failure(e)
        }
    }

    /**
     * Observes live Mehfil rooms from `/mehfil_rooms` when authenticated.
     * Uses exact rule-aligned query `.whereEqualTo("live", true)`.
     */
    fun observeLiveMehfilRooms(): Flow<List<MehfilRoom>> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) return flowOf(emptyList())
        val path = "mehfil_rooms"
        return callbackFlow {
            val registration = firestore.collection(path)
                .whereEqualTo("live", true)
                .limit(20)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, path)
                        close(error)
                        return@addSnapshotListener
                    }
                    val rooms = snapshot?.documents.orEmpty().mapNotNull { doc ->
                        val dto = doc.toObject(
                            FirestoreMehfilRoom::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        MehfilRoom(
                            id = dto.id.ifBlank { doc.id },
                            hostUid = dto.hostUid,
                            hostName = dto.hostName.ifBlank { "Ustaad" },
                            title = dto.title.ifBlank { "Mehfil Room" },
                            language = normalizeLanguage(dto.language),
                            currentVerse = dto.currentVerse,
                            currentPoet = dto.currentPoet.ifBlank { "Classical" },
                            wahWahCount = dto.wahWahCount.toInt(),
                            irshadCount = dto.irshadCount.toInt(),
                            mukarrarCount = dto.mukarrarCount.toInt(),
                            speakerQueue = dto.speakerQueue,
                            live = dto.live,
                            updatedAtMillis = dto.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }.sortedByDescending { it.updatedAtMillis }
                    trySend(rooms)
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun createMehfilRoom(
        roomId: String,
        hostName: String,
        title: String,
        language: String,
        initialVerse: String,
        initialPoet: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Sign in with Google to host a live Mehfil room"))
        val cleanId = sanitizeDocId(roomId)
        val docRef = firestore.collection("mehfil_rooms").document(cleanId)
        val path = docRef.path
        try {
            val safeHost = hostName.trim().ifBlank { "Ustaad" }.take(80)
            val payload = mapOf(
                "hostUid" to uid,
                "hostName" to safeHost,
                "title" to title.trim().ifBlank { "Shaam-e-Ghazal Live" }.take(120),
                "language" to normalizeLanguage(language),
                "currentVerse" to initialVerse.trim().ifBlank { "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले" }.take(2000),
                "currentPoet" to initialPoet.trim().ifBlank { "Mirza Ghalib" }.take(100),
                "wahWahCount" to 1L,
                "irshadCount" to 0L,
                "mukarrarCount" to 0L,
                "speakerQueue" to listOf(safeHost),
                "live" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMehfilApplause(roomId: String, field: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (auth.currentUser?.uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        val validField = when (field) {
            "wahWahCount", "irshadCount", "mukarrarCount" -> field
            else -> "wahWahCount"
        }
        val docRef = firestore.collection("mehfil_rooms").document(sanitizeDocId(roomId))
        val path = docRef.path
        try {
            firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) return@runTransaction
                val current = snap.getLong(validField) ?: 0L
                tx.update(
                    docRef,
                    mapOf(
                        validField to (current + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinMehfilSpeakerQueue(roomId: String, speakerName: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (auth.currentUser?.uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        val cleanName = speakerName.trim().ifBlank { "Sukhanwar" }.take(40)
        val docRef = firestore.collection("mehfil_rooms").document(sanitizeDocId(roomId))
        val path = docRef.path
        try {
            firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) return@runTransaction
                val existingQueue = (snap.get("speakerQueue") as? List<*>)
                    ?.mapNotNull { it?.toString() }
                    ?.toMutableList() ?: mutableListOf()
                if (!existingQueue.contains(cleanName) && existingQueue.size < 25) {
                    existingQueue.add(cleanName)
                    tx.update(
                        docRef,
                        mapOf(
                            "speakerQueue" to existingQueue,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun advanceMehfilVerse(
        roomId: String,
        verse: String,
        poet: String,
        language: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (auth.currentUser?.uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Not authenticated"))
        }
        val docRef = firestore.collection("mehfil_rooms").document(sanitizeDocId(roomId))
        val path = docRef.path
        try {
            docRef.update(
                mapOf(
                    "currentVerse" to verse.trim().ifBlank { "Verse" }.take(2000),
                    "currentPoet" to poet.trim().ifBlank { "Poet" }.take(100),
                    "language" to normalizeLanguage(language),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
