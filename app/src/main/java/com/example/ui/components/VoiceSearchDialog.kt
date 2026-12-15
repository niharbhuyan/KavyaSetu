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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceSearchDialog(
    shayariPool: List<Shayari>,
    audioReciter: AudioReciter,
    onSelectAndOpen: (Shayari) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var voiceLocaleTag by remember { mutableStateOf("hi-IN") }
    var isListening by remember { mutableStateOf(false) }
    var statusLabel by remember { mutableStateOf("Tap the microphone and speak a poet, mood, or line") }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val matchedPoems = remember(query, shayariPool) {
        val q = query.trim().lowercase()
        if (q.isBlank()) {
            shayariPool.take(6)
        } else {
            shayariPool.filter { item ->
                item.lines.lowercase().contains(q) ||
                    item.author.lowercase().contains(q) ||
                    item.penName.lowercase().contains(q) ||
                    item.emotion.lowercase().contains(q) ||
                    item.category.lowercase().contains(q) ||
                    item.language.lowercase().contains(q) ||
                    item.translationEnglish.lowercase().contains(q) ||
                    item.translationHindi.lowercase().contains(q) ||
                    item.translationOdia.lowercase().contains(q)
            }.take(10)
        }
    }

    fun startVoiceRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            statusLabel = "Device voice recognition unavailable — type or tap a spoken phrase below."
            return
        }
        runCatching {
            recognizer?.destroy()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    statusLabel = "Listening ($voiceLocaleTag)… speak clearly"
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                }
                override fun onError(error: Int) {
                    isListening = false
                    statusLabel = "Tap mic to try again or edit text below"
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (spoken.isNotBlank()) {
                        query = spoken
                        statusLabel = "Heard: \"$spoken\""
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) query = partial
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLocaleTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            recognizer = sr
            sr.startListening(intent)
        }.onFailure {
            isListening = false
            statusLabel = "Could not open mic; use quick search chips below."
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecognition()
        else Toast.makeText(context, "Microphone permission required for voice search", Toast.LENGTH_SHORT).show()
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { recognizer?.destroy() } }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .testTag("voice_search_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🎙️ Bol Kar Khojein • Voice Search",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(statusLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Voice Search")
                    }
                }

                // Mic Trigger + Language Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        listOf("hi-IN" to "हिन्दी", "or-IN" to "ଓଡ଼ିଆ", "en-IN" to "English").forEach { (tag, lbl) ->
                            FilterChip(
                                selected = voiceLocaleTag == tag,
                                onClick = { voiceLocaleTag = tag },
                                label = { Text(lbl, fontSize = 11.sp) }
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (isListening) {
                                recognizer?.stopListening()
                                isListening = false
                            } else {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) startVoiceRecognition()
                                else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        shape = CircleShape,
                        color = if (isListening) VelvetRose else AntiqueGold,
                        modifier = Modifier.size(54.dp).testTag("voice_search_mic_btn")
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Voice Search Microphone",
                                tint = if (isListening) Color.White else DeepMidnight
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Spoken or typed search query") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("voice_search_input")
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Ghalib", "Kabisurya", "Ishq", "Sufi", "चाँद", "ମନ").forEach { hint ->
                        FilterChip(
                            selected = query.equals(hint, ignoreCase = true),
                            onClick = { query = hint },
                            label = { Text(hint, fontSize = 11.sp) }
                        )
                    }
                }

                Text(
                    text = "${matchedPoems.size} matching verses",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldSage
                )

                matchedPoems.forEach { poem ->
                    Surface(
                        onClick = { onSelectAndOpen(poem) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = poem.lines.trim(),
                                    fontFamily = resolveScriptFontFamily(poem.language, "serif"),
                                    fontSize = 13.sp,
                                    maxLines = 2
                                )
                                Text("— ${poem.author} • ${poem.language.uppercase()}", fontSize = 11.sp, color = AntiqueGold)
                            }
                            IconButton(onClick = { audioReciter.speak(poem.lines, poem.language) }) {
                                Icon(Icons.Default.VolumeUp, contentDescription = "Recite match", tint = AntiqueGold)
                            }
                        }
                    }
                }
            }
        }
    }
}
