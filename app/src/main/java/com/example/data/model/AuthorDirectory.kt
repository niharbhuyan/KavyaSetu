package com.example.data.model

import android.content.Context
import com.example.util.UiLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Rich trilingual metadata for a verified Kavya Setu poet/author across Hindi, Odia, and English.
 */
data class VerifiedAuthorProfile(
    val id: String,
    val fullName: String,
    val penName: String,
    val hindiName: String,
    val odiaName: String,
    val englishName: String,
    val eraAndOrigin: String,
    val hindiOrigin: String,
    val odiaOrigin: String,
    val primaryLanguageCode: String, // "hi", "or", "en"
    val tradition: String, // "Hindi / Urdu", "Odia Classical", "English / World"
    val signatureForm: String,
    val bioEnglish: String,
    val bioHindi: String,
    val bioOdia: String,
    val signatureCouplet: String,
    val signatureTranslation: String,
    val isVerified: Boolean = true,
    val verificationTitleEnglish: String = "Verified Master Poet",
    val verificationTitleHindi: String = "सत्यापित महान शायर",
    val verificationTitleOdia: String = "ସତ୍ୟାପିତ ବିଶିଷ୍ଟ କବି",
    val hindiPublishedBase: Int,
    val odiaPublishedBase: Int,
    val englishPublishedBase: Int,
    val hindiFollowers: Int,
    val odiaFollowers: Int,
    val englishFollowers: Int,
    val followingCount: Int = 18,
    val accentHex: Long = 0xFFD4AF37,
    val aliases: List<String> = emptyList()
) {
    fun localizedDisplayName(locale: UiLocale): String = when (locale) {
        UiLocale.HINDI -> hindiName
        UiLocale.ODIA -> odiaName
        UiLocale.ENGLISH -> englishName
    }

    fun localizedOrigin(locale: UiLocale): String = when (locale) {
        UiLocale.HINDI -> hindiOrigin
        UiLocale.ODIA -> odiaOrigin
        UiLocale.ENGLISH -> eraAndOrigin
    }

    fun localizedBio(locale: UiLocale): String = when (locale) {
        UiLocale.HINDI -> bioHindi
        UiLocale.ODIA -> bioOdia
        UiLocale.ENGLISH -> bioEnglish
    }

    fun localizedVerificationTitle(locale: UiLocale): String = when (locale) {
        UiLocale.HINDI -> verificationTitleHindi
        UiLocale.ODIA -> verificationTitleOdia
        UiLocale.ENGLISH -> verificationTitleEnglish
    }

    fun matchesAuthorOrAlias(query: String): Boolean {
        val needle = query.trim().lowercase()
        if (needle.isBlank()) return false
        return id.equals(needle, ignoreCase = true) ||
            fullName.equals(needle, ignoreCase = true) ||
            englishName.equals(needle, ignoreCase = true) ||
            penName.equals(needle, ignoreCase = true) ||
            hindiName.contains(query.trim(), ignoreCase = true) ||
            odiaName.contains(query.trim(), ignoreCase = true) ||
            aliases.any { it.equals(needle, ignoreCase = true) || needle.contains(it.lowercase()) } ||
            fullName.lowercase().contains(needle) ||
            englishName.lowercase().contains(needle)
    }

    fun matchesShayari(shayari: Shayari): Boolean {
        return matchesAuthorOrAlias(shayari.author) ||
            (shayari.penName.isNotBlank() && matchesAuthorOrAlias(shayari.penName))
    }
}

/**
 * Aggregated live counts for a poet combining verified catalog reach, Room database verses,
 * and the current user's follow state across Hindi, Odia, and English.
 */
data class AuthorProfileStats(
    val totalPublishedShayaris: Int,
    val liveFeedVerseCount: Int,
    val hindiPublishedCount: Int,
    val odiaPublishedCount: Int,
    val englishPublishedCount: Int,
    val hindiFollowers: Int,
    val odiaFollowers: Int,
    val englishFollowers: Int,
    val totalFollowers: Int,
    val totalLikesAcrossWorks: Int,
    val isFollowedByUser: Boolean
)

/**
 * Persists which verified poets the reader follows so follower counts and UI states survive restarts.
 */
object FollowedPoetsManager {
    private const val PREFS_NAME = "kavyasetu_followed_poets"
    private const val KEY_FOLLOWED_IDS = "followed_author_ids"

    private val defaultFollowed = setOf("mirza_ghalib", "kabisurya_baladev", "faiz_ahmad_faiz")
    private val _followedAuthorIds = MutableStateFlow(defaultFollowed)
    val followedAuthorIds: StateFlow<Set<String>> = _followedAuthorIds.asStateFlow()

    @Volatile
    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getStringSet(KEY_FOLLOWED_IDS, null)
            if (saved != null) {
                _followedAuthorIds.value = saved.toSet()
            }
            initialized = true
        }
    }

    fun isFollowing(authorId: String): Boolean = _followedAuthorIds.value.contains(authorId)

    fun toggleFollow(context: Context, authorId: String): Boolean {
        initialize(context)
        val current = _followedAuthorIds.value.toMutableSet()
        val nowFollowing = if (current.contains(authorId)) {
            current.remove(authorId)
            false
        } else {
            current.add(authorId)
            true
        }
        _followedAuthorIds.value = current.toSet()
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_FOLLOWED_IDS, current)
            .apply()
        return nowFollowing
    }

    fun setFollowedForTesting(ids: Set<String>) {
        _followedAuthorIds.value = ids
    }
}

