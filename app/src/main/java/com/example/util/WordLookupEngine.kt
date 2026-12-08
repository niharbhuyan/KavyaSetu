package com.example.util

import com.example.data.remote.GeminiClient

data class PoeticLexiconEntry(
    val word: String,
    val transliteration: String,
    val rootOrigin: String,
    val literalMeaning: String,
    val poeticUsage: String,
    val isFromBuiltInLexicon: Boolean = true
)

/**
 * Word-by-Word Tap-to-Define Lexicon Engine combining an instant offline classical
 * dictionary across Hindi/Urdu, Odia, and English with Firebase AI Logic deep lookup.
 */
object WordLookupEngine {

    private val builtInEntries: List<PoeticLexiconEntry> = listOf(
        PoeticLexiconEntry(
            word = "ख़्वाहिशें",
            transliteration = "Khwāhishein",
            rootOrigin = "Persian (ख़्वाहिश)",
            literalMeaning = "Longings, heartfelt desires, or deep aspirations.",
            poeticUsage = "Ghalib turns infinite desires into a measure of human vulnerability and courage."
        ),
        PoeticLexiconEntry(
            word = "अरमान",
            transliteration = "Armān",
            rootOrigin = "Persian (آرمان)",
            literalMeaning = "Cherished yearnings or unfulfilled dreams held in the heart.",
            poeticUsage = "Frequently contrasted with quiet patience (sabr) in classical Rekhta ghazals."
        ),
        PoeticLexiconEntry(
            word = "इश्क़",
            transliteration = "Ishq",
            rootOrigin = "Arabic / Persian (عشق)",
            literalMeaning = "All-consuming, transformative love — worldly (Majāzī) or divine (Haqīqī).",
            poeticUsage = "The central flame of Sufi and Urdu poetry, symbolizing surrender beyond ego."
        ),
        PoeticLexiconEntry(
            word = "महफ़िल",
            transliteration = "Mehfil",
            rootOrigin = "Arabic / Urdu (محفل)",
            literalMeaning = "An intimate evening gathering of poets, musicians, and connoisseurs.",
            poeticUsage = "Evokes shared warmth, candlelit mushairas, and appreciative calls of 'Wah-Wah'."
        ),
        PoeticLexiconEntry(
            word = "सुख़न",
            transliteration = "Sukhan",
            rootOrigin = "Persian (سخن)",
            literalMeaning = "Crafted speech, eloquence, and elevated verse.",
            poeticUsage = "A 'Sukhanwar' is a master wordsmith devoted to truth and beauty in language."
        ),
        PoeticLexiconEntry(
            word = "जुस्तजू",
            transliteration = "Justujū",
            rootOrigin = "Persian (جستجو)",
            literalMeaning = "Restless quest, devoted search for meaning or the beloved.",
            poeticUsage = "Celebrates the dignity of seeking even when the destination stays veiled."
        ),
        PoeticLexiconEntry(
            word = "तख़ल्लुस",
            transliteration = "Takhallus",
            rootOrigin = "Arabic (تخلص)",
            literalMeaning = "The poet's signature pen name woven into the Maqta (final couplet).",
            poeticUsage = "Allows the poet to step inside the poem and address themselves intimately."
        ),
        PoeticLexiconEntry(
            word = "विरह",
            transliteration = "Viraha",
            rootOrigin = "Sanskrit (विरह)",
            literalMeaning = "Sacred longing and ache born from separation.",
            poeticUsage = "Celebrated across Hindi Bhakti poetry and Odia Chhanda as love's deepest crucible."
        ),
        PoeticLexiconEntry(
            word = "ମନ",
            transliteration = "Mana",
            rootOrigin = "Sanskrit / Odia (ମନସ୍)",
            literalMeaning = "The reflective heart-mind, seat of memory and silent devotion.",
            poeticUsage = "In classical Odia Padi and Champu, the poet dialogues directly with 'Re Mana'."
        ),
        PoeticLexiconEntry(
            word = "ପ୍ରେମ",
            transliteration = "Prema",
            rootOrigin = "Sanskrit / Odia (ପ୍ରେମ)",
            literalMeaning = "Selfless affection, luminous tenderness, and spiritual devotion.",
            poeticUsage = "Foundational rasa across Kabisurya Baladev Ratha and Banamali compositions."
        ),
        PoeticLexiconEntry(
            word = "ବର୍ଷା",
            transliteration = "Barshā",
            rootOrigin = "Sanskrit / Odia (ବର୍ଷା)",
            literalMeaning = "Monsoon rainclouds bringing renewal and poignant remembrance.",
            poeticUsage = "Echoes Kalidasa's Meghaduta and Ashadha-era Odia lyrics."
        ),
        PoeticLexiconEntry(
            word = "junoon",
            transliteration = "Junūn",
            rootOrigin = "Arabic (جنون)",
            literalMeaning = "Sacred madness, passionate obsession that defies worldly caution.",
            poeticUsage = "Used admiringly in revolutionary and romantic verses alike."
        )
    )

    private val lookupCache = mutableMapOf<String, PoeticLexiconEntry>()

    fun extractTappableWords(lines: String): List<String> {
        return lines
            .replace(Regex("[।॥,.!?;:\"'()\\[\\]—\\-]+"), " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
            .take(28)
    }

    fun quickOfflineMatch(word: String): PoeticLexiconEntry? {
        val clean = word.trim().lowercase()
        lookupCache[clean]?.let { return it }
        return builtInEntries.firstOrNull { entry ->
            entry.word.equals(clean, ignoreCase = true) ||
                entry.transliteration.equals(clean, ignoreCase = true) ||
                clean.contains(entry.word.lowercase()) ||
                entry.word.lowercase().contains(clean)
        }
    }

    suspend fun lookupWordWithAiFallback(
        word: String,
        verseContext: String,
        language: String
    ): Result<PoeticLexiconEntry> {
        val clean = word.trim()
        quickOfflineMatch(clean)?.let { return Result.success(it) }

        val aiResult = GeminiClient.definePoeticWord(
            word = clean,
            verseContext = verseContext,
            language = language
        )
        return aiResult.map { def ->
            val entry = PoeticLexiconEntry(
                word = def.word,
                transliteration = def.transliteration,
                rootOrigin = def.rootOrigin,
                literalMeaning = def.literalMeaning,
                poeticUsage = def.poeticUsage,
                isFromBuiltInLexicon = false
            )
            lookupCache[clean.lowercase()] = entry
            entry
        }
    }
}
