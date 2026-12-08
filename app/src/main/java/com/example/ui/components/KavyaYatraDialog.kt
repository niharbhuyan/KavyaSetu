package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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

data class LiteraryLandmark(
    val id: String,
    val landmarkName: String,
    val cityAndRegion: String,
    val poetIcons: String,
    val languageCode: String,
    val mapXFraction: Float, // 0..1 on stylized heritage canvas
    val mapYFraction: Float, // 0..1 on stylized heritage canvas
    val historicalStory: String,
    val signatureVerse: String,
    val verseTranslation: String,
    val dialectGlossary: List<Pair<String, String>>,
    val filterPoetKeyword: String,
    val accentHex: Long
)

object KavyaYatraAtlas {
    val landmarks: List<LiteraryLandmark> = listOf(
        LiteraryLandmark(
            id = "ballimaran_delhi",
            landmarkName = "Ghalib ki Haveli, Ballimaran",
            cityAndRegion = "Old Delhi (Shahjahanabad)",
            poetIcons = "Mirza Ghalib • Zauq • Bahadur Shah Zafar",
            languageCode = "hindi",
            mapXFraction = 0.34f,
            mapYFraction = 0.28f,
            historicalStory = "Nestled in the winding lanes of Chandni Chowk, Ghalib's sandstone haveli witnessed candle-lit Mushairas where Rekhta and Persian philosophical Ghazals reached their zenith.",
            signatureVerse = "पूछते हैं वो कि 'ग़ालिब' कौन है\nकोई बतलाओ कि हम बतलाएँ क्या",
            verseTranslation = "They ask: 'Who is this Ghalib?' Someone tell me—what should I tell them?",
            dialectGlossary = listOf(
                "रेख़्ता (Rekhta)" to "Classical synthesis of Hindavi and Persian poetic diction",
                "बल्लीमारान (Ballimaran)" to "Historic boatmen's quarter in Old Delhi where Ghalib lived"
            ),
            filterPoetKeyword = "Ghalib",
            accentHex = 0xFFD4AF37
        ),
        LiteraryLandmark(
            id = "ganjam_puri_odisha",
            landmarkName = "Kabisurya Mandapa & Puri Nilachala",
            cityAndRegion = "Ganjam & Puri, Coastal Odisha",
            poetIcons = "Kabisurya Baladev Rath • Upendra Bhanja • Gopabandhu Das",
            languageCode = "odia",
            mapXFraction = 0.68f,
            mapYFraction = 0.66f,
            historicalStory = "From the royal courts of Athagad-Ganjam to the sacred sea breeze of Puri's Jagannath Temple, coastal Odisha birthed musical Champu, Riti-Yuga ornate Alankara, and patriotic Gitika.",
            signatureVerse = "ତୁମ୍ଭେ ପରା ମୋର ପ୍ରାଣର ଦେବତା\nହୃଦୟ ମନ୍ଦିରେ ତୁମ୍ଭରି ମୂର୍ତ୍ତି ସଦା ବିରାଜିତା",
            verseTranslation = "You alone are the sovereign deity of my soul; in the temple of my heart, your presence eternally shines.",
            dialectGlossary = listOf(
                "ଚମ୍ପୂ (Champu)" to "Classical Odia genre blending musical alliterative verse and prose",
                "ନୀଳାଚଳ (Nilachala)" to "The sacred Blue Mountain abode of Lord Jagannath in Puri"
            ),
            filterPoetKeyword = "Kabisurya",
            accentHex = 0xFF26A69A
        ),
        LiteraryLandmark(
            id = "barpali_sambalpur",
            landmarkName = "Tapaswini Ashram, Barpali",
            cityAndRegion = "Bargarh & Sambalpur, Western Odisha",
            poetIcons = "Swabhaba Kabi Gangadhar Meher",
            languageCode = "odia",
            mapXFraction = 0.56f,
            mapYFraction = 0.58f,
            historicalStory = "Weaving handloom by day and immortal poetry by night, Gangadhar Meher transformed the forests, Mahanadi river banks, and Valmiki's ashram into living characters in Odia literature.",
            signatureVerse = "ମଙ୍ଗଳ ଅଇଲା ଉଷା ବିଶ୍ବ-ବିନୋଦିନୀ\nନିହାର-ମୁକୁତା-ମାଳା ବକ୍ଷେ ବିରାଜିନୀ",
            verseTranslation = "Auspicious Dawn arrives to enchant the universe, wearing a garland of dewdrops like pearls upon her chest.",
            dialectGlossary = listOf(
                "ନିହାର (Nihara)" to "Morning dewdrops glistening like pearls at sunrise",
                "ସ୍ୱଭାବ କବି (Swabhaba Kabi)" to "Nature's own poet—honorific bestowed on Gangadhar Meher"
            ),
            filterPoetKeyword = "Gangadhar Meher",
            accentHex = 0xFF42A5F5
        ),
        LiteraryLandmark(
            id = "kashi_awadh",
            landmarkName = "Kabir Chaura & Kaiserbagh",
            cityAndRegion = "Kashi (Varanasi) & Lucknow",
            poetIcons = "Sant Kabir Das • Mir Taqi Mir",
            languageCode = "hindi",
            mapXFraction = 0.54f,
            mapYFraction = 0.38f,
            historicalStory = "Where the timeless ghats of Varanasi echo with Kabir's fearless Dohas and the arches of Awadh carry Mir Taqi Mir's delicate Lucknowi Nazakat.",
            signatureVerse = "पत्ता पत्ता बूटा बूटा हाल हमारा जाने है\nजाने न जाने गुल ही न जाने बाग़ तो सारा जाने है",
            verseTranslation = "Every leaf and every sapling knows my state; whether the rose knows or not, the entire garden knows.",
            dialectGlossary = listOf(
                "सधुक्कड़ी (Sadhukkadi)" to "Kabir's vibrant vernacular blending Bhojpuri, Awadhi, and Braj",
                "नज़ाकत (Nazakat)" to "Subtle grace and emotional delicacy of the Lucknow school"
            ),
            filterPoetKeyword = "Mir",
            accentHex = 0xFFAB47BC
        ),
        LiteraryLandmark(
            id = "lahore_sialkot",
            landmarkName = "Ravi Riverbank & Sialkot Courtyard",
            cityAndRegion = "Punjab Literary Corridor",
            poetIcons = "Faiz Ahmad Faiz • Allama Iqbal",
            languageCode = "hindi",
            mapXFraction = 0.22f,
            mapYFraction = 0.18f,
            historicalStory = "A crucible of soaring philosophical Nazms on selfhood (Khudi) and revolutionary modern verse uniting classical romance with social justice.",
            signatureVerse = "बोल कि लब आज़ाद हैं तेरे\nबोल ज़बाँ अब तक तेरी है",
            verseTranslation = "Speak, for your lips are free; speak, for your tongue is still your own.",
            dialectGlossary = listOf(
                "ख़ुदी (Khudi)" to "Awakened spiritual selfhood and creative resilience",
                "नज़्म (Nazm)" to "Thematically unified poetic composition"
            ),
            filterPoetKeyword = "Faiz",
            accentHex = 0xFFE91E63
        ),
        LiteraryLandmark(
            id = "santiniketan_bengal",
            landmarkName = "Uttarayan Grove, Santiniketan",
            cityAndRegion = "Birbhum & Kolkata",
            poetIcons = "Kabiguru Rabindranath Tagore",
            languageCode = "english",
            mapXFraction = 0.78f,
            mapYFraction = 0.48f,
            historicalStory = "Under the open skies and sal trees of Santiniketan, Tagore crafted the English and Indian lyrics of Gitanjali, celebrating the meeting of finite humanity and the infinite.",
            signatureVerse = "Faith is the bird that feels the light\nand sings when the dawn is still dark.",
            verseTranslation = "Even before daybreak is visible, the awakened heart sings to the approaching light.",
            dialectGlossary = listOf(
                "Gitanjali (गीतांजलि / ଗୀତାଞ୍ଜଳି)" to "Song Offerings—cycles of devotional and nature lyrics",
                "Jiban-Debata" to "The indwelling Lord of Life and poetic muse"
            ),
            filterPoetKeyword = "Tagore",
            accentHex = 0xFF66BB6A
        )
    )
}

