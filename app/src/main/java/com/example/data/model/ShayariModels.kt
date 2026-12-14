package com.example.data.model

import com.example.util.UiLocale
import com.squareup.moshi.JsonClass

enum class Language(
    val displayName: String,
    val code: String,
    val scriptSample: String,
    val hindiLabel: String,
    val odiaLabel: String
) {
    ALL("All", "all", "✨", "सभी", "ସମସ୍ତ"),
    URDU("اردو / Urdu", "urdu", "شاعری", "उर्दू", "ଉର୍ଦ୍ଦୁ"),
    HINDI("हिंदी / Hindi", "hindi", "शायरी", "हिंदी", "ହିନ୍ଦୀ"),
    ODIA("ଓଡ଼ିଆ / Odia", "odia", "କବିତା", "ओड़िया", "ଓଡ଼ିଆ"),
    ENGLISH("English", "english", "Poetry", "अंग्रेज़ी", "ଇଂରାଜୀ");

    fun getLocalizedName(locale: UiLocale): String = when (locale) {
        UiLocale.HINDI -> hindiLabel
        UiLocale.ODIA -> odiaLabel
        UiLocale.ENGLISH -> displayName
    }

    companion object {
        fun fromCode(code: String): Language =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: ALL
    }
}

enum class SearchScope(
    val displayName: String,
    val icon: String,
    val hint: String,
    val hindiLabel: String,
    val odiaLabel: String,
    val hindiHint: String,
    val odiaHint: String
) {
    ALL(
        displayName = "All Fields",
        icon = "✨",
        hint = "Search title, verse, poet, language...",
        hindiLabel = "सभी क्षेत्र",
        odiaLabel = "ସମସ୍ତ କ୍ଷେତ୍ର",
        hindiHint = "शीर्षक, शेर, शायर या भाषा खोजें...",
        odiaHint = "ଶୀର୍ଷକ, ପଂକ୍ତି, କବି କିମ୍ବା ଭାଷା ଖୋଜନ୍ତୁ..."
    ),
    POET(
        displayName = "Poet Name",
        icon = "✍️",
        hint = "Search Ghalib, Faiz, Meer, Iqbal...",
        hindiLabel = "शायर का नाम",
        odiaLabel = "କବିଙ୍କ ନାମ",
        hindiHint = "ग़ालिब, फ़ैज़, मीर, इक़बाल खोजें...",
        odiaHint = "ଗାଲିବ, ଫୈଜ, ମୀର, କବିସୂର୍ଯ୍ୟ ଖୋଜନ୍ତୁ..."
    ),
    TITLE_VERSE(
        displayName = "Title / Verse",
        icon = "📜",
        hint = "Search couplets, keywords, radif...",
        hindiLabel = "शीर्षक / शेर",
        odiaLabel = "ଶୀର୍ଷକ / ପଂକ୍ତି",
        hindiHint = "शेर, शब्द या रदीफ़ खोजें...",
        odiaHint = "ପଂକ୍ତି, ଶବ୍ଦ କିମ୍ବା ଭାବ ଖୋଜନ୍ତୁ..."
    ),
    LANGUAGE(
        displayName = "Language",
        icon = "🌐",
        hint = "Search Urdu, Hindi, Odia, English...",
        hindiLabel = "भाषा",
        odiaLabel = "ଭାଷା",
        hindiHint = "उर्दू, हिंदी, ओड़िया या अंग्रेज़ी खोजें...",
        odiaHint = "ଉର୍ଦ୍ଦୁ, ହିନ୍ଦୀ, ଓଡ଼ିଆ କିମ୍ବା ଇଂରାଜୀ ଖୋଜନ୍ତୁ..."
    );

    fun getDisplayName(locale: UiLocale): String = when (locale) {
        UiLocale.HINDI -> hindiLabel
        UiLocale.ODIA -> odiaLabel
        UiLocale.ENGLISH -> displayName
    }

    fun getHint(locale: UiLocale): String = when (locale) {
        UiLocale.HINDI -> hindiHint
        UiLocale.ODIA -> odiaHint
        UiLocale.ENGLISH -> hint
    }
}

