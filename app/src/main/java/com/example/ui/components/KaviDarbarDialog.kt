package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.VelvetRose

data class KaviDarbarProfile(
    val id: String,
    val fullName: String,
    val takhallus: String,
    val nativeScriptName: String,
    val era: String,
    val tradition: String, // "Hindi / Urdu", "Odia Classical", "English / World"
    val languageCode: String, // "hindi", "odia", "english"
    val signatureForm: String,
    val biography: String,
    val signatureCouplet: String,
    val signatureTranslation: String,
    val accentHex: Long
)

object KaviDarbarRepository {
    val masterPoets: List<KaviDarbarProfile> = listOf(
        KaviDarbarProfile(
            id = "mirza_ghalib",
            fullName = "Mirza Asadullah Baig Khan",
            takhallus = "Ghalib",
            nativeScriptName = "मिर्ज़ा ग़ालिब • مرزا غالب",
            era = "1797 – 1869 • Mughal Delhi",
            tradition = "Hindi / Urdu",
            languageCode = "hindi",
            signatureForm = "Philosophical Ghazal & Paradoxical Sher",
            biography = "The preeminent master of the Urdu and Persian Ghazal, celebrated for weaving metaphysical longing, wit, and existential depth into razor-sharp couplets.",
            signatureCouplet = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले",
            signatureTranslation = "Thousands of desires, each worth dying for; many of my longings were fulfilled, yet still too few.",
            accentHex = 0xFFD4AF37
        ),
        KaviDarbarProfile(
            id = "kabisurya_baladev",
            fullName = "Kabisurya Baladev Rath",
            takhallus = "Kabisurya",
            nativeScriptName = "କବିସୂର୍ଯ୍ୟ ବଳଦେବ ରଥ",
            era = "1789 – 1845 • Ganjam, Odisha",
            tradition = "Odia Classical",
            languageCode = "odia",
            signatureForm = "Champu, Chhanda & Odissi Gitikavya",
            biography = "Revered as the 'Sun of Poets' in Odia literature, composer of the immortal Kishorachandrananda Champu and master of musical alliteration.",
            signatureCouplet = "ତୁମ୍ଭେ ପରା ମୋର ପ୍ରାଣର ଦେବତା\nହୃଦୟ ମନ୍ଦିରେ ତୁମ୍ଭରି ମୂର্ত୍ତି ସദା ବିରାଜିତା",
            signatureTranslation = "You alone are the sovereign deity of my soul; within the temple of my heart, your presence eternally shines.",
            accentHex = 0xFF26A69A
        ),
        KaviDarbarProfile(
            id = "faiz_ahmad_faiz",
            fullName = "Faiz Ahmad Faiz",
            takhallus = "Faiz",
            nativeScriptName = "फ़ैज़ अहमद फ़ैज़ • فیض احمد فیض",
            era = "1911 – 1984 • Sialkot & Lahore",
            tradition = "Hindi / Urdu",
            languageCode = "hindi",
            signatureForm = "Inqilabi Nazm & Romantic Realism",
            biography = "Bridged classical beloved-and-lover ghazal metaphors with human dignity, resilience, and social conscience.",
            signatureCouplet = "बोल कि लब आज़ाद हैं तेरे\nबोल ज़बाँ अब तक तेरी है",
            signatureTranslation = "Speak, for your lips are free; speak, for your tongue is still your own.",
            accentHex = 0xFFE91E63
        ),
        KaviDarbarProfile(
            id = "gangadhar_meher",
            fullName = "Swabhaba Kabi Gangadhar Meher",
            takhallus = "Swabhaba Kabi",
            nativeScriptName = "ସ୍ୱଭାବ କବି ଗଙ୍ଗାଧର ମେହେର",
            era = "1862 – 1924 • Barpali, Odisha",
            tradition = "Odia Classical",
            languageCode = "odia",
            signatureForm = "Prakruti Kavya & Tapaswini Epics",
            biography = "Known as Nature's Poet of Odisha, celebrated for personifying dawn, rivers, and forests with unmatched tenderness and moral clarity.",
            signatureCouplet = "ମଙ୍ଗଳ ଅଇলা ଉଷା ବିଶ୍ବ-ବିନୋଦିନୀ\nନିହାର-ମୁକୁତା-ମାଳା ବକ୍ଷେ ବିରାജിନୀ",
            signatureTranslation = "Auspicious Dawn arrives to enchant the universe, wearing a garland of dewdrops like pearls upon her heart.",
            accentHex = 0xFF42A5F5
        ),
        KaviDarbarProfile(
            id = "allama_iqbal",
            fullName = "Sir Muhammad Iqbal",
            takhallus = "Iqbal",
            nativeScriptName = "अल्लामा इक़बाल • علامہ اقبال",
            era = "1877 – 1938 • Sialkot",
            tradition = "Hindi / Urdu",
            languageCode = "hindi",
            signatureForm = "Khudi (Selfhood) & Cosmic Nazm",
            biography = "Poet-philosopher of spiritual awakening and soaring ambition, using the Shaheen (falcon) as an emblem of self-realization.",
            signatureCouplet = "ख़ुदी को कर बुलंद इतना कि हर तक़दीर से पहले\nख़ुदा बंदे से ख़ुद पूछे बता तेरी रज़ा क्या है",
            signatureTranslation = "Elevate your selfhood to such heights that before every decree of destiny, God Himself asks: Tell me, what is your wish?",
            accentHex = 0xFFFFB300
        ),
        KaviDarbarProfile(
            id = "gopabandhu_das",
            fullName = "Utkalmani Gopabandhu Das",
            takhallus = "Utkalmani",
            nativeScriptName = "ଉତ୍କଳମଣି ଗୋପବନ୍ଧୁ ଦାସ",
            era = "1877 – 1928 • Puri, Odisha",
            tradition = "Odia Classical",
            languageCode = "odia",
            signatureForm = "Bandira Atmakatha & Seva Gitika",
            biography = "The 'Jewel of Utkal', whose verses from prison transformed selfless compassion and sacrifice into timeless Odia literature.",
            signatureCouplet = "ମିଶୁ ମୋର ଦେହ ଏ ଦେଶ ମାଟିରେ\nଦେଶବାସୀ ଚାଲି ଯାଆନ୍ତୁ ପିଠିରେ",
            signatureTranslation = "Let my body mingle with the soil of this land, and let my countrymen walk forward across my shoulders.",
            accentHex = 0xFF66BB6A
        ),
        KaviDarbarProfile(
            id = "mir_taqi_mir",
            fullName = "Mir Taqi Mir",
            takhallus = "Mir",
            nativeScriptName = "मीर तक़ी मीर • میر تقی میر",
            era = "1723 – 1810 • Agra & Lucknow",
            tradition = "Hindi / Urdu",
            languageCode = "hindi",
            signatureForm = "Khuda-e-Sukhan Melancholic Ghazal",
            biography = "Honored as 'Khuda-e-Sukhan' (God of Poesy), whose deceptively simple diction carries bottomless pathos and musical cadence.",
            signatureCouplet = "पत्ता पत्ता बूटा बूटा हाल हमारा जाने है\nजाने न जाने गुल ही न जाने बाग़ तो सारा जाने है",
            signatureTranslation = "Every leaf and every sapling knows my state; whether the rose knows or not, the whole garden knows.",
            accentHex = 0xFFAB47BC
        ),
        KaviDarbarProfile(
            id = "rabindranath_tagore",
            fullName = "Kabiguru Rabindranath Tagore",
            takhallus = "Tagore",
            nativeScriptName = "Rabindranath Tagore • रबीन्द्रनाथ टैगोर",
            era = "1861 – 1941 • Santiniketan",
            tradition = "English / World",
            languageCode = "english",
            signatureForm = "Gitanjali Mystic Lyric & Free Verse",
            biography = "Nobel laureate whose English and Indian lyrical offerings bridge finite human love with the infinite music of nature.",
            signatureCouplet = "Faith is the bird that feels the light\nand sings when the dawn is still dark.",
            signatureTranslation = "Even before the sun crests the horizon, the awakened spirit intuits the coming radiance.",
            accentHex = 0xFF29B6F6
        )
    )
}

