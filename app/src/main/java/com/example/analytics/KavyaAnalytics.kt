package com.example.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Privacy-Focused Firebase Analytics Engine for Kavya Setu (काव्यसेतु).
 *
 * Privacy Guarantees:
 * - Strictly NO Personally Identifiable Information (PII) is tracked (no names, emails, raw user text).
 * - Full user transparency with in-app toggle: users can opt-out or reset analytics data at any time.
 * - Anonymous usage patterns, feature interactions, update events, and aggregated retention cohorts only.
 */
object KavyaAnalytics {
    private const val TAG = "KavyaAnalytics"
    private const val PREFS_NAME = "kavya_privacy_analytics_prefs"
    private const val KEY_ANALYTICS_ENABLED = "analytics_collection_opt_in"
    private const val KEY_FIRST_INSTALL_TIME = "first_install_timestamp"
    private const val KEY_LAST_ACTIVE_DATE = "last_active_date_string"
    private const val KEY_CURRENT_STREAK_DAYS = "current_retention_streak"
    private const val KEY_TOTAL_SESSIONS = "total_lifetime_sessions"
    private const val KEY_D1_RECORDED = "retention_milestone_d1"
    private const val KEY_D3_RECORDED = "retention_milestone_d3"
    private const val KEY_D7_RECORDED = "retention_milestone_d7"
    private const val KEY_D30_RECORDED = "retention_milestone_d30"

    @Volatile
    private var firebaseAnalytics: FirebaseAnalytics? = null

