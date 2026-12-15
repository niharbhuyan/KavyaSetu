package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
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
import com.example.data.local.VoiceDuetManager
import com.example.data.local.VoiceDuetStitch
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceDuetDialog(
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val duets by VoiceDuetManager.duets.collectAsState()

    var newTitle by remember { mutableStateOf("") }
    var newMisraOne by remember { mutableStateOf("") }
    var newLang by remember { mutableStateOf("hindi") }
    var recordedFilePath by remember { mutableStateOf<String?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var activeStitchTarget by remember { mutableStateOf<VoiceDuetStitch?>(null) }
    var stitchMisraTwo by remember { mutableStateOf("") }
    var stitchAudioPath by remember { mutableStateOf<String?>(null) }

    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopRecorderSafely() {
        runCatching {
            mediaRecorder?.stop()
            mediaRecorder?.release()
        }
        mediaRecorder = null
        isRecording = false
    }

    fun startRecordingTo(targetFile: File, onPathSaved: (String) -> Unit) {
        stopRecorderSafely()
        runCatching {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setOutputFile(targetFile.absolutePath)
            recorder.prepare()
            recorder.start()
            mediaRecorder = recorder
            isRecording = true
            onPathSaved(targetFile.absolutePath)
        }.onFailure {
            Toast.makeText(context, "Mic unavailable; you can still compose & duet via TTS voice!", Toast.LENGTH_SHORT).show()
            isRecording = false
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val outFile = File(VoiceDuetManager.getAudioDirectory(context), "misra_${System.currentTimeMillis()}.m4a")
            startRecordingTo(outFile) { path ->
                if (activeStitchTarget != null) stitchAudioPath = path else recordedFilePath = path
            }
        } else {
            Toast.makeText(context, "Microphone permission denied — TTS voice synthesis remains available.", Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerMicRecord() {
        if (isRecording) {
            stopRecorderSafely()
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val outFile = File(VoiceDuetManager.getAudioDirectory(context), "misra_${System.currentTimeMillis()}.m4a")
            startRecordingTo(outFile) { path ->
                if (activeStitchTarget != null) stitchAudioPath = path else recordedFilePath = path
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun playDuet(duet: VoiceDuetStitch) {
        runCatching { mediaPlayer?.release() }
        val p1 = duet.misraOneAudioPath?.let { File(it) }?.takeIf { it.exists() }
        val p2 = duet.misraTwoAudioPath?.let { File(it) }?.takeIf { it.exists() }
        if (p1 != null) {
            runCatching {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(p1.absolutePath)
                    prepare()
                    setOnCompletionListener {
                        if (p2 != null) {
                            runCatching {
                                val nextPlayer = MediaPlayer().apply {
                                    setDataSource(p2.absolutePath)
                                    prepare()
                                    start()
                                }
                                mediaPlayer = nextPlayer
                            }
                        } else if (duet.misraTwoText.isNotBlank()) {
                            audioReciter.speak(duet.misraTwoText, duet.language)
                        }
                    }
                    start()
                }
            }
        } else {
            val combined = listOf(duet.misraOneText, duet.misraTwoText)
                .filter { it.isNotBlank() }
                .joinToString("\n")
            audioReciter.speak(combined, duet.language)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopRecorderSafely()
            runCatching { mediaPlayer?.release() }
            audioReciter.stop()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("voice_duet_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🎙️ Voice Duet Stitches",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Record Misra-e-Ula & invite poets to stitch Misra-e-Sani",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Voice Duets")
                    }
                }

                // Start a new Misra-e-Ula prompt
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, VelvetRose.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Start a New Misra-e-Ula Prompt", style = MaterialTheme.typography.titleSmall, color = AntiqueGold)
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text("Duet Title") },
                            placeholder = { Text("e.g., Barish aur Tum") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newMisraOne,
                            onValueChange = { newMisraOne = it },
                            label = { Text("First Line (Misra-e-Ula)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("hindi" to "हिन्दी", "odia" to "ଓଡ଼ିଆ", "english" to "English").forEach { (code, lbl) ->
                                FilterChip(
                                    selected = newLang == code,
                                    onClick = { newLang = code },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    activeStitchTarget = null
                                    triggerMicRecord()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (isRecording && activeStitchTarget == null) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    if (isRecording && activeStitchTarget == null) "Stop Mic" else if (recordedFilePath != null) "Re-record" else "Record Audio"
                                )
                            }
                            Button(
                                onClick = {
                                    if (newMisraOne.isBlank()) {
                                        Toast.makeText(context, "Enter Misra-e-Ula first", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    stopRecorderSafely()
                                    VoiceDuetManager.createMisraOnePrompt(
                                        context = context,
                                        title = newTitle,
                                        misraOneText = newMisraOne,
                                        poetName = "You",
                                        language = newLang,
                                        audioPath = recordedFilePath
                                    )
                                    newTitle = ""
                                    newMisraOne = ""
                                    recordedFilePath = null
                                    Toast.makeText(context, "🎙️ Misra-e-Ula duet prompt published!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VelvetRose),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Post Duet")
                            }
                        }
                    }
                }

                // Active stitch reply composer if user tapped "Stitch Line 2"
                activeStitchTarget?.let { target ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = EmeraldSage.copy(alpha = 0.12f),
                        border = BorderStroke(1.2.dp, EmeraldSage),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Stitch Misra-e-Sani for \"${target.title}\"", style = MaterialTheme.typography.titleSmall, color = EmeraldSage)
                            Text(target.misraOneText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            OutlinedTextField(
                                value = stitchMisraTwo,
                                onValueChange = { stitchMisraTwo = it },
                                label = { Text("Your Replying Second Line (Misra-e-Sani)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { triggerMicRecord() }, modifier = Modifier.weight(1f)) {
                                    Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(if (isRecording) "Stop Mic" else "Record Part 2")
                                }
                                Button(
                                    onClick = {
                                        if (stitchMisraTwo.isBlank()) return@Button
                                        stopRecorderSafely()
                                        VoiceDuetManager.completeMisraTwoStitch(
                                            context = context,
                                            duetId = target.id,
                                            misraTwoText = stitchMisraTwo,
                                            poetName = "You",
                                            audioPath = stitchAudioPath
                                        )
                                        activeStitchTarget = null
                                        stitchMisraTwo = ""
                                        stitchAudioPath = null
                                        Toast.makeText(context, "✨ Duet stitched!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Complete Duet")
                                }
                            }
                        }
                    }
                }

                Text("Community Duet Reels (${duets.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

                duets.forEach { duet ->
                    val fontFam = remember(duet.language) { resolveScriptFontFamily(duet.language, "serif") }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(duet.title, style = MaterialTheme.typography.titleSmall, color = AntiqueGold)
                                Text(
                                    text = if (duet.isCompleted) "✅ Duet Ready" else "🎤 Open for Line 2",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (duet.isCompleted) EmeraldSage else VelvetRose
                                )
                            }
                            Text(
                                text = "1️⃣ ${duet.misraOneText} — ${duet.misraOnePoet}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFam)
                            )
                            if (duet.misraTwoText.isNotBlank()) {
                                HorizontalDivider(color = AntiqueGold.copy(alpha = 0.2f))
                                Text(
                                    text = "2️⃣ ${duet.misraTwoText} — ${duet.misraTwoPoet}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFam),
                                    color = EmeraldSage
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { playDuet(duet) }, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        if (duet.misraOneAudioPath != null) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Play Duet")
                                }
                                OutlinedButton(
                                    onClick = {
                                        activeStitchTarget = duet
                                        stitchMisraTwo = ""
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Stitch Line 2")
                                }
                                IconButton(onClick = {
                                    val shareBody = "🎙️ Kavya Duet (${duet.title}):\n${duet.misraOneText} — ${duet.misraOnePoet}\n${duet.misraTwoText}"
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareBody)
                                            },
                                            "Share Voice Duet"
                                        )
                                    )
                                }) {
                                    Icon(Icons.Default.Share, contentDescription = "Share Duet")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