@Composable
fun KaviDarbarDialog(
    allShayaris: List<Shayari>,
    audioReciter: AudioReciter,
    onSelectPoetFilter: (String) -> Unit,
    onOpenJugalbandiWithPoet: (KaviDarbarProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTradition by remember { mutableStateOf("All") }
    var selectedPoet by remember { mutableStateOf<KaviDarbarProfile?>(KaviDarbarRepository.masterPoets.first()) }
    val traditions = listOf("All", "Hindi / Urdu", "Odia Classical", "English / World")

    val filteredPoets = remember(selectedTradition) {
        if (selectedTradition == "All") {
            KaviDarbarRepository.masterPoets
        } else {
            KaviDarbarRepository.masterPoets.filter { it.tradition == selectedTradition }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
                .testTag("kavi_darbar_dialog"),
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
                            text = "🏛️ Kavi Darbar • कवि दरबार • କବି ଦରବାର",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AntiqueGold
                        )
                        Text(
                            text = "Immortal Masters of Hindi, Urdu, Odia & English Poetry",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Kavi Darbar",
                            tint = AntiqueGold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tradition Filter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    traditions.forEach { tradition ->
                        val isSelected = selectedTradition == tradition
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTradition = tradition
                                selectedPoet = if (tradition == "All") {
                                    KaviDarbarRepository.masterPoets.first()
                                } else {
                                    KaviDarbarRepository.masterPoets.firstOrNull { it.tradition == tradition }
                                }
                            },
                            label = {
                                Text(
                                    text = tradition,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold,
                                selectedLabelColor = DeepMidnight,
                                containerColor = RoyalPlum.copy(alpha = 0.7f),
                                labelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    // Featured Spotlight Card for Active Poet
                    selectedPoet?.let { activePoet ->
                        item {
                            val matchingVerses = remember(allShayaris, activePoet) {
                                allShayaris.filter {
                                    it.author.contains(activePoet.takhallus, ignoreCase = true) ||
                                        it.author.contains(activePoet.fullName, ignoreCase = true) ||
                                        it.penName.contains(activePoet.takhallus, ignoreCase = true)
                                }
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                                border = BorderStroke(1.2.dp, Color(activePoet.accentHex))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(activePoet.accentHex).copy(alpha = 0.16f),
                                                    RoyalPlum
                                                )
                                            )
                                        )
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activePoet.nativeScriptName,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Serif,
                                                color = AntiqueGold
                                            )
                                            Text(
                                                text = "${activePoet.fullName} ('${activePoet.takhallus}')",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "${activePoet.era} • ${activePoet.signatureForm}",
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.72f)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(activePoet.accentHex).copy(alpha = 0.22f),
                                            border = BorderStroke(0.8.dp, Color(activePoet.accentHex))
                                        ) {
                                            Text(
                                                text = activePoet.tradition,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(activePoet.accentHex),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = activePoet.biography,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )

                                    // Signature Couplet Callout
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = DeepMidnight.copy(alpha = 0.78f),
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
                                                    text = "✨ Signature Verse (शाहकार शेर / ଶ୍ରେଷ୍ଠ ପଦ)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AntiqueGold
                                                )
                                                IconButton(
                                                    onClick = {
                                                        audioReciter.speak(
                                                            activePoet.signatureCouplet,
                                                            activePoet.languageCode
                                                        )
                                                    },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Recite Signature Couplet",
                                                        tint = AntiqueGold,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = activePoet.signatureCouplet,
                                                fontSize = 16.sp,
                                                lineHeight = 25.sp,
                                                fontFamily = FontFamily.Serif,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "“${activePoet.signatureTranslation}”",
                                                fontSize = 12.sp,
                                                fontStyle = FontStyle.Italic,
                                                color = AntiqueGold.copy(alpha = 0.9f)
                                            )
                                        }
                                    }

                                    // Action Buttons: Filter Verses or Start AI Jugalbandi
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                onSelectPoetFilter(activePoet.takhallus)
                                                onDismiss()
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AntiqueGold,
                                                contentColor = DeepMidnight
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Explore,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Explore Anthology (${matchingVerses.size.coerceAtLeast(1)})",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                onOpenJugalbandiWithPoet(activePoet)
                                            },
                                            modifier = Modifier.weight(1f),
                                            border = BorderStroke(1.dp, MysticTeal),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MysticTeal
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "AI Jugalbandi",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Select a Master Poet from the Darbar (${filteredPoets.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(filteredPoets, key = { it.id }) { poet ->
                        val isSelected = selectedPoet?.id == poet.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPoet = poet },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) Color(poet.accentHex).copy(alpha = 0.16f) else RoyalPlum.copy(alpha = 0.65f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 0.7.dp,
                                color = if (isSelected) Color(poet.accentHex) else AntiqueGold.copy(alpha = 0.25f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(poet.accentHex).copy(alpha = 0.24f),
                                    border = BorderStroke(1.dp, Color(poet.accentHex)),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = poet.takhallus.take(2).uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 14.sp,
                                            color = Color(poet.accentHex)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = poet.nativeScriptName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = AntiqueGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${poet.fullName} • ${poet.era}",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = poet.signatureCouplet.lines().firstOrNull().orEmpty(),
                                        fontSize = 12.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        audioReciter.speak(poet.signatureCouplet, poet.languageCode)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Recite ${poet.takhallus}",
                                        tint = AntiqueGold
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
