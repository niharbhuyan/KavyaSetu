package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.Shayari
import com.example.data.model.UserProfile

@Entity(tableName = "shayari_posts")
data class ShayariEntity(
    @PrimaryKey val id: String,
    val lines: String,
    val author: String,
    val penName: String,
    val language: String,
    val emotion: String,
    val category: String = "love",
    val tags: String = "",
    val likesCount: Int,
    val isLiked: Boolean,
    val isSaved: Boolean,
    val timestamp: Long,
    val translationEnglish: String,
    val translationHindi: String,
    val translationOdia: String,
    val poeticAnalysis: String,
    val isTrending: Boolean,
    val isDailyPick: Boolean,
    val cardBackgroundUrl: String?,
    val isDownloaded: Boolean = false,
    val downloadedAt: Long? = null,
    val moderationStatus: String = "APPROVED",
    val moderationReason: String? = null,
    val moderationSeverity: String = "SAFE",
    val moderatedAt: Long? = null
) {
    fun toDomain(): Shayari = Shayari(
        id = id,
        lines = lines,
        author = author,
        penName = penName,
        language = language,
        emotion = emotion,
        category = category,
        tags = tags,
        likesCount = likesCount,
        isLiked = isLiked,
        isSaved = isSaved,
        timestamp = timestamp,
        translationEnglish = translationEnglish,
        translationHindi = translationHindi,
        translationOdia = translationOdia,
        poeticAnalysis = poeticAnalysis,
        isTrending = isTrending,
        isDailyPick = isDailyPick,
        cardBackgroundUrl = cardBackgroundUrl,
        isDownloaded = isDownloaded,
        downloadedAt = downloadedAt,
        moderationStatus = moderationStatus,
        moderationReason = moderationReason,
        moderationSeverity = moderationSeverity,
        moderatedAt = moderatedAt
    )

    companion object {
        fun fromDomain(domain: Shayari): ShayariEntity = ShayariEntity(
            id = domain.id,
            lines = domain.lines,
            author = domain.author,
            penName = domain.penName,
            language = domain.language,
            emotion = domain.emotion,
            category = domain.category,
            tags = domain.tags,
            likesCount = domain.likesCount,
            isLiked = domain.isLiked,
            isSaved = domain.isSaved,
            timestamp = domain.timestamp,
            translationEnglish = domain.translationEnglish,
            translationHindi = domain.translationHindi,
            translationOdia = domain.translationOdia,
            poeticAnalysis = domain.poeticAnalysis,
            isTrending = domain.isTrending,
            isDailyPick = domain.isDailyPick,
            cardBackgroundUrl = domain.cardBackgroundUrl,
            isDownloaded = domain.isDownloaded,
            downloadedAt = domain.downloadedAt,
            moderationStatus = domain.moderationStatus,
            moderationReason = domain.moderationReason,
            moderationSeverity = domain.moderationSeverity,
            moderatedAt = domain.moderatedAt
        )
    }
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val penName: String,
    val bio: String,
    val photoUrl: String?,
    val email: String? = null,
    val isEmailVerified: Boolean = false,
    val authProvider: String = "anonymous",
    val preferredLanguage: String,
    val favoriteEmotion: String,
    val isGuest: Boolean,
    val followers: Int,
    val following: Int,
    val shayariCount: Int,
    val streakDays: Int = 5
) {
    fun toDomain(): UserProfile = UserProfile(
        uid = uid,
        displayName = displayName,
        penName = penName,
        bio = bio,
        photoUrl = photoUrl,
        email = email,
        isEmailVerified = isEmailVerified,
        authProvider = authProvider,
        preferredLanguage = preferredLanguage,
        favoriteEmotion = favoriteEmotion,
        isGuest = isGuest,
        followers = followers,
        following = following,
        shayariCount = shayariCount,
        streakDays = streakDays
    )

    companion object {
        fun fromDomain(domain: UserProfile): UserProfileEntity = UserProfileEntity(
            uid = domain.uid,
            displayName = domain.displayName,
            penName = domain.penName,
            bio = domain.bio,
            photoUrl = domain.photoUrl,
            email = domain.email,
            isEmailVerified = domain.isEmailVerified,
            authProvider = domain.authProvider,
            preferredLanguage = domain.preferredLanguage,
            favoriteEmotion = domain.favoriteEmotion,
            isGuest = domain.isGuest,
            followers = domain.followers,
            following = domain.following,
            shayariCount = domain.shayariCount,
            streakDays = domain.streakDays
        )
    }
}

