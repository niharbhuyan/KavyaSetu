package com.example.util

/**
 * Live offline Qafiya (rhyme) & Radif (refrain) matcher + syllable balance coach
 * across Hindi, Urdu, Odia, and English poetry drafts.
 */
data class LiveRhymeAnalysis(
    val detectedRadif: String,
    val qafiyaLine1: String,
    val qafiyaLine2: String,
    val line1Syllables: Int,
    val line2Syllables: Int,
    val rhymeAligned: Boolean,
    val radifAligned: Boolean,
    val meterBalanceScore: Int,
    val coachTip: String
)

object RhymeCoachEngine {

    private val PUNCTUATION_REGEX = Regex("[\\p{Punct}।॥,;:!?\"'\\-—]+")

    fun analyzeCouple(line1Raw: String, line2Raw: String): LiveRhymeAnalysis {
        val tokens1 = tokenize(line1Raw)
        val tokens2 = tokenize(line2Raw)

        val syl1 = estimateSyllables(line1Raw)
        val syl2 = estimateSyllables(line2Raw)

        if (tokens1.isEmpty()) {
            return LiveRhymeAnalysis(
                detectedRadif = "—",
                qafiyaLine1 = "—",
                qafiyaLine2 = "—",
                line1Syllables = 0,
                line2Syllables = 0,
                rhymeAligned = false,
                radifAligned = false,
                meterBalanceScore = 0,
                coachTip = "Enter your Misra-e-Ula (opening line) to detect Qafiya, Radif & cadence."
            )
        }

        val last1 = tokens1.last()
        val prev1 = if (tokens1.size >= 2) tokens1[tokens1.size - 2] else last1

        if (tokens2.isEmpty()) {
            return LiveRhymeAnalysis(
                detectedRadif = last1,
                qafiyaLine1 = prev1,
                qafiyaLine2 = "Awaiting",
                line1Syllables = syl1,
                line2Syllables = 0,
                rhymeAligned = false,
                radifAligned = false,
                meterBalanceScore = 40,
                coachTip = "Target closing sound: '$prev1 $last1' (~$syl1 matras/syllables)."
            )
        }

        val last2 = tokens2.last()
        val prev2 = if (tokens2.size >= 2) tokens2[tokens2.size - 2] else last2

        val radifMatch = last1.equals(last2, ignoreCase = true)
        val qafiyaCand1 = if (radifMatch && tokens1.size >= 2) prev1 else last1
        val qafiyaCand2 = if (radifMatch && tokens2.size >= 2) prev2 else last2

        val rhymeScore = computeEndingSimilarity(qafiyaCand1, qafiyaCand2)
        val rhymeAligned = rhymeScore >= 0.55f || qafiyaCand1.takeLast(2) == qafiyaCand2.takeLast(2)

        val sylDiff = kotlin.math.abs(syl1 - syl2)
        val meterBalance = (100 - (sylDiff * 6)).coerceIn(25, 100)

        val tip = when {
            radifMatch && rhymeAligned && sylDiff <= 3 ->
                "Exemplary Sher! Both Radif ('$last1'), Qafiya ('$qafiyaCand1' / '$qafiyaCand2'), and meter are in harmony."
            rhymeAligned && sylDiff <= 4 ->
                "Strong Qafiya alignment ('$qafiyaCand2'). Ending '${if (radifMatch) last1 else "free refrain"}' flows naturally."
            radifMatch ->
                "Radif ('$last1') matches cleanly! Try rhyming the word just before '$last1' with '$qafiyaCand1'."
            else ->
                "Tip: Mirror ending refrain '$last1' or match the final vowel cadence of '$qafiyaCand1' (~$syl1 syllables)."
        }

        return LiveRhymeAnalysis(
            detectedRadif = if (radifMatch) last1 else "Free / $last1",
            qafiyaLine1 = qafiyaCand1,
            qafiyaLine2 = qafiyaCand2,
            line1Syllables = syl1,
            line2Syllables = syl2,
            rhymeAligned = rhymeAligned,
            radifAligned = radifMatch,
            meterBalanceScore = meterBalance,
            coachTip = tip
        )
    }

    private fun tokenize(line: String): List<String> {
        return line.trim()
            .replace(PUNCTUATION_REGEX, " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    private fun computeEndingSimilarity(a: String, b: String): Float {
        if (a.isBlank() || b.isBlank()) return 0f
        if (a.equals(b, ignoreCase = true)) return 1f
        val tailLen = minOf(3, a.length, b.length)
        var matches = 0
        for (i in 1..tailLen) {
            if (a[a.length - i].lowercaseChar() == b[b.length - i].lowercaseChar()) {
                matches++
            }
        }
        return matches.toFloat() / tailLen.toFloat()
    }

    fun estimateSyllables(text: String): Int {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return 0
        // Count vowel/matra clusters across Devanagari, Odia, Urdu/Arabic & Latin
        var count = 0
        var prevVowel = false
        for (ch in cleaned) {
            val isVowelOrMatra = ch in "aeiouyAEIOUY" ||
                (ch in '\u0904'..'\u0914') || (ch in '\u093E'..'\u094F') || // Devanagari vowels/matras
                (ch in '\u0B05'..'\u0B14') || (ch in '\u0B3E'..'\u0B4C') || // Odia vowels/matras
                (ch in '\u0627'..'\u064A' && ch in "اويى")
            if (isVowelOrMatra && !prevVowel) {
                count++
                prevVowel = true
            } else if (!isVowelOrMatra) {
                prevVowel = false
            }
        }
        // Fallback for consonant-heavy abjad or Indic aksharas
        if (count < 2) {
            val letters = cleaned.count { it.isLetter() }
            return (letters / 2).coerceAtLeast(if (letters > 0) 1 else 0)
        }
        return count
    }
}
