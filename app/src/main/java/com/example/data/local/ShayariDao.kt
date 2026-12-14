package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShayariDao {
    @Query("SELECT * FROM shayari_posts ORDER BY timestamp DESC")
    fun getAllShayaris(): Flow<List<ShayariEntity>>

    @Query("SELECT * FROM shayari_posts WHERE moderationStatus = 'APPROVED' ORDER BY timestamp DESC")
    fun getAllApprovedShayaris(): Flow<List<ShayariEntity>>

    @Query("SELECT * FROM shayari_posts WHERE moderationStatus IN ('PENDING', 'FLAGGED') ORDER BY timestamp DESC")
    fun getPendingModerationShayaris(): Flow<List<ShayariEntity>>

    @Query("SELECT * FROM shayari_posts WHERE moderationStatus = :status ORDER BY timestamp DESC")
    fun getShayarisByModerationStatus(status: String): Flow<List<ShayariEntity>>

    @Query("SELECT * FROM shayari_posts WHERE isDailyPick = 1 AND moderationStatus = 'APPROVED' LIMIT 1")
    fun getDailyPick(): Flow<ShayariEntity?>

    @Query("SELECT * FROM shayari_posts WHERE isSaved = 1 ORDER BY timestamp DESC")
    fun getSavedShayaris(): Flow<List<ShayariEntity>>

    @Query("SELECT * FROM shayari_posts WHERE isDownloaded = 1 ORDER BY downloadedAt DESC, timestamp DESC")
    fun getDownloadedShayaris(): Flow<List<ShayariEntity>>

    @Query("SELECT COUNT(*) FROM shayari_posts WHERE isDownloaded = 1")
    fun getDownloadedCount(): Flow<Int>

    @Query("SELECT * FROM shayari_posts WHERE language = :lang AND moderationStatus = 'APPROVED' ORDER BY timestamp DESC")
    fun getShayarisByLanguage(lang: String): Flow<List<ShayariEntity>>

    @Query("SELECT * FROM shayari_posts WHERE emotion = :emotion AND moderationStatus = 'APPROVED' ORDER BY timestamp DESC")
    fun getShayarisByEmotion(emotion: String): Flow<List<ShayariEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShayaris(shayaris: List<ShayariEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShayari(shayari: ShayariEntity)

    @Update
    suspend fun updateShayari(shayari: ShayariEntity)

    @Query("UPDATE shayari_posts SET isLiked = :isLiked, likesCount = :likesCount WHERE id = :id")
    suspend fun updateLikeStatus(id: String, isLiked: Boolean, likesCount: Int)

    @Query("UPDATE shayari_posts SET isSaved = :isSaved WHERE id = :id")
    suspend fun updateSaveStatus(id: String, isSaved: Boolean)

    @Query("UPDATE shayari_posts SET category = :category, tags = :tags WHERE id = :id")
    suspend fun updateCategoryAndTags(id: String, category: String, tags: String)

    @Query("SELECT * FROM shayari_posts WHERE isSaved = 1 AND (category = :category OR tags LIKE '%' || :category || '%') ORDER BY timestamp DESC")
    fun getSavedShayarisByCategory(category: String): Flow<List<ShayariEntity>>

    @Query("SELECT * FROM shayari_posts WHERE isDownloaded = 1 AND (category = :category OR tags LIKE '%' || :category || '%') ORDER BY downloadedAt DESC, timestamp DESC")
    fun getDownloadedShayarisByCategory(category: String): Flow<List<ShayariEntity>>

    @Query("UPDATE shayari_posts SET isDownloaded = :isDownloaded, downloadedAt = :downloadedAt WHERE id = :id")
    suspend fun updateDownloadStatus(id: String, isDownloaded: Boolean, downloadedAt: Long?)

    @Query("UPDATE shayari_posts SET isDownloaded = 1, downloadedAt = :timestamp WHERE id IN (:ids)")
    suspend fun batchDownload(ids: List<String>, timestamp: Long)

    @Query("UPDATE shayari_posts SET isDownloaded = 0, downloadedAt = NULL")
    suspend fun clearAllDownloaded()

    @Query("UPDATE shayari_posts SET moderationStatus = :status, moderationReason = :reason, moderatedAt = :timestamp WHERE id = :id")
    suspend fun updateModerationStatus(id: String, status: String, reason: String?, timestamp: Long)

    @Query("UPDATE shayari_posts SET isDailyPick = 0")
    suspend fun clearDailyPicks()

    @Query("UPDATE shayari_posts SET isDailyPick = 1 WHERE id = :id")
    suspend fun setDailyPick(id: String)

    @Query("SELECT COUNT(*) FROM shayari_posts")
    suspend fun getCount(): Int

    // --- Local Database Search Queries ---
    @Query("""
        SELECT * FROM shayari_posts 
        WHERE moderationStatus = 'APPROVED' 
        AND (
            lines LIKE '%' || :query || '%' 
            OR author LIKE '%' || :query || '%' 
            OR penName LIKE '%' || :query || '%' 
            OR language LIKE '%' || :query || '%'
            OR category LIKE '%' || :query || '%'
            OR tags LIKE '%' || :query || '%'
            OR translationEnglish LIKE '%' || :query || '%'
            OR translationHindi LIKE '%' || :query || '%'
            OR translationOdia LIKE '%' || :query || '%'
        )
        ORDER BY timestamp DESC
    """)
    fun searchShayaris(query: String): Flow<List<ShayariEntity>>

    @Query("""
        SELECT * FROM shayari_posts 
        WHERE moderationStatus = 'APPROVED' 
        AND (author LIKE '%' || :poetQuery || '%' OR penName LIKE '%' || :poetQuery || '%')
        ORDER BY timestamp DESC
    """)
    fun searchShayarisByPoet(poetQuery: String): Flow<List<ShayariEntity>>

    @Query("""
        SELECT * FROM shayari_posts 
        WHERE moderationStatus = 'APPROVED' 
        AND LOWER(language) = LOWER(:langQuery)
        ORDER BY timestamp DESC
    """)
    fun searchShayarisByLanguage(langQuery: String): Flow<List<ShayariEntity>>

    @Query("""
        SELECT * FROM shayari_posts 
        WHERE moderationStatus = 'APPROVED' 
        AND (
            (:query = '' OR lines LIKE '%' || :query || '%' OR translationEnglish LIKE '%' || :query || '%' OR translationHindi LIKE '%' || :query || '%' OR translationOdia LIKE '%' || :query || '%')
            AND (:poet = '' OR author LIKE '%' || :poet || '%' OR penName LIKE '%' || :poet || '%')
            AND (:lang = 'all' OR LOWER(language) = LOWER(:lang))
        )
        ORDER BY timestamp DESC
    """)
    fun searchShayarisMultiFilter(query: String, poet: String, lang: String): Flow<List<ShayariEntity>>

    @Query("SELECT DISTINCT author FROM shayari_posts WHERE moderationStatus = 'APPROVED' AND author != '' ORDER BY author ASC")
    fun getDistinctPoets(): Flow<List<String>>

    @Query("SELECT DISTINCT language FROM shayari_posts WHERE moderationStatus = 'APPROVED' AND language != '' ORDER BY language ASC")
    fun getDistinctLanguages(): Flow<List<String>>

    // User Profile Queries
    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    fun getUserProfile(uid: String): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(user: UserProfileEntity)

    // --- Poetic Rubric Evaluations SQL Queries (Sort, Score & Decide) ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoeticEvaluation(evaluation: PoeticEvaluationEntity)

    @Query("SELECT * FROM poetic_evaluations ORDER BY timestamp DESC LIMIT 30")
    fun getRecentEvaluations(): Flow<List<PoeticEvaluationEntity>>

    @Query("SELECT AVG(overallScore) FROM poetic_evaluations")
    fun getAverageEvaluationScore(): Flow<Float?>

    @Query("DELETE FROM poetic_evaluations WHERE id = :id")
    suspend fun deleteEvaluation(id: String)

    // --- Smart Semantic Search Logs SQL Queries ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemanticSearchLog(log: SemanticSearchLogEntity)

    @Query("SELECT * FROM semantic_search_logs ORDER BY timestamp DESC LIMIT 20")
    fun getRecentSemanticSearches(): Flow<List<SemanticSearchLogEntity>>

    // --- Multi-Language Schema (en / hi / or) & Categorized Fetching Queries ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranslation(translation: ContentTranslationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranslations(translations: List<ContentTranslationEntity>)

    @Query("SELECT * FROM content_translations WHERE shayariId = :shayariId ORDER BY languageCode ASC")
    fun getTranslationsForShayari(shayariId: String): Flow<List<ContentTranslationEntity>>

    @Query("SELECT * FROM content_translations ORDER BY updatedAt DESC")
    fun getAllTranslations(): Flow<List<ContentTranslationEntity>>

    @Query("SELECT * FROM content_translations WHERE shayariId = :shayariId AND languageCode = :languageCode LIMIT 1")
    suspend fun getTranslationOnce(shayariId: String, languageCode: String): ContentTranslationEntity?

    @Query("SELECT * FROM content_translations WHERE languageCode = :languageCode AND (:category = 'all' OR LOWER(category) = LOWER(:category)) ORDER BY updatedAt DESC")
    fun getTranslationsByLanguageAndCategory(languageCode: String, category: String = "all"): Flow<List<ContentTranslationEntity>>

    @Query("""
        SELECT * FROM shayari_posts
        WHERE moderationStatus = 'APPROVED'
        AND (:lang = 'all' OR LOWER(language) = LOWER(:lang))
        AND (:category = 'all' OR LOWER(category) = LOWER(:category) OR LOWER(tags) LIKE '%' || LOWER(:category) || '%')
        ORDER BY isDailyPick DESC, isTrending DESC, timestamp DESC
    """)
    fun getShayarisByLanguageAndCategory(lang: String, category: String): Flow<List<ShayariEntity>>

    @Query("""
        SELECT * FROM shayari_posts
        WHERE moderationStatus = 'APPROVED'
        AND (:lang = 'all' OR LOWER(language) = LOWER(:lang))
        AND (:category = 'all' OR LOWER(category) = LOWER(:category) OR LOWER(tags) LIKE '%' || LOWER(:category) || '%')
        ORDER BY isDailyPick DESC, isTrending DESC, timestamp DESC
    """)
    suspend fun getShayarisByLanguageAndCategoryOnce(lang: String, category: String = "all"): List<ShayariEntity>

    @Query("SELECT * FROM content_translations WHERE languageCode = :languageCode ORDER BY updatedAt DESC")
    suspend fun getTranslationsByLanguageOnce(languageCode: String): List<ContentTranslationEntity>

    @Query("""
        SELECT LOWER(language) AS language, COUNT(*) AS count
        FROM shayari_posts
        WHERE moderationStatus = 'APPROVED'
        GROUP BY LOWER(language)
    """)
    fun getLanguageCatalogCounts(): Flow<List<LanguageBucketCount>>

    @Transaction
    @Query("SELECT * FROM shayari_posts WHERE moderationStatus = 'APPROVED' ORDER BY timestamp DESC")
    fun getAllApprovedShayarisWithTranslations(): Flow<List<ShayariWithTranslations>>

    @Transaction
    @Query("SELECT * FROM shayari_posts WHERE id = :id LIMIT 1")
    fun getShayariWithTranslationsById(id: String): Flow<ShayariWithTranslations?>

    @Query("""
        SELECT LOWER(languageCode) AS language, COUNT(*) AS count
        FROM content_translations
        GROUP BY LOWER(languageCode)
    """)
    fun getTranslationCoverageCounts(): Flow<List<LanguageBucketCount>>
}
