package com.example

import com.example.notification.CommunityUpdateWorker
import com.example.notification.DailyNotificationManager
import com.example.notification.ShayariFirebaseMessagingService
import com.example.ui.components.PoetrySwipeDirection
import com.example.ui.components.evaluateSwipeGestureRelease
import com.example.ui.components.resolvePoetrySwipeVisualState
import com.example.ui.theme.detectScriptCode
import com.example.util.UiLocale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeAndNotificationUnitTest {

    @Test
    fun swipeVisualStateTracksDirectionProgressAndClampedTilt() {
        val threshold = 100f
        val maxSwipe = 200f

        val resting = resolvePoetrySwipeVisualState(0f, threshold, maxSwipe)
        assertEquals(PoetrySwipeDirection.NONE, resting.direction)
        assertEquals(0f, resting.progress, 0.0001f)
        assertFalse(resting.thresholdReached)
        assertEquals(0f, resting.tiltDegrees, 0.0001f)

        val partialRight = resolvePoetrySwipeVisualState(50f, threshold, maxSwipe)
        assertEquals(PoetrySwipeDirection.LIKE_RIGHT, partialRight.direction)
        assertEquals(0.5f, partialRight.progress, 0.0001f)
        assertFalse(partialRight.thresholdReached)
        assertTrue(partialRight.tiltDegrees > 0f && partialRight.tiltDegrees < 2.4f)

        val pastRight = resolvePoetrySwipeVisualState(250f, threshold, maxSwipe)
        assertEquals(PoetrySwipeDirection.LIKE_RIGHT, pastRight.direction)
        assertEquals(1f, pastRight.progress, 0.0001f)
        assertTrue(pastRight.thresholdReached)
        assertEquals(2.4f, pastRight.tiltDegrees, 0.0001f)

        val pastLeft = resolvePoetrySwipeVisualState(-250f, threshold, maxSwipe)
        assertEquals(PoetrySwipeDirection.SAVE_LEFT, pastLeft.direction)
        assertEquals(1f, pastLeft.progress, 0.0001f)
        assertTrue(pastLeft.thresholdReached)
        assertEquals(-2.4f, pastLeft.tiltDegrees, 0.0001f)
    }

    @Test
    fun evaluateSwipeGestureReleaseRespectsThresholdForLikeAndSave() {
        val threshold = 96f
        assertEquals(PoetrySwipeDirection.NONE, evaluateSwipeGestureRelease(0f, threshold))
        assertEquals(PoetrySwipeDirection.NONE, evaluateSwipeGestureRelease(95.5f, threshold))
        assertEquals(PoetrySwipeDirection.NONE, evaluateSwipeGestureRelease(-95.5f, threshold))

        assertEquals(PoetrySwipeDirection.LIKE_RIGHT, evaluateSwipeGestureRelease(96f, threshold))
        assertEquals(PoetrySwipeDirection.LIKE_RIGHT, evaluateSwipeGestureRelease(140f, threshold))

        assertEquals(PoetrySwipeDirection.SAVE_LEFT, evaluateSwipeGestureRelease(-96f, threshold))
        assertEquals(PoetrySwipeDirection.SAVE_LEFT, evaluateSwipeGestureRelease(-140f, threshold))
    }

    @Test
    fun parseFcmPayloadActionRoutesCommunityAndDailyRemindersTrilingually() {
        val communityPayload = mapOf(
            ShayariFirebaseMessagingService.KEY_TYPE to ShayariFirebaseMessagingService.TYPE_COMMUNITY_UPDATE,
            ShayariFirebaseMessagingService.KEY_ROUTE_TARGET to "challenge",
            ShayariFirebaseMessagingService.KEY_TITLE_EN to "Community Challenge",
            ShayariFirebaseMessagingService.KEY_TITLE_HI to "समुदाय चुनौती",
            ShayariFirebaseMessagingService.KEY_TITLE_OR to "ସମ୍ପ୍ରଦାୟ ପ୍ରତିଯୋଗିତା",
            ShayariFirebaseMessagingService.KEY_TRANSLATION_EN to "New Radif prompt is live!",
            ShayariFirebaseMessagingService.KEY_TRANSLATION_HI to "नया रदीफ़ विषय शुरू हो गया है!",
            ShayariFirebaseMessagingService.KEY_TRANSLATION_OR to "ନୂଆ ରଦୀଫ୍ ବିଷୟ ଆରମ୍ଭ ହୋଇଛି!"
        )

        val hiCommunity = ShayariFirebaseMessagingService.parseFcmPayloadAction(
            data = communityPayload,
            notificationTitle = null,
            notificationBody = null,
            fallbackTitle = "Community",
            activeLocale = UiLocale.HINDI
        )
        assertEquals(ShayariFirebaseMessagingService.FcmPayloadKind.COMMUNITY_UPDATE, hiCommunity.kind)
        assertEquals("समुदाय चुनौती", hiCommunity.title)
        assertEquals("नया रदीफ़ विषय शुरू हो गया है!", hiCommunity.body)
        assertEquals("challenge", hiCommunity.routeTarget)
        assertEquals("shayari://community?target=challenge", hiCommunity.deepLinkUri)

        val orCommunity = ShayariFirebaseMessagingService.parseFcmPayloadAction(
            data = communityPayload,
            notificationTitle = null,
            notificationBody = null,
            fallbackTitle = "Community",
            activeLocale = UiLocale.ODIA
        )
        assertEquals("ସମ୍ପ୍ରଦାୟ ପ୍ରତିଯୋଗିତା", orCommunity.title)
        assertEquals("ନୂଆ ରଦୀଫ୍ ବିଷୟ ଆରମ୍ଭ ହୋଇଛି!", orCommunity.body)

        val reminderPayload = mapOf(
            ShayariFirebaseMessagingService.KEY_TYPE to ShayariFirebaseMessagingService.TYPE_DAILY_REMINDER,
            ShayariFirebaseMessagingService.KEY_SHAYARI_ID to "verse_42",
            ShayariFirebaseMessagingService.KEY_TITLE_EN to "Daily Poetry Moment",
            ShayariFirebaseMessagingService.KEY_BODY to "Read today's couplet to keep your streak alive."
        )

        val enReminder = ShayariFirebaseMessagingService.parseFcmPayloadAction(
            data = reminderPayload,
            notificationTitle = null,
            notificationBody = null,
            fallbackTitle = "Reminder",
            activeLocale = UiLocale.ENGLISH
        )
        assertEquals(ShayariFirebaseMessagingService.FcmPayloadKind.DAILY_REMINDER, enReminder.kind)
        assertEquals("verse_42", enReminder.shayariId)
        assertEquals("streak", enReminder.routeTarget)
        assertEquals("shayari://detail?id=verse_42", enReminder.deepLinkUri)
    }

    @Test
    fun communityUpdateWorkerBuildsLocalizedDigestAndChannelsAreDistinct() {
        val (enTitle, enBody) = CommunityUpdateWorker.buildLocalizedCommunityDigest(
            locale = UiLocale.ENGLISH,
            clubName = "Lucknow Ghazal Gharana",
            weeklyPrompt = "Monsoon Rain",
            challengeTitle = "Subah-e-Noor",
            utsavTitle = "Shab-e-Mehfil",
            jawabCount = 4
        )
        assertTrue(enTitle.contains("Lucknow Ghazal Gharana"))
        assertTrue(enBody.contains("Monsoon Rain"))
        assertTrue(enBody.contains("4 Jawab exchanges"))

        val (hiTitle, hiBody) = CommunityUpdateWorker.buildLocalizedCommunityDigest(
            locale = UiLocale.HINDI,
            clubName = "Lucknow Ghazal Gharana",
            weeklyPrompt = "सावन",
            challengeTitle = "नूर",
            utsavTitle = "शब-ए-महफ़िल",
            jawabCount = 2
        )
        assertEquals("hi", detectScriptCode(hiTitle))
        assertEquals("hi", detectScriptCode(hiBody))

        val (orTitle, orBody) = CommunityUpdateWorker.buildLocalizedCommunityDigest(
            locale = UiLocale.ODIA,
            clubName = "Utkala Kabita Sabha",
            weeklyPrompt = "ବର୍ଷା",
            challengeTitle = "ଶରତ",
            utsavTitle = "ଉତ୍ସବ",
            jawabCount = 3
        )
        assertEquals("or", detectScriptCode(orTitle))
        assertEquals("or", detectScriptCode(orBody))

        assertEquals("kavya_community_updates_channel", DailyNotificationManager.CHANNEL_COMMUNITY_ID)
        assertEquals("kavya_daily_reminders_channel", DailyNotificationManager.CHANNEL_REMINDERS_ID)
        assertEquals("kavya_community_updates", ShayariFirebaseMessagingService.TOPIC_COMMUNITY_UPDATES)
        assertEquals("kavya_daily_reminders", ShayariFirebaseMessagingService.TOPIC_DAILY_REMINDERS)

        // FCM/FIS remote sync runs only on real Android devices with validated internet connectivity
        assertTrue(ShayariFirebaseMessagingService.shouldSyncFcmWithServer(isEmulator = false, isRobolectric = false, hasValidatedNetwork = true))
        assertFalse(ShayariFirebaseMessagingService.shouldSyncFcmWithServer(isEmulator = false, isRobolectric = false, hasValidatedNetwork = false))
        assertFalse(ShayariFirebaseMessagingService.shouldSyncFcmWithServer(isEmulator = true, isRobolectric = false, hasValidatedNetwork = true))
        assertFalse(ShayariFirebaseMessagingService.shouldSyncFcmWithServer(isEmulator = false, isRobolectric = true, hasValidatedNetwork = true))

        // Personalized mood-scoped FCM topics & morning trending curation
        assertEquals("daily_mood_ishq", ShayariFirebaseMessagingService.resolveMoodTopic("Ishq!"))
        assertEquals("daily_mood_ishq", ShayariFirebaseMessagingService.resolveMoodTopic(""))
        assertEquals("daily_mood_sufi", ShayariFirebaseMessagingService.resolveMoodTopic("sufi"))

        val engagedList = listOf(
            com.example.data.model.Shayari(id = "e1", lines = "a", author = "Rumi", language = "en", emotion = "sufi", isLiked = true, likesCount = 50),
            com.example.data.model.Shayari(id = "e2", lines = "b", author = "Kabir", language = "hi", emotion = "sufi", isSaved = true, likesCount = 50),
            com.example.data.model.Shayari(id = "e3", lines = "c", author = "Ghalib", language = "hi", emotion = "ishq", isLiked = false, likesCount = 50)
        )
        assertEquals("sufi", com.example.sync.DailyTrendingBatchManager.resolvePreferredEmotion(engagedList))
        val favAuthors = com.example.sync.DailyTrendingBatchManager.resolveFavoriteAuthors(engagedList)
        assertTrue("rumi" in favAuthors && "kabir" in favAuthors)

        val baseScore = com.example.sync.DailyTrendingBatchManager.computeTrendingScore(
            shayari = engagedList[0],
            rotationSeed = "2026-12-26",
            activeLocale = UiLocale.ENGLISH
        )
        val personalizedScore = com.example.sync.DailyTrendingBatchManager.computeTrendingScore(
            shayari = engagedList[0],
            rotationSeed = "2026-12-26",
            activeLocale = UiLocale.ENGLISH,
            preferredEmotion = "sufi",
            favoriteAuthors = favAuthors
        )
        assertEquals(baseScore + 36, personalizedScore)

        assertEquals(
            "Morning Top Trending • Sufi",
            com.example.sync.DailyTrendingBatchManager.buildPersonalizedMorningTitle(
                locale = UiLocale.ENGLISH,
                baseTitle = "Morning Top Trending",
                matchedEmotionLabel = "Sufi"
            )
        )
        assertEquals(
            "Morning Top Trending",
            com.example.sync.DailyTrendingBatchManager.buildPersonalizedMorningTitle(
                locale = UiLocale.ENGLISH,
                baseTitle = "Morning Top Trending",
                matchedEmotionLabel = null
            )
        )
    }

    @Test
    fun adMobManagerResolvesProductionAndTestIdsAndCapsInterstitialFrequency() {
        assertEquals("ca-app-pub-4880243637225183~8845456827", com.example.ads.AdMobManager.APP_ID)
        assertEquals("ca-app-pub-4880243637225183/2356459074", com.example.ads.AdMobManager.PRODUCTION_BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-4880243637225183/5518129837", com.example.ads.AdMobManager.PRODUCTION_INTERSTITIAL_AD_UNIT_ID)

        // Debug/emulator mode always resolves Google's official test ad unit IDs
        assertEquals(
            com.example.ads.AdMobManager.TEST_BANNER_AD_UNIT_ID,
            com.example.ads.AdMobManager.resolveBannerAdUnitId(useTestAds = true)
        )
        assertEquals(
            com.example.ads.AdMobManager.TEST_INTERSTITIAL_AD_UNIT_ID,
            com.example.ads.AdMobManager.resolveInterstitialAdUnitId(useTestAds = true)
        )

        // Release mode resolves the user's live production AdMob unit IDs
        assertEquals(
            "ca-app-pub-4880243637225183/2356459074",
            com.example.ads.AdMobManager.resolveBannerAdUnitId(useTestAds = false)
        )
        assertEquals(
            "ca-app-pub-4880243637225183/5518129837",
            com.example.ads.AdMobManager.resolveInterstitialAdUnitId(useTestAds = false)
        )

        // Interstitial frequency & 3-minute cooldown gating
        val startMs = 1_000_000L
        assertFalse(com.example.ads.AdMobManager.shouldShowInterstitial(0, 0L, startMs))
        assertFalse(com.example.ads.AdMobManager.shouldShowInterstitial(1, 0L, startMs))
        assertFalse(com.example.ads.AdMobManager.shouldShowInterstitial(3, 0L, startMs))
        assertTrue(com.example.ads.AdMobManager.shouldShowInterstitial(4, 0L, startMs))

        // Blocked inside 3-minute cooldown even on 8th interaction
        assertFalse(com.example.ads.AdMobManager.shouldShowInterstitial(8, startMs, startMs + 60_000L))
        // Allowed once 3-minute cooldown has elapsed
        assertTrue(com.example.ads.AdMobManager.shouldShowInterstitial(8, startMs, startMs + 180_000L))

        // Native WebView-backed AdMob SDK runs on real Android devices and stays disabled on virtualized emulators/Robolectric
        assertTrue(com.example.ads.AdMobManager.shouldUseNativeAdsSdk(isEmulator = false, isRobolectric = false))
        assertFalse(com.example.ads.AdMobManager.shouldUseNativeAdsSdk(isEmulator = true, isRobolectric = false))
        assertFalse(com.example.ads.AdMobManager.shouldUseNativeAdsSdk(isEmulator = false, isRobolectric = true))
    }

    @Test
    fun twoStageSwipeSpringStateAndVelocityReleaseActions() {
        val primary = 84f
        val deep = 164f
        val max = 216f

        val idle = com.example.ui.components.resolvePoetrySwipeSpringState(0f, primary, deep, max)
        assertEquals(com.example.ui.components.PoetrySwipeStage.IDLE, idle.stage)
        assertEquals(1f, idle.dragScale, 0.0001f)

        val preview = com.example.ui.components.resolvePoetrySwipeSpringState(42f, primary, deep, max)
        assertEquals(com.example.ui.components.PoetrySwipeStage.PREVIEW, preview.stage)
        assertEquals(0.5f, preview.progress, 0.0001f)
        assertEquals(0f, preview.deepProgress, 0.0001f)

        val primaryRight = com.example.ui.components.resolvePoetrySwipeSpringState(100f, primary, deep, max)
        assertEquals(com.example.ui.components.PoetrySwipeStage.PRIMARY_READY, primaryRight.stage)
        assertEquals(1f, primaryRight.progress, 0.0001f)
        assertTrue(primaryRight.deepProgress > 0f && primaryRight.deepProgress < 1f)

        val deepLeft = com.example.ui.components.resolvePoetrySwipeSpringState(-180f, primary, deep, max)
        assertEquals(com.example.ui.components.PoetrySwipeStage.DEEP_READY, deepLeft.stage)
        assertEquals(1f, deepLeft.deepProgress, 0.0001f)
        assertTrue(deepLeft.dragScale < 0.98f)

        // Release evaluation: Primary, Deep, and Velocity-based quick flicks
        assertEquals(
            com.example.ui.components.PoetrySwipeAction.NONE,
            com.example.ui.components.evaluateSwipeReleaseAction(20f, 100f, primary, deep)
        )
        assertEquals(
            com.example.ui.components.PoetrySwipeAction.LIKE,
            com.example.ui.components.evaluateSwipeReleaseAction(95f, 0f, primary, deep)
        )
        assertEquals(
            com.example.ui.components.PoetrySwipeAction.LIKE,
            com.example.ui.components.evaluateSwipeReleaseAction(40f, 1100f, primary, deep)
        )
        assertEquals(
            com.example.ui.components.PoetrySwipeAction.SHARE,
            com.example.ui.components.evaluateSwipeReleaseAction(175f, 0f, primary, deep)
        )
        assertEquals(
            com.example.ui.components.PoetrySwipeAction.SAVE,
            com.example.ui.components.evaluateSwipeReleaseAction(-95f, 0f, primary, deep)
        )
        assertEquals(
            com.example.ui.components.PoetrySwipeAction.SAVE,
            com.example.ui.components.evaluateSwipeReleaseAction(-40f, -1100f, primary, deep)
        )
        assertEquals(
            com.example.ui.components.PoetrySwipeAction.DISMISS,
            com.example.ui.components.evaluateSwipeReleaseAction(-175f, 0f, primary, deep)
        )
    }

    @Test
    fun clickSpringSpecAndOfflineFavoritesFilteringAndNavigationRoutes() {
        val standardClick = com.example.ui.components.resolvePoetryCardClickSpringSpec(isDailyPick = false)
        val dailyClick = com.example.ui.components.resolvePoetryCardClickSpringSpec(isDailyPick = true)
        assertTrue(standardClick.clickPressScale in 0.95f..0.99f)
        assertEquals(1.0f, standardClick.reboundScale, 0.0001f)
        assertTrue(standardClick.clickElevationLiftDp > 0f)
        assertTrue(dailyClick.clickElevationLiftDp > standardClick.clickElevationLiftDp)

        assertEquals(
            com.example.ui.navigation.KavyaNavDestination.LIBRARY,
            com.example.ui.navigation.KavyaNavDestination.fromRoute("library")
        )
        assertEquals(
            com.example.ui.navigation.KavyaNavDestination.LIBRARY,
            com.example.ui.navigation.KavyaNavDestination.fromRoute("favorites")
        )
        assertEquals(
            com.example.ui.navigation.KavyaNavDestination.LIBRARY,
            com.example.ui.navigation.KavyaNavDestination.fromRoute("vault")
        )
        assertEquals(
            com.example.ui.navigation.KavyaNavDestination.FEED,
            com.example.ui.navigation.KavyaNavDestination.fromRoute(null)
        )
        assertEquals(5, com.example.ui.navigation.KavyaNavDestination.entries.size)

        val sampleItems = listOf(
            com.example.data.model.Shayari(
                id = "fav_1",
                lines = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले",
                author = "Mirza Ghalib",
                language = "hi",
                emotion = "ishq",
                isSaved = true,
                isLiked = false,
                isDownloaded = true,
                likesCount = 120
            ),
            com.example.data.model.Shayari(
                id = "fav_2",
                lines = "The woods are lovely, dark and deep",
                author = "Robert Frost",
                language = "en",
                emotion = "peace",
                isSaved = false,
                isLiked = true,
                isDownloaded = false,
                likesCount = 95
            ),
            com.example.data.model.Shayari(
                id = "plain_3",
                lines = "Unbookmarked verse",
                author = "Unknown",
                language = "en",
                emotion = "hope",
                isSaved = false,
                isLiked = false,
                isDownloaded = true,
                likesCount = 10
            )
        )

        val allFavs = com.example.ui.screens.filterFavoriteShayaris(
            allShayaris = sampleItems,
            filterMode = com.example.ui.screens.FavoritesFilterMode.ALL_FAVORITES,
            language = com.example.data.model.Language.ALL,
            query = ""
        )
        assertEquals(listOf("fav_1", "fav_2"), allFavs.map { it.id })

        val bookmarkedOnly = com.example.ui.screens.filterFavoriteShayaris(
            allShayaris = sampleItems,
            filterMode = com.example.ui.screens.FavoritesFilterMode.BOOKMARKED,
            language = com.example.data.model.Language.ALL,
            query = ""
        )
        assertEquals(listOf("fav_1"), bookmarkedOnly.map { it.id })

        val offlineOnly = com.example.ui.screens.filterFavoriteShayaris(
            allShayaris = sampleItems,
            filterMode = com.example.ui.screens.FavoritesFilterMode.OFFLINE_READY,
            language = com.example.data.model.Language.ALL,
            query = "Ghalib"
        )
        assertEquals(listOf("fav_1"), offlineOnly.map { it.id })

        // Custom bookmark folders / collections CRUD + JSON round-trip + filtering
        val created = com.example.data.local.FavoriteCollectionsManager.addCollectionToList(
            current = emptyList(),
            name = "Late Night",
            idProvider = { "col_1" }
        )
        assertEquals(1, created.size)
        // Case-insensitive dedupe
        val deduped = com.example.data.local.FavoriteCollectionsManager.addCollectionToList(
            current = created,
            name = "late night",
            idProvider = { "col_2" }
        )
        assertEquals(1, deduped.size)

        val withPoem = com.example.data.local.FavoriteCollectionsManager.togglePoemInCollectionList(
            current = created,
            collectionId = "col_1",
            shayariId = "fav_2"
        )
        assertTrue("fav_2" in withPoem.first().shayariIds)

        val folderFiltered = com.example.ui.screens.filterFavoriteShayaris(
            allShayaris = sampleItems,
            filterMode = com.example.ui.screens.FavoritesFilterMode.ALL_FAVORITES,
            language = com.example.data.model.Language.ALL,
            query = "",
            activeCollection = withPoem.first()
        )
        assertEquals(listOf("fav_2"), folderFiltered.map { it.id })

        val removedPoem = com.example.data.local.FavoriteCollectionsManager.togglePoemInCollectionList(
            current = withPoem,
            collectionId = "col_1",
            shayariId = "fav_2"
        )
        assertTrue(removedPoem.first().shayariIds.isEmpty())

        // Reader Mode initial page index resolution
        assertEquals(0, com.example.ui.components.resolveReaderPageIndex(null, sampleItems))
        assertEquals(1, com.example.ui.components.resolveReaderPageIndex("fav_2", sampleItems))
        assertEquals(0, com.example.ui.components.resolveReaderPageIndex("missing_id", sampleItems))
        assertEquals(0, com.example.ui.components.resolveReaderPageIndex("fav_1", emptyList()))
    }
}
