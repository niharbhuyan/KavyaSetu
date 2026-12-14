package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Poet",
    val penName: String = "Shayar",
    val bio: String = "Words carrying the weight of my heart.",
    val photoUrl: String? = null,
    val email: String? = null,
    val preferredLanguage: String = "hindi",
    val favoriteEmotion: String = "ishq",
    val followers: Long = 124L,
    val following: Long = 48L,
    val shayariCount: Long = 0L,
    val streakDays: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreShayari(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lines: String = "",
    val author: String = "",
    val penName: String = "",
    val language: String = "hindi",
    val emotion: String = "ishq",
    val category: String = "love",
    val tags: String = "",
    val likesCount: Long = 0L,
    val translationEnglish: String = "",
    val translationHindi: String = "",
    val translationOdia: String = "",
    val poeticAnalysis: String = "",
    val trending: Boolean = false,
    val dailyPick: Boolean = false,
    val cardBackgroundUrl: String? = null,
    val moderationStatus: String = "APPROVED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestorePoeticEvaluation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shayariId: String = "",
    val excerpt: String = "",
    val language: String = "hindi",
    val publishReady: Boolean = true,
    val meterValid: Boolean = true,
    val category: String = "love",
    val mood: String = "ishq",
    val imageryScore: Long = 0L,
    val rhythmScore: Long = 0L,
    val depthScore: Long = 0L,
    val originalityScore: Long = 0L,
    val overallScore: Long = 0L,
    val verdict: String = "APPROVE",
    val rationale: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSemanticSearchLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    val matchCount: Long = 0L,
    val topMatchId: String = "",
    val topMatchScore: Long = 0L,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreMehfilRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "Ustaad",
    val title: String = "Midnight Mushaira",
    val language: String = "hindi",
    val currentVerse: String = "",
    val currentPoet: String = "Ghalib",
    val wahWahCount: Long = 0L,
    val irshadCount: Long = 0L,
    val mukarrarCount: Long = 0L,
    val speakerQueue: List<String> = emptyList(),
    val live: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MehfilRoom(
    val id: String,
    val hostUid: String,
    val hostName: String,
    val title: String,
    val language: String,
    val currentVerse: String,
    val currentPoet: String,
    val wahWahCount: Int,
    val irshadCount: Int,
    val mukarrarCount: Int,
    val speakerQueue: List<String>,
    val live: Boolean,
    val updatedAtMillis: Long
)

@Keep
@IgnoreExtraProperties
data class FirestoreDailyTrendingBatch(
    @DocumentId val id: String = "",
    val batchDate: String = "",
    val topTrendingId: String = "",
    val topTrendingEnglishId: String = "",
    val topTrendingHindiId: String = "",
    val topTrendingOdiaId: String = "",
    val topTrendingAuthor: String = "",
    val topTrendingLanguage: String = "hindi",
    val topTrendingEmotion: String = "ishq",
    val topTrendingCategory: String = "love",
    val topTrendingLines: String = "",
    val translationEnglish: String = "",
    val translationHindi: String = "",
    val translationOdia: String = "",
    val likesCount: Long = 0L,
    val batchShayariIds: List<String> = emptyList(),
    val morningPushSent: Boolean = false,
    @ServerTimestamp val refreshedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DailyTrendingBatchSnapshot(
    val batchDate: String,
    val topTrendingId: String,
    val topTrendingEnglishId: String = "",
    val topTrendingHindiId: String = "",
    val topTrendingOdiaId: String = "",
    val topTrendingAuthor: String,
    val topTrendingLanguage: String,
    val topTrendingEmotion: String,
    val topTrendingCategory: String,
    val topTrendingLines: String,
    val translationEnglish: String,
    val translationHindi: String,
    val translationOdia: String,
    val likesCount: Int,
    val batchShayariIds: List<String>,
    val morningPushSent: Boolean,
    val refreshedAtMillis: Long
)