enum class Emotion(
    val englishLabel: String,
    val hindiLabel: String,
    val odiaLabel: String,
    val code: String,
    val emoji: String,
    val subtitle: String = "",
    val hindiSubtitle: String = "",
    val odiaSubtitle: String = ""
) {
    ISHQ(
        englishLabel = "Love",
        hindiLabel = "इश्क़",
        odiaLabel = "ପ୍ରେମ",
        code = "ishq",
        emoji = "❤️",
        subtitle = "Romance & Devotion",
        hindiSubtitle = "प्रेम और समर्पण",
        odiaSubtitle = "ପ୍ରେମ ଓ ଭକ୍ତି"
    ),
    DARD(
        englishLabel = "Sadness",
        hindiLabel = "दर्द",
        odiaLabel = "ବିରହ",
        code = "dard",
        emoji = "🥀",
        subtitle = "Heartbreak & Melancholy",
        hindiSubtitle = "दुःख और तन्हाई",
        odiaSubtitle = "ଦୁଃଖ ଓ ବିରହ"
    ),
    HAUSLA(
        englishLabel = "Motivation",
        hindiLabel = "हौसला",
        odiaLabel = "ପ୍ରେରଣା",
        code = "hausla",
        emoji = "🦅",
        subtitle = "Courage & Resilience",
        hindiSubtitle = "प्रेरणा और साहस",
        odiaSubtitle = "ସାହସ ଓ ଉତ୍ସାହ"
    ),
    DOSTI(
        englishLabel = "Friendship",
        hindiLabel = "दोस्ती",
        odiaLabel = "ମିତ୍ରତା",
        code = "dosti",
        emoji = "🤝",
        subtitle = "Bonds & Camaraderie",
        hindiSubtitle = "यारी और साथ",
        odiaSubtitle = "ବନ୍ଧୁତା ଓ ସାଥୀ"
    ),
    SUFI(
        englishLabel = "Mystic",
        hindiLabel = "रूहानी",
        odiaLabel = "ଆଧ୍ୟାତ୍ମିକ",
        code = "sufi",
        emoji = "🕊️",
        subtitle = "Spiritual Peace",
        hindiSubtitle = "आध्यात्मिक शांति",
        odiaSubtitle = "ଆତ୍ମିକ ଶାନ୍ତି"
    ),
    YAADEIN(
        englishLabel = "Nostalgia",
        hindiLabel = "यादें",
        odiaLabel = "ସ୍ମୃତି",
        code = "yaadein",
        emoji = "🌙",
        subtitle = "Memories & Solitude",
        hindiSubtitle = "स्मृतियाँ और एकांत",
        odiaSubtitle = "ପୁରୁଣା ସ୍ମୃତି"
    );

    fun getDisplayName(lang: Language): String = when (lang) {
        Language.HINDI -> "$hindiLabel $emoji"
        Language.ODIA -> "$odiaLabel $emoji"
        else -> "$englishLabel $emoji"
    }

    fun getLocalizedName(locale: UiLocale, includeEmoji: Boolean = false): String {
        val base = when (locale) {
            UiLocale.HINDI -> hindiLabel
            UiLocale.ODIA -> odiaLabel
            UiLocale.ENGLISH -> englishLabel
        }
        return if (includeEmoji) "$base $emoji" else base
    }

    fun getLocalizedSubtitle(locale: UiLocale): String = when (locale) {
        UiLocale.HINDI -> hindiSubtitle.ifBlank { subtitle }
        UiLocale.ODIA -> odiaSubtitle.ifBlank { subtitle }
        UiLocale.ENGLISH -> subtitle
    }

    fun trilingualLabel(): String = "$englishLabel • $hindiLabel • $odiaLabel"

    companion object {
        fun fromCode(code: String): Emotion {
            val normalized = code.lowercase().trim()
            return when (normalized) {
                "ishq", "love", "romance", "prem", "mohabbat", "इश्क़", "प्रेम", "ପ୍ରେମ" -> ISHQ
                "dard", "sad", "sadness", "sorrow", "heartbreak", "gam", "biraha", "दर्द", "दुःख", "गम", "ବିରହ", "ଦୁଃଖ" -> DARD
                "hausla", "inspirational", "inspiration", "courage", "motivation", "prerana", "हौसला", "प्रेरणा", "ପ୍ରେରଣା" -> HAUSLA
                "dosti", "friendship", "yaari", "mitrata", "दोस्ती", "ମିତ୍ରତା", "ବନ୍ଧୁତା" -> DOSTI
                "sufi", "mystic", "spiritual", "roohani", "adhyatmika", "रूहानी", "सूफ़ी", "ଆଧ୍ୟାତ୍ମିକ" -> SUFI
                "yaadein", "nostalgia", "memories", "yaad", "smruti", "यादें", "ସ୍ମୃତି" -> YAADEIN
                else -> entries.find {
                    it.code.equals(code, ignoreCase = true) ||
                    it.englishLabel.equals(code, ignoreCase = true) ||
                    it.hindiLabel == code.trim() ||
                    it.odiaLabel == code.trim()
                } ?: ISHQ
            }
        }
    }
}

