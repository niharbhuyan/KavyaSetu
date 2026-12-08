package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.VelvetRose

data class MeterLesson(
    val id: String,
    val title: String,
    val tradition: String, // "Ilm-e-Arooz (Urdu/Hindi)", "Odia Chhanda & Champu", "Doha & Chaupai"
    val languageCode: String,
    val ruknOrPattern: String,
    val beatSequence: String, // e.g., "1-2-2-2 • 1-2-2-2"
    val explanation: String,
    val exampleVerse: String,
    val examplePoet: String
)

data class SyllableBeatToken(
    val tokenText: String,
    val isGuru: Boolean, // true = Guru (— / 2 matras), false = Laghu (• / 1 matra)
    val matraWeight: Int
)

data class MeterQuizQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val ustaadExplanation: String
)

object ChhandaBahrAcademyEngine {
    val lessons: List<MeterLesson> = listOf(
        MeterLesson(
            id = "bahr_hazaj",
            title = "Bahr-e-Hazaj Musamman Saalim",
            tradition = "Ilm-e-Arooz (Urdu/Hindi)",
            languageCode = "hindi",
            ruknOrPattern = "मफ़ाईलुन × 4 (Mafaa'eelan × 4)",
            beatSequence = "• — — — | • — — — | • — — — | • — — — (1222 × 4)",
            explanation = "One of the most beloved and melodious meters in Urdu and Hindi Ghazal. Each foot begins with a short syllable (Laghu, 1) followed by three long syllables (Guru, 2-2-2).",
            exampleVerse = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले",
            examplePoet = "Mirza Ghalib"
        ),
        MeterLesson(
            id = "odia_chokhi_chhanda",
            title = "Chokhi Chhanda (ଚୋଖି ଛନ୍ଦ)",
            tradition = "Odia Chhanda & Champu",
            languageCode = "odia",
            ruknOrPattern = "4 Lines • 16-9-9-14 Akshara Cadence",
            beatSequence = "— • — • | — • — — (Musical Odissi Raga Kedar / Chokhi)",
            explanation = "A classical Odia Akshara-vritta Chhanda celebrated in Kavyas and Bhajans. Its asymmetrical line lengths create a cresting wave of emotion when sung in Tarannum.",
            exampleVerse = "ମଙ୍ଗଳ ଅଇଲା ଉଷା ବିଶ୍ବ-ବିନୋଦିନୀ\nନିହାର-ମୁକୁତା-ମାଳା ବକ୍ଷେ ବିରାଜିନୀ",
            examplePoet = "Swabhaba Kabi Gangadhar Meher"
        ),
        MeterLesson(
            id = "bahr_ramal",
            title = "Bahr-e-Ramal Musamman Mahzoof",
            tradition = "Ilm-e-Arooz (Urdu/Hindi)",
            languageCode = "hindi",
            ruknOrPattern = "फ़ाइलातुन × 3 + फ़ाइलुन (Faa'ilaatun × 3 + Faa'ilun)",
            beatSequence = "— • — — | — • — — | — • — — | — • — (2122 × 3 + 212)",
            explanation = "A stately, reflective meter ideal for philosophical Ghazals and introspective recitations. Each foot opens with a strong long beat (Guru).",
            exampleVerse = "दिल-ए-नादाँ तुझे हुआ क्या है\nआख़िर इस दर्द की दवा क्या है",
            examplePoet = "Mirza Ghalib"
        ),
        MeterLesson(
            id = "odia_kishorachandra_champu",
            title = "Kishorachandrananda Champu (ଚମ୍ପୂ ରୀତି)",
            tradition = "Odia Chhanda & Champu",
            languageCode = "odia",
            ruknOrPattern = "Alliterative Adi-Prasa & Antya-Prasa",
            beatSequence = "— — • — | — — • — (Odissi Tala Ektali / Tripata)",
            explanation = "Mastered by Kabisurya Baladev Rath, Champu blends lyrical poetry with rhythmic prose, matching every stanza to a specific classical Odissi Raga and initial consonant chime.",
            exampleVerse = "ତୁମ୍ଭେ ପରା ମୋର ପ୍ରାଣର ଦେବତା\nହୃଦୟ ମନ୍ଦିରେ ତୁମ୍ଭରି ମୂର୍ତ୍ତି ସଦା ବିରାଜିତା",
            examplePoet = "Kabisurya Baladev Rath"
        ),
        MeterLesson(
            id = "doha_chhand",
            title = "Classical Doha Chhand (दोहा छंद)",
            tradition = "Doha & Chaupai",
            languageCode = "hindi",
            ruknOrPattern = "Matrik Chhand: 13 + 11 = 24 Matras per line",
            beatSequence = "13 Matras (Vishram) • 11 Matras (Ending on Guru-Laghu 2-1)",
            explanation = "Immortalized by Kabir Das, Tulsi, and Rahim. Each line pauses at 13 Matras and concludes after 11 more Matras with a crisp Guru-Laghu (— •) cadence.",
            exampleVerse = "बुरा जो देखन मैं चला, बुरा न मिलिया कोय\nजो दिल खोजा आपना, मुझसे बुरा न कोय",
            examplePoet = "Sant Kabir Das"
        )
    )

