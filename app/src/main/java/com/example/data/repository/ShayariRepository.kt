package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.ContentTranslationEntity
import com.example.data.local.LanguageBucketCount
import com.example.data.local.PoeticEvaluationEntity
import com.example.data.local.SemanticSearchLogEntity
import com.example.data.local.ShayariDao
import com.example.data.local.ShayariEntity
import com.example.data.local.ShayariWithTranslations
import com.example.data.local.UserProfileEntity
import com.example.data.model.ActivityType
import com.example.data.model.Emotion
import com.example.data.model.Language
import com.example.data.model.PoeticRubricResult
import com.example.data.model.SemanticSearchHistoryEntry
import com.example.data.model.SemanticSearchResponse
import com.example.data.model.Shayari
import com.example.data.model.UserActivityItem
import com.example.data.model.UserProfile
import com.example.data.model.VaultItemUploadStatus
import com.example.data.model.VaultSyncProgressState
import com.example.data.remote.FirebaseService
import com.example.data.remote.GeminiClient
import com.example.firebase.MehfilRoom
import com.example.util.UiLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class LocalizedCatalogFetchResult(
    val localeCode: String,
    val nativeShayaris: List<Shayari>,
    val translatedCount: Int,
    val remoteSyncedCount: Int,
    val sourceLabel: String,
    val fetchedAtMillis: Long
)