@Composable
fun KavyaYatraDialog(
    audioReciter: AudioReciter,
    ambientPlayer: AmbientSoundscapePlayer,
    onExplorePoetFromRegion: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedLandmark by remember { mutableStateOf(KavyaYatraAtlas.landmarks[1]) } // Default to Odisha Ganjam/Puri or Delhi

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("kavya_yatra_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = DeepMidnight,
            border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🗺️ Kavya Yatra • काव्य यात्रा • କାବ୍ୟ ଯାତ୍ରା",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AntiqueGold
                        )
                        Text(
                            text = "Interactive Literary Heritage Map across India & Odisha",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Kavya Yatra",
                            tint = AntiqueGold
                        )
                    }
                }

                // Stylized Literary Heritage Map Canvas
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1022)),
                    border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.6f))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                            // Draw poetic caravan route lines between landmarks
                            val pts = KavyaYatraAtlas.landmarks.map {
                                Offset(w * it.mapXFraction, h * it.mapYFraction)
                            }
                            for (i in 0 until pts.size - 1) {
                                drawLine(
                                    color = Color(0x55D4AF37),
                                    start = pts[i],
                                    end = pts[i + 1],
                                    strokeWidth = 3f,
                                    pathEffect = dashEffect
                                )
                            }

                            // Draw landmark nodes
                            KavyaYatraAtlas.landmarks.forEach { node ->
                                val center = Offset(w * node.mapXFraction, h * node.mapYFraction)
                                val isSelected = node.id == selectedLandmark.id
                                val nodeColor = Color(node.accentHex)
                                if (isSelected) {
                                    drawCircle(
                                        color = nodeColor.copy(alpha = 0.32f),
                                        radius = 28f,
                                        center = center
                                    )
                                }
                                drawCircle(
                                    color = if (isSelected) AntiqueGold else nodeColor,
                                    radius = if (isSelected) 13f else 9f,
                                    center = center
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DeepMidnight.copy(alpha = 0.85f),
                            border = BorderStroke(0.7.dp, AntiqueGold),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "📍 Active Stop: ${selectedLandmark.cityAndRegion}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Region Selector Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KavyaYatraAtlas.landmarks.forEach { landmark ->
                        val isSelected = selectedLandmark.id == landmark.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedLandmark = landmark },
                            label = {
                                Text(
                                    text = landmark.cityAndRegion,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(landmark.accentHex),
                                selectedLabelColor = DeepMidnight,
                                containerColor = RoyalPlum,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                // Detailed Landmark Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                    border = BorderStroke(1.2.dp, Color(selectedLandmark.accentHex))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(selectedLandmark.accentHex).copy(alpha = 0.16f),
                                        RoyalPlum
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = selectedLandmark.landmarkName,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                        Text(
                            text = "✒️ Masters: ${selectedLandmark.poetIcons}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = selectedLandmark.historicalStory,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )

                        // Signature Regional Verse
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = DeepMidnight.copy(alpha = 0.82f),
                            border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.45f))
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
                                        text = "✨ Heritage Verse of ${selectedLandmark.cityAndRegion}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )
                                    IconButton(
                                        onClick = {
                                            audioReciter.speak(
                                                selectedLandmark.signatureVerse,
                                                selectedLandmark.languageCode
                                            )
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Recite Regional Verse",
                                            tint = AntiqueGold
                                        )
                                    }
                                }
                                Text(
                                    text = selectedLandmark.signatureVerse,
                                    fontSize = 16.sp,
                                    lineHeight = 25.sp,
                                    fontFamily = FontFamily.Serif,
                                    color = Color.White
                                )
                                Text(
                                    text = "“${selectedLandmark.verseTranslation}”",
                                    fontSize = 12.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = AntiqueGold.copy(alpha = 0.9f)
                                )
                            }
                        }

                        // Local Dialect & Literary Glossary
                        Text(
                            text = "📖 Regional Literary & Dialect Glossary:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticTeal
                        )
                        selectedLandmark.dialectGlossary.forEach { (term, meaning) ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = DeepMidnight.copy(alpha = 0.65f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(text = term, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AntiqueGold)
                                    Text(text = meaning, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onExplorePoetFromRegion(selectedLandmark.filterPoetKeyword)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AntiqueGold,
                                contentColor = DeepMidnight
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Explore ${selectedLandmark.filterPoetKeyword} Verses from ${selectedLandmark.cityAndRegion}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
