package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.PoeticAnalysisResult
import com.example.data.model.PoeticRubricResult
import com.example.data.model.PoetryStyle
import com.example.data.model.SemanticMatchItem
import com.example.data.model.SemanticSearchResponse
import com.example.data.model.Shayari
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import org.json.JSONObject
import java.util.UUID

/**
 * Gemini AI client powered by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic failover to
 * `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) and `gemini-nano-banana-2.1` for image generation.
 */
object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun generateTextWithFailover(
        prompt: String,
        temperature: Float = 0.7f,
        responseMimeType: String? = null,
        responseSchema: Schema? = null
    ): String {
        val primaryModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                this.temperature = temperature
                this.maxOutputTokens = 4096
                if (responseMimeType != null) this.responseMimeType = responseMimeType
                if (responseSchema != null) this.responseSchema = responseSchema
                this.thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val buffer = StringBuilder()
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $PRIMARY_MODEL timed out; failing over to $FALLBACK_MODEL")
            runFallbackModel(prompt, temperature, responseMimeType, responseSchema)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.w(TAG, "Primary model $PRIMARY_MODEL error (${e.message}); attempting $FALLBACK_MODEL")
            }
            runFallbackModel(prompt, temperature, responseMimeType, responseSchema)
        }
    }

    private suspend fun runFallbackModel(
        prompt: String,
        temperature: Float,
        responseMimeType: String?,
        responseSchema: Schema?
    ): String {
        val fallbackModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                this.temperature = temperature
                this.maxOutputTokens = 4096
                if (responseMimeType != null) this.responseMimeType = responseMimeType
                if (responseSchema != null) this.responseSchema = responseSchema
                this.thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            val buffer = StringBuilder()
            fallbackModel.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun generateJsonWithFailover(
        prompt: String,
        temperature: Float = 0.7f
    ): JSONObject = withContext(Dispatchers.IO) {
        val raw = generateTextWithFailover(
            prompt = prompt,
            temperature = temperature,
            responseMimeType = "application/json"
        )
        extractJsonObject(raw)
    }

    private fun extractJsonObject(raw: String): JSONObject {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val startIdx = trimmed.indexOf('{')
        val endIdx = trimmed.lastIndexOf('}')
        val slice = if (startIdx >= 0 && endIdx > startIdx) {
            trimmed.substring(startIdx, endIdx + 1)
        } else {
            trimmed
        }
        return JSONObject(slice)
    }

    /**
     * Generates stylized shayari or poetry via Firebase AI Logic.
     */
    suspend fun generateShayari(
        topic: String,
        emotion: String,
        language: String,
        authorPenName: String,
        style: PoetryStyle = PoetryStyle.GHAZAL
    ): Result<String> = withContext(Dispatchers.IO) {
        val langPrompt = when (language.lowercase()) {
            "urdu" -> "Urdu (Hindustani/Urdu poetic vocabulary in Devanagari or Nastaliq script)"
            "hindi" -> "Hindi (written in Devanagari script)"
            "odia" -> "Odia (written in pure Odia script ଓଡ଼ିଆ)"
            else -> "English with refined poetic diction"
        }

        val promptText = """
            You are a revered master poet (Ustād-e-Shāyari) and literary craftsman.
            Language: $langPrompt
            Topic / Inspiration: "$topic"
            Emotion / Mood: "$emotion"
            Author Pen Name (Takhallus): "$authorPenName"
            Poetic Style / Form: ${style.displayName} (${style.description})

            Style & Metrical Constraints:
            - ${style.promptInstruction}
            - Maintain pristine rhythm, evocative imagery, and resonant cadence.
            - Do NOT output any preamble, markdown code fences, or conversational text.
            - Output strictly the poem lines. If the poem is in Hindi, Urdu, or Odia, add a brief 1-line English translation beneath it with the prefix "English: ".
        """.trimIndent()

        try {
            val text = generateTextWithFailover(prompt = promptText, temperature = 0.8f)
            if (text.isNotBlank()) {
                Result.success(text)
            } else {
                Result.failure(Exception("AI returned an empty poetic response. Please try again."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateShayari failed", e)
            Result.failure(Exception("AI composition failed: ${e.localizedMessage ?: "Network or App Check error"}"))
        }
    }

    /**
     * Deep scholarly literary breakdown of a couplet using structured JSON via Firebase AI Logic.
     */
    suspend fun analyzePoetryWithHighThinking(
        shayariText: String,
        language: String
    ): Result<PoeticAnalysisResult> = withContext(Dispatchers.IO) {
        val analysisSchema = Schema.obj(
            properties = mapOf(
                "behrMeter" to Schema.string("Rhythm, cadence or classical meter explanation"),
                "radif" to Schema.string("Repeating word or refrain"),
                "qaafiya" to Schema.string("Rhyming syllable or phoneme"),
                "takhallus" to Schema.string("Pen name invocation or poetic voice"),
                "emotionalWeight" to Schema.string("Core Ras / emotion and depth"),
                "literaryCommentary" to Schema.string("2-3 sentence literary commentary on imagery and craft")
            )
        )

        val prompt = """
            Perform a profound, scholarly literary breakdown of this poem/couplet:
            "$shayariText"
            Language: $language
            Return all requested fields accurately.
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.4f,
                responseMimeType = "application/json",
                responseSchema = analysisSchema
            )
            val jsonObj = extractJsonObject(raw)
            val result = PoeticAnalysisResult(
                behrMeter = jsonObj.optString("behrMeter", "Measured classical meter"),
                radif = jsonObj.optString("radif", "Resonant closing refrain"),
                qaafiya = jsonObj.optString("qaafiya", "Harmonic internal rhyme"),
                takhallus = jsonObj.optString("takhallus", "Implicit poetic signature"),
                emotionalWeight = jsonObj.optString("emotionalWeight", "Intense emotional yearning"),
                literaryCommentary = jsonObj.optString("literaryCommentary", "Rich in subtext and nuanced imagery.")
            )
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "analyzePoetryWithHighThinking failed", e)
            Result.failure(Exception("Poetic analysis failed: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * SORT, SCORE & DECIDE:
     * Calibrated yes/no checks (publishReady, meterValid, originalityPass),
     * automatic category/mood sorting, 4-axis rubric scoring (0-100), and final decision verdict.
     */
    suspend fun scoreAndDecidePoetry(
        shayariText: String,
        language: String,
        shayariId: String = "draft_${System.currentTimeMillis()}"
    ): Result<PoeticRubricResult> = withContext(Dispatchers.IO) {
        val rubricSchema = Schema.obj(
            properties = mapOf(
                "publishReady" to Schema.boolean("Calibrated yes/no decision: safe, coherent, and ready for publication"),
                "meterValid" to Schema.boolean("Calibrated yes/no check: exhibits rhythmic/metrical balance"),
                "originalityPass" to Schema.boolean("Calibrated yes/no check: fresh poetic expression, not spam or cliché"),
                "category" to Schema.enumeration(
                    values = listOf("love", "nature", "sorrow", "inspiration", "mystic", "friendship", "life", "philosophy"),
                    description = "Primary literary category"
                ),
                "mood" to Schema.enumeration(
                    values = listOf("ishq", "dard", "hausla", "dosti", "sufi", "yaadein"),
                    description = "Dominant emotional Ras/mood"
                ),
                "recommendedStyle" to Schema.string("Closest poetic form (e.g., Ghazal, Sher, Doha, Haiku, Free Verse, Rubai)"),
                "imageryScore" to Schema.integer("Rubric score 0 to 100 for vivid metaphor & sensory imagery"),
                "rhythmScore" to Schema.integer("Rubric score 0 to 100 for cadence, bahr, and musical flow"),
                "emotionalDepthScore" to Schema.integer("Rubric score 0 to 100 for resonance and emotional impact"),
                "originalityScore" to Schema.integer("Rubric score 0 to 100 for craft originality"),
                "overallScore" to Schema.integer("Weighted composite rubric score 0 to 100"),
                "verdict" to Schema.enumeration(
                    values = listOf("FEATURE", "APPROVE", "REVISE", "FLAG"),
                    description = "Final editorial decision: FEATURE (>=85), APPROVE (65-84), REVISE (40-64), FLAG (unsafe/spam/<40)"
                ),
                "rationale" to Schema.string("Concise 2-sentence calibrated explanation of the rubric scores and decision"),
                "improvementTips" to Schema.array(
                    items = Schema.string("Concrete craft suggestion"),
                    description = "Up to 3 actionable poetic craft improvements"
                )
            )
        )

        val prompt = """
            You are the chief literary editor and rubric evaluator for Kavya Setu (Hindi, Urdu, Odia, and English poetry).
            Evaluate the following submission strictly using calibrated editorial standards:
            - Be honest and discriminating across the 0-100 scale (do not inflate weak or spam text).
            - Flag spam, abusive text, URLs, or gibberish with publishReady=false and verdict="FLAG".
            - Sort it into the best category and mood.

            Language: $language
            Submission:
            "$shayariText"
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.2f,
                responseMimeType = "application/json",
                responseSchema = rubricSchema
            )
            val json = extractJsonObject(raw)
            val tipsArray = json.optJSONArray("improvementTips")
            val tips = mutableListOf<String>()
            if (tipsArray != null) {
                for (i in 0 until tipsArray.length()) {
                    val tip = tipsArray.optString(i).trim()
                    if (tip.isNotBlank()) tips.add(tip)
                }
            }

            val imagery = json.optInt("imageryScore", 70).coerceIn(0, 100)
            val rhythm = json.optInt("rhythmScore", 70).coerceIn(0, 100)
            val depth = json.optInt("emotionalDepthScore", 70).coerceIn(0, 100)
            val originality = json.optInt("originalityScore", 70).coerceIn(0, 100)
            val overall = json.optInt("overallScore", (imagery + rhythm + depth + originality) / 4).coerceIn(0, 100)
            val verdict = json.optString("verdict", "APPROVE").uppercase().let {
                if (it in setOf("FEATURE", "APPROVE", "REVISE", "FLAG")) it else "APPROVE"
            }

            Result.success(
                PoeticRubricResult(
                    id = "eval_${UUID.randomUUID().toString().take(8)}",
                    shayariId = shayariId,
                    excerpt = shayariText.trim().take(360),
                    language = language.lowercase().ifBlank { "hindi" },
                    publishReady = json.optBoolean("publishReady", verdict == "FEATURE" || verdict == "APPROVE"),
                    meterValid = json.optBoolean("meterValid", rhythm >= 65),
                    originalityPass = json.optBoolean("originalityPass", originality >= 60),
                    category = json.optString("category", "love").lowercase(),
                    mood = json.optString("mood", "ishq").lowercase(),
                    recommendedStyle = json.optString("recommendedStyle", "Ghazal"),
                    imageryScore = imagery,
                    rhythmScore = rhythm,
                    emotionalDepthScore = depth,
                    originalityScore = originality,
                    overallScore = overall,
                    verdict = verdict,
                    rationale = json.optString("rationale", "Evaluated on imagery, rhythm, depth, and originality."),
                    improvementTips = tips.take(3),
                    timestamp = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "scoreAndDecidePoetry failed", e)
            Result.failure(Exception("AI rubric scoring failed: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * SMART SEARCH & MATCH:
     * Performs cross-lingual semantic search & similarity ranking across the local SQLite catalog.
     */
    suspend fun semanticSearchAndMatch(
        query: String,
        catalog: List<Shayari>
    ): Result<SemanticSearchResponse> = withContext(Dispatchers.IO) {
        if (query.isBlank() || catalog.isEmpty()) {
            return@withContext Result.failure(Exception("Provide a search intent and non-empty poetry catalog."))
        }

        val candidates = catalog.take(35)
        val byId = candidates.associateBy { it.id }

        val matchSchema = Schema.obj(
            properties = mapOf(
                "intentSummary" to Schema.string("1-sentence summary of the emotional/thematic intent extracted from the user query"),
                "matches" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "shayariId" to Schema.string("Exact ID from the provided catalog"),
                            "similarityScore" to Schema.integer("Semantic match percentage 0 to 100"),
                            "matchReason" to Schema.string("Brief 1-sentence reason explaining the semantic/metaphorical match"),
                            "matchedThemes" to Schema.array(
                                items = Schema.string("Matched theme keyword"),
                                description = "2-4 semantic concepts linking query and verse"
                            )
                        )
                    ),
                    description = "Top 1 to 8 matching poems sorted by descending similarityScore"
                )
            )
        )

        val catalogDigest = candidates.joinToString("\n") { s ->
            val preview = s.lines.replace("\n", " / ").take(140)
            val eng = s.translationEnglish.replace("\n", " ").take(120)
            "- ID=${s.id} | Author=${s.author} | Lang=${s.language} | Category=${s.category} | Emotion=${s.emotion} | Tags=${s.tags} | Verse=\"$preview\" | Meaning=\"$eng\""
        }

        val prompt = """
            You are a multilingual semantic search & similarity matcher for Kavya Setu (Urdu, Hindi, Odia, English poetry).
            Match the user's natural-language query to the most semantically resonant poems from the catalog below,
            even when the query is in a different language or describes a feeling, metaphor, or situation rather than exact keywords.

            User Query: "$query"

            Catalog:
            $catalogDigest

            Return ONLY poems whose shayariId appears verbatim in the catalog, ordered from highest to lowest similarityScore.
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.2f,
                responseMimeType = "application/json",
                responseSchema = matchSchema
            )
            val json = extractJsonObject(raw)
            val summary = json.optString("intentSummary", "Matched verses by poetic theme and emotional resonance.")
            val arr = json.optJSONArray("matches")
            val ranked = mutableListOf<SemanticMatchItem>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("shayariId")
                    val poem = byId[id] ?: continue
                    val score = obj.optInt("similarityScore", 70).coerceIn(0, 100)
                    val reason = obj.optString("matchReason", "Strong thematic alignment.")
                    val themesArr = obj.optJSONArray("matchedThemes")
                    val themes = mutableListOf<String>()
                    if (themesArr != null) {
                        for (t in 0 until themesArr.length()) {
                            val theme = themesArr.optString(t).trim()
                            if (theme.isNotBlank()) themes.add(theme)
                        }
                    }
                    if (ranked.none { it.shayari.id == poem.id }) {
                        ranked.add(
                            SemanticMatchItem(
                                shayari = poem,
                                similarityScore = score,
                                matchReason = reason,
                                matchedThemes = themes.take(4)
                            )
                        )
                    }
                }
            }
            Result.success(
                SemanticSearchResponse(
                    query = query.trim(),
                    intentSummary = summary,
                    matches = ranked.sortedByDescending { it.similarityScore }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "semanticSearchAndMatch failed", e)
            Result.failure(Exception("Smart semantic search failed: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * Fast Rhyming & Qaafiya Assistant using Firebase AI Logic.
     */
    suspend fun findRhymesAndQaafiya(
        seedWord: String,
        language: String
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val prompt = """
            Give me a list of 8 musical rhyming words (Qaafiya / Tukbandi) for the word "$seedWord" in $language.
            Return ONLY the rhyming words separated by commas, nothing else.
        """.trimIndent()

        try {
            val text = generateTextWithFailover(prompt = prompt, temperature = 0.5f)
            val list = text.split(",", "\n")
                .map { it.trim().removePrefix("-").removePrefix("•").trim() }
                .filter { it.isNotBlank() }
                .distinct()
            if (list.isNotEmpty()) Result.success(list)
            else Result.failure(Exception("No rhyming suggestions returned."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "findRhymesAndQaafiya failed", e)
            Result.failure(Exception("Rhyme search failed: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * Runtime AI Card Background Image generation using Firebase AI Logic (`gemini-3.1-flash-image-preview`).
     */
    suspend fun generateCardBackground(
        themeDescription: String,
        imageSize: String = "1K",
        aspectRatio: String = "1:1"
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        val prompt = "Aesthetic fine-art wallpaper for a $aspectRatio poetry card, dark ambient mood: $themeDescription, ethereal textures, subtle antique gold ink glow, no text, clean canvas suitable for overlaying typography"

        try {
            val imageModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = IMAGE_MODEL,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.TEXT, ResponseModality.IMAGE)
                }
            )
            val response = withTimeout(45_000L) {
                imageModel.generateContent(prompt)
            }
            val bitmap = response.candidates.firstOrNull()?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image

            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(Exception("No image returned from Gemini AI."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateCardBackground failed", e)
            Result.failure(Exception("Card art generation failed: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * Multilingual translation between Urdu, Hindi, Odia, and English via Firebase AI Logic.
     */
    suspend fun translateShayari(
        lines: String,
        targetLanguage: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val targetDesc = when (targetLanguage.lowercase()) {
            "urdu" -> "Urdu poetic diction"
            "hindi" -> "Hindi in Devanagari script with poetic sensibility"
            "odia" -> "Odia in Odia script (ଓଡ଼ିଆ) preserving rhythmic cadence"
            else -> "English preserving poetic tone"
        }

        val prompt = "Translate this poetic couplet into $targetDesc. Output ONLY the translated lines:\n\"$lines\""
        try {
            val txt = generateTextWithFailover(prompt = prompt, temperature = 0.4f)
            if (txt.isNotBlank()) Result.success(txt)
            else Result.failure(Exception("Empty translation returned."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "translateShayari failed", e)
            Result.failure(e)
        }
    }

    data class PronunciationHintItem(
        val word: String,
        val phoneticGuide: String,
        val nuqtaOrIzafatNote: String
    )

    data class TransliterationResult(
        val scriptCode: String,
        val transliteratedLines: String,
        val hints: List<PronunciationHintItem>
    )

    /**
     * Multi-script phonetic transliteration + Nuqta & Izafat pronunciation breakdown via Firebase AI Logic.
     */
    suspend fun transliterateAndPronunciation(
        lines: String,
        targetScript: String
    ): Result<TransliterationResult> = withContext(Dispatchers.IO) {
        val scriptLabel = when (targetScript.lowercase()) {
            "hindi" -> "Hindi Devanagari script (preserving Nuqta dots like क़, ख़, ग़, ज़, फ़ accurately)"
            "urdu" -> "Urdu Nastaliq/Perso-Arabic script"
            "odia" -> "Odia script (ଓଡ଼ିଆ ଲିପି preserving phonetic flow)"
            "roman" -> "Readable Roman Hindustani transliteration with long-vowel markers where helpful"
            else -> "Devanagari script"
        }

        val schema = Schema.obj(
            properties = mapOf(
                "transliteratedLines" to Schema.string("Phonetic transliteration of the exact poem lines into the requested script without translating the meaning"),
                "hints" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "word" to Schema.string("Word with Nuqta (क़/ख़/ग़/ज़/फ़), Izafat (-e-), or delicate classical pronunciation"),
                            "phoneticGuide" to Schema.string("Clear spoken syllable breakdown"),
                            "nuqtaOrIzafatNote" to Schema.string("Brief 1-line note on Nuqta throat/lip articulation or Izafat pause")
                        )
                    ),
                    description = "Up to 4 key pronunciation hints"
                )
            )
        )

        val prompt = """
            Phonetic-transliterate (DO NOT translate meaning; keep the original words' sounds intact) the verse below into $scriptLabel.
            Preserve line breaks. Also identify up to 4 words needing Nuqta or Izafat pronunciation care.
            Verse:
            "$lines"
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.2f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            val transliterated = json.optString("transliteratedLines", "").trim()
            val hintsArr = json.optJSONArray("hints")
            val hints = mutableListOf<PronunciationHintItem>()
            if (hintsArr != null) {
                for (i in 0 until hintsArr.length()) {
                    val item = hintsArr.optJSONObject(i) ?: continue
                    val w = item.optString("word").trim()
                    val guide = item.optString("phoneticGuide").trim()
                    val note = item.optString("nuqtaOrIzafatNote").trim()
                    if (w.isNotBlank() && guide.isNotBlank()) {
                        hints.add(PronunciationHintItem(w, guide, note))
                    }
                }
            }
            if (transliterated.isNotBlank()) {
                Result.success(TransliterationResult(targetScript, transliterated, hints))
            } else {
                Result.failure(Exception("Empty transliteration response"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "transliterateAndPronunciation fallback: ${e.message}")
            Result.failure(e)
        }
    }

    data class BaitBaziAiTurn(
        val lines: String,
        val poet: String,
        val language: String
    )

    /**
     * Generates a classical Bait-Bazi response couplet beginning with [requiredLetter].
     */
    suspend fun generateBaitBaziResponse(
        requiredLetter: Char,
        language: String,
        avoidExcerpts: List<String> = emptyList()
    ): Result<BaitBaziAiTurn> = withContext(Dispatchers.IO) {
        val schema = Schema.obj(
            properties = mapOf(
                "lines" to Schema.string("A classic 2-line couplet strictly beginning with the sound/letter '$requiredLetter'"),
                "poet" to Schema.string("Author name or 'Ustad AI'"),
                "language" to Schema.string("Language code: hindi, urdu, odia, or english")
            )
        )
        val prompt = """
            We are playing classical Bait-Bazi (poetry chain duel).
            Recite a resonant 2-line couplet in $language that starts cleanly with the letter/sound '$requiredLetter'.
            Avoid repeating these recent snippets: ${avoidExcerpts.takeLast(4).joinToString(" | ")}
        """.trimIndent()
        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.75f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            val lines = json.optString("lines", "").trim()
            val poet = json.optString("poet", "Ustad Sukhanwar").trim()
            val lang = json.optString("language", language).lowercase().ifBlank { language }
            if (lines.isNotBlank()) Result.success(BaitBaziAiTurn(lines, poet, lang))
            else Result.failure(Exception("No Bait-Bazi couplet returned"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "generateBaitBaziResponse failed: ${e.message}")
            Result.failure(e)
        }
    }

    data class DictationAssistantResult(
        val polishedLines: String,
        val detectedQafiya: String,
        val detectedRadif: String,
        val meterNote: String,
        val suggestedQafiyaWords: List<String>,
        val nextMisraSuggestion: String
    )

    /**
     * Cleans raw spoken dictation into metered couplet lines and suggests matching Qafiya & Radif.
     */
    suspend fun refineVoiceDictatedShayari(
        spokenTranscript: String,
        language: String,
        penName: String
    ): Result<DictationAssistantResult> = withContext(Dispatchers.IO) {
        val schema = Schema.obj(
            properties = mapOf(
                "polishedLines" to Schema.string("Refined, punctuated couplet lines preserving the poet's voice"),
                "detectedQafiya" to Schema.string("Identified Qafiya rhyme stem"),
                "detectedRadif" to Schema.string("Identified Radif closing refrain word(s)"),
                "meterNote" to Schema.string("Concise Behr / cadence feedback"),
                "suggestedQafiyaWords" to Schema.array(
                    items = Schema.string("Rhyming Qafiya word matching the spoken line"),
                    description = "6 musical Qafiya rhyme suggestions"
                ),
                "nextMisraSuggestion" to Schema.string("A harmonious second Misra (line) completing the couplet using matching Qafiya and Radif")
            )
        )
        val prompt = """
            A poet just dictated raw spoken verse in $language (pen name: "$penName"):
            "$spokenTranscript"

            Clean up speech-to-text punctuation, preserve their authentic meaning, extract the Qafiya & Radif,
            give 6 matching Qafiya rhyme words, and propose a rhythmic completing second Misra.
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.55f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            val arr = json.optJSONArray("suggestedQafiyaWords")
            val rhymes = mutableListOf<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val w = arr.optString(i).trim()
                    if (w.isNotBlank()) rhymes.add(w)
                }
            }
            val polished = json.optString("polishedLines", spokenTranscript).trim().ifBlank { spokenTranscript }
            Result.success(
                DictationAssistantResult(
                    polishedLines = polished,
                    detectedQafiya = json.optString("detectedQafiya", "—"),
                    detectedRadif = json.optString("detectedRadif", "—"),
                    meterNote = json.optString("meterNote", "Balanced conversational cadence"),
                    suggestedQafiyaWords = rhymes,
                    nextMisraSuggestion = json.optString("nextMisraSuggestion", "")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "refineVoiceDictatedShayari failed: ${e.message}")
            Result.failure(e)
        }
    }

    data class TranslatedContentPayload(
        val languageCode: String, // "en", "hi", "or"
        val title: String,
        val body: String,
        val script: String // "Latn", "Deva", "Orya"
    )

    /**
     * Translates a poem/couplet into the requested target language (`en`, `hi`, `or`)
     * using structured JSON output via Firebase AI Logic so it can be cached in Room `content_translations`.
     */
    suspend fun translateShayariToTargetLanguage(
        shayari: Shayari,
        targetLangCode: String
    ): Result<TranslatedContentPayload> = withContext(Dispatchers.IO) {
        val code = when (targetLangCode.trim().lowercase()) {
            "hi", "hindi" -> "hi"
            "or", "odia" -> "or"
            else -> "en"
        }
        val (langLabel, scriptCode, scriptInstruction) = when (code) {
            "hi" -> Triple("Hindi", "Deva", "Devanagari script (हिन्दी)")
            "or" -> Triple("Odia", "Orya", "Odia script (ଓଡ଼ିଆ)")
            else -> Triple("English", "Latn", "refined poetic English (Latin script)")
        }

        val schema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Evocative 3-6 word poetic title in $langLabel ($scriptInstruction)"),
                "body" to Schema.string("Faithful, lyrical translation of the full poem/couplet in $langLabel ($scriptInstruction)")
            )
        )

        val prompt = """
            Translate the following poetry/shayari by ${shayari.author} (originally in ${shayari.language}, category: ${shayari.category})
            into lyrical $langLabel written strictly in $scriptInstruction.
            Preserve the metaphor, emotional resonance, and line breaks.

            Original Verse:
            "${shayari.lines}"
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.35f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            val body = json.optString("body", "").trim()
            val title = json.optString("title", "").trim().ifBlank {
                body.lines().firstOrNull()?.take(42) ?: shayari.author
            }
            if (body.isNotBlank()) {
                Result.success(
                    TranslatedContentPayload(
                        languageCode = code,
                        title = title,
                        body = body,
                        script = scriptCode
                    )
                )
            } else {
                Result.failure(Exception("Empty translation returned for $langLabel"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "translateShayariToTargetLanguage($code) failed: ${e.message}")
            Result.failure(e)
        }
    }

    data class JugalbandiReplyPayload(
        val replyLines: String,
        val ustaadPersona: String,
        val language: String,
        val translationEnglish: String,
        val translationHindi: String,
        val translationOdia: String,
        val bahrAndRhymeNote: String
    )

    /**
     * AI Poetic Jugalbandi (Jawab-e-Shikwa / Co-Writing Companion) via Firebase AI Logic.
     * Composes a matching response couplet echoing the user's verse's mood, meter, and imagery,
     * along with English, Hindi, and Odia translations.
     */
    suspend fun generateJugalbandiReply(
        seedLines: String,
        language: String,
        personaStyle: String = "Mirza Ghalib"
    ): Result<JugalbandiReplyPayload> = withContext(Dispatchers.IO) {
        val schema = Schema.obj(
            properties = mapOf(
                "replyLines" to Schema.string("A lyrical 2-line response couplet (Jawab-e-Sher) in the requested language and persona style"),
                "translationEnglish" to Schema.string("Refined 1-2 line English poetic translation of the response couplet"),
                "translationHindi" to Schema.string("Devanagari Hindi translation of the response couplet"),
                "translationOdia" to Schema.string("Odia script (ଓଡ଼ିଆ) translation of the response couplet"),
                "bahrAndRhymeNote" to Schema.string("1-sentence note from the Ustaad explaining how the response echoes the user's Qafiya, Radif, or emotional Ras")
            )
        )

        val langInstruction = when (language.lowercase().trim()) {
            "odia", "or" -> "Odia (written in pure Odia script ଓଡ଼ିଆ)"
            "english", "en" -> "English with classical poetic cadence"
            "urdu" -> "Urdu poetic diction in Devanagari script"
            else -> "Hindi/Urdu in Devanagari script"
        }

        val prompt = """
            You are $personaStyle participating in an intimate poetic Jugalbandi (Jawab-e-Sher) in Kavya Setu.
            The poet has recited this couplet:
            "$seedLines"

            Compose a resonant 2-line response couplet (Jawab-e-Sher) in $langInstruction that directly answers or elevates their metaphor and matches their emotional cadence.
            Also provide accurate translations of your response couplet in English, Hindi (Devanagari), and Odia (ଓଡ଼ିଆ).
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.72f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            val reply = json.optString("replyLines", "").trim()
            if (reply.isNotBlank()) {
                Result.success(
                    JugalbandiReplyPayload(
                        replyLines = reply,
                        ustaadPersona = personaStyle,
                        language = language.lowercase().trim(),
                        translationEnglish = json.optString("translationEnglish", "").trim(),
                        translationHindi = json.optString("translationHindi", "").trim(),
                        translationOdia = json.optString("translationOdia", "").trim(),
                        bahrAndRhymeNote = json.optString(
                            "bahrAndRhymeNote",
                            "Crafted to mirror the emotional Ras and cadence of your opening couplet."
                        ).trim()
                    )
                )
            } else {
                Result.failure(Exception("Ustaad returned an empty Jugalbandi response."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateJugalbandiReply failed", e)
            Result.failure(Exception("Jugalbandi co-writing failed: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    data class KavyaLensResult(
        val mode: String, // "SCENE_TO_POETRY" or "MANUSCRIPT_OCR"
        val visualMoodAndImagery: String,
        val primaryLines: String,
        val detectedOrChosenLanguage: String,
        val translationEnglish: String,
        val translationHindi: String,
        val translationOdia: String,
        val meterAndCraftNote: String
    )

    /**
     * Multimodal Kavya Lens:
     * - SCENE_TO_POETRY: Analyzes a photograph's mood, light, and setting to compose an original verse
     *   in the requested language with trilingual translations (`en`, `hi`, `or`).
     * - MANUSCRIPT_OCR: Digitizes/transcribes visible poetry or calligraphy from a photo or manuscript
     *   and translates it across English, Hindi, and Odia.
     */
    suspend fun analyzeImageWithKavyaLens(
        bitmap: Bitmap,
        mode: String = "SCENE_TO_POETRY",
        targetLanguage: String = "hindi"
    ): Result<KavyaLensResult> = withContext(Dispatchers.IO) {
        val scaledBitmap = runCatching {
            val maxDim = 1024
            if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
        }.getOrDefault(bitmap)

        val schema = Schema.obj(
            properties = mapOf(
                "visualMoodAndImagery" to Schema.string("1-2 sentence description of the visual atmosphere, colors, or manuscript script detected in the image"),
                "primaryLines" to Schema.string("The composed poem/couplet (for SCENE_TO_POETRY) or the digitized/transcribed poem lines (for MANUSCRIPT_OCR)"),
                "translationEnglish" to Schema.string("Lyrical English translation of the poem lines"),
                "translationHindi" to Schema.string("Devanagari Hindi translation of the poem lines"),
                "translationOdia" to Schema.string("Odia script (ଓଡ଼ିଆ) translation of the poem lines"),
                "meterAndCraftNote" to Schema.string("Brief note on the poetic meter (Bahr/Chhanda), script, or visual metaphor")
            )
        )

        val langDesc = when (targetLanguage.lowercase().trim()) {
            "odia", "or" -> "Odia (written in pure Odia script ଓଡ଼ିଆ)"
            "english", "en" -> "English with classical poetic cadence"
            "urdu" -> "Urdu poetic diction in Devanagari script"
            else -> "Hindi/Urdu in Devanagari script"
        }

        val promptText = if (mode == "MANUSCRIPT_OCR") {
            """
                You are Kavya Lens, a multilingual literary manuscript & calligraphy OCR specialist.
                Examine this image carefully:
                1. If poetic text, calligraphy, or a notebook verse is visible in the image, transcribe it faithfully into `primaryLines`.
                2. If the image is an artistic or symbolic canvas with minimal text, read any visible words and reconstruct the complete classical couplet in $langDesc.
                3. Provide faithful, lyrical translations in English, Hindi (Devanagari), and Odia (ଓଡ଼ିଆ), and describe the script and meter in `meterAndCraftNote`.
            """.trimIndent()
        } else {
            """
                You are Kavya Lens, a master visual poet for Kavya Setu.
                Gaze upon this photograph and absorb its lighting, colors, season, and emotional atmosphere.
                1. Describe the visual mood and poetic symbols you perceive in `visualMoodAndImagery`.
                2. Compose an evocative 2-to-4 line original poem/shayari in $langDesc inspired directly by this image in `primaryLines`.
                3. Provide lyrical translations of your verse in English, Hindi (Devanagari), and Odia (ଓଡ଼ିଆ), and explain your choice of metaphor and meter in `meterAndCraftNote`.
            """.trimIndent()
        }

        val multimodalInput = content {
            image(scaledBitmap)
            text(promptText)
        }

        try {
            val raw = try {
                val primaryModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = PRIMARY_MODEL,
                    generationConfig = generationConfig {
                        this.temperature = 0.65f
                        this.maxOutputTokens = 4096
                        this.responseMimeType = "application/json"
                        this.responseSchema = schema
                        this.thinkingConfig = thinkingConfig {
                            thinkingLevel = ThinkingLevel.LOW
                        }
                    }
                )
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    val buf = StringBuilder()
                    primaryModel.generateContentStream(multimodalInput).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buf.append(delta)
                    }
                    buf.toString().trim()
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                val fallbackModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = FALLBACK_MODEL,
                    generationConfig = generationConfig {
                        this.temperature = 0.65f
                        this.maxOutputTokens = 4096
                        this.responseMimeType = "application/json"
                        this.responseSchema = schema
                        this.thinkingConfig = thinkingConfig {
                            thinkingLevel = ThinkingLevel.MINIMAL
                        }
                    }
                )
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val buf = StringBuilder()
                    fallbackModel.generateContentStream(multimodalInput).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buf.append(delta)
                    }
                    buf.toString().trim()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fallbackModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = FALLBACK_MODEL,
                    generationConfig = generationConfig {
                        this.temperature = 0.65f
                        this.maxOutputTokens = 4096
                        this.responseMimeType = "application/json"
                        this.responseSchema = schema
                        this.thinkingConfig = thinkingConfig {
                            thinkingLevel = ThinkingLevel.MINIMAL
                        }
                    }
                )
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val buf = StringBuilder()
                    fallbackModel.generateContentStream(multimodalInput).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buf.append(delta)
                    }
                    buf.toString().trim()
                }
            }

            val json = extractJsonObject(raw)
            val lines = json.optString("primaryLines", "").trim()
            if (lines.isNotBlank()) {
                Result.success(
                    KavyaLensResult(
                        mode = mode,
                        visualMoodAndImagery = json.optString("visualMoodAndImagery", "Rich atmospheric imagery captured through Kavya Lens.").trim(),
                        primaryLines = lines,
                        detectedOrChosenLanguage = targetLanguage.lowercase().trim(),
                        translationEnglish = json.optString("translationEnglish", "").trim(),
                        translationHindi = json.optString("translationHindi", "").trim(),
                        translationOdia = json.optString("translationOdia", "").trim(),
                        meterAndCraftNote = json.optString("meterAndCraftNote", "Crafted in balanced classical cadence.").trim()
                    )
                )
            } else {
                Result.failure(Exception("Kavya Lens returned an empty verse."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "analyzeImageWithKavyaLens failed", e)
            Result.failure(Exception("Kavya Lens analysis failed: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    data class MushairaPodcastEpisode(
        val episodeTitle: String,
        val adabHostIntro: String,
        val ustaadCriticCommentary: String,
        val trilingualSpotlight: String,
        val closingTarannumCue: String
    )

    /**
     * Generates a 2-Host "Story Behind the Sher" Mushaira Podcast script via Firebase AI Logic.
     */
    suspend fun generateMushairaPodcastEpisode(
        shayari: Shayari,
        hostLanguage: String = "english"
    ): Result<MushairaPodcastEpisode> = withContext(Dispatchers.IO) {
        val schema = Schema.obj(
            properties = mapOf(
                "episodeTitle" to Schema.string("Evocative podcast episode title"),
                "adabHostIntro" to Schema.string("Host 1 (Aarav - Adab Narrator): 2-3 sentences setting the historical and emotional stage for the verse"),
                "ustaadCriticCommentary" to Schema.string("Host 2 (Ustaad Zoya - Literary Critic): 2-3 sentences unpacking the core metaphor (Istiara), wordplay, and rhythm"),
                "trilingualSpotlight" to Schema.string("How this emotion resonates across Hindi/Urdu, Odia, and English traditions"),
                "closingTarannumCue" to Schema.string("1-sentence dramatic introduction inviting the listener to hear the verse recited over the Tanpura drone")
            )
        )

        val langLabel = when (hostLanguage.lowercase().trim()) {
            "hi", "hindi" -> "conversational poetic Hindi (Devanagari)"
            "or", "odia" -> "expressive literary Odia (ଓଡ଼ିଆ)"
            else -> "warm, eloquent English with classical Urdu/Hindi and Odia literary terms"
        }

        val prompt = """
            Create an engaging 2-host "Story Behind the Sher" (शेर की दास्तान / ପଦ ପଛର କାହାଣୀ) audio podcast episode in $langLabel
            for the following verse by ${shayari.author}:
            "${shayari.lines}"
            Category: ${shayari.category} | Emotion: ${shayari.emotion}
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.65f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            Result.success(
                MushairaPodcastEpisode(
                    episodeTitle = json.optString("episodeTitle", "The Story Behind ${shayari.author}'s Verse").trim(),
                    adabHostIntro = json.optString("adabHostIntro", "Welcome to Mehfil-e-Sukhan. Today we explore a timeless couplet by ${shayari.author}.").trim(),
                    ustaadCriticCommentary = json.optString("ustaadCriticCommentary", "Notice how every syllable balances longing with quiet dignity.").trim(),
                    trilingualSpotlight = json.optString("trilingualSpotlight", "This sentiment bridges the Urdu Ghazal, Odia Chhanda, and English lyric.").trim(),
                    closingTarannumCue = json.optString("closingTarannumCue", "Let the Tanpura resonate as we listen to the couplet in full.").trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateMushairaPodcastEpisode failed", e)
            Result.failure(Exception("Podcast episode generation failed: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    data class DiwanForewordPayload(
        val diwanTitle: String,
        val epigraphCouplet: String,
        val forewordParagraph: String,
        val chapterDedication: String
    )

    /**
     * Generates an AI Foreword & Epigraph for the Personal Diwan & QR Anthology Chapbook Builder.
     */
    suspend fun generateDiwanForeword(
        diwanTitle: String,
        themeDescription: String,
        language: String,
        poetName: String
    ): Result<DiwanForewordPayload> = withContext(Dispatchers.IO) {
        val schema = Schema.obj(
            properties = mapOf(
                "epigraphCouplet" to Schema.string("A 2-line opening epigraph couplet blessing the anthology"),
                "forewordParagraph" to Schema.string("A refined 3-sentence literary foreword introducing the poet's anthology and themes"),
                "chapterDedication" to Schema.string("A poetic 1-line dedication for the cover page")
            )
        )

        val prompt = """
            Write an elevated literary foreword, opening epigraph couplet, and cover dedication in $language
            for a personal poetry anthology (Diwan / Chapbook) titled "$diwanTitle" curated by $poetName.
            Anthology Theme: "$themeDescription".
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.7f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            Result.success(
                DiwanForewordPayload(
                    diwanTitle = diwanTitle,
                    epigraphCouplet = json.optString("epigraphCouplet", "").trim(),
                    forewordParagraph = json.optString("forewordParagraph", "").trim(),
                    chapterDedication = json.optString("chapterDedication", "").trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateDiwanForeword failed", e)
            Result.failure(Exception("Diwan foreword generation failed: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    data class SherCompletionSuggestion(
        val misraSani: String,
        val qafiyaUsed: String,
        val craftNote: String
    )

    data class SherCompletionCoachResult(
        val detectedRadif: String,
        val detectedQafiya: String,
        val meterNote: String,
        val suggestions: List<SherCompletionSuggestion>
    )

    /**
     * Interactive Sher Completion & Rhyme Coach: suggests Misra-e-Sani matching Qafiya & Radif.
     */
    suspend fun suggestSecondLineCompletions(
        firstLine: String,
        partialSecondLine: String,
        language: String,
        emotion: String
    ): Result<SherCompletionCoachResult> = withContext(Dispatchers.IO) {
        val suggestionItemSchema = Schema.obj(
            properties = mapOf(
                "misraSani" to Schema.string("Complete evocative second line matching the meter, Qafiya rhyme, and Radif refrain"),
                "qafiyaUsed" to Schema.string("The rhyming Qafiya word used near the end of this line"),
                "craftNote" to Schema.string("Brief 1-sentence note explaining why the imagery and cadence fit")
            )
        )
        val schema = Schema.obj(
            properties = mapOf(
                "detectedRadif" to Schema.string("Repeating refrain word or phrase (or 'Free Rhyme' if none)"),
                "detectedQafiya" to Schema.string("Core rhyming syllable/ending sound from the first line"),
                "meterNote" to Schema.string("Cadence and syllable balance summary"),
                "suggestions" to Schema.array(
                    items = suggestionItemSchema,
                    description = "Exactly 3 poetic Misra-e-Sani suggestions"
                )
            )
        )

        val prompt = """
            You are an Ustad-e-Shayari (master ghazal & poetry mentor).
            Given this Misra-e-Ula (opening line) in $language (Mood: $emotion):
            "$firstLine"
            Optional draft direction from the poet for line 2: "${partialSecondLine.ifBlank { "none" }}"

            Analyze its closing Radif and Qafiya syllable pattern, then compose 3 distinct, emotionally resonant second-line (Misra-e-Sani) completions in $language script that match the rhythm and rhyme seamlessly.
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.75f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            val arr = json.optJSONArray("suggestions")
            val items = mutableListOf<SherCompletionSuggestion>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val line = obj.optString("misraSani", "").trim()
                    if (line.isNotBlank()) {
                        items.add(
                            SherCompletionSuggestion(
                                misraSani = line,
                                qafiyaUsed = obj.optString("qafiyaUsed", "").trim(),
                                craftNote = obj.optString("craftNote", "").trim()
                            )
                        )
                    }
                }
            }
            if (items.isNotEmpty()) {
                Result.success(
                    SherCompletionCoachResult(
                        detectedRadif = json.optString("detectedRadif", "Refrain").trim(),
                        detectedQafiya = json.optString("detectedQafiya", "Rhyme").trim(),
                        meterNote = json.optString("meterNote", "Balanced classical cadence.").trim(),
                        suggestions = items
                    )
                )
            } else {
                Result.failure(Exception("Rhyme Coach returned no suggestions. Try refining your first line."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "suggestSecondLineCompletions failed", e)
            Result.failure(Exception("Rhyme Coach failed: ${e.localizedMessage ?: "Network error"}"))
        }
    }

    data class PoeticWordDefinition(
        val word: String,
        val transliteration: String,
        val rootOrigin: String,
        val literalMeaning: String,
        val poeticUsage: String
    )

    /**
     * Word-by-Word Tap-to-Define literary lexicon lookup via Firebase AI Logic.
     */
    suspend fun definePoeticWord(
        word: String,
        verseContext: String,
        language: String
    ): Result<PoeticWordDefinition> = withContext(Dispatchers.IO) {
        val schema = Schema.obj(
            properties = mapOf(
                "transliteration" to Schema.string("Clear Roman phonetic pronunciation"),
                "rootOrigin" to Schema.string("Linguistic root (e.g., Persian/Arabic, Sanskrit Tatsama, Desaja Odia, or English)"),
                "literalMeaning" to Schema.string("Concise 1-sentence meaning in context"),
                "poeticUsage" to Schema.string("1-2 sentences on classical literary nuance or metaphor in poetry")
            )
        )

        val prompt = """
            Explain the literary word "$word" ($language) as used in this verse context:
            "$verseContext"
            Provide accurate pronunciation transliteration, linguistic root/origin, concise meaning, and poetic nuance.
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.35f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            Result.success(
                PoeticWordDefinition(
                    word = word,
                    transliteration = json.optString("transliteration", word).trim(),
                    rootOrigin = json.optString("rootOrigin", "Classical Literary").trim(),
                    literalMeaning = json.optString("literalMeaning", "").trim(),
                    poeticUsage = json.optString("poeticUsage", "").trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "definePoeticWord failed", e)
            Result.failure(Exception("Lexicon lookup failed: ${e.localizedMessage ?: "Network error"}"))
        }
    }

    data class PoeticPersonaInsight(
        val personaTitle: String,
        val literaryLineage: String,
        val insightSummary: String,
        val recommendedPoet: String
    )

    /**
     * Generates a personalized "Your Poetic Persona" summary for Profile Reading Insights.
     */
    suspend fun generatePoeticPersona(
        topLanguage: String,
        topEmotion: String,
        savedCount: Int,
        streakDays: Int,
        sampleLines: List<String>
    ): Result<PoeticPersonaInsight> = withContext(Dispatchers.IO) {
        val schema = Schema.obj(
            properties = mapOf(
                "personaTitle" to Schema.string("Evocative poetic archetype title, 3-5 words (e.g. 'Midnight Chhanda Wanderer')"),
                "literaryLineage" to Schema.string("Tradition blend matching the user's taste (e.g. 'Rekhta Ghazal & Bhakti Lyric')"),
                "insightSummary" to Schema.string("2-3 personalized sentences celebrating their reading sensibility and emotional resonance"),
                "recommendedPoet" to Schema.string("1 classical poet name from Hindi, Urdu, Odia, or English to explore next")
            )
        )

        val prompt = """
            Analyze this reader's literary profile in Kavya Setu:
            - Primary Language Affinity: $topLanguage
            - Dominant Emotional Rasa: $topEmotion
            - Saved Couplets: $savedCount | Current Poetic Streak: $streakDays days
            - Sample Liked Verses: ${sampleLines.take(3).joinToString(" | ")}

            Craft an insightful, uplifting "Poetic Persona" card.
        """.trimIndent()

        try {
            val raw = generateTextWithFailover(
                prompt = prompt,
                temperature = 0.65f,
                responseMimeType = "application/json",
                responseSchema = schema
            )
            val json = extractJsonObject(raw)
            Result.success(
                PoeticPersonaInsight(
                    personaTitle = json.optString("personaTitle", "Sufi Ink Wanderer").trim(),
                    literaryLineage = json.optString("literaryLineage", "Hindustani Ghazal & Odia Lyric").trim(),
                    insightSummary = json.optString("insightSummary", "").trim(),
                    recommendedPoet = json.optString("recommendedPoet", "Faiz Ahmad Faiz").trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generatePoeticPersona failed", e)
            Result.failure(Exception("Persona insight failed: ${e.localizedMessage ?: "Network error"}"))
        }
    }
}