enum class PoemCategory(
    val id: String,
    val displayName: String,
    val hindiName: String,
    val odiaName: String,
    val emoji: String,
    val description: String,
    val defaultTags: List<String>
) {
    ALL(
        id = "all",
        displayName = "All Categories",
        hindiName = "सभी श्रेणियाँ",
        odiaName = "ସମସ୍ତ ବର୍ଗ",
        emoji = "✨",
        description = "All poems across every category",
        defaultTags = emptyList()
    ),
    LOVE(
        id = "love",
        displayName = "Love",
        hindiName = "इश्क़ / प्रेम",
        odiaName = "ପ୍ରେମ",
        emoji = "❤️",
        description = "Romance, affection, deep passion, longing & devotion",
        defaultTags = listOf("love", "romance", "ishq", "prem", "heart", "longing")
    ),
    NATURE(
        id = "nature",
        displayName = "Nature",
        hindiName = "प्रकृति / कुदरत",
        odiaName = "ପ୍ରକୃତି",
        emoji = "🍃",
        description = "Rain, seasons, spring, rivers, sky, flowers & dawn",
        defaultTags = listOf("nature", "rain", "kudrat", "monsoon", "prakriti", "flowers", "breeze")
    ),
    SORROW(
        id = "sorrow",
        displayName = "Sorrow",
        hindiName = "दर्द / विरह",
        odiaName = "ବିରହ / ଦୁଃଖ",
        emoji = "🥀",
        description = "Heartbreak, tears, grief, melancholy & separation",
        defaultTags = listOf("sorrow", "dard", "heartbreak", "separation", "tears", "virah", "grief")
    ),
    INSPIRATION(
        id = "inspiration",
        displayName = "Inspiration",
        hindiName = "हौसला / प्रेरणा",
        odiaName = "ପ୍ରେରଣା",
        emoji = "🦅",
        description = "Courage, perseverance, resilience, fearless spirit & hope",
        defaultTags = listOf("inspiration", "hausla", "courage", "strength", "hope", "fire", "prerana")
    ),
    MYSTIC(
        id = "mystic",
        displayName = "Mystic",
        hindiName = "रूहानी / सूफ़ी",
        odiaName = "ଆଧ୍ୟାତ୍ମିକ",
        emoji = "🕊️",
        description = "Sufi devotion, spiritual bliss, transcendence & divine peace",
        defaultTags = listOf("mystic", "sufi", "spiritual", "peace", "divine", "soul", "roohani")
    ),
    FRIENDSHIP(
        id = "friendship",
        displayName = "Friendship",
        hindiName = "दोस्ती / यारी",
        odiaName = "ମିତ୍ରତା",
        emoji = "🤝",
        description = "Companionship, loyal camaraderie & shared paths",
        defaultTags = listOf("friendship", "dosti", "yaari", "bonds", "companionship", "mitrata")
    ),
    LIFE(
        id = "life",
        displayName = "Life",
        hindiName = "ज़िंदगी / जीवन",
        odiaName = "ଜୀବନ",
        emoji = "🌱",
        description = "Daily journeys, realities, struggles, hope & life reflections",
        defaultTags = listOf("life", "zindagi", "jeevan", "journey", "struggles", "destiny", "reality")
    ),
    PHILOSOPHY(
        id = "philosophy",
        displayName = "Philosophy",
        hindiName = "फ़लसफ़ा / दर्शन",
        odiaName = "ଦର୍ଶନ",
        emoji = "📜",
        description = "Existential reflections, truth, wisdom, cosmos & human existence",
        defaultTags = listOf("philosophy", "falsafa", "wisdom", "truth", "darshan", "time")
    );

    fun getDisplayName(lang: Language): String = when (lang) {
        Language.HINDI -> "$hindiLabel $emoji"
        Language.ODIA -> "$odiaName $emoji"
        else -> "$displayName $emoji"
    }

    fun getLocalizedName(locale: UiLocale, includeEmoji: Boolean = false): String {
        val base = when (locale) {
            UiLocale.HINDI -> hindiName
            UiLocale.ODIA -> odiaName
            UiLocale.ENGLISH -> displayName
        }
        return if (includeEmoji) "$base $emoji" else base
    }

    val hindiLabel: String get() = hindiName

    companion object {
        fun fromId(id: String?): PoemCategory {
            if (id.isNullOrBlank()) return LOVE
            val lower = id.trim().lowercase()
            return entries.find {
                it.id.equals(lower, ignoreCase = true) ||
                it.displayName.equals(lower, ignoreCase = true) ||
                it.name.equals(lower, ignoreCase = true)
            } ?: fallbackFromKeyword(lower)
        }

        fun fallbackFromKeyword(keyword: String): PoemCategory {
            val k = keyword.lowercase()
            return when {
                k.contains("nature") || k.contains("prakriti") || k.contains("kudrat") || k.contains("rain") || k.contains("spring") || k.contains("monsoon") || k.contains("barsha") || k.contains("flower") -> NATURE
                k.contains("sorrow") || k.contains("sad") || k.contains("dard") || k.contains("virah") || k.contains("biraha") || k.contains("gam") || k.contains("tear") || k.contains("grief") || k.contains("dukh") -> SORROW
                k.contains("inspire") || k.contains("inspiration") || k.contains("hausla") || k.contains("prerana") || k.contains("courage") || k.contains("motivation") || k.contains("hope") || k.contains("fire") -> INSPIRATION
                k.contains("love") || k.contains("ishq") || k.contains("prem") || k.contains("romance") || k.contains("dil") || k.contains("pyar") -> LOVE
                k.contains("mystic") || k.contains("sufi") || k.contains("spiritual") || k.contains("roohani") || k.contains("bhakti") -> MYSTIC
                k.contains("friend") || k.contains("dosti") || k.contains("yaari") || k.contains("mitrata") -> FRIENDSHIP
                k.contains("life") || k.contains("zindagi") || k.contains("jeevan") || k.contains("journey") -> LIFE
                k.contains("philosophy") || k.contains("falsafa") || k.contains("darshan") || k.contains("wisdom") || k.contains("waqt") -> PHILOSOPHY
                else -> LOVE
            }
        }
    }
}

