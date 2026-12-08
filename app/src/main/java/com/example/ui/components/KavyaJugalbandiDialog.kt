package com.example.ui.components

import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.GeminiClient
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.launch

@Composable
fun KavyaJugalbandiDialog(
    initialSeedLines: String,
    initialLanguage: String = "hindi",
    initialPersona: String = "Mirza Ghalib",
    audioReciter: AudioReciter,
    onPublishJugalbandi: (
        combinedLines: String,
        translationEn: String,
        translationHi: String,
        translationOr: String,
        language: String,
        persona: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var seedLines by remember {
        mutableStateOf(
            initialSeedLines.ifBlank {
                "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले"
            }
        )
    }
    var selectedPersona by remember { mutableStateOf(initialPersona) }
    var selectedLanguage by remember { mutableStateOf(initialLanguage.lowercase()) }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var jugalbandiResult by remember { mutableStateOf<GeminiClient.JugalbandiReplyPayload?>(null) }

    val personas = listOf(
        "Mirza Ghalib",
        "Kabisurya Baladev Rath",
        "Faiz Ahmad Faiz",
        "Gangadhar Meher",
        "Allama Iqbal",
        "Rabindranath Tagore"
    )
    val languages = listOf(
        "hindi" to "हिन्दी (Devanagari)",
        "odia" to "ଓଡ଼ିଆ (Odia)",
        "urdu" to "उर्दू (Hindustani)",
        "english" to "English"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("kavya_jugalbandi_dialog"),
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
                            text = "🎶 Kavya Jugalbandi • काव्य जुगलबंदी • କାବ୍ୟ ଯୁଗଳବନ୍ଦୀ",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AntiqueGold
                        )
                        Text(
                            text = "Co-write a Jawab-e-Sher (response couplet) with an AI Master Poet",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Jugalbandi Studio",
                            tint = AntiqueGold
                        )
                    }
                }

                // 1. Persona Selector
                Text(
                    text = "1. Choose Master Poet Persona (उस्ताद / କବି):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    personas.forEach { persona ->
                        val isSelected = selectedPersona == persona
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedPersona = persona },
                            label = {
                                Text(
                                    text = persona,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold,
                                selectedLabelColor = DeepMidnight,
                                containerColor = RoyalPlum,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                // 2. Language Selector
                Text(
                    text = "2. Target Response Language (भाषा / ଭାଷା):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    languages.forEach { (code, label) ->
                        val isSelected = selectedLanguage == code
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedLanguage = code },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MysticTeal,
                                selectedLabelColor = Color.White,
                                containerColor = RoyalPlum,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                // 3. Opening Couplet Input
                Text(
                    text = "3. Your Opening Couplet (आपका मतला / ଆପଣଙ୍କ ପଦ):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )
                OutlinedTextField(
                    value = seedLines,
                    onValueChange = { seedLines = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = AntiqueGold.copy(alpha = 0.4f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                // Generate Button
                Button(
                    onClick = {
                        if (seedLines.isBlank()) {
                            Toast.makeText(context, "Please enter an opening couplet first", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isGenerating = true
                        errorMessage = null
                        scope.launch {
                            val res = GeminiClient.generateJugalbandiReply(
                                seedLines = seedLines,
                                language = selectedLanguage,
                                personaStyle = selectedPersona
                            )
                            isGenerating = false
                            res.onSuccess { payload ->
                                jugalbandiResult = payload
                            }.onFailure { err ->
                                errorMessage = err.localizedMessage ?: "Jugalbandi generation failed."
                            }
                        }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_jugalbandi_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VelvetRose,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Composing Jawab-e-Sher with $selectedPersona...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compose AI Jugalbandi Response", fontWeight = FontWeight.Bold)
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = VelvetRose.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, VelvetRose)
                    ) {
                        Text(
                            text = "⚠️ $errorMessage",
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Result Card
                jugalbandiResult?.let { reply ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                        border = BorderStroke(1.2.dp, AntiqueGold)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(AntiqueGold.copy(alpha = 0.14f), RoyalPlum)
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "✨ Jawab-e-Sher by ${reply.ustaadPersona}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = AntiqueGold
                                )
                                IconButton(
                                    onClick = {
                                        audioReciter.speak(
                                            "$seedLines\n\n${reply.replyLines}",
                                            reply.language
                                        )
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Recite Full Jugalbandi",
                                        tint = AntiqueGold
                                    )
                                }
                            }

                            Text(
                                text = reply.replyLines,
                                fontSize = 18.sp,
                                lineHeight = 27.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )

                            // Trilingual Translations
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = DeepMidnight.copy(alpha = 0.72f),
                                border = BorderStroke(0.7.dp, AntiqueGold.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (reply.translationEnglish.isNotBlank()) {
                                        Text(
                                            text = "EN: ${reply.translationEnglish}",
                                            fontSize = 11.sp,
                                            fontStyle = FontStyle.Italic,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                    if (reply.translationHindi.isNotBlank()) {
                                        Text(
                                            text = "हि: ${reply.translationHindi}",
                                            fontSize = 11.sp,
                                            color = AntiqueGold.copy(alpha = 0.92f)
                                        )
                                    }
                                    if (reply.translationOdia.isNotBlank()) {
                                        Text(
                                            text = "ଓ: ${reply.translationOdia}",
                                            fontSize = 11.sp,
                                            color = MysticTeal
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "📜 Craft Note: ${reply.bahrAndRhymeNote}",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.78f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val combined = "${seedLines.trim()}\n\n${reply.replyLines.trim()}"
                                        onPublishJugalbandi(
                                            combined,
                                            reply.translationEnglish,
                                            reply.translationHindi,
                                            reply.translationOdia,
                                            reply.language,
                                            reply.ustaadPersona
                                        )
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AntiqueGold,
                                        contentColor = DeepMidnight
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Publish Jugalbandi to Feed",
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
    }
}