    val quizQuestions: List<MeterQuizQuestion> = listOf(
        MeterQuizQuestion(
            id = "q1",
            question = "In Urdu/Hindi Ilm-e-Arooz, what is the numeric beat pattern of the foot 'Mafaa'eelan' (मफ़ाईलुन) in Bahr-e-Hazaj?",
            options = listOf("1-2-2-2 (• — — —)", "2-1-2-2 (— • — —)", "2-2-1-2 (— — • —)", "1-1-2-1 (• • — •)"),
            correctIndex = 0,
            ustaadExplanation = "'Mafaa'eelan' begins with a short Laghu syllable ('Ma' = 1) followed by three long Guru syllables ('faa-ee-lan' = 2-2-2)."
        ),
        MeterQuizQuestion(
            id = "q2",
            question = "Which Odia poetic form, perfected by Kabisurya Baladev Rath, combines alphabetical alliteration with classical Odissi Ragas?",
            options = listOf("Kishorachandrananda Champu", "Rubaiyat", "Marsiya", "Free Verse"),
            correctIndex = 0,
            ustaadExplanation = "Kabisurya Baladev Rath's Kishorachandrananda Champu famously pairs 34 songs with the 34 consonants of the Odia alphabet from 'Ka' to 'Ksha'."
        ),
        MeterQuizQuestion(
            id = "q3",
            question = "How many Matras (prosodic beats) make up the first and second halves (Charans) of a classical Doha couplet?",
            options = listOf("13 Matras + 11 Matras (24 total)", "16 Matras + 16 Matras", "10 Matras + 10 Matras", "8 Matras + 8 Matras"),
            correctIndex = 0,
            ustaadExplanation = "A Doha has 13 Matras in its odd Charans (1st & 3rd) and 11 Matras in its even Charans (2nd & 4th), totaling 24 Matras per line."
        ),
        MeterQuizQuestion(
            id = "q4",
            question = "In Chhanda prosody, what is a long vowel syllable (like आ, ई, ऊ, ए, ओ, or Odia ଆ, ঈ, ਊ) called and how many Matras does it carry?",
            options = listOf("Guru (—) carrying 2 Matras", "Laghu (•) carrying 1 Matra", "Sakin carrying 0 Matras", "Radif carrying 4 Matras"),
            correctIndex = 0,
            ustaadExplanation = "Long vowel sounds are classified as Guru (—) and count as 2 Matras, whereas short vowels (अ, इ, उ / ଅ, ଇ, ଉ) are Laghu (•) and count as 1 Matra."
        )
    )

    private val longVowelMarkers = setOf(
        // Devanagari long matras & independent vowels
        'ा', 'ी', 'ू', 'े', 'ै', 'ो', 'ौ', 'ं', 'ः', 'आ', 'ई', 'ऊ', 'ए', 'ऐ', 'ओ', 'औ',
        // Odia long matras & independent vowels
        'ା', 'ୀ', 'ୂ', 'େ', 'ୈ', 'ୋ', 'ୌ', 'ଂ', 'ଃ', 'ଆ', 'ଈ', 'ଊ', 'ଏ', 'ଐ', 'ଓ', 'ଔ'
    )

    /**
     * Live Syllable & Matra Tapping Analyzer:
     * Breaks any Hindi, Odia, Urdu, or English poetic line into word/syllable tokens
     * and calculates Laghu (• / 1) vs Guru (— / 2) prosodic weight.
     */
    fun analyzeLineProsody(inputLine: String): List<SyllableBeatToken> {
        val words = inputLine.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()

        return words.map { word ->
            val hasLongMarker = word.any { ch -> ch in longVowelMarkers } ||
                word.length >= 4 ||
                word.contains("aa", ignoreCase = true) ||
                word.contains("ee", ignoreCase = true) ||
                word.contains("oo", ignoreCase = true)
            val isGuru = hasLongMarker
            SyllableBeatToken(
                tokenText = word,
                isGuru = isGuru,
                matraWeight = if (isGuru) 2 else 1
            )
        }
    }

