package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Emotion
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NindGhazalDialog(
    shayariPool: List<Shayari>,
    audioReciter: AudioReciter,
    ambientPlayer: AmbientSoundscapePlayer,
    onDismiss: () -> Unit
) {
    val sleepPool = remember(shayariPool) {
        shayariPool.filter {
            it.emotion.equals(Emotion.SUFI.code, ignoreCase = true) ||
                it.emotion.equals(Emotion.DARD.code, ignoreCase = true) ||
                it.emotion.equals(Emotion.ISHQ.code, ignoreCase = true)
        }.ifEmpty { shayariPool }
    }

    var isSleepSessionActive by remember { mutableStateOf(false) }
    var currentIdx by remember { mutableIntStateOf(0) }
    var breathPauseSec by remember { mutableIntStateOf(4) }
    var timerMinutes by remember { mutableIntStateOf(15) }
    var selectedAmbient by remember { mutableStateOf(AmbientSoundPreset.MONSOON_RAIN) }
    val remainingSleepMins by audioReciter.sleepTimerMinutesRemaining.collectAsState()

    val breathAnim = rememberInfiniteTransition(label = "breath_orb")
    val breathScale by breathAnim.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val breathLabel = if (breathScale > 0.82f) "Exhale Gently…" else "Inhale Calm…"

    LaunchedEffect(isSleepSessionActive, currentIdx) {
        if (isSleepSessionActive && sleepPool.isNotEmpty()) {
            val item = sleepPool[currentIdx % sleepPool.size]
            audioReciter.setVoiceParameters(rate = 0.70f, pitchVal = 0.88f)
            audioReciter.speak(item.lines, item.language)
            delay(4500L)
            while (audioReciter.isSpeaking.value) {
                delay(500L)
            }
            delay(breathPauseSec * 1000L)
            if (isSleepSessionActive) {
                currentIdx = (currentIdx + 1) % sleepPool.size
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioReciter.stop()
            ambientPlayer.stop()
        }
    }

    val currentVerse = sleepPool.getOrNull(currentIdx % sleepPool.size.coerceAtLeast(1))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("nind_ghazal_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = DeepMidnight,
            border = BorderStroke(1.dp, MysticTeal.copy(alpha = 0.55f))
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
                            text = "🌙 Nind-e-Ghazal Sleep Mode",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = AntiqueGold
                        )
                        Text(
                            text = "Slow nocturnal poetry, breath-paced pauses & auto fade-out timer",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Sleep Mode", tint = Color.White)
                    }
                }

                // Breath-Paced Sanctuary Orb
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(136.dp)) {
                            val r = (size.minDimension / 2f) * breathScale
                            drawCircle(color = MysticTeal.copy(alpha = 0.18f), radius = r)
                            drawCircle(color = AntiqueGold.copy(alpha = 0.28f), radius = r * 0.68f)
                        }
                        Text(
                            text = if (isSleepSessionActive) breathLabel else "Ready for Rest",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFFF8E8)
                        )
                    }
                }

                if (currentVerse != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF151226),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = currentVerse.lines.trim(),
                                fontFamily = resolveScriptFontFamily(currentVerse.language, "serif"),
                                fontSize = 15.sp,
                                lineHeight = 24.sp,
                                color = Color(0xFFFFF8E8),
                                textAlign = TextAlign.Center
                            )
                            Text("— ${currentVerse.author}", fontSize = 11.sp, color = AntiqueGold)
                        }
                    }
                }

                Text("Night Soundscape", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AntiqueGold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AmbientSoundPreset.MONSOON_RAIN,
                        AmbientSoundPreset.NIGHT_WHISPERS,
                        AmbientSoundPreset.TANPURA,
                        AmbientSoundPreset.TEMPLE_BELL,
                        AmbientSoundPreset.OFF
                    ).forEach { preset ->
                        FilterChip(
                            selected = selectedAmbient == preset,
                            onClick = {
                                selectedAmbient = preset
                                if (isSleepSessionActive) ambientPlayer.play(preset)
                            },
                            label = { Text("${preset.emoji} ${preset.title}", fontSize = 11.sp) }
                        )
                    }
                }

                Text("Breath Pause & Auto Fade-Out Timer", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AntiqueGold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4, 6).forEach { sec ->
                        FilterChip(
                            selected = breathPauseSec == sec,
                            onClick = { breathPauseSec = sec },
                            label = { Text("${sec}s Pause") }
                        )
                    }
                    listOf(10, 15, 30).forEach { mins ->
                        FilterChip(
                            selected = timerMinutes == mins,
                            onClick = { timerMinutes = mins },
                            label = { Text("${mins}m Fade") }
                        )
                    }
                }

                if (remainingSleepMins != null) {
                    Text(
                        text = "⏳ Sleep fade-out active: $remainingSleepMins min remaining",
                        fontSize = 12.sp,
                        color = MysticTeal
                    )
                }

                Button(
                    onClick = {
                        if (isSleepSessionActive) {
                            isSleepSessionActive = false
                            audioReciter.stop()
                            ambientPlayer.stop()
                            audioReciter.startSleepTimer(null, null)
                        } else {
                            isSleepSessionActive = true
                            ambientPlayer.setVolume(0.28f)
                            ambientPlayer.play(selectedAmbient)
                            audioReciter.startSleepTimer(timerMinutes, ambientPlayer)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSleepSessionActive) VelvetRose else MysticTeal,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("toggle_sleep_session_btn")
                ) {
                    Icon(
                        imageVector = if (isSleepSessionActive) Icons.Default.Stop else Icons.Default.Bedtime,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        if (isSleepSessionActive) "End Sleep Session" else "Begin Nind-e-Ghazal (${timerMinutes}m Fade)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
