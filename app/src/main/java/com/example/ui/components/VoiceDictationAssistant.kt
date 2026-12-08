package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.remote.GeminiClient
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceDictationAssistantCard(
    selectedLanguage: String,
    penName: String,
    onApplyToComposer: (String) -> Unit,
    onAutoPublishVerse: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var spokenDraft by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var isRefining by remember { mutableStateOf(false) }
    var assistantResult by remember { mutableStateOf<GeminiClient.DictationAssistantResult?>(null) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val localeTag = when (selectedLanguage.lowercase()) {
        "urdu" -> "ur-PK"
        "odia" -> "or-IN"
        "english" -> "en-IN"
        else -> "hi-IN"
    }

    fun startSpeechCapture() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            statusNote = "Device Speech Service unavailable here — type or tap a spoken starter below, then refine with Gemini AI!"
            Toast.makeText(context, "Voice service unavailable on this device; use text draft + Qafiya AI.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    statusNote = "Listening in $localeTag... Speak your Misra (line) aloud!"
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                }
                override fun onError(error: Int) {
                    isListening = false
                    statusNote = "Voice capture ended cleanly. Tap mic again or edit draft below."
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val captured = matches?.firstOrNull().orEmpty()
                    if (captured.isNotBlank()) {
                        spokenDraft = captured
                        statusNote = "Captured voice line! Tap 'Polish & Find Qafiya' below."
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        spokenDraft = partial
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            speechRecognizer = recognizer
            recognizer.startListening(intent)
        } catch (e: Exception) {
            isListening = false
            statusNote = "Could not start mic: ${e.localizedMessage}. You can type or tap a draft chip!"
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSpeechCapture()
        } else {
            statusNote = "Microphone permission declined. You can still type your first Misra below for instant Qafiya & 2nd line suggestions!"
            Toast.makeText(context, "Mic permission required for voice dictation", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val micScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.15f else 1f,
        animationSpec = infiniteRepeatable(animation = tween(500, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "mic_scale"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF171326)),
        border = BorderStroke(1.dp, VelvetRose.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_dictation_assistant_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🎙️ Voice-to-Shayari & Live Qafiya Assistant",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = AntiqueGold
                    )
                    Text(
                        text = "Speak a raw line in Hindi, Urdu, Odia or English — AI completes the couplet & rhyming Qafiya.",
                        fontSize = 11.sp,
                        color = Color.LightGray
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isListening) VelvetRose else AntiqueGold,
                    modifier = Modifier
                        .size(48.dp)
                        .scale(micScale)
                        .clickable {
                            if (isListening) {
                                speechRecognizer?.stopListening()
                                isListening = false
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    startSpeechCapture()
                                } else {
                                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                        .testTag("voice_dictation_mic_btn")
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isListening) "Stop listening" else "Dictate Shayari with microphone",
                            tint = if (isListening) Color.White else DeepMidnight,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (statusNote != null) {
                Text(text = statusNote!!, fontSize = 11.sp, color = MysticTeal)
            }

            // Quick spoken starter chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "चाँदनी रात में तेरी याद आई" to "Hindi Draft",
                    "ନୀରବ ସନ୍ଧ୍ୟାରେ ତୁମରି କଥା" to "Odia Draft",
                    "ख़ामोश लबों पर एक दुआ है" to "Ghazal Line"
                ).forEach { (line, label) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF251E3D),
                        border = BorderStroke(0.5.dp, AntiqueGold.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable {
                            spokenDraft = line
                            statusNote = "Draft loaded! Tap 'Polish & Find Qafiya'."
                        }
                    ) {
                        Text(
                            text = "+ $label",
                            fontSize = 10.sp,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = spokenDraft,
                onValueChange = { spokenDraft = it },
                label = { Text("Spoken / Draft First Line (Misra-e-Ula)") },
                placeholder = { Text("Tap mic or type your spoken poetic thought...") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_dictation_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AntiqueGold,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Button(
                onClick = {
                    if (spokenDraft.isBlank()) {
                        Toast.makeText(context, "Speak or enter a line first!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    scope.launch {
                        isRefining = true
                        val res = GeminiClient.refineVoiceDictatedShayari(
                            spokenTranscript = spokenDraft,
                            language = selectedLanguage,
                            penName = penName
                        )
                        isRefining = false
                        res.onSuccess {
                            assistantResult = it
                        }.onFailure { err ->
                            Toast.makeText(context, "Refinement error: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = !isRefining && spokenDraft.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = VelvetRose, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_dictation_refine_btn")
            ) {
                if (isRefining) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Finding Qafiya & Completing Couplet...")
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Polish & Find Qafiya / Radif", fontWeight = FontWeight.Bold)
                }
            }

            AnimatedVisibility(visible = assistantResult != null) {
                val res = assistantResult
                if (res != null) {
                    val combinedCouplet = remember(res) {
                        listOf(res.polishedLines, res.nextMisraSuggestion)
                            .filter { it.isNotBlank() }
                            .joinToString("\n")
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0E0B18),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("✨ AI Qafiya & Misra Completion", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AntiqueGold)
                                if (res.detectedRadif.isNotBlank() && res.detectedRadif != "—") {
                                    Surface(shape = RoundedCornerShape(6.dp), color = MysticTeal.copy(alpha = 0.2f)) {
                                        Text(
                                            text = "Radif: ${res.detectedRadif}",
                                            fontSize = 10.sp,
                                            color = MysticTeal,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = combinedCouplet,
                                fontFamily = FontFamily.Serif,
                                fontSize = 16.sp,
                                lineHeight = 25.sp,
                                color = Color.White
                            )

                            if (res.meterNote.isNotBlank() || (res.detectedQafiya.isNotBlank() && res.detectedQafiya != "—")) {
                                Text(
                                    text = "🎼 Qafiya: ${res.detectedQafiya} • ${res.meterNote}",
                                    fontSize = 11.sp,
                                    color = Color.LightGray
                                )
                            }

                            if (res.suggestedQafiyaWords.isNotEmpty()) {
                                Text("Qafiya Rhyme Palette (tap to insert):", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AntiqueGold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    res.suggestedQafiyaWords.forEach { rhyme ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = AntiqueGold.copy(alpha = 0.16f),
                                            border = BorderStroke(0.5.dp, AntiqueGold.copy(alpha = 0.4f)),
                                            modifier = Modifier.clickable {
                                                spokenDraft = "${spokenDraft.trim()} ($rhyme)"
                                            }
                                        ) {
                                            Text(
                                                text = rhyme,
                                                fontSize = 11.sp,
                                                color = AntiqueGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onApplyToComposer(combinedCouplet) },
                                    border = BorderStroke(1.dp, AntiqueGold),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f).testTag("voice_dictation_load_btn")
                                ) {
                                    Text("Use in Composer", fontSize = 11.sp, color = AntiqueGold)
                                }
                                Button(
                                    onClick = { onAutoPublishVerse(combinedCouplet) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = DeepMidnight),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f).testTag("voice_dictation_autopost_btn")
                                ) {
                                    Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("AI Auto-Post", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