enum class PoetryStyle(
    val id: String,
    val displayName: String,
    val hindiName: String,
    val odiaName: String,
    val emoji: String,
    val description: String,
    val promptInstruction: String
) {
    GHAZAL(
        id = "ghazal",
        displayName = "Ghazal",
        hindiName = "ग़ज़ल",
        odiaName = "ଗଜଲ",
        emoji = "🪕",
        description = "Classical rhyming couplets with Matla, Maqta, Radif, and Qafiya.",
        promptInstruction = "Classical Ghazal structure: Create paired couplets (shers) adhering to authentic Urdu/Hindi meter (bahr), with a recurring refrain (radif) preceded by a consistent rhyming sound (qafiya)."
    ),
    HAIKU(
        id = "haiku",
        displayName = "Haiku",
        hindiName = "हाइकु",
        odiaName = "ହାଇକୁ",
        emoji = "🌸",
        description = "Evocative 3-line nature poem with 5-7-5 syllable essence.",
        promptInstruction = "Strict Haiku format: Exactly 3 lines capturing an evocative snapshot of nature, emotion, or transience, following the 5-7-5 syllable essence."
    ),
    FREE_VERSE(
        id = "free_verse",
        displayName = "Free Verse",
        hindiName = "नज़्म-ए-आज़ाद",
        odiaName = "ମୁକ୍ତକ ଛନ୍ଦ",
        emoji = "🕊️",
        description = "Modern lyrical expression unconstrained by rigid meter.",
        promptInstruction = "Modern Free Verse (Nazam-e-Azad / Muktaka): Fluid, lyrical, unrhymed or slant-rhymed open-form poetry driven by organic rhythm, vivid sensory imagery, and poignant metaphorical resonance."
    ),
    COUPLET(
        id = "couplet",
        displayName = "Sher / Couplet",
        hindiName = "शेर / बैत",
        odiaName = "ଦ୍ୱିପଦୀ",
        emoji = "✨",
        description = "Intense 2-line standalone poetic couplet.",
        promptInstruction = "High-impact 2-line couplet (Sher / Bait): Compressed, memorable, and thought-provoking with a setup line and a devastating emotional punchline."
    ),
    RUBAI(
        id = "rubai",
        displayName = "Rubai",
        hindiName = "रुबाई",
        odiaName = "ରୁବାଇ",
        emoji = "📜",
        description = "4-line quatrain with AABA rhyming scheme.",
        promptInstruction = "Classical Rubaiyat quatrain: Exactly 4 lines following the timeless AABA rhyme scheme, meditating on life, love, or existential mystery."
    ),
    DOHA(
        id = "doha",
        displayName = "Doha",
        hindiName = "दोहा",
        odiaName = "ଦୋହା",
        emoji = "🪔",
        description = "Philosophical 24-matra rhyming couplet (Kabir / Tulsidas style).",
        promptInstruction = "Traditional Hindi/Braj/Odia Doha: 2-line self-contained philosophical couplet with 13-11 matra rhythm and end-rhyme, offering timeless wisdom."
    );

    fun getLocalizedName(locale: UiLocale, includeEmoji: Boolean = false): String {
        val base = when (locale) {
            UiLocale.HINDI -> hindiName
            UiLocale.ODIA -> odiaName
            UiLocale.ENGLISH -> displayName
        }
        return if (includeEmoji) "$base $emoji" else base
    }

    companion object {
        fun fromId(id: String?): PoetryStyle {
            if (id.isNullOrBlank()) return GHAZAL
            val lower = id.trim().lowercase()
            return entries.find {
                it.id.equals(lower, ignoreCase = true) ||
                it.displayName.equals(lower, ignoreCase = true) ||
                it.name.equals(lower, ignoreCase = true)
            } ?: GHAZAL
        }
    }
}

