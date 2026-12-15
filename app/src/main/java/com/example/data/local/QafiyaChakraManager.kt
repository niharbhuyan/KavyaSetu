package com.example.data.local

import android.content.Context
import com.example.data.model.Shayari
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class QafiyaRhymeCluster(
    val id: String,
    val language: String,
    val title: String,
    val endingSound: String,
    val meterHint: String,
    val words: List<String>,
    val sampleRadif: String
)

data class SilsilaPoetNode(
    val id: String,
    val name: String,
    val nativeName: String,
    val era: String,
    val tradition: String,
    val city: String,
    val mentorOrPredecessorId: String?,
    val signatureThemes: List<String>,
    val favoriteMetaphors: List<String>,
    val vocabRichnessScore: Int,
    val sampleCouplet: String,
    val sampleLang: String
)

data class PronunciationCardItem(
    val id: String,
    val word: String,
    val scriptTag: String,
    val languageCode: String,
    val transliteration: String,
    val literalMeaning: String,
    val poeticUsageNote: String,
    val sampleLine: String
)

object QafiyaChakraManager {
    private const val PREFS_NAME = "kavya_qafiya_chakra_prefs"
    private const val KEY_DAILY_CLUSTER_ID = "daily_cluster_id"
    private const val KEY_CORPUS_WORDS = "corpus_words_json"

    private val _clusters = MutableStateFlow(seedClusters())
    val clusters: StateFlow<List<QafiyaRhymeCluster>> = _clusters.asStateFlow()

    private val _dailyFeaturedCluster = MutableStateFlow(_clusters.value.first())
    val dailyFeaturedCluster: StateFlow<QafiyaRhymeCluster> = _dailyFeaturedCluster.asStateFlow()