    @Volatile
    private var collectionEnabled: Boolean = true

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_FIRST_INSTALL_TIME)) {
            prefs.edit().putLong(KEY_FIRST_INSTALL_TIME, System.currentTimeMillis()).apply()
        }
        val enabled = prefs.getBoolean(KEY_ANALYTICS_ENABLED, true)
        collectionEnabled = enabled

        firebaseAnalytics = runCatching {
            Firebase.analytics.apply {
                setAnalyticsCollectionEnabled(enabled)
            }
        }.onFailure { e ->
            Log.w(TAG, "Firebase Analytics initialization deferred: ${e.message}")
        }.getOrNull()

        Log.d(TAG, "KavyaAnalytics initialized (Firebase Analytics active=${firebaseAnalytics != null}, enabled=$enabled).")
    }

    fun isAnalyticsEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ANALYTICS_ENABLED, true)
    }

    fun setAnalyticsEnabled(context: Context, enabled: Boolean) {
        collectionEnabled = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ANALYTICS_ENABLED, enabled).apply()
        runCatching {
            getOrInitAnalytics()?.setAnalyticsCollectionEnabled(enabled)
        }.onFailure { e ->
            Log.w(TAG, "Failed to update Firebase Analytics collection state: ${e.message}")
        }
    }

    fun resetLocalAnalytics(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        runCatching {
            getOrInitAnalytics()?.resetAnalyticsData()
        }.onFailure { e ->
            Log.w(TAG, "Failed to reset Firebase Analytics data: ${e.message}")
        }
    }

    fun trackScreenView(screenName: String) {
        logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
            }
        )
    }

    fun trackPoetryInteraction(
        action: String,
        category: String = "",
        language: String = "",
        extraTag: String = ""
    ) {
        val bundle = Bundle().apply {
            putString("action", action)
            if (category.isNotBlank()) putString("category", category)
            if (language.isNotBlank()) putString("language", language)
            if (extraTag.isNotBlank()) putString("extra_tag", extraTag)
        }
        logEvent("poetry_interaction", bundle)
    }

    fun trackFeatureUsed(featureName: String, extraInfo: String = "") {
        val bundle = Bundle().apply {
            putString("feature_name", featureName)
            if (extraInfo.isNotBlank()) putString("extra_info", extraInfo)
        }
        logEvent("feature_used", bundle)
    }

    fun trackCommunityEngagement(feature: String, action: String) {
        val bundle = Bundle().apply {
            putString("feature", feature)
            putString("action", action)
        }
        logEvent("community_engagement", bundle)
    }

    fun trackAutoUpdate(
        eventType: String,
        targetVersion: String = "",
        isAutomatic: Boolean = false
    ) {
        val bundle = Bundle().apply {
            putString("event_type", eventType)
            if (targetVersion.isNotBlank()) putString("target_version", targetVersion)
            putString("is_automatic", isAutomatic.toString())
        }
        logEvent("auto_update", bundle)
    }

    fun trackSessionStart(context: Context) {
        if (!isAnalyticsEnabled(context)) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))

        val lastActiveStr = prefs.getString(KEY_LAST_ACTIVE_DATE, null)
        val totalSessions = prefs.getInt(KEY_TOTAL_SESSIONS, 0) + 1
        var currentStreak = prefs.getInt(KEY_CURRENT_STREAK_DAYS, 1)

        if (lastActiveStr != null && lastActiveStr != todayStr) {
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val lastDate = sdf.parse(lastActiveStr)
                val todayDate = sdf.parse(todayStr)
                if (lastDate != null && todayDate != null) {
                    val diffDays = TimeUnit.MILLISECONDS.toDays(todayDate.time - lastDate.time)
                    if (diffDays == 1L) {
                        currentStreak += 1
                    } else if (diffDays > 1L) {
                        currentStreak = 1
                    }
                }
            } catch (_: Exception) {
                currentStreak = 1
            }
        }

        val firstInstall = prefs.getLong(KEY_FIRST_INSTALL_TIME, now)
        val daysSinceInstall = TimeUnit.MILLISECONDS.toDays(now - firstInstall)

        val editor = prefs.edit()
            .putString(KEY_LAST_ACTIVE_DATE, todayStr)
            .putInt(KEY_TOTAL_SESSIONS, totalSessions)
            .putInt(KEY_CURRENT_STREAK_DAYS, currentStreak)

        // Track anonymous retention milestones (D1, D3, D7, D30) once each
        recordRetentionMilestoneIfDue(prefs, editor, daysSinceInstall, 1L, KEY_D1_RECORDED, "d1")
        recordRetentionMilestoneIfDue(prefs, editor, daysSinceInstall, 3L, KEY_D3_RECORDED, "d3")
        recordRetentionMilestoneIfDue(prefs, editor, daysSinceInstall, 7L, KEY_D7_RECORDED, "d7")
        recordRetentionMilestoneIfDue(prefs, editor, daysSinceInstall, 30L, KEY_D30_RECORDED, "d30")

        editor.apply()

        val sessionBundle = Bundle().apply {
            putInt("session_count", totalSessions)
            putInt("streak_days", currentStreak)
            putLong("days_since_install", daysSinceInstall)
        }
        logEvent("session_opened", sessionBundle)
    }

    private fun recordRetentionMilestoneIfDue(
        prefs: android.content.SharedPreferences,
        editor: android.content.SharedPreferences.Editor,
        daysSinceInstall: Long,
        thresholdDays: Long,
        prefKey: String,
        milestoneLabel: String
    ) {
        if (daysSinceInstall >= thresholdDays && !prefs.getBoolean(prefKey, false)) {
            editor.putBoolean(prefKey, true)
            logEvent(
                "retention_milestone",
                Bundle().apply { putString("milestone", milestoneLabel) }
            )
        }
    }

    private fun getOrInitAnalytics(): FirebaseAnalytics? {
        if (firebaseAnalytics == null) {
            firebaseAnalytics = runCatching { Firebase.analytics }.getOrNull()
        }
        return firebaseAnalytics
    }

    private fun logEvent(eventName: String, params: Bundle?) {
        if (!collectionEnabled) return
        try {
            getOrInitAnalytics()?.logEvent(eventName, params)
            Log.d(TAG, "KavyaEvent: $eventName")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to log event $eventName: ${e.message}")
        }
    }
}
