package com.example

import com.example.data.local.ContentTranslationEntity
import com.example.data.local.ShayariEntity
import com.example.data.local.ShayariWithTranslations
import com.example.data.model.Emotion
import com.example.data.model.Language
import com.example.data.model.PoemCategory
import com.example.data.model.PoetryStyle
import com.example.data.model.SearchScope
import com.example.data.model.Shayari
import com.example.sync.DailyTrendingBatchState
import com.example.ui.components.resolveAdaptedShayariText
import com.example.ui.components.resolvePoetryCardHoverMetrics
import com.example.ui.components.resolvePoetryCardStaggeredEntrySpec
import com.example.ui.components.resolveStaggeredEntryTransform
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.NotoSansOriyaFontFamily
import com.example.ui.theme.NotoSerifDevanagariFontFamily
import com.example.ui.theme.NotoSerifOriyaFontFamily
import com.example.ui.theme.detectScriptCode
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier
import com.example.util.UiLocale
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
}
