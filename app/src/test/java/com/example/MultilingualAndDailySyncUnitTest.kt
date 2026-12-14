package com.example

import com.example.data.local.ContentTranslationEntity
import com.example.data.local.ShayariEntity
import com.example.data.local.ShayariWithTranslations
import com.example.data.model.AuthorDirectory
import com.example.data.model.Emotion
import com.example.data.model.Language
import com.example.data.model.PoemCategory
import com.example.data.model.PoetryStyle
import com.example.data.model.SearchScope
import com.example.data.model.Shayari
import com.example.notification.ShayariFirebaseMessagingService
import com.example.sync.DailyTrendingBatchState
import com.example.ui.components.CardAspectRatio
import com.example.ui.components.CardFontChoice
import com.example.ui.components.CardFontScale
import com.example.ui.components.isLazyItemVisible
import com.example.ui.components.resolveAdaptedShayariText
import com.example.ui.components.resolveCardExportVerseLines
import com.example.ui.components.resolveDefaultCardFontChoice
import com.example.ui.components.resolvePoetryCardHoverMetrics
import com.example.ui.components.resolvePoetryCardStaggeredEntrySpec
import com.example.ui.components.resolveStaggeredEntryTransform
import com.example.ui.components.resolveVerifiedBadgeAnimatedValues
import com.example.ui.components.resolveVerifiedBadgePulseSpec
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.NotoSansOriyaFontFamily
import com.example.ui.theme.NotoSerifDevanagariFontFamily
import com.example.ui.theme.NotoSerifOriyaFontFamily
import com.example.ui.theme.detectScriptCode
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier
import com.example.ui.theme.resolveScriptTextDirection
import com.example.util.UiLocale
import com.example.util.resolveLayoutDirectionForCode
import com.example.widget.ShayariDailyWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultilingualAndDailySyncUnitTest {

    @Test
    fun uiLocaleMappingAndFcmTopics() {
        assertEquals(UiLocale.ENGLISH, UiLocale.fromCode("en"))
        assertEquals(UiLocale.HINDI, UiLocale.fromCode("hi"))
        assertEquals(UiLocale.HINDI, UiLocale.fromCode("hindi"))
        assertEquals(UiLocale.ODIA, UiLocale.fromCode("or"))
        assertEquals(UiLocale.ODIA, UiLocale.fromCode("odia"))
        assertEquals(UiLocale.ENGLISH, UiLocale.fromCode("unknown"))

        assertEquals("daily_trending_en", UiLocale.ENGLISH.fcmTopicName)
        assertEquals("daily_trending_hi", UiLocale.HINDI.fcmTopicName)
        assertEquals("daily_trending_or", UiLocale.ODIA.fcmTopicName)
    }

    @Test
    fun detectScriptIdentifiesDevanagariOdiaAndLatin() {
        assertEquals("hi", detectScriptCode("हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले", "english"))
        assertEquals("or", detectScriptCode("ସୁପ୍ରଭାତ ଓଡ଼ିଆ କବିତା ସଂଗ୍ରହ", "english"))
        assertEquals("en", detectScriptCode("Thousands of desires, each worth dying for", "english"))
        assertEquals("hi", detectScriptCode("Hazaaron khwahishein aisi", "hindi"))
        assertEquals("or", detectScriptCode("Kabisurya chhanda", "odia"))
    }

    @Test
    fun resolveScriptFontsAndSafeLineHeights() {
        assertEquals(NotoSerifDevanagariFontFamily, resolveScriptFontFamily("hi", "serif"))
        assertEquals(NotoSansDevanagariFontFamily, resolveScriptFontFamily("hi", "sans"))
        assertEquals(NotoSerifOriyaFontFamily, resolveScriptFontFamily("or", "serif"))
        assertEquals(NotoSansOriyaFontFamily, resolveScriptFontFamily("or", "sans"))

        assertTrue(resolveScriptLineHeightMultiplier("hi", 1.3f) >= 1.58f)
        assertTrue(resolveScriptLineHeightMultiplier("or", 1.3f) >= 1.66f)
        assertTrue(resolveScriptLineHeightMultiplier("en", 1.4f) >= 1.4f)
    }

    @Test
    fun resolveAdaptedShayariTextRespectsLocaleCacheAndAutoAdapt() {
        val sample = Shayari(
            id = "test_verse_1",
            lines = "हज़ारों ख़्वाहिशें ऐसी",
            author = "Mirza Ghalib",
            language = "hindi",
            emotion = "ishq",
            translationEnglish = "Thousands of such desires",
            translationHindi = "हज़ारों ख़्वाहिशें ऐसी",
            translationOdia = "ହଜାର ହଜାର ଇଚ୍ଛା ଏପରି"
        )

        // When autoAdapt is false, always keep original lines
        assertEquals(
            "हज़ारों ख़्वाहिशें ऐसी",
            resolveAdaptedShayariText(sample, UiLocale.ODIA, autoAdapt = false)
        )

        // When switching to English or Odia, use embedded translation
        assertEquals(
            "Thousands of such desires",
            resolveAdaptedShayariText(sample, UiLocale.ENGLISH, autoAdapt = true)
        )
        assertEquals(
            "ହଜାର ହଜାର ଇଚ୍ଛା ଏପରି",
            resolveAdaptedShayariText(sample, UiLocale.ODIA, autoAdapt = true)
        )

        // Room cached translation overrides embedded fallback
        val cached = listOf(
            ContentTranslationEntity(
                shayariId = "test_verse_1",
                languageCode = "or",
                primaryLanguage = "hindi",
                category = "love",
                title = "Mirza Ghalib",
                body = "ଓଡ଼ିଆ କ୍ୟାଚ୍ ଅନୁବାଦ",
                script = "Orya",
                isMachineTranslated = true
            )
        )
        assertEquals(
            "ଓଡ଼ିଆ କ୍ୟାଚ୍ ଅନୁବାଦ",
            resolveAdaptedShayariText(sample, UiLocale.ODIA, autoAdapt = true, cachedTranslations = cached)
        )
    }

    @Test
    fun dailyTrendingBatchStateFormatsDeliveryTime() {
        assertEquals("8:00 AM", DailyTrendingBatchState(deliveryHour = 8, deliveryMinute = 0).formattedDeliveryTime)
        assertEquals("6:30 AM", DailyTrendingBatchState(deliveryHour = 6, deliveryMinute = 30).formattedDeliveryTime)
        assertEquals("12:00 PM", DailyTrendingBatchState(deliveryHour = 12, deliveryMinute = 0).formattedDeliveryTime)
        assertEquals("12:15 AM", DailyTrendingBatchState(deliveryHour = 0, deliveryMinute = 15).formattedDeliveryTime)
    }

    @Test
    fun dailyMorningNotificationDedupePreventsDoubleSend() {
        val today = "2026-12-09"
        val yesterday = "2026-12-08"

        // First notification on a new day should dispatch
        assertTrue(
            com.example.sync.DailyTrendingBatchManager.shouldDispatchDailyNotification(
                lastNotifiedDate = yesterday,
                todayDate = today,
                bypassDedupe = false
            )
        )
        // Second automatic trigger on the same day should be skipped
        assertEquals(
            false,
            com.example.sync.DailyTrendingBatchManager.shouldDispatchDailyNotification(
                lastNotifiedDate = today,
                todayDate = today,
                bypassDedupe = false
            )
        )
        // Explicit manual test push always bypasses dedupe
        assertTrue(
            com.example.sync.DailyTrendingBatchManager.shouldDispatchDailyNotification(
                lastNotifiedDate = today,
                todayDate = today,
                bypassDedupe = true
            )
        )
    }

    @Test
    fun shayariDomainTrilingualHelpersAndCoverage() {
        val verse = Shayari(
            id = "trilingual_1",
            lines = "हज़ारों ख़्वाहिशें ऐसी",
            author = "Mirza Ghalib",
            language = "hindi",
            emotion = "ishq",
            translationEnglish = "A thousand such desires",
            translationHindi = "हज़ारों ख़्वाहिशें ऐसी",
            translationOdia = ""
        )

        assertEquals("hi", verse.primaryLanguageCode())
        assertEquals(false, verse.hasCompleteTrilingualCoverage())
        assertEquals("A thousand such desires", verse.localizedLines("en"))
        assertEquals("हज़ारों ख़्वाहिशें ऐसी", verse.localizedLines("hindi"))

        val cached = mapOf("or" to "ହଜାର ହଜାର ଇଚ୍ଛା ଏପରି")
        assertTrue(verse.hasCompleteTrilingualCoverage(cached))
        assertEquals("ହଜାର ହଜାର ଇଚ୍ଛା ଏପରି", verse.localizedLines("odia", cached))
        assertEquals(setOf("hi", "en", "or"), verse.availableLanguageCodes(cached))

        val texts = verse.toLocalizedShayariTexts(cached)
        assertEquals(3, texts.size)
        assertTrue(texts.first { it.languageCode == "hi" }.isOriginal)
        assertEquals("Orya", texts.first { it.languageCode == "or" }.script)
    }

    @Test
    fun shayariWithTranslationsRelationalAggregateResolvesLocalizedBody() {
        val base = Shayari(
            id = "rel_1",
            lines = "Original English verse",
            author = "Tagore",
            language = "english",
            emotion = "sufi",
            translationEnglish = "Original English verse"
        )
        val aggregate = ShayariWithTranslations(
            shayari = ShayariEntity.fromDomain(base),
            translations = listOf(
                ContentTranslationEntity(
                    shayariId = "rel_1",
                    languageCode = "hi",
                    primaryLanguage = "english",
                    category = "mystic",
                    title = "Tagore",
                    body = "हिंदी अनुवाद",
                    script = "Deva"
                ),
                ContentTranslationEntity(
                    shayariId = "rel_1",
                    languageCode = "or",
                    primaryLanguage = "english",
                    category = "mystic",
                    title = "Tagore",
                    body = "ଓଡ଼ିଆ ଅନୁବାଦ",
                    script = "Orya"
                )
            )
        )

        assertEquals("Original English verse", aggregate.localizedBody("en"))
        assertEquals("हिंदी अनुवाद", aggregate.localizedBody("hi"))
        assertEquals("ଓଡ଼ିଆ ଅନୁବାଦ", aggregate.localizedBody("or"))
        val (domain, map) = aggregate.toDomainWithTranslationMap()
        assertEquals("rel_1", domain.id)
        assertEquals(setOf("hi", "or"), map.keys)
    }

    @Test
    fun enumsReturnDistinctLocalizedLabelsAcrossEnglishHindiAndOdia() {
        assertEquals("All", Language.ALL.getLocalizedName(UiLocale.ENGLISH))
        assertEquals("सभी", Language.ALL.getLocalizedName(UiLocale.HINDI))
        assertEquals("ସମସ୍ତ", Language.ALL.getLocalizedName(UiLocale.ODIA))

        assertEquals("Poet Name", SearchScope.POET.getDisplayName(UiLocale.ENGLISH))
        assertEquals("शायर का नाम", SearchScope.POET.getDisplayName(UiLocale.HINDI))
        assertEquals("କବିଙ୍କ ନାମ", SearchScope.POET.getDisplayName(UiLocale.ODIA))
        assertTrue(SearchScope.ALL.getHint(UiLocale.ODIA).contains("ଖୋଜନ୍ତୁ"))

        assertEquals("Love", Emotion.ISHQ.getLocalizedName(UiLocale.ENGLISH))
        assertEquals("इश्क़", Emotion.ISHQ.getLocalizedName(UiLocale.HINDI))
        assertEquals("ପ୍ରେମ", Emotion.ISHQ.getLocalizedName(UiLocale.ODIA))

        assertEquals("Nature", PoemCategory.NATURE.getLocalizedName(UiLocale.ENGLISH))
        assertEquals("ପ୍ରକୃତି", PoemCategory.NATURE.getLocalizedName(UiLocale.ODIA))
        assertEquals("ग़ज़ल", PoetryStyle.GHAZAL.getLocalizedName(UiLocale.HINDI))
        assertEquals("ଗଜଲ", PoetryStyle.GHAZAL.getLocalizedName(UiLocale.ODIA))
    }

    @Test
    fun poetryCardHoverMetricsTransitionScaleAndElevationSmoothly() {
        val resting = resolvePoetryCardHoverMetrics(isHoveredOrFocused = false, isPressed = false, isDailyPick = false)
        val hovered = resolvePoetryCardHoverMetrics(isHoveredOrFocused = true, isPressed = false, isDailyPick = false)
        val pressed = resolvePoetryCardHoverMetrics(isHoveredOrFocused = true, isPressed = true, isDailyPick = false)
        val dailyHovered = resolvePoetryCardHoverMetrics(isHoveredOrFocused = true, isPressed = false, isDailyPick = true)

        assertEquals(1.0f, resting.targetScale)
        assertEquals(2f, resting.targetElevationDp)
        assertTrue(hovered.targetScale > resting.targetScale)
        assertTrue(hovered.targetElevationDp > resting.targetElevationDp)
        assertTrue(pressed.targetScale > resting.targetScale && pressed.targetScale < hovered.targetScale)
        assertTrue(dailyHovered.targetElevationDp > hovered.targetElevationDp)
    }

    @Test
    fun widgetStreakAndFeaturedShayariPickerHelpers() {
        assertEquals("🔥 7-Day Streak", ShayariDailyWidgetProvider.formatWidgetStreakLabel(7, UiLocale.ENGLISH))
        assertEquals("🔥 7 दिन की लड़ी", ShayariDailyWidgetProvider.formatWidgetStreakLabel(7, UiLocale.HINDI))
        assertEquals("🔥 7 ଦିନର ଧାରା", ShayariDailyWidgetProvider.formatWidgetStreakLabel(7, UiLocale.ODIA))

        assertEquals("☀️ Featured Pick #2/5", ShayariDailyWidgetProvider.formatWidgetPickerCounter(2, 5, UiLocale.ENGLISH))
        assertEquals("☀️ आज का शेर #2/5", ShayariDailyWidgetProvider.formatWidgetPickerCounter(2, 5, UiLocale.HINDI))
        assertEquals("☀️ ଆଜିର କବିତା #2/5", ShayariDailyWidgetProvider.formatWidgetPickerCounter(2, 5, UiLocale.ODIA))

        val pos0 = ShayariDailyWidgetProvider.resolvePickerPosition(totalCount = 5, dateKey = "20261209", offset = 0)
        val posNext = ShayariDailyWidgetProvider.resolvePickerPosition(totalCount = 5, dateKey = "20261209", offset = 1)
        val posPrev = ShayariDailyWidgetProvider.resolvePickerPosition(totalCount = 5, dateKey = "20261209", offset = -1)
        assertTrue(pos0 in 1..5)
        assertTrue(posNext in 1..5 && posNext != pos0)
        assertTrue(posPrev in 1..5 && posPrev != pos0)
    }

    @Test
    fun poetryCardStaggeredEntrySpecsAndSpringTransforms() {
        val spec0 = resolvePoetryCardStaggeredEntrySpec(index = 0)
        val spec2 = resolvePoetryCardStaggeredEntrySpec(index = 2)
        val spec20 = resolvePoetryCardStaggeredEntrySpec(index = 20)

        assertEquals(0L, spec0.staggerDelayMs)
        assertEquals(90L, spec2.staggerDelayMs)
        assertTrue(spec20.staggerDelayMs <= 270L)

        val (startAlpha, startY, startScale) = resolveStaggeredEntryTransform(0f, spec0)
        assertEquals(0f, startAlpha)
        assertEquals(28f, startY)
        assertEquals(0.94f, startScale)

        val (endAlpha, endY, endScale) = resolveStaggeredEntryTransform(1f, spec0)
        assertEquals(1f, endAlpha)
        assertEquals(0f, endY)
        assertEquals(1f, endScale)

        val (overshootAlpha, overshootY, overshootScale) = resolveStaggeredEntryTransform(1.06f, spec0)
        assertEquals(1f, overshootAlpha)
        assertTrue(overshootY < 0f)
        assertTrue(overshootScale > 1f)
    }

    @Test
    fun poetryCardCustomTypographyAndExportHelpers() {
        assertEquals(
            CardFontChoice.NOTO_SERIF_HINDI,
            resolveDefaultCardFontChoice("हज़ारों ख़्वाहिशें ऐसी", "hindi", preferSans = false)
        )
        assertEquals(
            CardFontChoice.NOTO_SANS_HINDI,
            resolveDefaultCardFontChoice("हज़ारों ख़्वाहिशें ऐसी", "hindi", preferSans = true)
        )
        assertEquals(
            CardFontChoice.NOTO_SERIF_ODIA,
            resolveDefaultCardFontChoice("ହଜାର ହଜାର ଇଚ୍ଛା ଏପରି", "odia", preferSans = false)
        )
        assertEquals(
            CardFontChoice.NOTO_SANS_ODIA,
            resolveDefaultCardFontChoice("ହଜାର ହଜାର ଇଚ୍ଛା ଏପରି", "odia", preferSans = true)
        )
        assertEquals(
            CardFontChoice.PLAYFAIR_SERIF,
            resolveDefaultCardFontChoice("Thousands of such desires", "english", preferSans = false)
        )
        assertEquals(
            CardFontChoice.JAKARTA_SANS,
            resolveDefaultCardFontChoice("Thousands of such desires", "english", preferSans = true)
        )

        val sample = Shayari(
            id = "export_card_1",
            lines = "हज़ारों ख़्वाहिशें ऐसी",
            author = "Mirza Ghalib",
            language = "hindi",
            emotion = "ishq",
            translationEnglish = "Thousands of such desires",
            translationHindi = "हज़ारों ख़्वाहिशें ऐसी",
            translationOdia = "ହଜାର ହଜାର ଇଚ୍ଛା ଏପରି"
        )
        assertEquals("हज़ारों ख़्वाहिशें ऐसी", resolveCardExportVerseLines(sample, "orig"))
        assertEquals("Thousands of such desires", resolveCardExportVerseLines(sample, "en"))
        assertEquals("हज़ारों ख़्वाहिशें ऐसी", resolveCardExportVerseLines(sample, "hi"))
        assertEquals("ହଜାର ହଜାର ଇଚ୍ଛା ଏପରି", resolveCardExportVerseLines(sample, "or"))

        assertEquals(1080, CardAspectRatio.SQUARE.exportWidthPx)
        assertEquals(1080, CardAspectRatio.SQUARE.exportHeightPx)
        assertEquals(1080, CardAspectRatio.STORY.exportWidthPx)
        assertEquals(1920, CardAspectRatio.STORY.exportHeightPx)
        assertEquals(1080, CardAspectRatio.PORTRAIT.exportWidthPx)
        assertEquals(1350, CardAspectRatio.PORTRAIT.exportHeightPx)
        assertTrue(CardFontScale.GRAND.scaleFactor > CardFontScale.CLASSIC.scaleFactor)
    }

    @Test
    fun verifiedAuthorProfilesStatsAndTrilingualLocalization() {
        val ghalib = AuthorDirectory.resolveAuthorProfile("Mirza Ghalib")
        val kabisurya = AuthorDirectory.resolveAuthorProfile("Kabisurya Pratibha")
        val tagore = AuthorDirectory.resolveAuthorProfile("Kabiguru Rabindranath Tagore")

        assertTrue(ghalib.isVerified)
        assertTrue(kabisurya.isVerified)
        assertTrue(tagore.isVerified)

        // Trilingual names & verification titles across Hindi, Odia, and English
        assertEquals("Mirza Ghalib", ghalib.localizedDisplayName(UiLocale.ENGLISH))
        assertEquals("मिर्ज़ा ग़ालिब", ghalib.localizedDisplayName(UiLocale.HINDI))
        assertEquals("ମିର୍ଜା ଗାଲିବ", ghalib.localizedDisplayName(UiLocale.ODIA))

        assertEquals("କବିସୂର୍ଯ୍ୟ ବଳଦେବ ରଥ", kabisurya.localizedDisplayName(UiLocale.ODIA))
        assertEquals("सत्यापित महान शायर", ghalib.localizedVerificationTitle(UiLocale.HINDI))
        assertEquals("ସତ୍ୟାପିତ ବିଶିଷ୍ଟ କବି", kabisurya.localizedVerificationTitle(UiLocale.ODIA))

        val feedVerses = listOf(
            Shayari(
                id = "ghalib_1",
                lines = "हज़ारों ख़्वाहिशें ऐसी",
                author = "Mirza Ghalib",
                penName = "Ghalib",
                language = "hindi",
                emotion = "ishq",
                likesCount = 342
            ),
            Shayari(
                id = "ghalib_2",
                lines = "On beauty and longing",
                author = "Mirza Ghalib",
                penName = "Ghalib",
                language = "english",
                emotion = "sufi",
                likesCount = 158
            ),
            Shayari(
                id = "kabisurya_1",
                lines = "ତୁମ ଆଖିର ଗଭୀର ନୀରବତା",
                author = "Kabisurya Pratibha",
                penName = "କବିସୂର୍ଯ୍ୟ",
                language = "odia",
                emotion = "ishq",
                likesCount = 378
            )
        )

        val unfollowedStats = AuthorDirectory.computeAuthorStats(ghalib, feedVerses, emptySet())
        val followedStats = AuthorDirectory.computeAuthorStats(ghalib, feedVerses, setOf(ghalib.id))

        assertEquals(2, unfollowedStats.liveFeedVerseCount)
        assertEquals(
            unfollowedStats.hindiPublishedCount + unfollowedStats.odiaPublishedCount + unfollowedStats.englishPublishedCount,
            unfollowedStats.totalPublishedShayaris
        )
        assertEquals(
            unfollowedStats.hindiFollowers + unfollowedStats.odiaFollowers + unfollowedStats.englishFollowers,
            unfollowedStats.totalFollowers
        )
        assertEquals(unfollowedStats.totalFollowers + 1, followedStats.totalFollowers)
        assertEquals(false, unfollowedStats.isFollowedByUser)
        assertEquals(true, followedStats.isFollowedByUser)

        assertEquals("148.2K", AuthorDirectory.formatCompactCount(148200))
        assertEquals("1.5M", AuthorDirectory.formatCompactCount(1_500_000))
        assertEquals("890", AuthorDirectory.formatCompactCount(890))
    }

    @Test
    fun verifiedBadgeScrollScaleAndPulseMotionHelpers() {
        val heroSpec = resolveVerifiedBadgePulseSpec(isHeroBadge = true)
        val compactSpec = resolveVerifiedBadgePulseSpec(isHeroBadge = false)

        assertTrue(heroSpec.entryStartScale < heroSpec.restingScale)
        assertTrue(heroSpec.restingScale < heroSpec.pulsePeakScale)
        assertTrue(heroSpec.haloMinAlpha < heroSpec.haloMaxAlpha)
        assertTrue(heroSpec.pulsePeakScale > compactSpec.pulsePeakScale)

        // Off-screen: resting at entry start scale with no halo glow
        val offScreen = resolveVerifiedBadgeAnimatedValues(
            entryProgress = 0f,
            pulseFraction = 0.7f,
            spec = heroSpec
        )
        assertEquals(heroSpec.entryStartScale, offScreen.scale, 0.0001f)
        assertEquals(0f, offScreen.haloAlpha, 0.0001f)
        assertEquals(1f, offScreen.haloRingScale, 0.0001f)

        // Just scrolled into view at pulse trough
        val settledBase = resolveVerifiedBadgeAnimatedValues(
            entryProgress = 1f,
            pulseFraction = 0f,
            spec = heroSpec
        )
        assertEquals(heroSpec.restingScale, settledBase.scale, 0.0001f)
        assertEquals(heroSpec.haloMinAlpha, settledBase.haloAlpha, 0.0001f)
        assertEquals(1f, settledBase.haloRingScale, 0.0001f)

        // Scrolled into view at pulse peak
        val pulsePeak = resolveVerifiedBadgeAnimatedValues(
            entryProgress = 1f,
            pulseFraction = 1f,
            spec = heroSpec
        )
        assertEquals(heroSpec.pulsePeakScale, pulsePeak.scale, 0.0001f)
        assertEquals(heroSpec.haloMaxAlpha, pulsePeak.haloAlpha, 0.0001f)
        assertEquals(heroSpec.haloRingExpansionScale, pulsePeak.haloRingScale, 0.0001f)

        // Viewport visibility lookup by LazyColumn/LazyRow item key
        val visibleKeys = setOf<Any>("author_hero_card", "mirza_ghalib")
        assertTrue(isLazyItemVisible(visibleKeys, "author_hero_card"))
        assertTrue(isLazyItemVisible(visibleKeys, "mirza_ghalib"))
        assertEquals(false, isLazyItemVisible(visibleKeys, "related_verified_poets"))
    }

    @Test
    fun backendCronFcmPayloadResolvesEnglishHindiAndOdiaScripts() {
        val payload = mapOf(
            ShayariFirebaseMessagingService.KEY_TITLE_EN to "🌅 Top Trending Shayari Today",
            ShayariFirebaseMessagingService.KEY_TITLE_HI to "🌅 आज का टॉप ट्रेंडिंग शेर",
            ShayariFirebaseMessagingService.KEY_TITLE_OR to "🌅 ଆଜିର ଶ୍ରେଷ୍ଠ ଟ୍ରେଣ୍ଡିଂ ଶାୟରୀ",
            ShayariFirebaseMessagingService.KEY_TRANSLATION_EN to "A thousand desires, each worth dying for",
            ShayariFirebaseMessagingService.KEY_TRANSLATION_HI to "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले",
            ShayariFirebaseMessagingService.KEY_TRANSLATION_OR to "ହଜାରେ ଇଚ୍ଛା ଏମିତି ଯେ ପ୍ରତି ଇଚ୍ଛାରେ ପ୍ରାଣ ଯାଏ"
        )

        val (enTitle, enBody) = ShayariFirebaseMessagingService.resolveLocalizedFcmContent(
            data = payload,
            notificationTitle = null,
            notificationBody = null,
            fallbackTitle = "Fallback",
            activeLocale = UiLocale.ENGLISH
        )
        assertEquals("🌅 Top Trending Shayari Today", enTitle)
        assertEquals("A thousand desires, each worth dying for", enBody)

        val (hiTitle, hiBody) = ShayariFirebaseMessagingService.resolveLocalizedFcmContent(
            data = payload,
            notificationTitle = null,
            notificationBody = null,
            fallbackTitle = "Fallback",
            activeLocale = UiLocale.HINDI
        )
        assertEquals("🌅 आज का टॉप ट्रेंडिंग शेर", hiTitle)
        assertEquals("हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले", hiBody)

        val (orTitle, orBody) = ShayariFirebaseMessagingService.resolveLocalizedFcmContent(
            data = payload,
            notificationTitle = null,
            notificationBody = null,
            fallbackTitle = "Fallback",
            activeLocale = UiLocale.ODIA
        )
        assertEquals("🌅 ଆଜିର ଶ୍ରେଷ୍ଠ ଟ୍ରେଣ୍ଡିଂ ଶାୟରୀ", orTitle)
        assertEquals("ହଜାରେ ଇଚ୍ଛା ଏମିତି ଯେ ପ୍ରତି ଇଚ୍ଛାରେ ପ୍ରାଣ ଯାଏ", orBody)
    }

    @Test
    fun fcmNotificationChannelMatchesBackendCronAndScriptFontsMatchAuthors() {
        assertEquals(
            "shayari_daily_channel",
            com.example.notification.DailyNotificationManager.FCM_BACKEND_CHANNEL_ID
        )
        val kabisurya = AuthorDirectory.resolveAuthorProfile("Kabisurya Pratibha")
        val hiName = kabisurya.localizedDisplayName(UiLocale.HINDI)
        val orName = kabisurya.localizedDisplayName(UiLocale.ODIA)
        assertEquals("hi", detectScriptCode(hiName, "en"))
        assertEquals("or", detectScriptCode(orName, "en"))
        assertEquals(
            NotoSerifDevanagariFontFamily,
            resolveScriptFontFamily(detectScriptCode(hiName), "serif", isDisplayHeading = true)
        )
        assertEquals(
            NotoSerifOriyaFontFamily,
            resolveScriptFontFamily(detectScriptCode(orName), "serif", isDisplayHeading = true)
        )
    }

    @Test
    fun emotionCategorizationSupportsLoveSadnessAndMotivationInAllThreeScripts() {
        // Love, Sadness, Motivation in English, Hindi (Devanagari), and Odia
        assertEquals("Love", Emotion.ISHQ.getLocalizedName(UiLocale.ENGLISH))
        assertEquals("इश्क़", Emotion.ISHQ.getLocalizedName(UiLocale.HINDI))
        assertEquals("ପ୍ରେମ", Emotion.ISHQ.getLocalizedName(UiLocale.ODIA))

        assertEquals("Sadness", Emotion.DARD.getLocalizedName(UiLocale.ENGLISH))
        assertEquals("दर्द", Emotion.DARD.getLocalizedName(UiLocale.HINDI))
        assertEquals("ବିରହ", Emotion.DARD.getLocalizedName(UiLocale.ODIA))

        assertEquals("Motivation", Emotion.HAUSLA.getLocalizedName(UiLocale.ENGLISH))
        assertEquals("हौसला", Emotion.HAUSLA.getLocalizedName(UiLocale.HINDI))
        assertEquals("ପ୍ରେରଣା", Emotion.HAUSLA.getLocalizedName(UiLocale.ODIA))

        // Trilingual script alias resolution
        assertEquals(Emotion.ISHQ, Emotion.fromCode("प्रेम"))
        assertEquals(Emotion.ISHQ, Emotion.fromCode("ପ୍ରେମ"))
        assertEquals(Emotion.DARD, Emotion.fromCode("sadness"))
        assertEquals(Emotion.DARD, Emotion.fromCode("दुःख"))
        assertEquals(Emotion.DARD, Emotion.fromCode("ବିରହ"))
        assertEquals(Emotion.HAUSLA, Emotion.fromCode("motivation"))
        assertEquals(Emotion.HAUSLA, Emotion.fromCode("प्रेरणा"))
        assertEquals(Emotion.HAUSLA, Emotion.fromCode("ପ୍ରେରଣା"))

        // Localized subtitles render in the proper scripts
        assertEquals("hi", detectScriptCode(Emotion.HAUSLA.getLocalizedSubtitle(UiLocale.HINDI)))
        assertEquals("or", detectScriptCode(Emotion.DARD.getLocalizedSubtitle(UiLocale.ODIA)))
        assertTrue(Emotion.ISHQ.trilingualLabel().contains("Love"))
        assertTrue(Emotion.ISHQ.trilingualLabel().contains("इश्क़"))
        assertTrue(Emotion.ISHQ.trilingualLabel().contains("ପ୍ରେମ"))
    }

    @Test
    fun dynamicLayoutDirectionAndScriptTextDirectionWorkAcrossScripts() {
        // Supported UI locales (English, Hindi, Odia) resolve to LTR
        assertEquals(LayoutDirection.Ltr, resolveLayoutDirectionForCode("en"))
        assertEquals(LayoutDirection.Ltr, resolveLayoutDirectionForCode("hi"))
        assertEquals(LayoutDirection.Ltr, resolveLayoutDirectionForCode("or"))
        assertEquals(LayoutDirection.Ltr, UiLocale.ENGLISH.layoutDirection)
        assertEquals(LayoutDirection.Ltr, UiLocale.HINDI.layoutDirection)
        assertEquals(LayoutDirection.Ltr, UiLocale.ODIA.layoutDirection)

        // RTL language codes resolve to RTL
        assertEquals(LayoutDirection.Rtl, resolveLayoutDirectionForCode("ur"))
        assertEquals(LayoutDirection.Rtl, resolveLayoutDirectionForCode("ar"))
        assertEquals(LayoutDirection.Rtl, resolveLayoutDirectionForCode("fa"))

        // Script-aware TextDirection resolves LTR for English, Devanagari, Odia and RTL for Urdu/Arabic
        assertEquals(TextDirection.Ltr, resolveScriptTextDirection("A thousand desires", "english"))
        assertEquals(TextDirection.Ltr, resolveScriptTextDirection("हज़ारों ख़्वाहिशें ऐसी", "hindi"))
        assertEquals(TextDirection.Ltr, resolveScriptTextDirection("ହଜାରେ ଇଚ୍ଛା ଏମିତି", "odia"))
        assertEquals("ur", detectScriptCode("ہزاروں خواہشیں ایسی کہ ہر خواہش پہ دم نکلے", "english"))
        assertEquals(TextDirection.Rtl, resolveScriptTextDirection("ہزاروں خواہشیں ایسی", "english"))
        assertEquals(TextDirection.Rtl, resolveScriptTextDirection("Hazaaron khwahishein", "ur"))
    }

    @Test
    fun morningWorkerPeriodicPolicyPreservesExistingScheduleOnColdStart() {
        assertEquals(
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            com.example.sync.DailyTrendingBatchManager.resolvePeriodicWorkPolicy(forceReschedule = false)
        )
        assertEquals(
            androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
            com.example.sync.DailyTrendingBatchManager.resolvePeriodicWorkPolicy(forceReschedule = true)
        )

        val defaultState = DailyTrendingBatchState()
        assertEquals(0L, defaultState.lastWorkerRunMillis)
        assertEquals("", defaultState.lastWorkerStatus)
    }

    @Test
    fun localizedCatalogSyncStateTracksLocaleAndCounts() {
        val initial = com.example.ui.LocalizedCatalogSyncState()
        assertEquals("en", initial.localeCode)
        assertEquals(false, initial.isFetching)
        assertEquals("Room Local DB", initial.sourceLabel)

        val updated = initial.copy(
            localeCode = "or",
            isFetching = false,
            nativeCount = 5,
            cachedTranslationCount = 12,
            remoteSyncedCount = 2,
            sourceLabel = "Firestore + Room DB"
        )
        assertEquals("or", updated.localeCode)
        assertEquals(5, updated.nativeCount)
        assertEquals(12, updated.cachedTranslationCount)
        assertEquals("Firestore + Room DB", updated.sourceLabel)
    }
}