    fun matchClosestMeter(totalMatras: Int): String {
        return when {
            totalMatras in 22..26 -> "Closest Match: Classical Doha / Bahr-e-Ramal (24 Matras)"
            totalMatras in 27..32 -> "Closest Match: Bahr-e-Hazaj Musamman Saalim / Chaupai (28-32 Matras)"
            totalMatras in 14..21 -> "Closest Match: Odia Chokhi / Kedar Chhanda Pada (16-20 Matras)"
            else -> "Free-flowing Nazm / Gitikavya Cadence ($totalMatras Matras)"
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChhandaBahrAcademyDialog(
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedLesson by remember { mutableStateOf(ChhandaBahrAcademyEngine.lessons.first()) }
    var liveTapInput by remember {
        mutableStateOf("हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले")
    }

    // Quiz State
    var currentQuizIndex by remember { mutableIntStateOf(0) }
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }
    var quizScore by remember { mutableIntStateOf(0) }
    var quizCompleted by remember { mutableStateOf(false) }

    val tabs = listOf("📚 Lessons", "🥁 Live Taqti Pad", "🏆 Meter Quiz")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.91f)
                .testTag("chhanda_bahr_academy_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = DeepMidnight,
            border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🎼 Chhanda & Bahr Academy • छंद और बहर",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AntiqueGold
                        )
                        Text(
                            text = "Master Urdu/Hindi Ilm-e-Arooz, Odia Chhanda & Doha Prosody",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Chhanda Academy",
                            tint = AntiqueGold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = RoyalPlum,
                    contentColor = AntiqueGold,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            // Lessons Tab
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ChhandaBahrAcademyEngine.lessons.forEach { lesson ->
                                    val isSelected = selectedLesson.id == lesson.id
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedLesson = lesson },
                                        label = { Text(lesson.title, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AntiqueGold,
                                            selectedLabelColor = DeepMidnight,
                                            containerColor = RoyalPlum,
                                            labelColor = Color.White
                                        )
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                                border = BorderStroke(1.2.dp, AntiqueGold)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MysticTeal.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, MysticTeal)
                                    ) {
                                        Text(
                                            text = selectedLesson.tradition,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MysticTeal,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    Text(
                                        text = selectedLesson.title,
                                        fontSize = 18.sp,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )

                                    Text(
                                        text = "Arkaan / Structure: ${selectedLesson.ruknOrPattern}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = DeepMidnight.copy(alpha = 0.8f),
                                        border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "🥁 Beat Map: ${selectedLesson.beatSequence}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }

                                    Text(
                                        text = selectedLesson.explanation,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = DeepMidnight,
                                        border = BorderStroke(1.dp, VelvetRose.copy(alpha = 0.6f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "✨ Classical Exemplar (${selectedLesson.examplePoet})",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AntiqueGold
                                                )
                                                IconButton(
                                                    onClick = {
                                                        audioReciter.speak(
                                                            selectedLesson.exampleVerse,
                                                            selectedLesson.languageCode
                                                        )
                                                    },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Recite Meter Exemplar",
                                                        tint = AntiqueGold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = selectedLesson.exampleVerse,
                                                fontSize = 16.sp,
                                                lineHeight = 24.sp,
                                                fontFamily = FontFamily.Serif,
                                                color = Color.White
                                            )
                                            Button(
                                                onClick = {
                                                    liveTapInput = selectedLesson.exampleVerse.lines().firstOrNull().orEmpty()
                                                    selectedTab = 1
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = AntiqueGold,
                                                    contentColor = DeepMidnight
                                                )
                                            ) {
                                                Text("Open in Live Taqti Syllable Pad →", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Live Syllable & Matra Tapping Pad
                            val tokens = remember(liveTapInput) {
                                ChhandaBahrAcademyEngine.analyzeLineProsody(liveTapInput)
                            }
                            val totalMatras = remember(tokens) { tokens.sumOf { it.matraWeight } }
                            val closestMeter = remember(totalMatras) {
                                ChhandaBahrAcademyEngine.matchClosestMeter(totalMatras)
                            }

                            Text(
                                text = "Type or paste any Hindi, Urdu, Odia, or English poetic line to inspect its Laghu (• / 1) and Guru (— / 2) prosodic beats in real time:",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )

                            OutlinedTextField(
                                value = liveTapInput,
                                onValueChange = { liveTapInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chhanda_live_taqti_input"),
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AntiqueGold,
                                    unfocusedBorderColor = AntiqueGold.copy(alpha = 0.4f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            // Quick Sample Line Presets
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले",
                                    "ମଙ୍ଗଳ ଅଇଲା ଉଷା ବିଶ୍ବ-ବିନୋଦିନୀ",
                                    "बुरा जो देखन मैं चला बुरा न मिलिया कोय",
                                    "Faith is the bird that feels the light"
                                ).forEach { sample ->
                                    FilterChip(
                                        selected = liveTapInput == sample,
                                        onClick = { liveTapInput = sample },
                                        label = { Text(sample.take(24) + "…", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MysticTeal,
                                            selectedLabelColor = Color.White,
                                            containerColor = RoyalPlum,
                                            labelColor = Color.White
                                        )
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                                border = BorderStroke(1.2.dp, AntiqueGold)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "🥁 Total Prosodic Weight: $totalMatras Matras",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold
                                        )
                                        Text(
                                            text = "${tokens.count { !it.isGuru }} Laghu • ${tokens.count { it.isGuru }} Guru",
                                            fontSize = 11.sp,
                                            color = MysticTeal,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Text(
                                        text = closestMeter,
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )

                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        tokens.forEach { token ->
                                            val badgeColor = if (token.isGuru) AntiqueGold else MysticTeal
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = badgeColor.copy(alpha = 0.18f),
                                                border = BorderStroke(1.dp, badgeColor),
                                                modifier = Modifier.clickable {
                                                    audioReciter.speak(token.tokenText, "hindi")
                                                }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = token.tokenText,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                    Text(
                                                        text = if (token.isGuru) "— Guru (2)" else "• Laghu (1)",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = badgeColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            // Gamified Meter Quiz
                            val questions = ChhandaBahrAcademyEngine.quizQuestions
                            if (quizCompleted) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                                    border = BorderStroke(1.5.dp, AntiqueGold)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Text(
                                            text = "Arooz & Chhanda Mastery Complete!",
                                            fontSize = 18.sp,
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold
                                        )
                                        Text(
                                            text = "You scored $quizScore / ${questions.size}",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Button(
                                            onClick = {
                                                currentQuizIndex = 0
                                                selectedOptionIndex = null
                                                quizScore = 0
                                                quizCompleted = false
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AntiqueGold,
                                                contentColor = DeepMidnight
                                            )
                                        ) {
                                            Text("Play Again", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                val currentQ = questions[currentQuizIndex]
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                                    border = BorderStroke(1.2.dp, AntiqueGold)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Question ${currentQuizIndex + 1} of ${questions.size} • Score: $quizScore",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MysticTeal
                                        )
                                        Text(
                                            text = currentQ.question,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )

                                        currentQ.options.forEachIndexed { idx, opt ->
                                            val isPicked = selectedOptionIndex == idx
                                            val isCorrect = idx == currentQ.correctIndex
                                            val borderColor = when {
                                                selectedOptionIndex == null -> AntiqueGold.copy(alpha = 0.4f)
                                                isCorrect -> Color(0xFF66BB6A)
                                                isPicked -> VelvetRose
                                                else -> AntiqueGold.copy(alpha = 0.2f)
                                            }
                                            Surface(
                                                onClick = {
                                                    if (selectedOptionIndex == null) {
                                                        selectedOptionIndex = idx
                                                        if (idx == currentQ.correctIndex) {
                                                            quizScore += 1
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                color = DeepMidnight.copy(alpha = 0.78f),
                                                border = BorderStroke(1.2.dp, borderColor)
                                            ) {
                                                Text(
                                                    text = opt,
                                                    fontSize = 13.sp,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(12.dp)
                                                )
                                            }
                                        }

                                        if (selectedOptionIndex != null) {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                color = AntiqueGold.copy(alpha = 0.14f),
                                                border = BorderStroke(0.8.dp, AntiqueGold)
                                            ) {
                                                Text(
                                                    text = "💡 Ustaad Note: ${currentQ.ustaadExplanation}",
                                                    fontSize = 12.sp,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }

                                            Button(
                                                onClick = {
                                                    if (currentQuizIndex + 1 < questions.size) {
                                                        currentQuizIndex += 1
                                                        selectedOptionIndex = null
                                                    } else {
                                                        quizCompleted = true
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = AntiqueGold,
                                                    contentColor = DeepMidnight
                                                )
                                            ) {
                                                Text(
                                                    text = if (currentQuizIndex + 1 < questions.size) "Next Question →" else "Finish Challenge",
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