    private val _learnedFlashcardIds = MutableStateFlow<Set<String>>(emptySet())
    val learnedFlashcardIds: StateFlow<Set<String>> = _learnedFlashcardIds.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedLearned = prefs.getStringSet("learned_flashcards", emptySet()) ?: emptySet()
        _learnedFlashcardIds.value = savedLearned
        rotateDailyCluster(context)
    }

    fun rotateDailyCluster(context: Context, corpusPool: List<Shayari> = emptyList()) {
        val all = seedClusters().toMutableList()
        if (corpusPool.isNotEmpty()) {
            val dynamicWords = corpusPool
                .flatMap { it.lines.split(Regex("[\\s,।॥?!.;:\n]+")) }
                .map { it.trim() }
                .filter { it.length in 3..12 }
                .distinct()
                .take(12)
            if (dynamicWords.size >= 4) {
                all.add(
                    QafiyaRhymeCluster(
                        id = "corpus_live",
                        language = "hindi",
                        title = "Today's Feed Vocabulary",
                        endingSound = "Live Corpus",
                        meterHint = "Auto-indexed from today's verses",
                        words = dynamicWords,
                        sampleRadif = "मेहफ़िल में"
                    )
                )
            }
        }
        _clusters.value = all
        val daySeed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val pick = all[daySeed % all.size]
        _dailyFeaturedCluster.value = pick
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DAILY_CLUSTER_ID, pick.id)
            .apply()
    }

    fun toggleFlashcardLearned(context: Context, cardId: String) {
        val current = _learnedFlashcardIds.value.toMutableSet()
        if (!current.add(cardId)) current.remove(cardId)
        _learnedFlashcardIds.value = current
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet("learned_flashcards", current)
            .apply()
    }

    fun getLineagePoets(): List<SilsilaPoetNode> = listOf(
        SilsilaPoetNode(
            id = "mir",
            name = "Mir Taqi Mir",
            nativeName = "मीर तक़ी मीर",
            era = "1723–1810",
            tradition = "Dehlavi Classical Ghazal",
            city = "Agra & Delhi",
            mentorOrPredecessorId = null,
            signatureThemes = listOf("Tender Pathos", "Heartache", "Simplicity"),
            favoriteMetaphors = listOf("Dil (Heart)", "Ashk (Tears)", "Gali (Lane)"),
            vocabRichnessScore = 92,
            sampleCouplet = "पत्ता पत्ता बूटा बूटा हाल हमारा जाने है,\nजाने न जाने गुल ही न जाने बाग़ तो सारा जाने है।",
            sampleLang = "hindi"
        ),
        SilsilaPoetNode(
            id = "ghalib",
            name = "Mirza Ghalib",
            nativeName = "मिर्ज़ा ग़ालिब",
            era = "1797–1869",
            tradition = "Philosophical Urdu-Persian",
            city = "Agra & Old Delhi",
            mentorOrPredecessorId = "mir",
            signatureThemes = listOf("Existential Wonder", "Wit", "Longing"),
            favoriteMetaphors = listOf("Aaina (Mirror)", "Qatra (Drop)", "Asman (Sky)"),
            vocabRichnessScore = 98,
            sampleCouplet = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले,\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले।",
            sampleLang = "hindi"
        ),
        SilsilaPoetNode(
            id = "iqbal",
            name = "Allama Iqbal",
            nativeName = "अल्लामा इक़बाल",
            era = "1877–1938",
            tradition = "Khudi & Spiritual Awakening",
            city = "Sialkot & Lahore",
            mentorOrPredecessorId = "ghalib",
            signatureThemes = listOf("Selfhood (Khudi)", "Eagle Flight", "Resilience"),
            favoriteMetaphors = listOf("Shaheen (Falcon)", "Sitare (Stars)", "Sahar (Dawn)"),
            vocabRichnessScore = 96,
            sampleCouplet = "सितारों से आगे जहाँ और भी हैं,\nअभी इश्क़ के इम्तिहाँ और भी हैं।",
            sampleLang = "hindi"
        ),
        SilsilaPoetNode(
            id = "faiz",
            name = "Faiz Ahmed Faiz",
            nativeName = "फ़ैज़ अहमद फ़ैज़",
            era = "1911–1984",
            tradition = "Progressive Romanticism",
            city = "Lahore & Delhi",
            mentorOrPredecessorId = "iqbal",
            signatureThemes = listOf("Hope in Darkness", "Beloved & Dawn", "Solidarity"),
            favoriteMetaphors = listOf("Subah (Morning)", "Zanjeer (Chains)", "Shama (Flame)"),
            vocabRichnessScore = 95,
            sampleCouplet = "दिल ना-उमीद तो नहीं नाकाम ही तो है,\nलम्बी है ग़म की शाम मगर शाम ही तो है।",
            sampleLang = "hindi"
        ),
        SilsilaPoetNode(
            id = "sarala",
            name = "Adikabi Sarala Das",
            nativeName = "ଆଦିକବି ସାରଳା ଦାସ",
            era = "15th Century",
            tradition = "Odia Epic & Folk Wisdom",
            city = "Jankoti, Odisha",
            mentorOrPredecessorId = null,
            signatureThemes = listOf("Dharma", "Kalinga Heritage", "Devotion"),
            favoriteMetaphors = listOf("Sagara (Ocean)", "Jyoti (Light)", "Mati (Earth)"),
            vocabRichnessScore = 94,
            sampleCouplet = "ମାଟିର ମହକ ଆଉ ମନର ଭାବନା,\nସତ୍ୟର ପଥେ ଚଲେ ଜୀବନର ସାଧନା।",
            sampleLang = "odia"
        ),
        SilsilaPoetNode(
            id = "kabisurya",
            name = "Kabisurya Baladeva Ratha",
            nativeName = "କବିସୂର୍ଯ୍ୟ ବଳଦେବ ରଥ",
            era = "1789–1845",
            tradition = "Odia Chhanda & Riti Kavya",
            city = "Ganjam, Odisha",
            mentorOrPredecessorId = "sarala",
            signatureThemes = listOf("Musical Chhanda", "Sringara", "Lyrical Precision"),
            favoriteMetaphors = listOf("Chandra (Moon)", "Malaya (Breeze)", "Banshi (Flute)"),
            vocabRichnessScore = 97,
            sampleCouplet = "କିଶୋର ଚନ୍ଦ୍ରାନନ ଚମ୍ପୂର ସ୍ୱର,\nହୃଦୟ ଆକାଶେ ଭରେ ପ୍ରେମର ଝର।",
            sampleLang = "odia"
        ),
        SilsilaPoetNode(
            id = "gopabandhu",
            name = "Utkalmani Gopabandhu",
            nativeName = "ଉତ୍କଳମଣି ଗୋପବନ୍ଧୁ ଦାସ",
            era = "1877–1928",
            tradition = "Satyabadi Humanist Verse",
            city = "Puri, Odisha",
            mentorOrPredecessorId = "kabisurya",
            signatureThemes = listOf("Service", "Homeland", "Quiet Courage"),
            favoriteMetaphors = listOf("Nadi (River)", "Aloka (Dawn Light)", "Patha (Path)"),
            vocabRichnessScore = 91,
            sampleCouplet = "ମିଶୁ ମୋର ଦେହ ଏ ଦେଶ ମାଟିରେ,\nଦେଶବାସୀ ଚାଲିଯାଆନ୍ତୁ ପିଠିରେ।",
            sampleLang = "odia"
        ),
        SilsilaPoetNode(
            id = "tagore",
            name = "Rabindranath Tagore",
            nativeName = "Rabindranath Tagore",
            era = "1861–1941",
            tradition = "Gitanjali Mystic Lyricism",
            city = "Santiniketan",
            mentorOrPredecessorId = null,
            signatureThemes = listOf("Infinite Nature", "Inner Freedom", "Monsoon"),
            favoriteMetaphors = listOf("Lotus", "Cloud Messenger", "Open Sky"),
            vocabRichnessScore = 99,
            sampleCouplet = "Where the mind is without fear and the head is held high,\nInto that heaven of freedom, my Father, let my country awake.",
            sampleLang = "english"
        )
    )

    fun getPronunciationDeck(): List<PronunciationCardItem> = listOf(
        PronunciationCardItem(
            id = "fc_sukhan",
            word = "सुख़न (Sukhan)",
            scriptTag = "Urdu / Hindi",
            languageCode = "hindi",
            transliteration = "Su-khan (soft gutteral 'kh')",
            literalMeaning = "Speech, Elevated Verse, Poetic Word",
            poeticUsageNote = "Signifies refined, soulful poetry spoken in a mehfil.",
            sampleLine = "महफ़िल-ए-सुख़न में लफ़्ज़ों की ख़ुशबू बिखरती है।"
        ),
        PronunciationCardItem(
            id = "fc_aarzoo",
            word = "आरज़ू (Aarzoo)",
            scriptTag = "Persian / Urdu",
            languageCode = "hindi",
            transliteration = "Aar-zoo",
            literalMeaning = "Deep Yearning, Cherished Hope",
            poeticUsageNote = "More tender and enduring than a passing wish.",
            sampleLine = "दिल में एक नर्म आरज़ू चाँद की तरह ठहर गई।"
        ),
        PronunciationCardItem(
            id = "fc_ruhsar",
            word = "रुख़सार (Rukhsaar)",
            scriptTag = "Urdu / Persian",
            languageCode = "hindi",
            transliteration = "Rukh-saar",
            literalMeaning = "Luminous Cheek, Countenance",
            poeticUsageNote = "Classical metaphor paired with dawn light or rose petals.",
            sampleLine = "चाँद भी शर्माए तेरे नूरानी रुख़सार के आगे।"
        ),
        PronunciationCardItem(
            id = "fc_chhanda",
            word = "ଛନ୍ଦ (Chhanda)",
            scriptTag = "Odia / Sanskrit",
            languageCode = "odia",
            transliteration = "Chhan-da",
            literalMeaning = "Poetic Meter, Musical Cadence",
            poeticUsageNote = "Core rhythm structure of classical Odia Odissi songs.",
            sampleLine = "ଓଡ଼ିଆ ଛନ୍ଦର ସୁର ମନକୁ ଶାନ୍ତି ଦିଏ।"
        ),
        PronunciationCardItem(
            id = "fc_jyotsna",
            word = "ଜ୍ୟୋତ୍ସ୍ନା (Jyotsna)",
            scriptTag = "Odia / Sanskrit",
            languageCode = "odia",
            transliteration = "Jyot-sna",
            literalMeaning = "Silver Moonlight",
            poeticUsageNote = "Used to evoke serene nocturnal reflection by rivers and temples.",
            sampleLine = "ଶରତ ଜ୍ୟୋତ୍ସ୍ନାରେ ମନର ନଦୀ ଝଲସି ଉଠେ।"
        ),
        PronunciationCardItem(
            id = "fc_firdaus",
            word = "फ़िरदौस (Firdaus)",
            scriptTag = "Arabic / Persian",
            languageCode = "hindi",
            transliteration = "Fir-daus",
            literalMeaning = "Radiant Paradise, Lush Garden",
            poeticUsageNote = "Famous from Amir Khusrau's couplet celebrating beauty on earth.",
            sampleLine = "गर फ़िरदौस बर रू-ए-ज़मीं अस्त, हमीं अस्तो।"
        ),
        PronunciationCardItem(
            id = "fc_solace",
            word = "Ethereal Cadence",
            scriptTag = "English Lyric",
            languageCode = "english",
            transliteration = "ih-THEER-ee-uhl KAY-duhns",
            literalMeaning = "Delicate, otherworldly rhythmic flow",
            poeticUsageNote = "Describes verse whose pauses carry as much emotion as its words.",
            sampleLine = "Silence bends around each line in ethereal cadence."
        )
    )

    private fun seedClusters(): List<QafiyaRhymeCluster> = listOf(
        QafiyaRhymeCluster(
            id = "hi_aan",
            language = "hindi",
            title = "आन (-aan) Ghazal Qafiya",
            endingSound = "-aan / -आन",
            meterHint = "12-14 Matra • Classical Ghazals",
            words = listOf("जहाँ", "आसमान", "अरमान", "दास्तान", "मेहरबान", "निशान", "गुलिस्तान", "तुफ़ान"),
            sampleRadif = "बाक़ी है"
        ),
        QafiyaRhymeCluster(
            id = "hi_aab",
            language = "hindi",
            title = "आब (-aab) Sufi Cluster",
            endingSound = "-aab / -आब",
            meterHint = "Short-Long-Long • Deep Lyric",
            words = listOf("ख़्वाब", "आफ़ताब", "जवाब", "किताब", "शबाब", "सैलाब", "गुलाब", "बेहिसाब"),
            sampleRadif = "देखते रहे"
        ),
        QafiyaRhymeCluster(
            id = "or_ara",
            language = "odia",
            title = "ଆର (-ara) Chhanda Cluster",
            endingSound = "-ara / -ଆର",
            meterHint = "Odia 9-14 Akshara Padya",
            words = listOf("ସଂସାର", "ଅପାର", "ଆଧାର", "ସୁନ୍ଦର", "ସାଗର", "ଅମ୍ବର", "ଅନ୍ତର", "ଝର"),
            sampleRadif = "ମନର କଥା"
        ),
        QafiyaRhymeCluster(
            id = "or_ana",
            language = "odia",
            title = "ଅନ (-ana) Bhava Cluster",
            endingSound = "-ana / -ଅନ",
            meterHint = "Bhagabata & Champu Cadence",
            words = listOf("ମନ", "ଜୀବନ", "ନୟନ", "ସପନ", "ପବନ", "ଗଗନ", "ବନ୍ଧନ", "ଚନ୍ଦନ"),
            sampleRadif = "ଧୀରେ ଧୀରେ"
        ),
        QafiyaRhymeCluster(
            id = "en_ight",
            language = "english",
            title = "-ight Dawn & Nocturne",
            endingSound = "-ight",
            meterHint = "Iambic Pentameter / Free Verse",
            words = listOf("night", "light", "flight", "twilight", "starlight", "sight", "bright", "quiet"),
            sampleRadif = "in the stillness"
        ),
        QafiyaRhymeCluster(
            id = "en_ame",
            language = "english",
            title = "-ame Ember & Memory",
            endingSound = "-ame",
            meterHint = "Lyrical Ballad & Sonnet",
            words = listOf("flame", "name", "same", "tame", "frame", "claim", "aflame", "acclaim"),
            sampleRadif = "stays unspoken"
        )
    )
}