object AuthorDirectory {
    val verifiedPoets: List<VerifiedAuthorProfile> = listOf(
        VerifiedAuthorProfile(
            id = "mirza_ghalib",
            fullName = "Mirza Asadullah Baig Khan",
            penName = "Ghalib",
            hindiName = "मिर्ज़ा ग़ालिब",
            odiaName = "ମିର୍ଜା ଗାଲିବ",
            englishName = "Mirza Ghalib",
            eraAndOrigin = "1797 – 1869 • Mughal Delhi",
            hindiOrigin = "1797 – 1869 • पुरानी दिल्ली",
            odiaOrigin = "୧୭୯୭ – ୧୮୬୯ • ଦିଲ୍ଲୀ",
            primaryLanguageCode = "hi",
            tradition = "Hindi / Urdu",
            signatureForm = "Philosophical Ghazal & Paradoxical Sher",
            bioEnglish = "The preeminent master of the classical ghazal, weaving metaphysical longing, irony, and razor-sharp wit across centuries.",
            bioHindi = "क्लासिकल ग़ज़ल के सर्वोच्च उस्ताद, जिनकी शायरी में दर्शन, इश्क़ और ज़िंदगी की बारीकियाँ अमर हैं।",
            bioOdia = "ଶାସ୍ତ୍ରୀୟ ଗଜଲର ସର୍ବଶ୍ରେଷ୍ଠ ସାଧକ, ଯାହାଙ୍କ ପଂକ୍ତିରେ ଦର୍ଶନ ଓ ପ୍ରେମର ଗଭୀରତା ଅମର ହୋଇ ରହିଛି।",
            signatureCouplet = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले",
            signatureTranslation = "Thousands of desires, each worth dying for; many of my longings came true, yet still too few.",
            hindiPublishedBase = 148,
            odiaPublishedBase = 42,
            englishPublishedBase = 64,
            hindiFollowers = 148200,
            odiaFollowers = 24600,
            englishFollowers = 68400,
            followingCount = 12,
            accentHex = 0xFFD4AF37,
            aliases = listOf("Mirza Ghalib", "Ghalib", "Mirza Asadullah Baig Khan", "Ghalib AI")
        ),
        VerifiedAuthorProfile(
            id = "kabisurya_baladev",
            fullName = "Kabisurya Baladev Rath",
            penName = "Kabisurya",
            hindiName = "कविसूर्य बलदेव रथ",
            odiaName = "କବିସୂର୍ଯ୍ୟ ବଳଦେବ ରଥ",
            englishName = "Kabisurya Pratibha",
            eraAndOrigin = "1789 – 1845 • Ganjam, Odisha",
            hindiOrigin = "1789 – 1845 • गंजाम, ओडिशा",
            odiaOrigin = "୧୭୮୯ – ୧୮୪୫ • ଗଞ୍ଜାମ, ଓଡ଼ିଶା",
            primaryLanguageCode = "or",
            tradition = "Odia Classical",
            signatureForm = "Champu, Chhanda & Odissi Gitikavya",
            bioEnglish = "Revered as the Sun of Poets in Odia literature, celebrated for Kishorachandrananda Champu and soaring musical alliteration.",
            bioHindi = "ओड़िया साहित्य के 'कविसूर्य', जो अपने संगीतबद्ध चंपू और अलंकारिक काव्य के लिए विख्यात हैं।",
            bioOdia = "ଓଡ଼ିଆ ସାହିତ୍ୟର କବିସୂର୍ଯ୍ୟ, କିଶୋରଚନ୍ଦ୍ରାନନ୍ଦ ଚମ୍ପୂ ଓ ଅପୂର୍ବ ଛନ୍ଦ ମାଧୁର୍ଯ୍ୟର ଅମର ସ୍ରଷ୍ଟା।",
            signatureCouplet = "ତୁମ ଆଖିର ଗଭୀର ନୀରବତା କହେ ଅକୁହା କାହାଣୀ,\nହୃଦୟର ପ୍ରତିଟି ସ୍ପନ୍ଦନେ ଲେଖା ତୁମରି ନାମର ବାଣୀ।",
            signatureTranslation = "The deep silence in your eyes speaks an unuttered tale; every heartbeat inscribes your sacred name.",
            hindiPublishedBase = 36,
            odiaPublishedBase = 132,
            englishPublishedBase = 28,
            hindiFollowers = 21400,
            odiaFollowers = 118500,
            englishFollowers = 32900,
            followingCount = 15,
            accentHex = 0xFF26A69A,
            aliases = listOf("Kabisurya Pratibha", "Kabisurya Baladev Rath", "Kabisurya Baladev Kartha", "Kabisurya", "କବିସୂର୍ଯ୍ୟ")
        ),
        VerifiedAuthorProfile(
            id = "faiz_ahmad_faiz",
            fullName = "Faiz Ahmad Faiz",
            penName = "Faiz",
            hindiName = "फ़ैज़ अहमद फ़ैज़",
            odiaName = "ଫୈଜ ଅହମଦ ଫୈଜ",
            englishName = "Faiz Ahmad Faiz",
            eraAndOrigin = "1911 – 1984 • Sialkot & Lahore",
            hindiOrigin = "1911 – 1984 • लाहौर",
            odiaOrigin = "୧୯୧୧ – ୧୯୮୪ • ଲାହୋର",
            primaryLanguageCode = "hi",
            tradition = "Hindi / Urdu",
            signatureForm = "Inqilabi Nazm & Romantic Realism",
            bioEnglish = "Merged classical ghazal imagery with human dignity, resistance, and hope in unforgettable modern nazms.",
            bioHindi = "इश्क़ और इंक़लाब को एक साथ पिरोने वाले आधुनिक नज़्म और ग़ज़ल के महान शायर।",
            bioOdia = "ପ୍ରେମ ଓ ମାନବିକ ସ୍ୱାଧୀନତାର ସ୍ୱରକୁ ଅମର କବିତାରେ ସଜାଇଥିବା ଯୁଗାନ୍ତକାରୀ କବି।",
            signatureCouplet = "बोल कि लब आज़ाद हैं तेरे\nबोल ज़बाँ अब तक तेरी है",
            signatureTranslation = "Speak, for your lips are free; speak, for your tongue is still your own.",
            hindiPublishedBase = 114,
            odiaPublishedBase = 31,
            englishPublishedBase = 79,
            hindiFollowers = 132600,
            odiaFollowers = 19200,
            englishFollowers = 84100,
            followingCount = 24,
            accentHex = 0xFFE91E63,
            aliases = listOf("Faiz Ahmad Faiz", "Faiz")
        ),
        VerifiedAuthorProfile(
            id = "radhanath_ray",
            fullName = "Kabibara Radhanath Ray",
            penName = "Kabibara",
            hindiName = "कविबर राधानाथ राय",
            odiaName = "କବିବର ରାଧାନାଥ ରାୟ",
            englishName = "Radhanath Ray",
            eraAndOrigin = "1848 – 1908 • Balasore, Odisha",
            hindiOrigin = "1848 – 1908 • बालासोर, ओडिशा",
            odiaOrigin = "୧୮୪୮ – ୧୯୦୮ • ବାଲେଶ୍ୱର, ଓଡ଼ିଶା",
            primaryLanguageCode = "or",
            tradition = "Odia Classical",
            signatureForm = "Modern Odia Epic & Nature Kavya",
            bioEnglish = "Architect of modern Odia romantic verse, immortalizing Chilika Lake, monsoon skies, and Utkal landscapes.",
            bioHindi = "आधुनिक ओड़िया काव्य के शिल्पकार, जिन्होंने चिलिका और प्रकृति के सौंदर्य को अमर काव्य रूप दिया।",
            bioOdia = "ଆଧୁନିକ ଓଡ଼ିଆ କାବ୍ୟ ଜଗତର କବିବର, ଚିଲିକା ଓ ପ୍ରକୃତି ସୌନ୍ଦର୍ଯ୍ୟର ଅଦ୍ୱିତୀୟ ରୂପକାର।",
            signatureCouplet = "ବରଷା ରାଣୀର ଆଗମନେ ହସି ଉଠେ ସବୁଜ ଧରଣୀ,\nନଦୀ ନାଳ ସବୁ ଉଛୁଳି ବହଇ ପ୍ରକୃତିର କଳଗାନ ଶୁଣି।",
            signatureTranslation = "With the arrival of the monsoon queen, green earth rejoices; rivers overflow with the song of nature.",
            hindiPublishedBase = 24,
            odiaPublishedBase = 96,
            englishPublishedBase = 29,
            hindiFollowers = 16800,
            odiaFollowers = 94300,
            englishFollowers = 24500,
            followingCount = 19,
            accentHex = 0xFF42A5F5,
            aliases = listOf("Radhanath Ray", "Kabibara Radhanath Ray", "କବିବର")
        ),
        VerifiedAuthorProfile(
            id = "allama_iqbal",
            fullName = "Sir Muhammad Iqbal",
            penName = "Iqbal",
            hindiName = "अल्लामा इक़बाल",
            odiaName = "ଅଲ୍ଲାମା ଇକବାଲ",
            englishName = "Allama Iqbal",
            eraAndOrigin = "1877 – 1938 • Sialkot & Lahore",
            hindiOrigin = "1877 – 1938 • सियालकोट",
            odiaOrigin = "୧୮୭୭ – ୧୯୩୮ • ସିଆଲକୋଟ",
            primaryLanguageCode = "hi",
            tradition = "Hindi / Urdu",
            signatureForm = "Khudi Philosophy & Soaring Nazm",
            bioEnglish = "Poet-philosopher of inner awakening and fearless aspiration, symbolized by the high-soaring Shaheen.",
            bioHindi = "ख़ुदी और आत्म-जागृति के दार्शनिक शायर, जिनकी पंक्तियाँ हौसलों को परवाज़ देती हैं।",
            bioOdia = "ଆତ୍ମବୋଧ ଓ ଅସୀମ ପ୍ରେରଣାର ଦାର୍ଶନିକ କବି, ଯାହାଙ୍କ ପଂକ୍ତି ଆତ୍ମବିଶ୍ୱାସ ଜଗାଏ।",
            signatureCouplet = "ख़ुदी को कर बुलंद इतना कि हर तक़दीर से पहले\nख़ुदा बंदे से ख़ुद पूछे बता तेरी रज़ा क्या है",
            signatureTranslation = "Elevate your selfhood so high that before every decree, God asks: Tell me, what is your desire?",
            hindiPublishedBase = 122,
            odiaPublishedBase = 27,
            englishPublishedBase = 71,
            hindiFollowers = 128400,
            odiaFollowers = 17900,
            englishFollowers = 76300,
            followingCount = 14,
            accentHex = 0xFFFFB300,
            aliases = listOf("Allama Iqbal", "Iqbal", "Sir Muhammad Iqbal")
        ),
        VerifiedAuthorProfile(
            id = "rahat_indori",
            fullName = "Dr. Rahat Indori",
            penName = "Rahat",
            hindiName = "डॉ. राहत इंदौरी",
            odiaName = "ଡ. ରାହତ ଇନ୍ଦୌରୀ",
            englishName = "Rahat Indori",
            eraAndOrigin = "1950 – 2020 • Indore, India",
            hindiOrigin = "1950 – 2020 • इंदौर, भारत",
            odiaOrigin = "୧୯୫୦ – ୨୦୨୦ • ଇନ୍ଦୌର, ଭାରତ",
            primaryLanguageCode = "hi",
            tradition = "Hindi / Urdu",
            signatureForm = "Mushaira Sher & Fearless Couplets",
            bioEnglish = "Iconic mushaira voice whose fiery rhythms, fearless candor, and vivid metaphors captivated millions worldwide.",
            bioHindi = "मुशायरों की बुलंद आवाज़, जिनके तेवर, अदाकारी और बेबाक शेर करोड़ों दिलों की धड़कन हैं।",
            bioOdia = "ମୁଶାୟରାର ଅପ୍ରତିଦ୍ୱନ୍ଦ୍ୱୀ କଣ୍ଠସ୍ୱର, ଯାହାଙ୍କ ଓଜସ୍ୱୀ ପଂକ୍ତି କୋଟି କୋଟି ହୃଦୟ ଜିତିଛି।",
            signatureCouplet = "शाख़ों से टूट जाएँ वो पत्ते नहीं हैं हम\nआँधी से कोई कह दे कि औक़ात में रहे",
            signatureTranslation = "We are not leaves that fall from brittle boughs; tell the storm to know its limits.",
            hindiPublishedBase = 108,
            odiaPublishedBase = 22,
            englishPublishedBase = 48,
            hindiFollowers = 164500,
            odiaFollowers = 26400,
            englishFollowers = 51200,
            followingCount = 22,
            accentHex = 0xFFFF7043,
            aliases = listOf("Rahat Indori", "Rahat")
        ),
        VerifiedAuthorProfile(
            id = "william_wordsworth",
            fullName = "William Wordsworth",
            penName = "Wordsworth",
            hindiName = "विलियम वर्ड्सवर्थ",
            odiaName = "ୱିଲିୟମ୍ ୱାର୍ଡସୱର୍ଥ",
            englishName = "William Wordsworth",
            eraAndOrigin = "1770 – 1850 • Lake District, England",
            hindiOrigin = "1770 – 1850 • इंग्लैंड",
            odiaOrigin = "୧୭୭୦ – ୧୮୫୦ • ଇଂଲଣ୍ଡ",
            primaryLanguageCode = "en",
            tradition = "English / World",
            signatureForm = "Romantic Lyric & Nature Verse",
            bioEnglish = "Pioneer of English Romanticism who turned meadows, mountain streams, and quiet solitude into luminous lyricism.",
            bioHindi = "प्रकृति और मानवीय संवेदनाओं को सरल, संगीतमय अंग्रेज़ी कविता में ढालने वाले महान रोमांटिक कवि।",
            bioOdia = "ପ୍ରକୃତି ଓ ମାନବ ହୃଦୟର ନିବିଡ଼ ସମ୍ପର୍କକୁ ଅମର କବିତାରେ ସଜାଇଥିବା ଇଂରାଜୀ ରୋମାଣ୍ଟିକ କବି।",
            signatureCouplet = "The earth awakens laughing in a tapestry of wildflowers,\nWhile morning skies bathe emerald hills in gentle summer showers.",
            signatureTranslation = "Morning showers anoint emerald hills while wildflowers wake the earth.",
            hindiPublishedBase = 34,
            odiaPublishedBase = 25,
            englishPublishedBase = 118,
            hindiFollowers = 29800,
            odiaFollowers = 21300,
            englishFollowers = 136400,
            followingCount = 16,
            accentHex = 0xFF66BB6A,
            aliases = listOf("William Wordsworth", "Wordsworth")
        ),
        VerifiedAuthorProfile(
            id = "rabindranath_tagore",
            fullName = "Kabiguru Rabindranath Tagore",
            penName = "Tagore",
            hindiName = "गुरुदेव रबीन्द्रनाथ टैगोर",
            odiaName = "କବିଗୁରୁ ରବୀନ୍ଦ୍ରନାଥ ଠାକୁର",
            englishName = "Rabindranath Tagore",
            eraAndOrigin = "1861 – 1941 • Santiniketan, India",
            hindiOrigin = "1861 – 1941 • शांतिनिकेतन",
            odiaOrigin = "୧୮୬୧ – ୧୯୪୧ • ଶାନ୍ତିନିକେତନ",
            primaryLanguageCode = "en",
            tradition = "English / World",
            signatureForm = "Gitanjali Mystic Lyric & Free Verse",
            bioEnglish = "Nobel laureate whose mystical songs unite earth, dawn, human longing, and boundless devotion.",
            bioHindi = "नोबेल पुरस्कार विजेता कविगुरु, जिनकी गीतांजलि ने भारतीय अध्यात्म और प्रकृति-प्रेम को विश्वव्यापी स्वर दिया।",
            bioOdia = "ନୋବେଲ ବିଜେତା କବିଗୁରୁ, ଯାହାଙ୍କ ଗୀତାଞ୍ଜଳି ଆଧ୍ୟାତ୍ମିକତା ଓ ପ୍ରେମର ଅମର ସଂଗୀତ।",
            signatureCouplet = "Faith is the bird that feels the light\nand sings when the dawn is still dark.",
            signatureTranslation = "The awakened heart intuits dawn even amidst darkness.",
            hindiPublishedBase = 58,
            odiaPublishedBase = 49,
            englishPublishedBase = 126,
            hindiFollowers = 89400,
            odiaFollowers = 64200,
            englishFollowers = 149000,
            followingCount = 21,
            accentHex = 0xFF29B6F6,
            aliases = listOf("Rabindranath Tagore", "Kabiguru Rabindranath Tagore", "Tagore")
        ),
        VerifiedAuthorProfile(
            id = "suryakant_tripathi_nirala",
            fullName = "Suryakant Tripathi 'Nirala'",
            penName = "Nirala",
            hindiName = "सूर्यकांत त्रिपाठी 'निराला'",
            odiaName = "ସୂର୍ଯ୍ୟକାନ୍ତ ତ୍ରିପାଠୀ 'ନିରାଲା'",
            englishName = "Suryakant Tripathi Nirala",
            eraAndOrigin = "1896 – 1961 • Allahabad, India",
            hindiOrigin = "1896 – 1961 • प्रयागराज, भारत",
            odiaOrigin = "୧୮୯୬ – ୧୯୬୧ • ପ୍ରୟାଗରାଜ",
            primaryLanguageCode = "hi",
            tradition = "Hindi / Urdu",
            signatureForm = "Chhayavaad & Free-Meter Hindi Kavita",
            bioEnglish = "Titan of Hindi Chhayavaad poetry who pioneered free verse while capturing monsoon vigor and compassionate humanism.",
            bioHindi = "छायावाद के आधार स्तंभ और मुक्त छंद के प्रणेता, जिनकी कविता में ओज, प्रकृति और करुणा का संगम है।",
            bioOdia = "ହିନ୍ଦୀ ଛାୟାବାଦ ଯୁଗର ମହାନ କବି, ପ୍ରକୃତି ଓ ମାନବୀୟ କରୂଣାର ଅନନ୍ୟ ସାଧକ।",
            signatureCouplet = "मेघ बजे, बिजली चमकी, भीगा सारा वन उपवन\nधरती के प्यासे अधरों पर जैसे बरस पड़ा सावन",
            signatureTranslation = "Clouds thunder and monsoon rains bless the thirsty earth.",
            hindiPublishedBase = 92,
            odiaPublishedBase = 18,
            englishPublishedBase = 37,
            hindiFollowers = 98400,
            odiaFollowers = 14200,
            englishFollowers = 31800,
            followingCount = 17,
            accentHex = 0xFF26C6DA,
            aliases = listOf("Suryakant Tripathi Nirala", "Nirala")
        ),
        VerifiedAuthorProfile(
            id = "mayadhar_mansingh",
            fullName = "Dr. Mayadhar Mansingh",
            penName = "Mansingh",
            hindiName = "डॉ. मायाधर मानसिंह",
            odiaName = "ଡ. ମାୟାଧର ମାନସିଂହ",
            englishName = "Mayadhar Mansingh",
            eraAndOrigin = "1905 – 1973 • Puri, Odisha",
            hindiOrigin = "1905 – 1973 • पुरी, ओडिशा",
            odiaOrigin = "୧୯୦୫ – ୧୯୭୩ • ପୁରୀ, ଓଡ଼ିଶା",
            primaryLanguageCode = "or",
            tradition = "Odia Classical",
            signatureForm = "Sabuja Romanticism & Philosophical Lyric",
            bioEnglish = "Celebrated Odia romantic poet and scholar renowned for luminous sonnets on love, friendship, and coastal Odisha.",
            bioHindi = "ओड़िया के प्रख्यात प्रेमिक कवि, जिनकी रचनाओं में मित्रता, सागर और प्रकृति की मधुर लय बसती है।",
            bioOdia = "ଓଡ଼ିଆ ରୋମାଣ୍ଟିକ କବିତାର ଅଗ୍ରଣୀ କବି, ପ୍ରେମ ଓ ବନ୍ଧୁତାର ମଧୁର ସ୍ୱର।",
            signatureCouplet = "ସୁଖ ଆଉ ଦୁଃଖର ଏଇ ଛାଇ ଆଲୁଅ ସଂସାରେ,\nକେବଳ ବନ୍ଧୁତା ହିଁ ରହେ ନିଃସ୍ୱାର୍ଥ ହୋଇ ପାଖରେ।",
            signatureTranslation = "In this shifting realm of sun and shadow, selfless friendship alone endures.",
            hindiPublishedBase = 19,
            odiaPublishedBase = 84,
            englishPublishedBase = 24,
            hindiFollowers = 12900,
            odiaFollowers = 82400,
            englishFollowers = 19800,
            followingCount = 20,
            accentHex = 0xFFAB47BC,
            aliases = listOf("Mayadhar Mansingh", "Mansingh", "ମାନସିଂହ")
        ),
        VerifiedAuthorProfile(
            id = "gulzar",
            fullName = "Sampooran Singh Kalra 'Gulzar'",
            penName = "Gulzar",
            hindiName = "गुलज़ार",
            odiaName = "ଗୁଲଜାର",
            englishName = "Gulzar",
            eraAndOrigin = "1934 – Present • Mumbai, India",
            hindiOrigin = "1934 – वर्तमान • मुंबई, भारत",
            odiaOrigin = "୧୯୩୪ – ବର୍ତ୍ତମାନ • ମୁମ୍ବାଇ",
            primaryLanguageCode = "hi",
            tradition = "Hindi / Urdu",
            signatureForm = "Triveni & Intimate Modern Nazm",
            bioEnglish = "Academy Award-winning poet who turns moonlit stillness, silence, and everyday memories into crystalline metaphors.",
            bioHindi = "त्रिवेणी छंद के जनक और संवेदनशील गीतकार, जो ख़ामोशी और यादों को अनूठे बिंबों में ढालते हैं।",
            bioOdia = "ଆଧୁନିକ ହିନ୍ଦୀ କବିତାର ବିଶିଷ୍ଟ କବି, ନୀରବତା ଓ ସ୍ମୃତିକୁ ଅପୂର୍ବ ରୂପକରେ ସଜାନ୍ତି।",
            signatureCouplet = "वक़्त रहता नहीं कहीं टिक कर\nआदत इस की भी आदमी सी है",
            signatureTranslation = "Time never stays still anywhere; its restless habits are just like humankind.",
            hindiPublishedBase = 116,
            odiaPublishedBase = 34,
            englishPublishedBase = 68,
            hindiFollowers = 159200,
            odiaFollowers = 28100,
            englishFollowers = 73500,
            followingCount = 29,
            accentHex = 0xFFEC407A,
            aliases = listOf("Gulzar", "Sampooran Singh Kalra")
        ),
        VerifiedAuthorProfile(
            id = "sahir_ludhianvi",
            fullName = "Sahir Ludhianvi",
            penName = "Sahir",
            hindiName = "साहिर लुधियानवी",
            odiaName = "ସାହିର ଲୁଧିଆନଭୀ",
            englishName = "Sahir Ludhianvi",
            eraAndOrigin = "1921 – 1980 • Ludhiana & Mumbai",
            hindiOrigin = "1921 – 1980 • लुधियाना",
            odiaOrigin = "୧୯୨୧ – ୧୯୮୦ • ଲୁଧିଆନା",
            primaryLanguageCode = "hi",
            tradition = "Hindi / Urdu",
            signatureForm = "Lyrical Nazm & Poignant Ghazal",
            bioEnglish = "Master of lyrical pathos and social conscience whose verses remain woven into South Asia's cultural memory.",
            bioHindi = "दर्द और संवेदना के अद्वितीय शायर, जिनकी नज़्मों में वफ़ा और इंसानियत का गहरा असर है।",
            bioOdia = "ହୃଦୟସ୍ପର୍ଶୀ ଗୀତ ଓ ଗଜଲର ସ୍ରଷ୍ଟା, ଯାହାଙ୍କ ପଂକ୍ତି ପ୍ରେମ ଓ ସଂବେଦନାର ପ୍ରତୀକ।",
            signatureCouplet = "दिल से रोए मगर होंठों से मुस्कुरा बैठे,\nयूँ ही हम किसी से वफ़ा निभा बैठे।",
            signatureTranslation = "The heart wept yet the lips offered a smile; thus faithfully we kept our love.",
            hindiPublishedBase = 88,
            odiaPublishedBase = 19,
            englishPublishedBase = 44,
            hindiFollowers = 112400,
            odiaFollowers = 15800,
            englishFollowers = 46900,
            followingCount = 14,
            accentHex = 0xFF7E57C2,
            aliases = listOf("Sahir Ludhianvi", "Sahir")
        ),
        VerifiedAuthorProfile(
            id = "dushyant_kumar",
            fullName = "Dushyant Kumar",
            penName = "Dushyant",
            hindiName = "दुष्यंत कुमार",
            odiaName = "ଦୁଷ୍ୟନ୍ତ କୁମାର",
            englishName = "Dushyant Kumar",
            eraAndOrigin = "1933 – 1975 • Bijnor & Bhopal",
            hindiOrigin = "1933 – 1975 • भोपाल, भारत",
            odiaOrigin = "୧୯୩୩ – ୧୯୭୫ • ଭୋପାଳ",
            primaryLanguageCode = "hi",
            tradition = "Hindi / Urdu",
            signatureForm = "Hindi Ghazal of Hope & Awakening",
            bioEnglish = "Gave Hindi poetry its most electrifying modern ghazal idiom in Saaye Mein Dhoop.",
            bioHindi = "हिंदी ग़ज़ल के युगप्रवर्तक, जिनके संग्रह 'साये में धूप' ने जनमानस को नई आवाज़ दी।",
            bioOdia = "ହିନ୍ଦୀ ଗଜଲର ଯୁଗାନ୍ତକାରୀ କବି, ଯାହାଙ୍କ କବିତା ଆଶା ଓ ପରିବର୍ତ୍ତନର ଅଗ୍ନିଶିଖା।",
            signatureCouplet = "हो गई है पीर पर्वत-सी पिघलनी चाहिए,\nइस हिमालय से कोई गंगा निकलनी चाहिए।",
            signatureTranslation = "Pain has risen like a mountain and must melt; from this Himalaya a Ganges must flow.",
            hindiPublishedBase = 74,
            odiaPublishedBase = 21,
            englishPublishedBase = 39,
            hindiFollowers = 121800,
            odiaFollowers = 16900,
            englishFollowers = 41200,
            followingCount = 11,
            accentHex = 0xFFFF8F00,
            aliases = listOf("Dushyant Kumar", "Dushyant")
        ),
        VerifiedAuthorProfile(
            id = "sachidananda_routray",
            fullName = "Sachidananda Routray",
            penName = "Sachi Routray",
            hindiName = "सच्चिदानंद राउतराय",
            odiaName = "ସଚ୍ଚିଦାନନ୍ଦ ରାଉତରାୟ",
            englishName = "Sachidananda Routray",
            eraAndOrigin = "1916 – 2004 • Khordha, Odisha",
            hindiOrigin = "1916 – 2004 • ओडिशा",
            odiaOrigin = "୧୯୧୬ – ୨୦୦୪ • ଖୋର୍ଦ୍ଧା, ଓଡ଼ିଶା",
            primaryLanguageCode = "or",
            tradition = "Odia Classical",
            signatureForm = "Jnanpith Modernist Odia Verse",
            bioEnglish = "Jnanpith Laureate who revolutionized modern Odia poetry with luminous nostalgia and luminous imagery.",
            bioHindi = "ज्ञानपीठ पुरस्कार से सम्मानित आधुनिक ओड़िया कविता के पुरोधा।",
            bioOdia = "ଜ୍ଞାନପୀଠ ପୁରସ୍କାରପ୍ରାପ୍ତ ଯୁଗାନ୍ତକାରୀ ଓଡ଼ିଆ କବି ଓ ଗଭୀର ସ୍ମୃତିଚାରଣର ଶିଳ୍ପୀ।",
            signatureCouplet = "ଅତୀତର ସେହି ସୁନେଲି ସନ୍ଧ୍ୟା ଯେବେ ମନେ ପଡ଼ିଯାଏ,\nଆଖିର ଅଶ୍ରୁ ଝରି ପଡ଼ି ସ୍ମୃତିର କବିତା ହୋଇଯାଏ।",
            signatureTranslation = "When golden sunsets of memory return, gentle tears turn into timeless poetry.",
            hindiPublishedBase = 22,
            odiaPublishedBase = 89,
            englishPublishedBase = 31,
            hindiFollowers = 14800,
            odiaFollowers = 88900,
            englishFollowers = 27400,
            followingCount = 18,
            accentHex = 0xFF26A69A,
            aliases = listOf("Sachidananda Routray", "Sachi Routray", "ରାଉତରାୟ")
        ),
        VerifiedAuthorProfile(
            id = "elena_vance",
            fullName = "Elena Vance",
            penName = "Vance",
            hindiName = "एलेना वैंस",
            odiaName = "ଏଲେନା ଭ୍ୟାନ୍ସ",
            englishName = "Elena Vance",
            eraAndOrigin = "Contemporary • London & Kyoto",
            hindiOrigin = "समकालीन • लंदन",
            odiaOrigin = "ସମସାମୟିକ • ଲଣ୍ଡନ",
            primaryLanguageCode = "en",
            tradition = "English / World",
            signatureForm = "Contemporary Free Verse & Resilience Couplets",
            bioEnglish = "Verified contemporary English poet blending botanical metaphor and meditative resilience for multilingual readers.",
            bioHindi = "सत्यापित समकालीन अंग्रेज़ी कवयित्री, जिनकी पंक्तियाँ धैर्य और आंतरिक शक्ति का उत्सव मनाती हैं।",
            bioOdia = "ସତ୍ୟାପିତ ଆଧୁନିକ ଇଂରାଜୀ କବି, ଯାହାଙ୍କ ପଂକ୍ତି ଧୈର୍ଯ୍ୟ ଓ ଅନ୍ତର୍ନିହିତ ଶକ୍ତିର ପ୍ରତୀକ।",
            signatureCouplet = "Storms may strip the ancient branches bare and cold,\nYet deep below, the undefeated roots hold fire and gold.",
            signatureTranslation = "Even when storms strip branches bare, deep roots guard fire and gold.",
            hindiPublishedBase = 29,
            odiaPublishedBase = 22,
            englishPublishedBase = 64,
            hindiFollowers = 24200,
            odiaFollowers = 18700,
            englishFollowers = 91600,
            followingCount = 34,
            accentHex = 0xFF5C6BC0,
            aliases = listOf("Elena Vance", "Vance", "Julian Sterling", "Sterling")
        )
    )

