package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

data class UtsavDrop(
    val id: String,
    val title: String,
    val dateWindowLabel: String,
    val monthRange: IntRange,
    val emoji: String,
    val accentHex: Long,
    val description: String,
    val coupletEn: String,
    val coupletHi: String,
    val coupletOr: String
)

/**
 * Cultural & Literary Calendar Auto-Drops ("Utsav Sangrah").
 * Automatically matches the active month/festival window and refreshes during background sync.
 */
object UtsavCalendarManager {
    private const val PREFS_NAME = "kavya_utsav_calendar_prefs"
    private const val KEY_LAST_SYNC_DAY = "utsav_last_sync_day"

    val allDrops: List<UtsavDrop> = listOf(
        UtsavDrop(
            id = "utsav_shab_winter",
            title = "Shab-e-Mehfil & Winter Mushaira",
            dateWindowLabel = "December • Winter Solstice",
            monthRange = Calendar.DECEMBER..Calendar.DECEMBER,
            emoji = "🕯️",
            accentHex = 0xFFD4AF37,
            description = "Long winter evenings dedicated to candlelit ghazals, hope, and year-end reflection.",
            coupletEn = "When winter deepens in the quiet courtyard,\nA warm couplet becomes a lantern for the soul.",
            coupletHi = "दिसंबर की सर्द रातों में चराग़-ए-सुख़न जलाए रखो,\nनए बरस की सुबह से पहले उम्मीद का दामन थामे रखो।",
            coupletOr = "ଶୀତର ନୀରବ ରାତିରେ କବିତାର ଦୀପ ଜଳାଇ ରଖ,\nନୂଆ ସକାଳର ଆଶାକୁ ମନରେ ସାଇତି ରଖ।"
        ),
        UtsavDrop(
            id = "utsav_fakir_mohan",
            title = "Fakir Mohan & Makar Kavya Parba",
            dateWindowLabel = "January • Makar & Odia Heritage",
            monthRange = Calendar.JANUARY..Calendar.JANUARY,
            emoji = "🌾",
            accentHex = 0xFF4CAF50,
            description = "Celebrating Odia literary renaissance, harvest gratitude, and new beginnings.",
            coupletEn = "Every seed planted in honest soil,\nBlooms into song when the harvest morning arrives.",
            coupletHi = "मकर की धूप और नई फ़सल की खुशबू,\nमेहनत के गीतों को आकाश तक ले जाती है।",
            coupletOr = "ମକର ସଂକ୍ରାନ୍ତିର ସୁନେଲି କିରଣରେ ହସେ ମାଟି ମା,\nଫକୀର ମୋହନଙ୍କ କଲମ ଆଜି ବି ଦିଏ ନୂଆ ଦିଶା।"
        ),
        UtsavDrop(
            id = "utsav_vasant_panchami",
            title = "Vasant & Saraswati Vandana",
            dateWindowLabel = "February • Spring Awakening",
            monthRange = Calendar.FEBRUARY..Calendar.FEBRUARY,
            emoji = "🌼",
            accentHex = 0xFFFFC107,
            description = "Saffron blossoms, classical ragas, and devotion to word, wisdom, and music.",
            coupletEn = "Spring arrives not in the calendar alone,\nIt blooms wherever a verse finds its melody.",
            coupletHi = "बसंत की बयार में वीणा के तार झंकृत हो उठे,\nहर पन्ने पर आज नए रंग और शब्द खिल उठे।",
            coupletOr = "ବସନ୍ତ ପଞ୍ଚମୀର ପବିତ୍ର ବେଳାରେ ମା ସରସ୍ୱତୀଙ୍କ ବନ୍ଦନା,\nଶବ୍ଦ ଓ ସୁରର ମିଳନରେ ପୂରି ଉଠେ କବିତାର ଆଙ୍ଗନା।"
        ),
        UtsavDrop(
            id = "utsav_world_poetry",
            title = "World Poetry Day & Holi Rang",
            dateWindowLabel = "March • Global Verse",
            monthRange = Calendar.MARCH..Calendar.APRIL,
            emoji = "🎨",
            accentHex = 0xFFE91E63,
            description = "Celebrating color, harmony, and the universal bridge across Urdu, Hindi, Odia, and English.",
            coupletEn = "Colors fade by sunset, yet ink endures for centuries,\nCarrying one heart's joy to a thousand distant minds.",
            coupletHi = "रंग तो शाम ढले उतर जाते हैं चेहरों से,\nअल्फ़ाज़ के रंग सदियों तक दिलों में बसते हैं।",
            coupletOr = "ରଙ୍ଗର ପର୍ବରେ ମନରେ ଫୁଟେ ପ୍ରେମର ଫୁଲ,\nକବିତାର ସେତୁ ଯୋଡ଼ିଦିଏ ସବୁ ଭାଷାର କୂଳ।"
        ),
        UtsavDrop(
            id = "utsav_raja_parba",
            title = "Raja Parba & Kabir Jayanti",
            dateWindowLabel = "May – June • Earth & Awakening",
            monthRange = Calendar.MAY..Calendar.JUNE,
            emoji = "🌿",
            accentHex = 0xFF26A69A,
            description = "Honoring Odisha's Raja festival of swings alongside Sant Kabir's timeless dohas.",
            coupletEn = "Seek the truth within the quiet mirror of the heart,\nNo temple bell rings louder than kindness.",
            coupletHi = "पोथी पढ़ि पढ़ि जग मुआ, पंडित भया न कोय,\nढाई आखर प्रेम का, पढ़े सो पंडित होय।",
            coupletOr = "ରଜ ଦୋଳିର ଗୀତରେ ନାଚେ ଓଡ଼ିଆ ମନ,\nମାଟି ଓ ପ୍ରକୃତି ସହ ବନ୍ଧା ଆମର ଜୀବନ।"
        ),
        UtsavDrop(
            id = "utsav_sawan_monsoon",
            title = "Sawan Mehfil & Monsoon Ghazals",
            dateWindowLabel = "July – August • Rains",
            monthRange = Calendar.JULY..Calendar.AUGUST,
            emoji = "🌧️",
            accentHex = 0xFF5C6BC0,
            description = "Petrichor, classical Malhar ragas, and rain-washed longing across Indian poetry.",
            coupletEn = "First raindrops write silver verses on the windowpane,\nAwakening memories tucked between dusty pages.",
            coupletHi = "सावन की पहली बूँद ने जब मिट्टी को छुआ,\nपुराना कोई ख़त फिर से ताज़ा हो गया।",
            coupletOr = "ଶ୍ରାବଣର ପ୍ରଥମ ବର୍ଷାରେ ଭିଜେ ମନର ପୃଷ୍ଠା,\nମେଘର ମଲ୍ଲାରରେ ଭାସି ଆସେ ପୁରୁଣା ସ୍ମୃତିର କଥା।"
        ),
        UtsavDrop(
            id = "utsav_sharad_diwali",
            title = "Sharad Purnima & Deepavali",
            dateWindowLabel = "September – November • Festival of Lights",
            monthRange = Calendar.SEPTEMBER..Calendar.NOVEMBER,
            emoji = "🪔",
            accentHex = 0xFFFF9800,
            description = "Moonlit autumn nights, diyas of hope, and luminous celebrations of peace.",
            coupletEn = "One earthen lamp defies the widest darkness,\nOne honest verse outlives a hundred storms.",
            coupletHi = "एक छोटा सा दिया अँधेरे से लड़ जाता है,\nएक सच्चा शेर दिलों में उजाला भर जाता है।",
            coupletOr = "ଦୀପାବଳିର ଆଲୋକରେ ଉଜ୍ଜ୍ୱଳ ହେଉ ପ୍ରତିଟି ଘର,\nକବିତାର ଆଶୀର୍ବାଦରେ ଦୂର ହେଉ ସବୁ ଅନ୍ଧାର।"
        )
    )

    private val _activeDrop = MutableStateFlow(resolveDropForCurrentCalendar())
    val activeDrop: StateFlow<UtsavDrop> = _activeDrop.asStateFlow()

    fun initialize(context: Context) {
        refreshTodayUtsav(context)
    }

    fun refreshTodayUtsav(context: Context): UtsavDrop {
        val drop = resolveDropForCurrentCalendar()
        _activeDrop.value = drop
        val dayKey = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_SYNC_DAY, dayKey)
            .apply()
        return drop
    }

    private fun resolveDropForCurrentCalendar(): UtsavDrop {
        val month = Calendar.getInstance().get(Calendar.MONTH)
        return allDrops.firstOrNull { month in it.monthRange } ?: allDrops.first()
    }
}