/**
 * First-class localized verse representation for English (`en`), Hindi (`hi`), and Odia (`or`).
 */
data class LocalizedShayariText(
    val languageCode: String, // "en", "hi", "or"
    val script: String, // "Latn", "Deva", "Orya"
    val title: String,
    val body: String,
    val isOriginal: Boolean = false
)

@JsonClass(generateAdapter = true)
data class GeneratedPoemItem(
    val id: String,
    val topic: String,
    val styleId: String,
    val styleDisplayName: String,
    val styleEmoji: String,
    val emotion: String,
    val language: String,
    val penName: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class Shayari(
    val id: String,
    val lines: String,
    val author: String,
    val penName: String = "",
    val language: String, // "hindi", "odia", "english"
    val emotion: String, // "ishq", "dard", etc.
    val category: String = "love", // "love", "nature", "sorrow", "inspiration", "mystic", "friendship", "philosophy"
    val tags: String = "", // comma-separated custom tags e.g. "nature, rain, monsoon"
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val isSaved: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val translationEnglish: String = "",
    val translationHindi: String = "",
    val translationOdia: String = "",
    val poeticAnalysis: String = "",
    val isTrending: Boolean = false,
    val isDailyPick: Boolean = false,
    val cardBackgroundUrl: String? = null,
    val isDownloaded: Boolean = false,
    val downloadedAt: Long? = null,
    val moderationStatus: String = "APPROVED", // "PENDING", "APPROVED", "REJECTED", "FLAGGED"
    val moderationReason: String? = null,
    val moderationSeverity: String = "SAFE", // "SAFE", "SUSPICIOUS", "HIGH_RISK"
    val moderatedAt: Long? = null
) {
    val poet: String get() = if (penName.isNotBlank()) penName else author

    fun getCategoryEnum(): PoemCategory = PoemCategory.fromId(category)

    fun getAllTags(): List<String> {
        val list = mutableListOf<String>()
        val cat = getCategoryEnum()
        if (cat != PoemCategory.ALL) {
            list.add(cat.displayName.lowercase())
        }
        if (tags.isNotBlank()) {
            tags.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.forEach {
                if (!list.contains(it)) list.add(it)
            }
        }
        return list
    }

    fun matchesCategory(categoryFilter: PoemCategory): Boolean {
        if (categoryFilter == PoemCategory.ALL) return true
        return getCategoryEnum() == categoryFilter || getAllTags().any { it.equals(categoryFilter.id, ignoreCase = true) || it.equals(categoryFilter.displayName, ignoreCase = true) }
    }

    fun matchesTag(tagQuery: String): Boolean {
        if (tagQuery.isBlank()) return true
        val query = tagQuery.trim().lowercase().removePrefix("#")
        return getCategoryEnum().id.contains(query, ignoreCase = true) ||
               getCategoryEnum().displayName.contains(query, ignoreCase = true) ||
               getAllTags().any { it.contains(query, ignoreCase = true) } ||
               lines.contains(query, ignoreCase = true)
    }

    /**
     * Canonical ISO-639-1 language code (`en`, `hi`, `or`) for the verse's primary language.
     */
    fun primaryLanguageCode(): String = when (language.trim().lowercase()) {
        "hindi", "hi", "deva" -> "hi"
        "odia", "oriya", "or", "orya" -> "or"
        "english", "en", "latn" -> "en"
        "urdu", "ur" -> "ur"
        else -> "en"
    }

    /**
     * Returns all non-blank localized verse renderings keyed by ISO-639-1 code (`en`, `hi`, `or`),
     * merging the original verse text, inline translation columns, and any cached Room translations.
     */
    fun toLocalizedTextMap(cachedTranslations: Map<String, String> = emptyMap()): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val primary = primaryLanguageCode()
        if (lines.isNotBlank() && primary in setOf("en", "hi", "or")) {
            result[primary] = lines.trim()
        }
        if (translationEnglish.isNotBlank()) result.putIfAbsent("en", translationEnglish.trim())
        if (translationHindi.isNotBlank()) result.putIfAbsent("hi", translationHindi.trim())
        if (translationOdia.isNotBlank()) result.putIfAbsent("or", translationOdia.trim())

        cachedTranslations.forEach { (rawCode, body) ->
            if (body.isNotBlank()) {
                val normalized = UiLocale.fromCode(rawCode).code
                if (result[normalized].isNullOrBlank()) {
                    result[normalized] = body.trim()
                }
            }
        }
        return result
    }

    /**
     * Resolves the best verse rendering for the requested locale (`en`, `hi`, `or`, or full name),
     * falling back cleanly to the original lines when a specific translation is unavailable.
     */
    fun localizedLines(
        localeCode: String,
        cachedTranslations: Map<String, String> = emptyMap()
    ): String {
        val targetCode = UiLocale.fromCode(localeCode).code
        val map = toLocalizedTextMap(cachedTranslations)
        return map[targetCode]?.takeIf { it.isNotBlank() } ?: lines
    }

    fun availableLanguageCodes(cachedTranslations: Map<String, String> = emptyMap()): Set<String> =
        toLocalizedTextMap(cachedTranslations).keys

    fun hasCompleteTrilingualCoverage(cachedTranslations: Map<String, String> = emptyMap()): Boolean {
        val keys = availableLanguageCodes(cachedTranslations)
        return "en" in keys && "hi" in keys && "or" in keys
    }

    fun toLocalizedShayariTexts(
        cachedTranslations: Map<String, String> = emptyMap()
    ): List<LocalizedShayariText> {
        val primary = primaryLanguageCode()
        val map = toLocalizedTextMap(cachedTranslations)
        return listOf("en" to "Latn", "hi" to "Deva", "or" to "Orya").mapNotNull { (code, script) ->
            val body = map[code]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val firstLine = body.lineSequence().firstOrNull { it.isNotBlank() }?.take(64).orEmpty()
            LocalizedShayariText(
                languageCode = code,
                script = script,
                title = firstLine,
                body = body,
                isOriginal = (code == primary)
            )
        }
    }
}

