package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.PoemCategory
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.VelvetRose
import java.util.Calendar

enum class IndianRituSeason(
    val id: String,
    val badgeTitle: String,
    val hindiOdiaName: String,
    val festivalSpotlight: String,
    val pairedRaga: String,
    val signatureCouplet: String,
    val signaturePoet: String,
    val languageCode: String,
    val translation: String,
    val recommendedCategory: PoemCategory,
    val accentHex: Long
) {
    VARSHA_SAWAN(
        id = "varsha",
        badgeTitle = "🌧️ Varsha Ritu (Monsoon)",
        hindiOdiaName = "वर्षा ऋतु • বর্ষା ଋତୁ (Sawan & Raja Parba)",
        festivalSpotlight = "Raja Parba (Odisha) & Sawan Jhoola Mehfil",
        pairedRaga = "Raag Megh Malhar & Miyan ki Malhar",
        signatureCouplet = "बरसात की भीगी रातों में फिर कोई सुहानी याद आई\nकुछ अपना ज़माना याद आया कुछ उनकी जवानी याद आई",
        signaturePoet = "Traditional Monsoon Ghazal",
        languageCode = "hindi",
        translation = "In the rain-drenched nights of monsoon, a tender memory returned once more.",
        recommendedCategory = PoemCategory.NATURE,
        accentHex = 0xFF26A69A
    ),
    SHARAD_KARTIKA(
        id = "sharad",
        badgeTitle = "🌕 Sharad Ritu (Autumn Moon)",
        hindiOdiaName = "शरद ऋतु • ଶରତ ଋତୁ (Kartika Purnima & Boita Bandana)",
        festivalSpotlight = "Kartika Purnima Boita Bandana (Odisha) & Sharad Purnima",
        pairedRaga = "Raag Yaman & Chandrakauns",
        signatureCouplet = "ଆ କା ମା ବୈ, ପାନ ଗୁଆ ଥୋଇ\nପାନ ଗୁଆ ତୋର, ମାସକ ଧରମ ମୋର",
        signaturePoet = "Odia Kartika Purnima Boita Bandana Heritage",
        languageCode = "odia",
        translation = "Sacred invocation of the maritime months of Ashwina, Kartika, and Margashira as paper boats sail at dawn.",
        recommendedCategory = PoemCategory.INSPIRATION,
        accentHex = 0xFFD4AF37
    ),
    HEMANT_MARGASHIRA(
        id = "hemant",
        badgeTitle = "🕯️ Hemant Ritu (Misty Dew)",
        hindiOdiaName = "हेमंत ऋतु • ହେମନ୍ତ ଋତୁ (Margashira & Manabasa)",
        festivalSpotlight = "Margashira Gurubara Lakshmi Puja & Winter Hearth Mushaira",
        pairedRaga = "Raag Hemant & Bageshri",
        signatureCouplet = "ମଙ୍ଗଳ ଅଇଲା ଉଷା ବିଶ୍ବ-ବିନୋଦିନୀ\nନିହାର-ମୁକୁତା-ମାଳା ବକ୍ଷେ ବିରାଜିନୀ",
        signaturePoet = "Swabhaba Kabi Gangadhar Meher",
        languageCode = "odia",
        translation = "Auspicious Dawn arrives to enchant the universe, wearing a garland of dewdrops like pearls upon her heart.",
        recommendedCategory = PoemCategory.NATURE,
        accentHex = 0xFF42A5F5
    ),
    BASANT_SPRING(
        id = "basant",
        badgeTitle = "🌼 Basant Ritu (Spring Blossom)",
        hindiOdiaName = "वसंत ऋतु • ବସନ୍ତ ଋତୁ (Vasant Panchami & Saraswati Vandana)",
        festivalSpotlight = "Vasant Panchami Saraswati Puja & Phagun Rang",
        pairedRaga = "Raag Basant & Bahar",
        signatureCouplet = "फूलों की महक और कोयल की तान\nबसंती हवाओं में जागा जहान",
        signaturePoet = "Basant Kavya Darbar",
        languageCode = "hindi",
        translation = "With the fragrance of blossoms and the cuckoo's melody, the world awakens in spring breezes.",
        recommendedCategory = PoemCategory.LOVE,
        accentHex = 0xFFFFB300
    )
}

object RituChakraManager {
    private var activeOverride: IndianRituSeason? = null

    fun resolveCurrentSeason(): IndianRituSeason {
        activeOverride?.let { return it }
        val month = Calendar.getInstance().get(Calendar.MONTH) // 0..11
        return when (month) {
            in 5..8 -> IndianRituSeason.VARSHA_SAWAN
            in 9..10 -> IndianRituSeason.SHARAD_KARTIKA
            11, 0 -> IndianRituSeason.HEMANT_MARGASHIRA
            else -> IndianRituSeason.BASANT_SPRING
        }
    }

    fun setSeasonOverride(season: IndianRituSeason) {
        activeOverride = season
    }
}

@Composable
fun RituChakraDialog(
    audioReciter: AudioReciter,
    onApplySeasonalFilter: (PoemCategory) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSeason by remember { mutableStateOf(RituChakraManager.resolveCurrentSeason()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .testTag("ritu_chakra_dialog"),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🕯️ Ritu-Chakra • ऋतु-चक्र • ଋତୁ-ଚକ୍ର",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AntiqueGold
                        )
                        Text(
                            text = "Seasonal & Festival Kavya Auto-Curator across India & Odisha",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Ritu-Chakra",
                            tint = AntiqueGold
                        )
                    }
                }

                // Season Selector Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndianRituSeason.entries.forEach { season ->
                        val isSelected = selectedSeason == season
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedSeason = season
                                RituChakraManager.setSeasonOverride(season)
                            },
                            label = {
                                Text(
                                    text = season.badgeTitle,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(season.accentHex),
                                selectedLabelColor = DeepMidnight,
                                containerColor = RoyalPlum,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                // Detailed Season Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                    border = BorderStroke(1.2.dp, Color(selectedSeason.accentHex))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(selectedSeason.accentHex).copy(alpha = 0.18f),
                                        RoyalPlum
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = selectedSeason.hindiOdiaName,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                        Text(
                            text = "🎉 Cultural Festival: ${selectedSeason.festivalSpotlight}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "🎶 Paired Classical Raga: ${selectedSeason.pairedRaga}",
                            fontSize = 12.sp,
                            color = MysticTeal,
                            fontWeight = FontWeight.Bold
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = DeepMidnight.copy(alpha = 0.8f),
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
                                        text = "✨ Featured Seasonal Verse (${selectedSeason.signaturePoet})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )
                                    IconButton(
                                        onClick = {
                                            audioReciter.speak(
                                                selectedSeason.signatureCouplet,
                                                selectedSeason.languageCode
                                            )
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Recite Seasonal Verse",
                                            tint = AntiqueGold
                                        )
                                    }
                                }
                                Text(
                                    text = selectedSeason.signatureCouplet,
                                    fontSize = 16.sp,
                                    lineHeight = 25.sp,
                                    fontFamily = FontFamily.Serif,
                                    color = Color.White
                                )
                                Text(
                                    text = "“${selectedSeason.translation}”",
                                    fontSize = 12.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = AntiqueGold.copy(alpha = 0.9f)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onApplySeasonalFilter(selectedSeason.recommendedCategory)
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
                                text = "Curate Feed for ${selectedSeason.badgeTitle}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
