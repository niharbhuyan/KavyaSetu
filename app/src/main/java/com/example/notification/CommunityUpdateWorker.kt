package com.example.notification

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.GharanaClubManager
import com.example.data.local.JawabNamaManager
import com.example.data.local.PoeticChallengeManager
import com.example.data.local.UtsavCalendarManager
import com.example.util.AppLocaleManager
import com.example.util.UiLocale

/**
 * WorkManager worker that periodically gathers community poetry updates
 * (Gharana Club weekly themes, Daily Radif Challenge, Utsav Cultural Drops,
 * and Jawab-Nama replies) and posts a localized community digest notification.
 */
class CommunityUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            AppLocaleManager.initialize(applicationContext)
            val isManual = inputData.getBoolean(INPUT_MANUAL_TRIGGER, false)
            if (!isManual && !ShayariFirebaseMessagingService.isCommunityUpdatesEnabled(applicationContext)) {
                Log.d(TAG, "Community digest notifications disabled by user; skipping.")
                return Result.success()
            }

            GharanaClubManager.initialize(applicationContext)
            PoeticChallengeManager.initialize(applicationContext)
            UtsavCalendarManager.initialize(applicationContext)
            JawabNamaManager.initialize(applicationContext)

            GharanaClubManager.refreshWeeklyPromptRotation(applicationContext)
            val utsav = UtsavCalendarManager.refreshTodayUtsav(applicationContext)
            val club = GharanaClubManager.clubs.value.firstOrNull { it.isJoined }
                ?: GharanaClubManager.clubs.value.firstOrNull()
            val challenge = PoeticChallengeManager.state.value.currentPrompt
            val jawabCount = JawabNamaManager.state.value.exchanges.size

            val (title, body) = buildLocalizedCommunityDigest(
                locale = AppLocaleManager.currentLocale.value,
                clubName = club?.name ?: "Kavya Gharana",
                weeklyPrompt = club?.weeklyPrompt ?: challenge.title,
                challengeTitle = challenge.title,
                utsavTitle = utsav.title,
                jawabCount = jawabCount
            )

            DailyNotificationManager.showCommunityNotification(
                context = applicationContext,
                title = title,
                body = body,
                routeTarget = "gharana"
            )
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "CommunityUpdateWorker failed: ${e.message}", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "CommunityUpdateWorker"
        const val INPUT_MANUAL_TRIGGER = "manual_community_trigger"

        fun buildLocalizedCommunityDigest(
            locale: UiLocale,
            clubName: String,
            weeklyPrompt: String,
            challengeTitle: String,
            utsavTitle: String,
            jawabCount: Int
        ): Pair<String, String> {
            return when (locale) {
                UiLocale.HINDI -> {
                    val title = "🏮 महफ़िल और समुदाय अपडेट • $clubName"
                    val body = "• इस सप्ताह का विषय: $weeklyPrompt\n" +
                        "• दैनिक प्रतियोगिता: $challengeTitle\n" +
                        "• उत्सव संग्रह: $utsavTitle ($jawabCount जवाब-नामा सक्रिय)"
                    title to body
                }
                UiLocale.ODIA -> {
                    val title = "🏮 ମେହଫିଲ୍ ଓ ସମ୍ପ୍ରଦାୟ ଅପଡେଟ୍ • $clubName"
                    val body = "• ସାପ୍ତାହିକ ବିଷୟ: $weeklyPrompt\n" +
                        "• ଦୈନିକ ପ୍ରତିଯୋଗିତା: $challengeTitle\n" +
                        "• ଉତ୍ସବ ସଂଗ୍ରହ: $utsavTitle ($jawabCount ଜବାବ-ନାମା ସକ୍ରିୟ)"
                    title to body
                }
                UiLocale.ENGLISH -> {
                    val title = "🏮 Community & Mehfil Digest • $clubName"
                    val body = "• Weekly Club Prompt: $weeklyPrompt\n" +
                        "• Daily Challenge: $challengeTitle\n" +
                        "• Utsav Spotlight: $utsavTitle ($jawabCount Jawab exchanges)"
                    title to body
                }
            }
        }
    }
}