enum class ModerationStatus(val displayName: String, val code: String) {
    PENDING("Pending Review", "PENDING"),
    APPROVED("Approved", "APPROVED"),
    REJECTED("Rejected", "REJECTED"),
    FLAGGED("Flagged by Auto-Filter", "FLAGGED")
}

enum class ModerationSeverity(val label: String, val level: Int) {
    SAFE("Clean / Safe", 0),
    SUSPICIOUS("Potential Risk", 1),
    HIGH_RISK("High Risk Violation", 2)
}

data class ModerationCheckResult(
    val isFlagged: Boolean,
    val severity: ModerationSeverity,
    val suggestedStatus: String,
    val detectedIssues: List<String>,
    val riskScore: Float,
    val summary: String
)

@JsonClass(generateAdapter = true)
data class UserProfile(
    val uid: String,
    val displayName: String,
    val penName: String = "Shayar",
    val bio: String = "Words carrying the weight of my heart.",
    val photoUrl: String? = null,
    val email: String? = null,
    val isEmailVerified: Boolean = false,
    val authProvider: String = "anonymous", // "password", "google", "anonymous"
    val preferredLanguage: String = "hindi",
    val favoriteEmotion: String = "ishq",
    val isGuest: Boolean = true,
    val followers: Int = 124,
    val following: Int = 48,
    val shayariCount: Int = 0,
    val streakDays: Int = 5
)