class ShayariRepository(
    private val dao: ShayariDao,
    private val firebaseService: FirebaseService
) {
    private val _userActivities = MutableStateFlow<List<UserActivityItem>>(
        listOf(
            UserActivityItem(
                id = "act_1",
                type = ActivityType.STREAK,
                title = "5-Day Streak Active",
                description = "Continuing daily poetic journey across Hindi & Odia verses.",
                timestamp = System.currentTimeMillis() - 3600000
            ),
            UserActivityItem(
                id = "act_2",
                type = ActivityType.SAVED,
                title = "Couplet Bookmarked",
                description = "Saved Mirza Ghalib: \"हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले...\"",
                timestamp = System.currentTimeMillis() - 7200000
            ),
            UserActivityItem(
                id = "act_3",
                type = ActivityType.RECITED,
                title = "Audio Recitation Played",
                description = "Listened to Kabisurya Pratibha's Odia masterpiece in high-clarity voice.",
                timestamp = System.currentTimeMillis() - 14400000
            ),
            UserActivityItem(
                id = "act_4",
                type = ActivityType.COMPOSE,
                title = "AI Couplet Composed",
                description = "Crafted custom Nazm on 'Rain & Memories' with Gemini 2.5 Flash.",
                timestamp = System.currentTimeMillis() - 86400000
            ),
            UserActivityItem(
                id = "act_5",
                type = ActivityType.CARD_EXPORT,
                title = "Visual Card Created",
                description = "Exported parchment-styled calligraphy card to gallery.",
                timestamp = System.currentTimeMillis() - 172800000
            )
        )
    )
    val userActivities: Flow<List<UserActivityItem>> = _userActivities.asStateFlow()

    fun recordActivity(type: ActivityType, title: String, description: String) {
        val newItem = UserActivityItem(
            id = UUID.randomUUID().toString(),
            type = type,
            title = title,
            description = description,
            timestamp = System.currentTimeMillis()
        )
        _userActivities.value = listOf(newItem) + _userActivities.value.take(40)
    }

    val allShayaris: Flow<List<Shayari>> = dao.getAllApprovedShayaris().map { list ->
        list.map { it.toDomain() }
    }

    val allModerationShayaris: Flow<List<Shayari>> = dao.getAllShayaris().map { list ->
        list.map { it.toDomain() }
    }

    val pendingModerationShayaris: Flow<List<Shayari>> = dao.getPendingModerationShayaris().map { list ->
        list.map { it.toDomain() }
    }

    val savedShayaris: Flow<List<Shayari>> = dao.getSavedShayaris().map { list ->
        list.map { it.toDomain() }
    }

    val downloadedShayaris: Flow<List<Shayari>> = dao.getDownloadedShayaris().map { list ->
        list.map { it.toDomain() }
    }

    val downloadedCount: Flow<Int> = dao.getDownloadedCount()

    val dailyPick: Flow<Shayari?> = dao.getDailyPick().map { it?.toDomain() }

    // Search and Filtering across Local Database
    fun searchShayaris(query: String): Flow<List<Shayari>> =
        dao.searchShayaris(query).map { list -> list.map { it.toDomain() } }

    fun searchShayarisByPoet(poet: String): Flow<List<Shayari>> =
        dao.searchShayarisByPoet(poet).map { list -> list.map { it.toDomain() } }

    fun searchShayarisByLanguage(language: String): Flow<List<Shayari>> =
        dao.searchShayarisByLanguage(language).map { list -> list.map { it.toDomain() } }

    fun searchShayarisMultiFilter(query: String, poet: String, language: String): Flow<List<Shayari>> =
        dao.searchShayarisMultiFilter(query, poet, language).map { list -> list.map { it.toDomain() } }

    val distinctPoets: Flow<List<String>> = dao.getDistinctPoets()
    val distinctLanguages: Flow<List<String>> = dao.getDistinctLanguages()

    val recentEvaluations: Flow<List<PoeticRubricResult>> = dao.getRecentEvaluations().map { list ->
        list.map { it.toDomain() }
    }
    val averageEvaluationScore: Flow<Float?> = dao.getAverageEvaluationScore()

    val recentSemanticSearches: Flow<List<SemanticSearchHistoryEntry>> = dao.getRecentSemanticSearches().map { list ->
        list.map { it.toDomain() }
    }

    // --- Multi-Language Schema (en / hi / or) & Categorized Language Buckets ---
    val languageCatalogCounts: Flow<Map<String, Int>> = dao.getLanguageCatalogCounts().map { rows ->
        rows.associate { it.language.lowercase() to it.count }
    }

    val translationCoverageCounts: Flow<Map<String, Int>> = dao.getTranslationCoverageCounts().map { rows ->
        rows.associate { it.language.lowercase() to it.count }
    }

    val approvedShayarisWithTranslations: Flow<List<ShayariWithTranslations>> =
        dao.getAllApprovedShayarisWithTranslations()

    val allCachedTranslations: Flow<Map<String, List<ContentTranslationEntity>>> =
        dao.getAllTranslations().map { rows ->
            rows.groupBy { it.shayariId }
        }

    fun getShayarisByLanguageAndCategory(languageCode: String, categoryId: String): Flow<List<Shayari>> =
        dao.getShayarisByLanguageAndCategory(languageCode, categoryId).map { list ->
            list.map { it.toDomain() }
        }

    fun observeTranslationsForShayari(shayariId: String): Flow<List<ContentTranslationEntity>> =
        dao.getTranslationsForShayari(shayariId)

    fun observeShayariWithTranslations(shayariId: String): Flow<ShayariWithTranslations?> =
        dao.getShayariWithTranslationsById(shayariId)

    fun getUserProfile(uid: String): Flow<UserProfile?> =
        dao.getUserProfile(uid).map { it?.toDomain() }

    suspend fun initializeSeedDataIfNeeded() = withContext(Dispatchers.IO) {
        val count = dao.getCount()
        val seeds = getCuratedSeedShayaris()
        if (count == 0) {
            dao.insertShayaris(seeds.map { ShayariEntity.fromDomain(it) })
            val first = seeds.firstOrNull { it.moderationStatus == "APPROVED" }
            if (first != null) {
                dao.setDailyPick(first.id)
            }
        } else {
            // Preserve user's like/save/download flags while backfilling any newly added trilingual
            // translations or seed poems across upgrades.
            val existingById = dao.getAllApprovedShayaris().firstOrNull()
                .orEmpty()
                .associateBy { it.id }
            val mergedSeeds = seeds.mapNotNull { seed ->
                val existing = existingById[seed.id]
                when {
                    existing == null && seed.moderationStatus == "APPROVED" -> ShayariEntity.fromDomain(seed)
                    existing != null -> existing.copy(
                        translationEnglish = existing.translationEnglish.ifBlank { seed.translationEnglish },
                        translationHindi = existing.translationHindi.ifBlank { seed.translationHindi },
                        translationOdia = existing.translationOdia.ifBlank { seed.translationOdia },
                        category = existing.category.ifBlank { seed.category },
                        tags = existing.tags.ifBlank { seed.tags }
                    )
                    else -> null
                }
            }
            if (mergedSeeds.isNotEmpty()) {
                dao.insertShayaris(mergedSeeds)
            }
        }
        // Populate Room content_translations table (en, hi, or) for all curated + local approved verses
        val allLocalApproved = dao.getAllApprovedShayaris().firstOrNull().orEmpty().map { it.toDomain() }
        val combined = (seeds + allLocalApproved).distinctBy { it.id }
        seedMultiLanguageTranslationsTable(combined)
    }

    /**
     * Populates the `content_translations` table from any embedded English (`en`), Hindi (`hi`),
     * and Odia (`or`) text on [shayaris] so every curated poem has structured multi-language rows.
     */
    suspend fun seedMultiLanguageTranslationsTable(shayaris: List<Shayari>) = withContext(Dispatchers.IO) {
        val rows = mutableListOf<ContentTranslationEntity>()
        val now = System.currentTimeMillis()
        for (poem in shayaris) {
            val primaryLang = poem.language.lowercase()
            val defaultTitle = poem.lines.lines().firstOrNull()?.take(44)?.trim().orEmpty().ifBlank { poem.author }

            // 1. Primary language row
            val primaryCode = when (primaryLang) {
                "hindi", "hi" -> "hi"
                "odia", "or" -> "or"
                "english", "en" -> "en"
                else -> null
            }
            if (primaryCode != null && poem.lines.isNotBlank()) {
                rows.add(
                    ContentTranslationEntity(
                        shayariId = poem.id,
                        languageCode = primaryCode,
                        primaryLanguage = primaryLang,
                        category = poem.category.lowercase(),
                        title = defaultTitle,
                        body = poem.lines,
                        script = when (primaryCode) {
                            "hi" -> "Deva"
                            "or" -> "Orya"
                            else -> "Latn"
                        },
                        isMachineTranslated = false,
                        updatedAt = now
                    )
                )
            }

            // 2. Embedded English translation row ("en")
            if (poem.translationEnglish.isNotBlank()) {
                rows.add(
                    ContentTranslationEntity(
                        shayariId = poem.id,
                        languageCode = "en",
                        primaryLanguage = primaryLang,
                        category = poem.category.lowercase(),
                        title = poem.translationEnglish.lines().firstOrNull()?.take(44)?.trim().orEmpty().ifBlank { defaultTitle },
                        body = poem.translationEnglish,
                        script = "Latn",
                        isMachineTranslated = false,
                        updatedAt = now
                    )
                )
            }

            // 3. Embedded Hindi translation row ("hi")
            if (poem.translationHindi.isNotBlank()) {
                rows.add(
                    ContentTranslationEntity(
                        shayariId = poem.id,
                        languageCode = "hi",
                        primaryLanguage = primaryLang,
                        category = poem.category.lowercase(),
                        title = poem.translationHindi.lines().firstOrNull()?.take(44)?.trim().orEmpty().ifBlank { defaultTitle },
                        body = poem.translationHindi,
                        script = "Deva",
                        isMachineTranslated = false,
                        updatedAt = now
                    )
                )
            }

            // 4. Embedded Odia translation row ("or")
            if (poem.translationOdia.isNotBlank()) {
                rows.add(
                    ContentTranslationEntity(
                        shayariId = poem.id,
                        languageCode = "or",
                        primaryLanguage = primaryLang,
                        category = poem.category.lowercase(),
                        title = poem.translationOdia.lines().firstOrNull()?.take(44)?.trim().orEmpty().ifBlank { defaultTitle },
                        body = poem.translationOdia,
                        script = "Orya",
                        isMachineTranslated = false,
                        updatedAt = now
                    )
                )
            }
        }
        if (rows.isNotEmpty()) {
            dao.upsertTranslations(rows)
        }
    }

    /**
     * Resolves a localized translation for [shayari] in [targetLangCode] (`"en"`, `"hi"`, `"or"`):
     * 1. Checks Room `content_translations` first (O(1) local cache hit).
     * 2. Checks embedded `translationEnglish` / `translationHindi` / `translationOdia` fields.
     * 3. Invokes Gemini AI (`GeminiClient.translateShayariToTargetLanguage`) on-demand and persists
     *    the translated row into Room `content_translations` (`isMachineTranslated = true`).
     */
    suspend fun resolveOrFetchTranslation(
        shayari: Shayari,
        targetLangCode: String
    ): Result<ContentTranslationEntity> = withContext(Dispatchers.IO) {
        val code = when (targetLangCode.trim().lowercase()) {
            "hi", "hindi" -> "hi"
            "or", "odia" -> "or"
            else -> "en"
        }
        // 1. Check Room cache
        val cached = dao.getTranslationOnce(shayari.id, code)
        if (cached != null && cached.body.isNotBlank()) {
            return@withContext Result.success(cached)
        }

        // 2. Check embedded fields
        val embeddedText = when (code) {
            "en" -> if (shayari.language.equals("english", true)) shayari.lines else shayari.translationEnglish
            "hi" -> if (shayari.language.equals("hindi", true)) shayari.lines else shayari.translationHindi
            "or" -> if (shayari.language.equals("odia", true)) shayari.lines else shayari.translationOdia
            else -> ""
        }.trim()

        if (embeddedText.isNotBlank()) {
            val entity = ContentTranslationEntity(
                shayariId = shayari.id,
                languageCode = code,
                primaryLanguage = shayari.language.lowercase(),
                category = shayari.category.lowercase(),
                title = embeddedText.lines().firstOrNull()?.take(44)?.trim().orEmpty().ifBlank { shayari.author },
                body = embeddedText,
                script = when (code) {
                    "hi" -> "Deva"
                    "or" -> "Orya"
                    else -> "Latn"
                },
                isMachineTranslated = false,
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertTranslation(entity)
            return@withContext Result.success(entity)
        }

        // 3. On-demand Gemini AI translation + Room cache persistence
        val aiResult = GeminiClient.translateShayariToTargetLanguage(shayari, code)
        aiResult.map { payload ->
            val entity = ContentTranslationEntity(
                shayariId = shayari.id,
                languageCode = payload.languageCode,
                primaryLanguage = shayari.language.lowercase(),
                category = shayari.category.lowercase(),
                title = payload.title,
                body = payload.body,
                script = payload.script,
                isMachineTranslated = true,
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertTranslation(entity)
            recordActivity(
                ActivityType.COMPOSE,
                "Cached ${code.uppercase()} Schema Translation",
                "Gemini AI translated & cached ${shayari.author}'s verse into ${code.uppercase()} (${payload.script})"
            )
            entity
        }
    }

    /**
     * Fetches categorized language buckets (`english`, `hindi`, `odia`) from Firestore
     * and upserts both `shayari_posts` and `content_translations` in Room.
     */
    suspend fun syncLanguageCategorizedCatalog(
        preferredLang: String = "all",
        category: String = "all"
    ): Int = withContext(Dispatchers.IO) {
        try {
            val remoteList = firebaseService.fetchRemoteShayarisByLanguage(preferredLang, category)
            if (remoteList.isNotEmpty()) {
                dao.insertShayaris(remoteList.map { ShayariEntity.fromDomain(it) })
                seedMultiLanguageTranslationsTable(remoteList)
            }
            remoteList.size
        } catch (e: Exception) {
            Log.w("ShayariRepository", "Language catalog sync note: ${e.message}")
            0
        }
    }

    /**
     * Queries both Firestore (when signed in) and the local Room `shayari_posts` +
     * `content_translations` tables for the user's selected [locale] and [category],
     * ensuring translation rows are warmed for instant trilingual rendering.
     */
    suspend fun fetchLocalizedShayariCatalog(
        locale: UiLocale,
        category: String = "all"
    ): LocalizedCatalogFetchResult = withContext(Dispatchers.IO) {
        val targetLangName = locale.contentLanguage.code
        val remoteSynced = if (firebaseService.currentUser != null) {
            syncLanguageCategorizedCatalog(preferredLang = targetLangName, category = category)
        } else {
            0
        }

        val nativeEntities = dao.getShayarisByLanguageAndCategoryOnce(
            lang = targetLangName,
            category = category
        )
        val nativeShayaris = nativeEntities.map { it.toDomain() }
        if (nativeShayaris.isNotEmpty()) {
            seedMultiLanguageTranslationsTable(nativeShayaris)
        }

        val cachedTranslations = dao.getTranslationsByLanguageOnce(locale.code)
        val sourceLabel = if (remoteSynced > 0) {
            "Firestore + Room DB"
        } else {
            "Room Local DB"
        }
        LocalizedCatalogFetchResult(
            localeCode = locale.code,
            nativeShayaris = nativeShayaris,
            translatedCount = cachedTranslations.size,
            remoteSyncedCount = remoteSynced,
            sourceLabel = sourceLabel,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun toggleLike(shayari: Shayari): Shayari = withContext(Dispatchers.IO) {
        val newLiked = !shayari.isLiked
        val newCount = if (newLiked) shayari.likesCount + 1 else maxOf(0, shayari.likesCount - 1)
        dao.updateLikeStatus(shayari.id, newLiked, newCount)
        firebaseService.updateLikeCount(shayari.id, if (newLiked) 1 else -1)
        if (newLiked) {
            recordActivity(ActivityType.LIKED, "Liked Couplet", "Loved ${shayari.author}'s verse: \"${shayari.lines.take(30)}...\"")
        }
        shayari.copy(isLiked = newLiked, likesCount = newCount)
    }

    suspend fun toggleSave(shayari: Shayari): Shayari = withContext(Dispatchers.IO) {
        val newSaved = !shayari.isSaved
        dao.updateSaveStatus(shayari.id, newSaved)
        var effectiveDownloaded = shayari.isDownloaded
        var effectiveDownloadedAt = shayari.downloadedAt
        if (newSaved) {
            if (!shayari.isDownloaded) {
                val now = System.currentTimeMillis()
                dao.updateDownloadStatus(shayari.id, true, now)
                effectiveDownloaded = true
                effectiveDownloadedAt = now
            }
            recordActivity(ActivityType.SAVED, "Bookmarked Couplet", "Saved to offline favorites: \"${shayari.lines.take(30)}...\"")
        } else {
            recordActivity(ActivityType.UNSAVED, "Removed Bookmark", "Removed \"${shayari.lines.take(25)}...\" from saved")
        }
        shayari.copy(
            isSaved = newSaved,
            isDownloaded = effectiveDownloaded,
            downloadedAt = effectiveDownloadedAt
        )
    }

    suspend fun toggleDownload(shayari: Shayari): Shayari = withContext(Dispatchers.IO) {
        val newDownloaded = !shayari.isDownloaded
        val downloadTime = if (newDownloaded) System.currentTimeMillis() else null
        dao.updateDownloadStatus(shayari.id, newDownloaded, downloadTime)
        shayari.copy(isDownloaded = newDownloaded, downloadedAt = downloadTime)
    }

    suspend fun syncOfflineVaultWithCloud(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val savedShayaris = dao.getSavedShayaris().firstOrNull() ?: emptyList()
            var count = 0
            for (shayariEntity in savedShayaris) {
                val synced = firebaseService.syncShayariToFirestore(shayariEntity.toDomain())
                if (synced) count++
            }
            // Fetch any new community / remote items from cloud to local DB
            val remoteList = firebaseService.fetchRemoteShayaris()
            if (remoteList.isNotEmpty()) {
                val entities = remoteList.map { ShayariEntity.fromDomain(it) }
                dao.insertShayaris(entities)
                seedMultiLanguageTranslationsTable(remoteList)
            }
            recordActivity(
                ActivityType.CLOUD_SYNC,
                "Offline Vault Synchronized",
                "Successfully synchronized ${savedShayaris.size} offline vault poems with the cloud database."
            )
            Result.success(savedShayaris.size)
        } catch (e: Exception) {
            Log.e("ShayariRepository", "Failed to sync offline vault: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun syncOfflineVaultWithLiveProgress(
        isConnectivityRegained: Boolean,
        onProgressUpdate: suspend (state: VaultSyncProgressState) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val savedEntities = dao.getSavedShayaris().firstOrNull() ?: emptyList()
            val total = savedEntities.size
            if (total == 0) {
                try {
                    val remoteList = firebaseService.fetchRemoteShayaris()
                    if (remoteList.isNotEmpty()) {
                        dao.insertShayaris(remoteList.map { ShayariEntity.fromDomain(it) })
                    }
                } catch (ignored: Exception) {}
                onProgressUpdate(
                    VaultSyncProgressState(
                        isSyncing = false,
                        isConnectivityRegained = isConnectivityRegained,
                        isCompleted = true,
                        totalItems = 0,
                        successCount = 0
                    )
                )
                return@withContext Result.success(0)
            }

            val itemStatusList = savedEntities.map { entity ->
                val s = entity.toDomain()
                VaultItemUploadStatus(
                    shayariId = s.id,
                    title = s.lines.lines().firstOrNull()?.take(45) ?: s.lines.take(45),
                    poet = s.poet,
                    language = s.language,
                    progress = 0f,
                    isUploaded = false
                )
            }.toMutableList()

            onProgressUpdate(
                VaultSyncProgressState(
                    isSyncing = true,
                    isConnectivityRegained = isConnectivityRegained,
                    currentItemIndex = 0,
                    totalItems = total,
                    currentItemTitle = itemStatusList[0].title,
                    overallProgress = 0f,
                    items = itemStatusList.toList(),
                    isCompleted = false
                )
            )

            var uploadedCount = 0
            for (i in 0 until total) {
                val current = itemStatusList[i]
                val shayari = savedEntities[i].toDomain()

                // Step 1: Starting item upload animation
                itemStatusList[i] = current.copy(progress = 0.25f)
                val overallStart = (i + 0.25f) / total.toFloat()
                onProgressUpdate(
                    VaultSyncProgressState(
                        isSyncing = true,
                        isConnectivityRegained = isConnectivityRegained,
                        currentItemIndex = i,
                        totalItems = total,
                        currentItemTitle = current.title,
                        overallProgress = overallStart,
                        items = itemStatusList.toList()
                    )
                )
                kotlinx.coroutines.delay(100)

                // Step 2: Uploading mid-way
                itemStatusList[i] = current.copy(progress = 0.70f)
                val overallMid = (i + 0.70f) / total.toFloat()
                onProgressUpdate(
                    VaultSyncProgressState(
                        isSyncing = true,
                        isConnectivityRegained = isConnectivityRegained,
                        currentItemIndex = i,
                        totalItems = total,
                        currentItemTitle = current.title,
                        overallProgress = overallMid,
                        items = itemStatusList.toList()
                    )
                )

                val success = firebaseService.syncShayariToFirestore(shayari)
                kotlinx.coroutines.delay(100)

                // Step 3: Finished item upload
                itemStatusList[i] = current.copy(progress = 1.0f, isUploaded = success, isFailed = !success)
                if (success) uploadedCount++
                val overallEnd = (i + 1f) / total.toFloat()
                onProgressUpdate(
                    VaultSyncProgressState(
                        isSyncing = i < total - 1,
                        isConnectivityRegained = isConnectivityRegained,
                        currentItemIndex = i,
                        totalItems = total,
                        currentItemTitle = current.title,
                        overallProgress = overallEnd,
                        items = itemStatusList.toList(),
                        isCompleted = i == total - 1,
                        successCount = uploadedCount
                    )
                )
                kotlinx.coroutines.delay(60)
            }

            // Sync remote catalog to local Room DB
            try {
                val remoteList = firebaseService.fetchRemoteShayaris()
                if (remoteList.isNotEmpty()) {
                    dao.insertShayaris(remoteList.map { ShayariEntity.fromDomain(it) })
                    seedMultiLanguageTranslationsTable(remoteList)
                }
            } catch (e: Exception) {
                Log.w("ShayariRepository", "Remote catalog sync note: ${e.message}")
            }

            recordActivity(
                ActivityType.CLOUD_SYNC,
                "Offline Vault Synchronized",
                "Uploaded $uploadedCount offline vault couplets to Firestore on connectivity restore."
            )
            Result.success(total)
        } catch (e: Exception) {
            Log.e("ShayariRepository", "Live vault sync error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun downloadAllFavorites() = withContext(Dispatchers.IO) {
        val savedIds = (dao.getSavedShayaris().firstOrNull() ?: emptyList()).map { it.id }
        if (savedIds.isNotEmpty()) {
            dao.batchDownload(savedIds, System.currentTimeMillis())
        }
    }

    suspend fun downloadAllFavorites(favIds: List<String>) = withContext(Dispatchers.IO) {
        if (favIds.isNotEmpty()) {
            dao.batchDownload(favIds, System.currentTimeMillis())
        }
    }

    suspend fun downloadCuratedPack(packType: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val allApproved = (dao.getAllApprovedShayaris().firstOrNull() ?: emptyList()).map { it.toDomain() }
        val pool = if (allApproved.isNotEmpty()) allApproved else getCuratedSeedShayaris().filter { it.moderationStatus == "APPROVED" }
        val targetIds = when (packType) {
            "hindi" -> pool.filter { it.language.equals("hindi", ignoreCase = true) }.map { it.id }
            "odia" -> pool.filter { it.language.equals("odia", ignoreCase = true) }.map { it.id }
            "english" -> pool.filter { it.language.equals("english", ignoreCase = true) }.map { it.id }
            "romance" -> pool.filter { it.emotion.equals("ishq", ignoreCase = true) || it.category.equals("love", ignoreCase = true) }.map { it.id }
            else -> pool.map { it.id }
        }
        if (targetIds.isNotEmpty()) {
            dao.batchDownload(targetIds, now)
        }
    }

    suspend fun clearDownloadedStorage() = withContext(Dispatchers.IO) {
        dao.clearAllDownloaded()
    }

    // Moderation Actions
    suspend fun approveSubmission(id: String) = withContext(Dispatchers.IO) {
        dao.updateModerationStatus(
            id = id,
            status = "APPROVED",
            reason = "Approved by Administrator",
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun rejectSubmission(id: String, reason: String) = withContext(Dispatchers.IO) {
        dao.updateModerationStatus(
            id = id,
            status = "REJECTED",
            reason = reason.ifBlank { "Rejected by Administrator" },
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun flagSubmission(id: String, reason: String) = withContext(Dispatchers.IO) {
        dao.updateModerationStatus(
            id = id,
            status = "FLAGGED",
            reason = reason.ifBlank { "Flagged for manual compliance audit" },
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun publishShayari(shayari: Shayari): Shayari = withContext(Dispatchers.IO) {
        // 1. Fast local safety pre-screen
        val localScan = com.example.moderation.ContentModerator.analyze(
            text = shayari.lines,
            author = shayari.author,
            penName = shayari.penName
        )

        // 2. Automated Gemini AI Rubric & Moderation decision (zero manual moderation needed)
        val aiRubric = GeminiClient.scoreAndDecidePoetry(
            shayariText = shayari.lines,
            language = shayari.language,
            shayariId = shayari.id
        ).getOrNull()

        if (aiRubric != null) {
            // Persist rubric log to Room SQLite + Firestore (if signed in)
            savePoeticEvaluation(aiRubric)
        }

        val isSevereLocalRisk = localScan.severity == com.example.data.model.ModerationSeverity.HIGH_RISK
        val isAiFlagged = aiRubric?.verdict.equals("FLAG", ignoreCase = true)

        val autoApproved = !isSevereLocalRisk && !isAiFlagged
        val finalStatus = if (autoApproved) "APPROVED" else "REJECTED"
        val finalReason = when {
            aiRubric != null && autoApproved ->
                "Auto-Published by Gemini AI (${aiRubric.overallScore}/100 • ${aiRubric.verdict})"
            aiRubric != null && !autoApproved ->
                "Declined by AI Safety (${aiRubric.overallScore}/100): ${aiRubric.rationale}"
            autoApproved ->
                "Auto-Published (Automated Safety Verified)"
            else ->
                "Declined by Safety Filter: ${localScan.detectedIssues.joinToString("; ")}"
        }

        val evaluatedShayari = shayari.copy(
            category = aiRubric?.category?.ifBlank { shayari.category } ?: shayari.category,
            emotion = aiRubric?.mood?.ifBlank { shayari.emotion } ?: shayari.emotion,
            isTrending = aiRubric?.verdict.equals("FEATURE", ignoreCase = true) || shayari.isTrending,
            poeticAnalysis = if (aiRubric != null) {
                "AI Verified (${aiRubric.overallScore}/100 • ${aiRubric.verdict}): ${aiRubric.rationale}"
            } else {
                shayari.poeticAnalysis
            },
            moderationStatus = finalStatus,
            moderationSeverity = if (autoApproved) "CLEAN" else localScan.severity.name,
            moderationReason = finalReason,
            moderatedAt = System.currentTimeMillis()
        )

        if (autoApproved) {
            dao.insertShayari(ShayariEntity.fromDomain(evaluatedShayari))
            seedMultiLanguageTranslationsTable(listOf(evaluatedShayari))
            if (firebaseService.currentUser != null) {
                firebaseService.syncShayariToFirestore(evaluatedShayari)
            }
            recordActivity(
                ActivityType.COMPOSE,
                "Auto-Published via AI",
                finalReason
            )
        }
        evaluatedShayari
    }

    suspend fun saveUserProfile(profile: UserProfile) = withContext(Dispatchers.IO) {
        dao.insertUserProfile(UserProfileEntity.fromDomain(profile))
        firebaseService.saveUserProfile(profile)
    }

    // --- Authenticated Google Identity & Firestore Sync Operations ---
    suspend fun loadAuthenticatedUserProfile(): Result<UserProfile> = withContext(Dispatchers.IO) {
        val result = firebaseService.fetchOrInitializeUserProfile()
        result.onSuccess { profile ->
            dao.insertUserProfile(UserProfileEntity.fromDomain(profile))
            recordActivity(ActivityType.LOGIN, "Google Account Synced", "Active session for ${profile.displayName}")
        }
    }

    suspend fun savePoeticEvaluation(result: PoeticRubricResult): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.insertPoeticEvaluation(PoeticEvaluationEntity.fromDomain(result))
            firebaseService.savePoeticEvaluation(
                evalId = result.id,
                shayariId = result.shayariId,
                excerpt = result.excerpt,
                language = result.language,
                result = result
            )
            recordActivity(
                ActivityType.COMPOSE,
                "AI Rubric Decision: ${result.verdict}",
                "Scored ${result.overallScore}/100 (${result.category}/${result.mood})"
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ShayariRepository", "Failed to save poetic evaluation", e)
            Result.failure(e)
        }
    }

    suspend fun deletePoeticEvaluation(id: String) = withContext(Dispatchers.IO) {
        dao.deleteEvaluation(id)
    }

    suspend fun saveSemanticSearchLog(response: SemanticSearchResponse): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val searchId = "sem_${UUID.randomUUID().toString().take(8)}"
            val top = response.matches.firstOrNull()
            val entity = SemanticSearchLogEntity(
                id = searchId,
                query = response.query.take(300),
                matchCount = response.matches.size,
                topMatchId = top?.shayari?.id ?: "",
                topMatchScore = top?.similarityScore ?: 0,
                summary = response.intentSummary.take(500),
                timestamp = System.currentTimeMillis()
            )
            dao.insertSemanticSearchLog(entity)
            firebaseService.saveSemanticSearchLog(
                searchId = searchId,
                query = entity.query,
                matchCount = entity.matchCount,
                topMatchId = entity.topMatchId,
                topMatchScore = entity.topMatchScore,
                summary = entity.summary
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ShayariRepository", "Failed to save semantic search log", e)
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        firebaseService.deleteAccount()
    }

    suspend fun updatePoemCategoryAndTags(id: String, category: String, tags: String) = withContext(Dispatchers.IO) {
        dao.updateCategoryAndTags(id, category, tags)
        recordActivity(ActivityType.SAVED, "Updated Category", "Categorized poem under ${category.replaceFirstChar { it.uppercase() }} [${tags}]")
    }

    suspend fun checkAndUpdateDailyTrending(forceRefresh: Boolean = false): Shayari? = withContext(Dispatchers.IO) {
        val approvedList = dao.getAllApprovedShayaris().firstOrNull() ?: emptyList()
        val candidates = if (approvedList.isNotEmpty()) {
            approvedList.map { it.toDomain() }
        } else {
            getCuratedSeedShayaris()
        }

        val dateKey = if (forceRefresh) System.currentTimeMillis().toString() else SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        val index = (dateKey.hashCode() and 0x7FFFFFFF) % candidates.size
        val selected = candidates[index]

        dao.clearDailyPicks()
        val dailyShayari = selected.copy(isDailyPick = true, isTrending = true)
        dao.insertShayari(ShayariEntity.fromDomain(dailyShayari))
        dao.setDailyPick(dailyShayari.id)
        dailyShayari
    }

    internal fun getCuratedSeedShayaris(): List<Shayari> {
        val now = System.currentTimeMillis()
        return listOf(
            // --- HINDI SHAYARI ---
            Shayari(
                id = "sh_hi_1",
                lines = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले",
                author = "Mirza Ghalib",
                penName = "Ghalib",
                language = "hindi",
                emotion = "ishq",
                category = "love",
                tags = "love, desire, ghazal, passion, longing",
                likesCount = 342,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 1000000,
                translationEnglish = "Thousands of desires, each worth dying for; many I have fulfilled, yet so many remain.",
                translationOdia = "ହଜାରେ ଏମିତି ଇଚ୍ଛା ଯାହା ପାଇଁ ପ୍ରାଣ ଯାଏ, ବହୁତ ସ୍ୱପ୍ନ ପୂରଣ ହେଲା ତଥାପି ବାକି ରହିଯାଏ।",
                poeticAnalysis = "Masterpiece of Urdu ghazal structure, capturing the insatiable human longing with profound irony.",
                isTrending = true,
                isDailyPick = true
            ),
            Shayari(
                id = "sh_hi_nazm_faiz",
                lines = "बोल कि लब आज़ाद हैं तेरे\nबोल ज़बाँ अब तक तेरी है\nतेरा सुतवाँ जिस्म है तेरा\nबोल कि जाँ अब तक तेरी है\n\nदेख कि शीशगर की दूकां में\nतुंद हैं शो'ले सुर्ख़ है आहिन\nखुलने लगे क़ुफ़्लों के दहाने\nफैला हर एक ज़ंजीर का दामन",
                author = "Faiz Ahmad Faiz",
                penName = "Faiz",
                language = "hindi",
                emotion = "hausla",
                category = "inspiration",
                tags = "nazm, long poem, resistance, faiz, voice, freedom, courage",
                likesCount = 680,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 500000,
                translationEnglish = "Speak, for your lips are yet free; speak, for your tongue is still your own; your upright body is still yours; speak, for your life is still your own.\nSee how in the blacksmith's forge, flames flare red and iron burns fierce; the mouths of padlocks are beginning to open, and every chain is beginning to widen its embrace.",
                translationOdia = "କୁହ ଯେ ତୁମ ଓଠ ଆଜି ବି ମୁକ୍ତ, କୁହ ଯେ ତୁମ କଣ୍ଠ ତୁମର ଅଟେ। ଲୁହା ଜଳୁଛି ନିଆଁର ଉତ୍ତାପରେ, ଶିକୁଳି ଭାଙ୍ଗିବାର ସମୟ ଆସିଛି।",
                poeticAnalysis = "Legendary revolutionary Nazm in classical meter, inspiring fearless truth, freedom of expression and fortitude.",
                isTrending = true
            ),
            Shayari(
                id = "sh_hi_ghazal_iqbal",
                lines = "ख़ुदी को कर बुलंद इतना कि हर तक़दीर से पहले\nख़ुदा बंदे से ख़ुद पूछे बता तेरी रज़ा क्या है\n\nसितारों से आगे जहाँ और भी हैं\nअभी इश्क़ के इम्तिहाँ और भी हैं\n\nतू शाहीं है परवाज़ है काम तेरा\nतेरे सामने आसमाँ और भी हैं",
                author = "Allama Iqbal",
                penName = "Iqbal",
                language = "hindi",
                emotion = "hausla",
                category = "philosophy",
                tags = "ghazal, long poem, khudi, iqbal, destiny, eagle, stars, ambition",
                likesCount = 740,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 600000,
                translationEnglish = "Elevate your selfhood to such heights that before decreeing your destiny, God Himself shall ask: 'Tell me, what is your desire?'\nBeyond the stars there are worlds yet to explore; there are still further trials of love awaiting you.\nYou are an eagle, flight is your true vocation; there are skies beyond skies spread before you.",
                translationOdia = "ନିଜର ଆତ୍ମବିଶ୍ୱାସକୁ ଏତେ ଉଚ୍ଚ କର ଯେ ବିଧାତା ନିଜେ ତୁମ ଇଚ୍ଛା ପଚାରିବେ। ତାରାମାନଙ୍କ ଆଗରେ ଅନନ୍ତ ଆକାଶ ବାକି ଅଛି।",
                poeticAnalysis = "Philosophical masterpiece celebrating human agency, limitless spiritual potential, and purposeful ascension.",
                isTrending = true
            ),
            Shayari(
                id = "sh_hi_2",
                lines = "शाख़ों से टूट जाएँ वो पत्ते नहीं हैं हम\nआँधी से कोई कह दे कि औक़ात में रहे",
                author = "Rahat Indori",
                penName = "Rahat",
                language = "hindi",
                emotion = "hausla",
                category = "inspiration",
                tags = "inspiration, courage, hausla, storm, resilience, defiance",
                likesCount = 512,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 2000000,
                translationEnglish = "We are not leaves that fall from brittle boughs; tell the ferocious storm to know its limits.",
                translationOdia = "ଡାଳରୁ ଝଡ଼ିବା ପତ୍ର ନୋହୁଁ ଆମେ, ଝଡ଼କୁ କହିଦିଅ ସୀମାରେ ରହିବାକୁ।",
                poeticAnalysis = "Defiant and electrifying couplet embodying resilience and fearless pride.",
                isTrending = true
            ),
            Shayari(
                id = "sh_hi_nat_1",
                lines = "मेघ बजे, बिजली चमकी, भीगा सारा वन उपवन\nधरती के प्यासे अधरों पर जैसे बरस पड़ा सावन",
                author = "Suryakant Tripathi Nirala",
                penName = "Nirala",
                language = "hindi",
                emotion = "hausla",
                category = "nature",
                tags = "nature, rain, monsoon, clouds, saavan, greenery, earth",
                likesCount = 428,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 2200000,
                translationEnglish = "Clouds thunder, lightning flares, the woodland is drenched; as if the sweet monsoon rain kissed the thirsty lips of the earth.",
                translationOdia = "ମେଘ ଗର୍ଜିଲା, ବିଜୁଳି ଚମକିଲା, ବରଷାରେ ଭିଜିଲା ସବୁଜ ବନାନୀ। ଧରଣୀର ପିପାସିତ ତନୁରେ ବହିଲା ଅମୃତ ବାରି।",
                poeticAnalysis = "Exquisite lyrical imagery of the Indian monsoon bringing life, relief, and awakening to mother nature.",
                isTrending = true
            ),
            Shayari(
                id = "sh_hi_6",
                lines = "दिल से रोए मगर होंठों से मुस्कुरा बैठे,\nयूँ ही हम किसी से वफ़ा निभा बैठे।",
                author = "Sahir Ludhianvi",
                penName = "Sahir",
                language = "hindi",
                emotion = "dard",
                category = "sorrow",
                tags = "sorrow, dard, heartbreak, tears, pain, loyalty, virah",
                likesCount = 365,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 900000,
                translationEnglish = "The heart wept in anguish yet the lips offered a smile; this is how faithfully we loved, enduring all in silence.",
                translationOdia = "ହୃଦୟ କାନ୍ଦିଲା କିନ୍ତୁ ଓଠରେ ହସ ଥିଲା, ଏମିତି ହିଁ ଆମେ ପ୍ରେମର ପ୍ରତିଶ୍ରୁତି ପାଳିଲୁ।",
                poeticAnalysis = "Iconic expression of poignant stoicism and heartbroken sacrifice.",
                isTrending = true
            ),
            Shayari(
                id = "sh_hi_3",
                lines = "वक़्त रहता नहीं कहीं टिक कर\nआदत इस की भी आदमी सी है",
                author = "Gulzar",
                penName = "Gulzar",
                language = "hindi",
                emotion = "yaadein",
                category = "philosophy",
                tags = "philosophy, time, memories, human, life",
                likesCount = 289,
                timestamp = now - 3000000,
                translationEnglish = "Time never halts or stays in one place; its restless habits are so like those of man.",
                translationOdia = "ସମୟ କେବେ ଗୋଟିଏ ଜାଗାରେ ଅଟକେନି, ଏହାର ଅଭ୍ୟାସ ମଣିଷ ପରି ଚଞ୍ଚଳ।",
                poeticAnalysis = "Modern existential couplet using delicate personification of time.",
                isTrending = false
            ),
            Shayari(
                id = "sh_hi_4",
                lines = "ना मंदिर में मिला ना मस्जिद में मिला\nजब दिल में झाँका तो हर जर्रे में तू मिला",
                author = "Bulleh Shah",
                penName = "Sufi",
                language = "hindi",
                emotion = "sufi",
                category = "mystic",
                tags = "mystic, sufi, spiritual, divine, soul, peace",
                likesCount = 410,
                timestamp = now - 4000000,
                translationEnglish = "Neither in the temple nor in the mosque was He found; but peering into the soul, the Divine spark shone everywhere.",
                translationOdia = "ମନ୍ଦିର କି ମସଜିଦ୍‌ରେ ମିଳିଲାନି, ନିଜ ହୃଦୟରେ ଦେଖିଲା ବେଳକୁ ତୁମେ ହିଁ ତୁମେ ଥିଲ।",
                poeticAnalysis = "Transcendent Sufi poetry pointing to the omnipresence of divine grace.",
                isTrending = true
            ),
            Shayari(
                id = "sh_hi_5",
                lines = "ज़िंदगी की इस कश्मकश में बस इतना ही कमाया है\nजब भी हम बिखरे दोस्तों ने बाँहों में उठाया है",
                author = "Waseem Barelvi",
                penName = "Waseem",
                language = "hindi",
                emotion = "dosti",
                category = "friendship",
                tags = "friendship, dosti, yaari, companion, trust",
                likesCount = 230,
                timestamp = now - 5000000,
                translationEnglish = "In life's relentless strife, this alone is my wealth: whenever I fell apart, my friends pieced me whole.",
                translationOdia = "ଜୀବନ ଯୁଦ୍ଧରେ ଏତିକି କମାଇଛି, ଯେବେ ଭାଙ୍ଗି ପଡ଼ିଲି ବନ୍ଧୁମାନେ ହିଁ ସମ୍ଭାଳି ନେଲେ।",
                poeticAnalysis = "Warm tribute to loyal companionship that stands firm in adversity.",
                isTrending = false
            ),

            // --- ODIA SHAYARI / KABITA COUPLETS ---
            Shayari(
                id = "sh_or_1",
                lines = "ତୁମ ଆଖିର ଗଭୀର ନୀରବତା କହେ ଅକୁହା କାହାଣୀ,\nହୃଦୟର ପ୍ରତିଟି ସ୍ପନ୍ଦନେ ଲେଖା ତୁମରି ନାମର ବାଣୀ।",
                author = "Kabisurya Pratibha",
                penName = "କବିସୂର୍ଯ୍ୟ",
                language = "odia",
                emotion = "ishq",
                category = "love",
                tags = "love, prem, romance, silence, devotion, heart",
                likesCount = 378,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 600000,
                translationEnglish = "The deep silence in your eyes speaks an unuttered tale; in every beat of my heart is inscribed your sacred name.",
                translationHindi = "तेरी आँखों की खामोशी में एक अनकही दास्तां है, दिल की हर धड़कन में बस तेरा ही नाम रवां है।",
                poeticAnalysis = "Lyrical Odia couplet marked by melodious alliteration and soulful devotion.",
                isTrending = true,
                isDailyPick = false
            ),
            Shayari(
                id = "sh_or_nat_1",
                lines = "ବରଷା ରାଣୀର ଆଗମନେ ହସି ଉଠେ ସବୁଜ ଧରଣୀ,\nନଦୀ ନାଳ ସବୁ ଉଛୁଳି ବହଇ ପ୍ରକୃତିର କଳଗାନ ଶୁଣି।",
                author = "Radhanath Ray",
                penName = "କବିବର",
                language = "odia",
                emotion = "hausla",
                category = "nature",
                tags = "nature, rain, barsha, prakriti, river, green, hills",
                likesCount = 392,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 1200000,
                translationEnglish = "With the grand arrival of the monsoon queen, green earth rejoices; rivers and brooks overflow with the sweet song of nature.",
                translationHindi = "बरसात की रानी के आते ही मुस्कुरा उठी हरी-भरी धरती, नदियों और झरनों से प्रकृति का मधुर संगीत बह निकला।",
                poeticAnalysis = "Classical Odia romantic description of natural abundance and seasonal rejuvenation.",
                isTrending = true
            ),
            Shayari(
                id = "sh_or_2",
                lines = "ଝଡ଼ର ତାଣ୍ଡବେ ବି ଥରିବନି ଆମ ଦମ୍ଭିଲା ପାଦ ଦୁଇଟି,\nସ୍ୱପ୍ନର ପଥେ ଜଳିବ ଆଲୋକ ଜିତିବୁ ସଂଗ୍ରାମଟି।",
                author = "Utkal Bard",
                penName = "ଉତ୍କଳୀୟ",
                language = "odia",
                emotion = "hausla",
                category = "inspiration",
                tags = "inspiration, prerana, courage, storm, dream, perseverance",
                likesCount = 445,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 1500000,
                translationEnglish = "Even amidst the roaring tempest, our firm footsteps will not falter; on the path of dreams, triumphant dawn shall break.",
                translationHindi = "तूफानों के दौर में भी हमारे कदम लड़खड़ाएंगे नहीं, हौसलों के दम पर हम नया सवेरा लाएंगे।",
                poeticAnalysis = "Vibrant patriotic and motivational meter in classical Odia verse tradition.",
                isTrending = true
            ),
            Shayari(
                id = "sh_or_5",
                lines = "ଲୁହରେ ଭିଜିଲା ଆଖିର ପଲକ କହେ ଅଶ୍ରୁଳ ବେଦନା,\nଯାହାକୁ ସାଇତି ରଖିଲି ମନେ ସେ ତ ବୁଝିଲାନି ଯନ୍ତ୍ରଣା।",
                author = "Radhanath Ray",
                penName = "କବିବର",
                language = "odia",
                emotion = "dard",
                category = "sorrow",
                tags = "sorrow, biraha, dard, tears, separation, heartbreak",
                likesCount = 312,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 1300000,
                translationEnglish = "Tears soak the lashes telling a tale of unuttered sorrow; the one treasured in heart never perceived the pain.",
                translationHindi = "आँसुओं से भीगी पलकें कहती हैं बेपनाह दर्द, जिसे चाहा उसने कभी ये तड़प समझी नहीं।",
                poeticAnalysis = "Soulful Odia classical verse tracing the silent ache of unexpressed grief.",
                isTrending = false
            ),
            Shayari(
                id = "sh_or_3",
                lines = "ସୁଖ ଆଉ ଦୁଃଖର ଏଇ ଛାଇ ଆଲୁଅ ସଂସାରେ,\nକେବଳ ବନ୍ଧୁତା ହିଁ ରହେ ନିଃସ୍ୱାର୍ଥ ହୋଇ ପାଖରେ।",
                author = "Mayadhar Mansingh",
                penName = "ମାନସିଂହ",
                language = "odia",
                emotion = "dosti",
                category = "friendship",
                tags = "friendship, dosti, mitrata, companion, trust",
                likesCount = 295,
                timestamp = now - 2500000,
                translationEnglish = "In this mortal realm of shifting sun and shadow, true friendship alone stands selfless and pure by your side.",
                translationHindi = "धूप-छाँव के इस जीवन में सब कुछ बदल जाता है, बस एक सच्चा दोस्त ही हमेशा साथ निभाता है।",
                poeticAnalysis = "Philosophical Odia couplet honoring unconditional friendship.",
                isTrending = false
            ),
            Shayari(
                id = "sh_or_4",
                lines = "ଅତୀତର ସେହି ସୁନେଲି ସନ୍ଧ୍ୟା ଯେବେ ମନେ ପଡ଼ିଯାଏ,\nଆଖିର ଅଶ୍ରୁ ଝରି ପଡ଼ି ସ୍ମୃତିର କବିତା ହୋଇଯାଏ।",
                author = "Sachidananda Routray",
                penName = "ରାଉତରାୟ",
                language = "odia",
                emotion = "yaadein",
                category = "philosophy",
                tags = "philosophy, nostalgia, memories, evening, tears, poetry",
                likesCount = 310,
                timestamp = now - 3500000,
                translationEnglish = "When those golden sunsets of the past reawaken in memory, tears flow gently, transforming into timeless poetry.",
                translationHindi = "बीते दिनों की वो सुनहरी शाम जब याद आती है, पलकों से गिरती बूँदें शायरी बन जाती हैं।",
                poeticAnalysis = "Nostalgic romanticism rooted in coastal Odia poetic heritage.",
                isTrending = false
            ),

            // --- ENGLISH POETIC COUPLETS ---
            Shayari(
                id = "sh_en_nat_1",
                lines = "The earth awakens laughing in a tapestry of wildflowers,\nWhile morning skies bathe emerald hills in gentle summer showers.",
                author = "William Wordsworth",
                penName = "Wordsworth",
                language = "english",
                emotion = "hausla",
                category = "nature",
                tags = "nature, flowers, rain, hills, morning, breeze, spring",
                likesCount = 475,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 500000,
                translationHindi = "खिले फूलों की महक में धरती मुस्कुराती है, सुबह की रिमझिम फुहार पहाड़ों को नहलाती है।",
                translationOdia = "ଫୁଲର ସୌରଭେ ହସି ଉଠେ ପୃଥିବୀର ରୂପ, ସକାଳର ଶୀତଳ ବର୍ଷାରେ ଧୋଇଯାଏ ସବୁଜ କାନନ।",
                poeticAnalysis = "Romantic pantheistic celebration of nature as a living, joyful sanctuary of tranquility.",
                isTrending = true
            ),
            Shayari(
                id = "sh_en_1",
                lines = "In the quiet chambers of the midnight soul,\nYour absence burns brighter than what made me whole.",
                author = "Julian Sterling",
                penName = "Sterling",
                language = "english",
                emotion = "dard",
                category = "sorrow",
                tags = "sorrow, absence, midnight, heartbreak, loss, grief",
                likesCount = 388,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 800000,
                translationHindi = "आधी रात की इस तन्हाई में तेरी कमी यूं खलती है, जैसे वीरान महफ़िल में कोई शमा जलती है।",
                translationOdia = "ଅଧରାତିର ନିର୍ଜନତାରେ ତୁମ ଅନୁପସ୍ଥିତି ଏମିତି ଜଳେ, ଯେମିତି କ୍ଷତ ଭିତରେ ନିଆଁର ଶିଖା ଥରେ।",
                poeticAnalysis = "Rich emotional cadence highlighting paradox: absence as an intensely palpable presence.",
                isTrending = true
            ),
            Shayari(
                id = "sh_en_2",
                lines = "Storms may strip the ancient branches bare and cold,\nYet deep below, the undefeated roots hold fire and gold.",
                author = "Elena Vance",
                penName = "Vance",
                language = "english",
                emotion = "hausla",
                category = "inspiration",
                tags = "inspiration, resilience, roots, fire, courage, strength",
                likesCount = 490,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 1800000,
                translationHindi = "आँधियां भले ही शाखों को वीरान कर दें, जो जड़ें ज़मीन में हैं वो कभी मिट नहीं सकतीं।",
                translationOdia = "ଝଡ଼ ଯେତେ ଶାଖା ଭାଙ୍ଗିଲେ ବି ଚେର ଅଚଳ ରହେ, ଭିତରେ ଥିବା ବିଶ୍ୱାସ ସଦା ଜୟଗାନ ଗାଏ।",
                poeticAnalysis = "Inspirational couplet celebrating unseen resilience and inner strength.",
                isTrending = true
            ),
            Shayari(
                id = "sh_en_4",
                lines = "She walks in beauty, like the night\nOf cloudless climes and starry skies.",
                author = "Lord Byron",
                penName = "Byron",
                language = "english",
                emotion = "ishq",
                category = "love",
                tags = "love, beauty, starry, skies, romance, night",
                likesCount = 440,
                isSaved = true,
                isDownloaded = true,
                timestamp = now - 1700000,
                translationHindi = "वो हुस्न की मल्लिका रातों की तरह चलती है, जैसे बे-अब्र फलक पर तारों की महफ़िल सजती है।",
                translationOdia = "ସେ ଚାଲେ ସୌନ୍ଦର୍ଯ୍ୟର ପରିଭାଷା ହୋଇ, ତାରାଖଚିତ ନିର୍ମଳ ଆକାଶର ନୀରବତା ପରି।",
                poeticAnalysis = "Harmonious romantic hymn celebrating pure, incandescent grace.",
                isTrending = true
            ),
            Shayari(
                id = "sh_en_3",
                lines = "We searched through skies for temples in the air,\nOnly to find the universe breathing in quiet prayer.",
                author = "Rumi Translated",
                penName = "Mystic",
                language = "english",
                emotion = "sufi",
                category = "mystic",
                tags = "mystic, sufi, prayer, universe, spiritual, rumi",
                likesCount = 422,
                timestamp = now - 2800000,
                translationHindi = "हम ढूंढते रहे फलक पर खुदा का घर, वो तो बस सांसों की सरगोशी में मुस्कुरा रहा था।",
                translationOdia = "ଆମେ ଆକାଶରେ ଖୋଜୁଥିଲୁ ଈଶ୍ୱରଙ୍କ ଆବାସ, ସେ ତ ଅନ୍ତରରେ ନେଉଥିଲେ ନିରବ ଶ୍ୱାସ।",
                poeticAnalysis = "Sufic epiphany in English couplet rhythm.",
                isTrending = false
            ),
            Shayari(
                id = "sh_hi_7",
                lines = "हो गई है पीर पर्वत-सी पिघलनी चाहिए,\nइस हिमालय से कोई गंगा निकलनी चाहिए।",
                author = "Dushyant Kumar",
                penName = "Dushyant",
                language = "hindi",
                emotion = "hausla",
                category = "inspiration",
                tags = "inspiration, change, revolution, ganga, himalaya, courage",
                likesCount = 580,
                timestamp = now - 1100000,
                translationEnglish = "This pain, huge as a mountain, must melt away now; from this very Himalaya, a Ganges must flow.",
                translationOdia = "ଏଇ ଦୁଃଖର ପାହାଡ଼ ଏବେ ତରଳିବା ଦରକାର, ହିମାଳୟରୁ ନୂଆ ଗଙ୍ଗା ବହିବା ଦରକାର।",
                poeticAnalysis = "Epoch-defining revolutionary Hindi ghazal igniting hope and righteous transformation.",
                isTrending = true
            ),
            // --- MODERATION QUEUE SEED SUBMISSIONS (FOR ADMIN REVIEW) ---
            Shayari(
                id = "mod_pend_1",
                lines = "तेरी आँखों की गहराई में डूब जाने का हुनर सीखा है,\nदुनिया से बेखबर अब तेरे ख्यालों में जीने का असर देखा है।",
                author = "Farhan Siddiqui",
                penName = "Farhan",
                language = "hindi",
                emotion = "ishq",
                likesCount = 0,
                timestamp = now - 120000,
                translationEnglish = "I learned the art of submerging into the depth of your eyes; untethered from the world, I live within your thoughts.",
                translationOdia = "ତୁମ ଆଖିର ଗଭୀରତାରେ ବୁଡ଼ିଯିବାର କଳା ଶିଖିଛି, ସଂସାର ଭୁଲି ତୁମ ସ୍ମୃତିରେ ଜଞ୍ଜାଳ କାଟିଛି।",
                poeticAnalysis = "Lyrical romantic couplet with delicate meter.",
                moderationStatus = "PENDING",
                moderationSeverity = "SAFE",
                moderationReason = "Automated scan: Clean couplet. Awaiting administrator review."
            ),
            Shayari(
                id = "mod_flag_1",
                lines = "Best daily shayari! Join our Telegram & WhatsApp group: https://t.me/shayari_free or call 9876543210 for paid promo!",
                author = "PromoSpam99",
                penName = "Promo",
                language = "english",
                emotion = "dosti",
                likesCount = 0,
                timestamp = now - 340000,
                translationHindi = "स्पैम लिंक और प्रोमोशन",
                translationOdia = "ଅନାବଶ୍ୟକ ବିଜ୍ଞାପନ",
                moderationStatus = "FLAGGED",
                moderationSeverity = "HIGH_RISK",
                moderationReason = "Automated scan: Prohibited URL link detected; Phone number pattern detected; Commercial spam pattern: \"whatsapp group\""
            ),
            Shayari(
                id = "mod_flag_2",
                lines = "तुम जैसे kamina और harami को क्या पता इश्क क्या होता है,\nदिल तोड़ कर चले गए अब पछताने का क्या फायदा।",
                author = "Heartbroken_Anon",
                penName = "Gumnaam",
                language = "hindi",
                emotion = "dard",
                likesCount = 0,
                timestamp = now - 520000,
                translationEnglish = "Abusive verse containing derogatory terms.",
                moderationStatus = "FLAGGED",
                moderationSeverity = "HIGH_RISK",
                moderationReason = "Automated scan: Abusive or inappropriate keywords detected (kamina, harami)"
            ),
            Shayari(
                id = "mod_pend_2",
                lines = "ସମୟ ଯେତେ ବଦଳିଲେ ବି ବଦଳିବନି ଏ ମିତ୍ରତା,\nତୋ ହସରେ ଖୁସି ମୋର ତୋ ଆଖି ଲୁହରେ ବ୍ୟଥା।",
                author = "Soumya Ranjan",
                penName = "ମିତ୍ର",
                language = "odia",
                emotion = "dosti",
                likesCount = 0,
                timestamp = now - 680000,
                translationHindi = "वक़्त जितना भी बदले कभी नहीं बदलेगी ये दोस्ती, तेरी हँसी में मेरी ख़ुशी तेरे अश्कों में मेरा दर्द।",
                translationEnglish = "No matter how time transforms, our bond remains eternal; your laughter is my joy, your tear is my grief.",
                poeticAnalysis = "Sweet melodious Odia couplet on unconditional companionship.",
                moderationStatus = "PENDING",
                moderationSeverity = "SAFE",
                moderationReason = "Automated scan: Clean verse. Awaiting administrator review."
            )
        )
    }

    fun observeLiveMehfilRooms(): Flow<List<MehfilRoom>> =
        firebaseService.observeLiveMehfilRooms()

    suspend fun createMehfilRoom(
        roomId: String,
        hostName: String,
        title: String,
        language: String,
        initialVerse: String,
        initialPoet: String
    ): Result<String> = firebaseService.createMehfilRoom(
        roomId = roomId,
        hostName = hostName,
        title = title,
        language = language,
        initialVerse = initialVerse,
        initialPoet = initialPoet
    )

    suspend fun sendMehfilApplause(roomId: String, field: String): Result<Unit> =
        firebaseService.sendMehfilApplause(roomId, field)

    suspend fun joinMehfilSpeakerQueue(roomId: String, speakerName: String): Result<Unit> =
        firebaseService.joinMehfilSpeakerQueue(roomId, speakerName)

    suspend fun advanceMehfilVerse(
        roomId: String,
        verse: String,
        poet: String,
        language: String
    ): Result<Unit> = firebaseService.advanceMehfilVerse(roomId, verse, poet, language)
}