@Entity(tableName = "poetic_evaluations")
data class PoeticEvaluationEntity(
    @PrimaryKey val id: String,
    val shayariId: String,
    val excerpt: String,
    val language: String,
    val publishReady: Boolean,
    val meterValid: Boolean,
    val originalityPass: Boolean,
    val category: String,
    val mood: String,
    val recommendedStyle: String,
    val imageryScore: Int,
    val rhythmScore: Int,
    val emotionalDepthScore: Int,
    val originalityScore: Int,
    val overallScore: Int,
    val verdict: String,
    val rationale: String,
    val improvementTipsJoined: String,
    val timestamp: Long
) {
    fun toDomain(): com.example.data.model.PoeticRubricResult =
        com.example.data.model.PoeticRubricResult(
            id = id,
            shayariId = shayariId,
            excerpt = excerpt,
            language = language,
            publishReady = publishReady,
            meterValid = meterValid,
            originalityPass = originalityPass,
            category = category,
            mood = mood,
            recommendedStyle = recommendedStyle,
            imageryScore = imageryScore,
            rhythmScore = rhythmScore,
            emotionalDepthScore = emotionalDepthScore,
            originalityScore = originalityScore,
            overallScore = overallScore,
            verdict = verdict,
            rationale = rationale,
            improvementTips = improvementTipsJoined.split("||").map { it.trim() }.filter { it.isNotBlank() },
            timestamp = timestamp
        )

    companion object {
        fun fromDomain(r: com.example.data.model.PoeticRubricResult): PoeticEvaluationEntity =
            PoeticEvaluationEntity(
                id = r.id,
                shayariId = r.shayariId,
                excerpt = r.excerpt,
                language = r.language,
                publishReady = r.publishReady,
                meterValid = r.meterValid,
                originalityPass = r.originalityPass,
                category = r.category,
                mood = r.mood,
                recommendedStyle = r.recommendedStyle,
                imageryScore = r.imageryScore,
                rhythmScore = r.rhythmScore,
                emotionalDepthScore = r.emotionalDepthScore,
                originalityScore = r.originalityScore,
                overallScore = r.overallScore,
                verdict = r.verdict,
                rationale = r.rationale,
                improvementTipsJoined = r.improvementTips.joinToString("||"),
                timestamp = r.timestamp
            )
    }
}

@Entity(tableName = "semantic_search_logs")
data class SemanticSearchLogEntity(
    @PrimaryKey val id: String,
    val query: String,
    val matchCount: Int,
    val topMatchId: String,
    val topMatchScore: Int,
    val summary: String,
    val timestamp: Long
) {
    fun toDomain(): com.example.data.model.SemanticSearchHistoryEntry =
        com.example.data.model.SemanticSearchHistoryEntry(
            id = id,
            query = query,
            matchCount = matchCount,
            topMatchId = topMatchId,
            topMatchScore = topMatchScore,
            summary = summary,
            timestamp = timestamp
        )
}

/**
 * Multi-language content schema entity for English (`en`), Hindi (`hi`), and Odia (`or`).
 * Decouples canonical poem identity (`shayariId`) and canonical `category` from localized
 * translations (`title`, `body`, `script`), with composite primary key `(shayariId, languageCode)`
 * and composite index on `(languageCode, category)` for O(1) language-categorized fetching.
 */
@Entity(
    tableName = "content_translations",
    primaryKeys = ["shayariId", "languageCode"],
    indices = [
        Index(value = ["languageCode", "category"]),
        Index(value = ["shayariId"])
    ]
)
data class ContentTranslationEntity(
    val shayariId: String,
    val languageCode: String, // "en", "hi", "or"
    val primaryLanguage: String, // "english", "hindi", "odia", "urdu"
    val category: String, // Canonical key: "love", "nature", "sorrow", etc.
    val title: String,
    val body: String,
    val script: String, // "Latn", "Deva", "Orya"
    val isMachineTranslated: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class LanguageBucketCount(
    val language: String,
    val count: Int
)

/**
 * Room relational aggregate pairing a canonical [ShayariEntity] with all of its
 * localized rows from `content_translations` (`en`, `hi`, `or`) in a single transaction.
 */
data class ShayariWithTranslations(
    @Embedded val shayari: ShayariEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "shayariId"
    )
    val translations: List<ContentTranslationEntity>
) {
    fun translationBodyMap(): Map<String, String> =
        translations
            .filter { it.body.isNotBlank() }
            .associate { it.languageCode.lowercase() to it.body }

    fun toDomainWithTranslationMap(): Pair<Shayari, Map<String, ContentTranslationEntity>> =
        shayari.toDomain() to translations.associateBy { it.languageCode.lowercase() }

    fun localizedBody(languageCode: String): String =
        shayari.toDomain().localizedLines(languageCode, translationBodyMap())
}


