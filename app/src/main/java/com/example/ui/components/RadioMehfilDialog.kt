package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.RadioMehfilManager
import com.example.audio.RadioMehfilService
import com.example.audio.RadioStation
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadioMehfilDialog(
    shayariPool: List<Shayari>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val state by RadioMehfilManager.state.collectAsState()
    if (state.queue.isEmpty() && shayariPool.isNotEmpty()) {
        RadioMehfilManager.refreshStations(context, shayariPool)
    }

    val spin = rememberInfiniteTransition(label = "vinyl_spin")
    val angle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_angle"
    )
    val track = state.currentTrack

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("radio_mehfil_dialog"),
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
                            text = "📻 Radio Mehfil • Lock-Screen FM",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Hands-free Bluetooth & Android Auto poetry stations with auto-refreshed playlists",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Radio Mehfil")
                    }
                }

                // Vinyl Disc & Active Track Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DeepMidnight,
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(
                                modifier = Modifier
                                    .size(106.dp)
                                    .rotate(if (state.isPlaying) angle else 0f)
                            ) {
                                drawCircle(color = Color(0xFF1A1626))
                                drawCircle(color = AntiqueGold.copy(alpha = 0.3f), radius = size.minDimension * 0.45f, style = Stroke(2f))
                                drawCircle(color = AntiqueGold.copy(alpha = 0.25f), radius = size.minDimension * 0.34f, style = Stroke(2f))
                                drawCircle(color = AntiqueGold, radius = size.minDimension * 0.18f)
                                drawCircle(color = DeepMidnight, radius = size.minDimension * 0.05f)
                                drawLine(
                                    color = VelvetRose,
                                    start = Offset(size.width * 0.5f, size.height * 0.1f),
                                    end = Offset(size.width * 0.5f, size.height * 0.24f),
                                    strokeWidth = 4f
                                )
                            }
                            Text(state.activeStation.emoji, fontSize = 20.sp)
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (state.lockScreenActive) EmeraldSage.copy(alpha = 0.2f) else AntiqueGold.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = if (state.lockScreenActive) "● Lock-Screen & MediaSession Active" else "Station Ready • Track ${state.currentIndex + 1}/${state.queue.size.coerceAtLeast(1)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.lockScreenActive) EmeraldSage else AntiqueGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (track != null) {
                            Text(
                                text = track.lines.trim(),
                                fontFamily = resolveScriptFontFamily(track.language, "serif"),
                                fontSize = 15.sp,
                                lineHeight = (15f * resolveScriptLineHeightMultiplier(track.language)).sp,
                                color = Color(0xFFFFF8E8),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "— ${track.author}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AntiqueGold
                            )
                        }

                        // Transport Controls
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (state.lockScreenActive) {
                                        RadioMehfilService.sendCommand(context, RadioMehfilService.ACTION_PREV)
                                    } else {
                                        RadioMehfilManager.stepPrevious()
                                    }
                                },
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                                    .testTag("radio_prev_btn")
                            ) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous Track", tint = AntiqueGold)
                            }

                            Button(
                                onClick = {
                                    if (state.isPlaying) {
                                        RadioMehfilService.sendCommand(context, RadioMehfilService.ACTION_PAUSE)
                                    } else {
                                        RadioMehfilService.sendCommand(context, RadioMehfilService.ACTION_PLAY)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = DeepMidnight),
                                shape = CircleShape,
                                modifier = Modifier.size(56.dp).testTag("radio_play_pause_btn")
                            ) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (state.isPlaying) "Pause Radio" else "Play Radio"
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (state.lockScreenActive) {
                                        RadioMehfilService.sendCommand(context, RadioMehfilService.ACTION_NEXT)
                                    } else {
                                        RadioMehfilManager.stepNext()
                                    }
                                },
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                                    .testTag("radio_next_btn")
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Next Track", tint = AntiqueGold)
                            }

                            if (state.lockScreenActive) {
                                IconButton(
                                    onClick = { RadioMehfilService.sendCommand(context, RadioMehfilService.ACTION_STOP) },
                                    modifier = Modifier.background(VelvetRose.copy(alpha = 0.25f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = "Stop Radio Service", tint = VelvetRose)
                                }
                            }
                        }
                    }
                }

                Text("Select Station", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RadioStation.entries.forEach { station ->
                        FilterChip(
                            selected = state.activeStation == station,
                            onClick = {
                                RadioMehfilManager.selectStation(context, station)
                                if (state.isPlaying) {
                                    RadioMehfilService.sendCommand(context, RadioMehfilService.ACTION_PLAY)
                                }
                            },
                            label = { Text("${station.emoji} ${station.title}") }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tanpura Drone Backing", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Auto-blends gentle classical drone behind spoken verses", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.ambientEnabled,
                            onCheckedChange = { RadioMehfilManager.setAmbientEnabled(context, it) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = { RadioMehfilManager.refreshStations(context, shayariPool) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("🔄 Refresh Station Queue from Latest Verses (${state.queue.size} tracks)")
                }
            }
        }
    }
}
