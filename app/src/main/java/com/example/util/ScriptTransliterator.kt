package com.example.util

import com.example.data.remote.GeminiClient
import java.util.concurrent.ConcurrentHashMap

enum class PoetryScriptOption(val code: String, val label: String) {
    ORIGINAL("original", "Orig"),
    HINDI("hindi", "हिन्दी"),
    URDU("urdu", "اردو"),
    ODIA("odia", "ଓଡ଼ିଆ"),
    ROMAN("roman", "Roman")
}

data class ScriptPronunciationHint(
    val word: String,
    val phoneticGuide: String,
    val nuqtaOrIzafatNote: String
)

data class TransliteratedDisplay(
    val script: PoetryScriptOption,
    val lines: String,
    val hints: List<ScriptPronunciationHint>,
    val isFromAi: Boolean
)

/**
 * Multi-Script Instant Transliteration & Nuqta/Izafat Pronunciation Engine.
 * Combines zero-latency deterministic script conversion + glossary hints with cached
 * Gemini AI phonetic script conversion via Firebase AI Logic.
 */
object ScriptTransliterator {

    private val cache = ConcurrentHashMap<String, TransliteratedDisplay>()

    private val nuqtaAndIzafatGlossary = listOf(
        Triple("ख़", "kh (uvular guttural)", "Nuqta on ख़ (ख़्वाहिश/ख़बर): pronounce smoothly from back of palate, not 'kh'."),
        Triple("क़", "q (deep uvular)", "Nuqta on क़ (क़दम/इश्क़): articulate slightly deeper than 'k' at the soft palate."),
        Triple("ग़", "gh (voiced guttural)", "Nuqta on ग़ (ग़ालिब/ग़ज़ल/ग़म): soft rolling throat sound, like French 'r'."),
        Triple("ज़", "z (voiced sibilant)", "Nuqta on ज़ (ज़िन्दगी/नज़र/हज़ारों): vibrate vocal cords cleanly as 'z', never 'j'."),
        Triple("फ़", "f (labiodental)", "Nuqta on फ़ (फ़साना/महफ़िल/अल्फ़ाज़): gentle lip-teeth breath 'f', not 'ph'."),
        Triple("-ए-", "-e- (Izafat linker)", "Persian Izafat (-e-): glide softly like 'e' in 'dil-e-nadan' linking two nouns."),
        Triple("ِ", "-e- (Urdu Zair Izafat)", "Urdu Izafat vowel: brief lyrical '-e-' connector between poetic noun and adjective.")
    )

    fun extractLocalHints(text: String): List<ScriptPronunciationHint> {
        val found = mutableListOf<ScriptPronunciationHint>()
        val words = text.split(Regex("[\\s,।॥?!\"'—\\n]+")).filter { it.isNotBlank() }
        for ((marker, guide, note) in nuqtaAndIzafatGlossary) {
            val matchedWord = words.firstOrNull { it.contains(marker) }
            if (matchedWord != null && found.none { it.word == matchedWord }) {
                found.add(
                    ScriptPronunciationHint(
                        word = matchedWord,
                        phoneticGuide = guide,
                        nuqtaOrIzafatNote = note
                    )
                )
            }
            if (found.size >= 4) break
        }
        return found
    }

    /**
     * Instant deterministic local script conversion for immediate offline/guest switching.
     */
    fun instantFallbackTransliterate(text: String, target: PoetryScriptOption): TransliteratedDisplay {
        if (target == PoetryScriptOption.ORIGINAL || text.isBlank()) {
            return TransliteratedDisplay(
                script = target,
                lines = text,
                hints = extractLocalHints(text),
                isFromAi = false
            )
        }

        val converted = when (target) {
            PoetryScriptOption.ROMAN -> toRomanPhonetic(text)
            PoetryScriptOption.HINDI -> romanOrOdiaToDevanagari(text)
            PoetryScriptOption.ODIA -> devanagariOrRomanToOdia(text)
            PoetryScriptOption.URDU -> toUrduQuickPreview(text)
            PoetryScriptOption.ORIGINAL -> text
        }

        return TransliteratedDisplay(
            script = target,
            lines = converted,
            hints = extractLocalHints(text),
            isFromAi = false
        )
    }

    /**
     * Resolves cached/AI phonetic transliteration with instant local fallback if offline/pending.
     */
    suspend fun transliterateWithAi(
        shayariId: String,
        originalLines: String,
        target: PoetryScriptOption
    ): TransliteratedDisplay {
        if (target == PoetryScriptOption.ORIGINAL) {
            return TransliteratedDisplay(target, originalLines, extractLocalHints(originalLines), false)
        }
        val key = "${shayariId}_${originalLines.hashCode()}_${target.code}"
        cache[key]?.let { return it }

        val aiRes = GeminiClient.transliterateAndPronunciation(originalLines, target.code)
        val resolved = aiRes.getOrNull()?.let { res ->
            val mappedHints = res.hints.map {
                ScriptPronunciationHint(it.word, it.phoneticGuide, it.nuqtaOrIzafatNote)
            }.ifEmpty { extractLocalHints(originalLines) }
            TransliteratedDisplay(
                script = target,
                lines = res.transliteratedLines,
                hints = mappedHints,
                isFromAi = true
            )
        } ?: instantFallbackTransliterate(originalLines, target)

        cache[key] = resolved
        return resolved
    }