    fun getById(authorId: String): VerifiedAuthorProfile? =
        verifiedPoets.firstOrNull { it.id.equals(authorId, ignoreCase = true) }

    /**
     * Resolves a verified poet by ID, author name, or Takhallus pen name. If no curated poet matches
     * (e.g., a community contributor or AI-coauthored poet), synthesizes a clean dynamic author profile.
     */
    fun resolveAuthorProfile(
        authorNameOrId: String,
        penNameHint: String = "",
        allShayaris: List<Shayari> = emptyList()
    ): VerifiedAuthorProfile {
        val cleaned = authorNameOrId.trim()
        getById(cleaned)?.let { return it }

        verifiedPoets.firstOrNull { poet ->
            poet.matchesAuthorOrAlias(cleaned) ||
                (penNameHint.isNotBlank() && poet.matchesAuthorOrAlias(penNameHint))
        }?.let { return it }

        // Dynamic profile for additional catalog / community poets (e.g. Bulleh Shah, Waseem Barelvi, Lord Byron, Rumi, Utkal Bard, User)
        val matchingPoems = allShayaris.filter {
            it.author.equals(cleaned, ignoreCase = true) ||
                (penNameHint.isNotBlank() && it.penName.equals(penNameHint, ignoreCase = true))
        }
        val firstPoem = matchingPoems.firstOrNull()
        val langCode = firstPoem?.primaryLanguageCode() ?: "en"
        val slug = cleaned.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "poet" }
        val resolvedPen = penNameHint.ifBlank { firstPoem?.penName.orEmpty().ifBlank { cleaned } }
        val isVerifiedClassical = cleaned.lowercase() in setOf(
            "bulleh shah", "waseem barelvi", "lord byron", "rumi translated",
            "utkal bard", "utkalmani gopabandhu das", "mir taqi mir", "meer taqi meer"
        )
        return VerifiedAuthorProfile(
            id = slug,
            fullName = cleaned,
            penName = resolvedPen,
            hindiName = cleaned,
            odiaName = cleaned,
            englishName = cleaned,
            eraAndOrigin = when (langCode) {
                "hi" -> "Hindi & Urdu Poetic Tradition"
                "or" -> "Odia Literary Heritage"
                else -> "World Poetry Collective"
            },
            hindiOrigin = "हिन्दी एवं उर्दू काव्य परंपरा",
            odiaOrigin = "ଓଡ଼ିଆ କାବ୍ୟ ପରମ୍ପରା",
            primaryLanguageCode = langCode,
            tradition = when (langCode) {
                "or" -> "Odia Classical"
                "hi" -> "Hindi / Urdu"
                else -> "English / World"
            },
            signatureForm = "Multilingual Shayari & Couplets",
            bioEnglish = "Published poet on Kavya Setu sharing evocative couplets translated across English, Hindi, and Odia.",
            bioHindi = "काव्य सेतु पर प्रकाशित शायर, जिनकी रचनाएँ हिंदी, ओड़िया और अंग्रेज़ी में उपलब्ध हैं।",
            bioOdia = "କାବ୍ୟ ସେତୁରେ ପ୍ରକାଶିତ କବି, ଯାହାଙ୍କ କବିତା ଓଡ଼ିଆ, ହିନ୍ଦୀ ଏବଂ ଇଂରାଜୀରେ ଉପଲବ୍ଧ।",
            signatureCouplet = firstPoem?.lines ?: "",
            signatureTranslation = firstPoem?.translationEnglish ?: "",
            isVerified = isVerifiedClassical || matchingPoems.isNotEmpty(),
            verificationTitleEnglish = if (isVerifiedClassical) "Verified Classical Poet" else "Verified Kavya Setu Poet",
            verificationTitleHindi = if (isVerifiedClassical) "सत्यापित क्लासिकल शायर" else "सत्यापित काव्य सेतु शायर",
            verificationTitleOdia = if (isVerifiedClassical) "ସତ୍ୟାପିତ ଶାସ୍ତ୍ରୀୟ କବି" else "ସତ୍ୟାପିତ କାବ୍ୟ ସେତୁ କବି",
            hindiPublishedBase = if (langCode == "hi") 24 else 6,
            odiaPublishedBase = if (langCode == "or") 24 else 6,
            englishPublishedBase = if (langCode == "en") 24 else 8,
            hindiFollowers = if (langCode == "hi") 38400 else 9200,
            odiaFollowers = if (langCode == "or") 36900 else 8400,
            englishFollowers = if (langCode == "en") 41200 else 14600,
            followingCount = 16,
            accentHex = 0xFFD4AF37,
            aliases = listOfNotNull(cleaned, resolvedPen.takeIf { it.isNotBlank() })
        )
    }

    /**
     * Computes live published shayari counts (broken down by Hindi, Odia, English) and follower stats
     * combining verified catalog archives, live Room feed verses, and interactive follow state.
     */
    fun computeAuthorStats(
        author: VerifiedAuthorProfile,
        allShayaris: List<Shayari>,
        followedIds: Set<String>
    ): AuthorProfileStats {
        val matchingShayaris = allShayaris.filter { author.matchesShayari(it) }
        val liveHi = matchingShayaris.count { it.primaryLanguageCode() == "hi" }
        val liveOr = matchingShayaris.count { it.primaryLanguageCode() == "or" }
        val liveEn = matchingShayaris.count { it.primaryLanguageCode() == "en" }

        val hiCount = author.hindiPublishedBase + liveHi
        val orCount = author.odiaPublishedBase + liveOr
        val enCount = author.englishPublishedBase + liveEn
        val totalPublished = hiCount + orCount + enCount

        val isFollowing = followedIds.contains(author.id)
        val hiFollowBonus = if (isFollowing && author.primaryLanguageCode == "hi") 1 else 0
        val orFollowBonus = if (isFollowing && author.primaryLanguageCode == "or") 1 else 0
        val enFollowBonus = if (isFollowing && author.primaryLanguageCode == "en") 1 else 0

        val hiFollowers = author.hindiFollowers + hiFollowBonus
        val orFollowers = author.odiaFollowers + orFollowBonus
        val enFollowers = author.englishFollowers + enFollowBonus
        val totalFollowers = hiFollowers + orFollowers + enFollowers
        val totalLikes = matchingShayaris.sumOf { it.likesCount } + (totalPublished * 42)

        return AuthorProfileStats(
            totalPublishedShayaris = totalPublished,
            liveFeedVerseCount = matchingShayaris.size,
            hindiPublishedCount = hiCount,
            odiaPublishedCount = orCount,
            englishPublishedCount = enCount,
            hindiFollowers = hiFollowers,
            odiaFollowers = orFollowers,
            englishFollowers = enFollowers,
            totalFollowers = totalFollowers,
            totalLikesAcrossWorks = totalLikes,
            isFollowedByUser = isFollowing
        )
    }

    /**
     * Formats large follower/like numbers cleanly (`148.2K`, `1.2M`, `845`).
     */
    fun formatCompactCount(value: Int): String = when {
        value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
        value >= 10_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
        value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
        else -> value.toString()
    }
}