enum class ActivityType(val emoji: String, val label: String) {
    COMPOSE("✍️", "AI Composition"),
    SAVED("🔖", "Bookmarked"),
    UNSAVED("🗑️", "Removed Bookmark"),
    LIKED("❤️", "Liked Couplet"),
    RECITED("🎧", "Recited Audio"),
    CARD_EXPORT("🎨", "Card Created"),
    PROMPT_USED("💡", "Prompt Inspiration"),
    LOGIN("🔑", "Authentication"),
    STREAK("🔥", "Daily Streak"),
    CLOUD_SYNC("☁️", "Cloud Sync")
}

data class UserActivityItem(
    val id: String,
    val type: ActivityType,
    val title: String,
    val description: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class PoeticAnalysisResult(
    val behrMeter: String = "",
    val radif: String = "",
    val qaafiya: String = "",
    val takhallus: String = "",
    val emotionalWeight: String = "",
    val literaryCommentary: String = ""
)

@JsonClass(generateAdapter = true)
data class Anthology(
    val id: String,
    val title: String,
    val description: String,
    val icon: String = "📚",
    val shayariIds: Set<String> = emptySet(),
    val createdAt: Long = System.currentTimeMillis()
)

data class VaultItemUploadStatus(
    val shayariId: String,
    val title: String,
    val poet: String,
    val language: String,
    val progress: Float = 0f, // 0.0f to 1.0f
    val isUploaded: Boolean = false,
    val isFailed: Boolean = false
)

data class VaultSyncProgressState(
    val isSyncing: Boolean = false,
    val isConnectivityRegained: Boolean = false,
    val currentItemIndex: Int = 0,
    val totalItems: Int = 0,
    val currentItemTitle: String = "",
    val overallProgress: Float = 0f,
    val items: List<VaultItemUploadStatus> = emptyList(),
    val isCompleted: Boolean = false,
    val successCount: Int = 0,
    val errorMessage: String? = null
)

/**
 * Structured AI Rubric Evaluation (Sort, Score & Decide) output from Firebase AI Logic.
 */
data class PoeticRubricResult(
    val id: String = "",
    val shayariId: String = "draft",
    val excerpt: String = "",
    val language: String = "hindi",
    val publishReady: Boolean = true,
    val meterValid: Boolean = true,
    val originalityPass: Boolean = true,
    val category: String = "love",
    val mood: String = "ishq",
    val recommendedStyle: String = "Ghazal",
    val imageryScore: Int = 0,
    val rhythmScore: Int = 0,
    val emotionalDepthScore: Int = 0,
    val originalityScore: Int = 0,
    val overallScore: Int = 0,
    val verdict: String = "APPROVE", // FEATURE, APPROVE, REVISE, FLAG
    val rationale: String = "",
    val improvementTips: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Single ranked poem from Smart Semantic Search & Match.
 */
data class SemanticMatchItem(
    val shayari: Shayari,
    val similarityScore: Int, // 0..100
    val matchReason: String,
    val matchedThemes: List<String> = emptyList()
)

data class SemanticSearchResponse(
    val query: String,
    val intentSummary: String,
    val matches: List<SemanticMatchItem>,
    val timestamp: Long = System.currentTimeMillis()
)

data class SemanticSearchHistoryEntry(
    val id: String,
    val query: String,
    val matchCount: Int,
    val topMatchId: String,
    val topMatchScore: Int,
    val summary: String,
    val timestamp: Long
)