    private fun toRomanPhonetic(input: String): String {
        val devMap = mapOf(
            'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee", 'उ' to "u", 'ऊ' to "oo",
            'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au", 'ऋ' to "ri",
            'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "n",
            'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "n",
            'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
            'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
            'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
            'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v",
            'श' to "sh", 'ष' to "sh", 'स' to "s", 'ह' to "h",
            'ा' to "aa", 'ि' to "i", 'ी' to "ee", 'ु' to "u", 'ू' to "oo",
            'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au",
            'ं' to "n", 'ँ' to "n", 'ः' to "h", '्' to "", '।' to ".", '॥' to "."
        )
        val odiaMap = mapOf(
            'ଅ' to "a", 'ଆ' to "aa", 'ଇ' to "i", 'ଈ' to "ee", 'ଉ' to "u", 'ଊ' to "oo",
            'ଏ' to "e", 'ଐ' to "ai", 'ଓ' to "o", 'ଔ' to "au",
            'କ' to "k", 'ଖ' to "kh", 'ଗ' to "g", 'ଘ' to "gh",
            'ଚ' to "ch", 'ଛ' to "chh", 'ଜ' to "j", 'ଝ' to "jh",
            'ଟ' to "t", 'ଠ' to "th", 'ଡ' to "d", 'ଢ' to "dh", 'ଣ' to "n",
            'ତ' to "t", 'ଥ' to "th", 'ଦ' to "d", 'ଧ' to "dh", 'ନ' to "n",
            'ପ' to "p", 'ଫ' to "ph", 'ବ' to "b", 'ଭ' to "bh", 'ମ' to "m",
            'ଯ' to "y", 'ୟ' to "y", 'ର' to "r", 'ଲ' to "l", 'ଳ' to "l",
            'ଶ' to "sh", 'ଷ' to "sh", 'ସ' to "s", 'ହ' to "h",
            'ା' to "aa", 'ି' to "i", 'ୀ' to "ee", 'ୁ' to "u", 'ୂ' to "oo",
            'େ' to "e", 'ୈ' to "ai", 'ୋ' to "o", 'ୌ' to "au", 'ଂ' to "n", '୍' to ""
        )
        val out = StringBuilder()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            val next = input.getOrNull(i + 1)
            // Nuqta pair in Devanagari
            if (next == '़') {
                val nuqtaRoman = when (c) {
                    'क' -> "q"
                    'ख' -> "kh"
                    'ग' -> "gh"
                    'ज' -> "z"
                    'फ' -> "f"
                    'ड' -> "r"
                    'ढ' -> "rh"
                    else -> devMap[c] ?: c.toString()
                }
                out.append(nuqtaRoman)
                val afterNuqta = input.getOrNull(i + 2)
                if (afterNuqta != null && !isMatraOrHalant(afterNuqta) && !afterNuqta.isWhitespace()) {
                    out.append('a')
                }
                i += 2
                continue
            }
            val mapped = devMap[c] ?: odiaMap[c]
            if (mapped != null) {
                out.append(mapped)
                if (isConsonant(c) && next != null && !isMatraOrHalant(next) && next.isLetter()) {
                    out.append('a')
                }
            } else {
                out.append(c)
            }
            i++
        }
        return out.toString()
    }

    private fun devanagariOrRomanToOdia(input: String): String {
        val devToOdia = mapOf(
            'अ' to 'ଅ', 'आ' to 'ଆ', 'इ' to 'ଇ', 'ई' to 'ଈ', 'उ' to 'ଉ', 'ऊ' to 'ଊ',
            'ए' to 'ଏ', 'ऐ' to 'ଐ', 'ओ' to 'ଓ', 'औ' to 'ଔ',
            'क' to 'କ', 'ख' to 'ଖ', 'ग' to 'ଗ', 'घ' to 'ଘ', 'ङ' to 'ଙ',
            'च' to 'ଚ', 'छ' to 'ଛ', 'ज' to 'ଜ', 'झ' to 'ଝ', 'ञ' to 'ଞ',
            'ट' to 'ଟ', 'ठ' to 'ଠ', 'ड' to 'ଡ', 'ढ' to 'ଢ', 'ण' to 'ଣ',
            'त' to 'ତ', 'थ' to 'ଥ', 'द' to 'ଦ', 'ध' to 'ଧ', 'न' to 'ନ',
            'प' to 'ପ', 'फ' to 'ଫ', 'ब' to 'ବ', 'भ' to 'ଭ', 'म' to 'ମ',
            'य' to 'ୟ', 'र' to 'ର', 'ल' to 'ଲ', 'व' to 'ୱ',
            'श' to 'ଶ', 'ष' to 'ଷ', 'स' to 'ସ', 'ह' to 'ହ',
            'ा' to 'ା', 'ि' to 'ି', 'ी' to 'ୀ', 'ु' to 'ୁ', 'ू' to 'ୂ',
            'े' to 'େ', 'ै' to 'ୈ', 'ो' to 'ୋ', 'ौ' to 'ୌ',
            'ं' to 'ଂ', 'ँ' to 'ଁ', 'ः' to 'ଃ', '्' to '୍'
        )
        val hasDevanagari = input.any { it in '\u0900'..'\u097F' }
        if (!hasDevanagari) return input
        val sb = StringBuilder()
        input.forEach { ch ->
            if (ch != '़') sb.append(devToOdia[ch] ?: ch)
        }
        return sb.toString()
    }

    private fun romanOrOdiaToDevanagari(input: String): String {
        val odiaToDev = mapOf(
            'ଅ' to 'अ', 'आ' to 'आ', 'ଆ' to 'आ', 'ଇ' to 'इ', 'ଈ' to 'ई', 'ଉ' to 'उ', 'ଊ' to 'ऊ',
            'ଏ' to 'ए', 'ଐ' to 'ऐ', 'ଓ' to 'ओ', 'ଔ' to 'औ',
            'କ' to 'क', 'ଖ' to 'ख', 'ଗ' to 'ग', 'ଘ' to 'घ', 'ଙ' to 'ङ',
            'ଚ' to 'च', 'ଛ' to 'छ', 'ଜ' to 'ज', 'ଝ' to 'झ', 'ଞ' to 'ञ',
            'ଟ' to 'ट', 'ଠ' to 'ठ', 'ଡ' to 'ड', 'ଢ' to 'ढ', 'ଣ' to 'ण',
            'ତ' to 'त', 'ଥ' to 'थ', 'ଦ' to 'द', 'ଧ' to 'ध', 'ନ' to 'न',
            'ପ' to 'प', 'ଫ' to 'फ', 'ବ' to 'ब', 'ଭ' to 'भ', 'ମ' to 'म',
            'ଯ' to 'य', 'ୟ' to 'य', 'ର' to 'र', 'ଲ' to 'ल', 'ଳ' to 'ल', 'ୱ' to 'व',
            'ଶ' to 'श', 'ଷ' to 'ष', 'ସ' to 'स', 'ହ' to 'ह',
            'ା' to 'ा', 'ି' to 'ि', 'ୀ' to 'ी', 'ୁ' to 'ु', 'ू' to 'ू', 'ୂ' to 'ू',
            'େ' to 'े', 'ୈ' to 'ै', 'ୋ' to 'ो', 'ୌ' to 'ौ',
            'ଂ' to 'ं', 'ଁ' to 'ँ', 'ଃ' to 'ः', '୍' to '्'
        )
        val hasOdia = input.any { it in '\u0B00'..'\u0B7F' }
        if (hasOdia) {
            return buildString { input.forEach { append(odiaToDev[it] ?: it) } }
        }
        return input
    }

    private fun toUrduQuickPreview(input: String): String {
        // Basic phonetic mapping when offline before Gemini AI returns full Nastaliq orthography
        val roman = toRomanPhonetic(input)
        val charMap = mapOf(
            'a' to 'ا', 'b' to 'ب', 'p' to 'پ', 't' to 'ت', 'j' to 'ج', 'h' to 'ہ',
            'k' to 'ک', 'g' to 'گ', 'l' to 'ل', 'm' to 'م', 'n' to 'ن', 'r' to 'ر',
            'z' to 'ز', 's' to 'س', 'f' to 'ف', 'q' to 'ق', 'v' to 'و', 'w' to 'و',
            'o' to 'و', 'u' to 'و', 'i' to 'ی', 'e' to 'ے', 'y' to 'ی', 'd' to 'د'
        )
        return buildString {
            roman.lowercase().forEach { append(charMap[it] ?: it) }
        }
    }

    private fun isConsonant(c: Char): Boolean {
        return (c in 'क'..'ह') || (c in 'କ'..'ହ') || c == 'ୟ'
    }

    private fun isMatraOrHalant(c: Char): Boolean {
        return c in setOf('ा', 'ि', 'ी', 'ु', 'ू', 'े', 'ै', 'ो', 'ौ', '्', 'ं', 'ँ', 'ः', 'ା', 'ି', 'ୀ', 'ୁ', 'ୂ', 'େ', 'ୈ', 'ୋ', 'ୌ', '୍', 'ଂ')
    }
}
