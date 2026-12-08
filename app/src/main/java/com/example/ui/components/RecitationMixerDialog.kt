package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.MysticTealSoft
import com.example.ui.theme.VelvetRose

/**
 * Custom Recitation Voice & Background Music Mixer Dialog:
 * Independent sliders for Voice Pace, Pitch, Ambient Tanpura/Rain/Bells loop,
 * Ambient Volume, and Bedtime Sleep Timer fade-out.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecitationMixerDialog(
    audioReciter: AudioReciter,
    ambientPlayer: AmbientSoundscapePlayer,
    sampleShayari: Shayari?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val voiceRate by audioReciter.speechRate.collectAsState()
    val voicePitch by audioReciter.pitch.collectAsState()
    val sleepTimerRemaining by audioReciter.sleepTimerMinutesRemaining.collectAsState()
    val activePreset by ambientPlayer.currentPreset.collectAsState()
    val ambientVolume by ambientPlayer.volume.collectAsState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 20.dp)
                .testTag("recitation_mixer_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp,
            border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AntiqueGold.copy(alpha = 0.16f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Recitation & Ambient Mixer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                            Text(
                                text = "Blend voice cadence, tanpura/rain & sleep fade",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Mixer",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // VOICE CADENCE & PITCH
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Voice Pace (Speed)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(String.format("%.2fx", voiceRate), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AntiqueGold)
                        }
                        Slider(
                            value = voiceRate,
                            onValueChange = { audioReciter.setVoiceParameters(it, voicePitch) },
                            valueRange = 0.6f..1.4f,
                            colors = SliderDefaults.colors(thumbColor = AntiqueGold, activeTrackColor = AntiqueGold),
                            modifier = Modifier.testTag("mixer_voice_rate_slider")
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Voice Tone (Pitch)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(String.format("%.2f", voicePitch), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MysticTealSoft)
                        }
                        Slider(
                            value = voicePitch,
                            onValueChange = { audioReciter.setVoiceParameters(voiceRate, it) },
                            valueRange = 0.7f..1.3f,
                            colors = SliderDefaults.colors(thumbColor = MysticTealSoft, activeTrackColor = MysticTealSoft),
                            modifier = Modifier.testTag("mixer_voice_pitch_slider")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // AMBIENT SOUNDSCAPE LOOP
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MysticTealSoft, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Background Sanctuary Loop",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AmbientSoundPreset.entries.forEach { preset ->
                        val selected = activePreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = { ambientPlayer.play(preset) },
                            label = { Text("${preset.emoji} ${preset.title}", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MysticTeal.copy(alpha = 0.22f),
                                selectedLabelColor = MysticTealSoft
                            ),
                            modifier = Modifier.testTag("mixer_preset_${preset.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ambient Volume", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${(ambientVolume * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MysticTealSoft)
                }
                Slider(
                    value = ambientVolume,
                    onValueChange = { ambientPlayer.setVolume(it) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = MysticTealSoft, activeTrackColor = MysticTealSoft),
                    modifier = Modifier.testTag("mixer_ambient_volume_slider")
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // SLEEP TIMER FADE-OUT
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Nightlight, contentDescription = null, tint = VelvetRose, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (sleepTimerRemaining != null) {
                            "Bedtime Sleep Timer • $sleepTimerRemaining min left"
                        } else {
                            "Bedtime Sleep Timer (Gentle Fade-Out)"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (sleepTimerRemaining != null) VelvetRose else MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Off" to null,
                        "5 min" to 5,
                        "15 min" to 15,
                        "30 min" to 30
                    ).forEach { (label, mins) ->
                        val isSelected = sleepTimerRemaining == mins
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                audioReciter.startSleepTimer(mins, ambientPlayer)
                                Toast.makeText(
                                    context,
                                    if (mins == null) "Sleep timer cleared" else "Fade-out timer set for $mins min",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VelvetRose.copy(alpha = 0.22f),
                                selectedLabelColor = VelvetRose
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            audioReciter.stop()
                            ambientPlayer.stop()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop All", fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            val lines = sampleShayari?.lines ?: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले"
                            val lang = sampleShayari?.language ?: "hindi"
                            if (activePreset == AmbientSoundPreset.OFF) {
                                ambientPlayer.play(AmbientSoundPreset.TANPURA)
                            }
                            audioReciter.speak(lines, lang)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("mixer_test_mix_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = DeepMidnight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Recital Mix", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepMidnight)
                    }
                }
            }
        }
    }
}
