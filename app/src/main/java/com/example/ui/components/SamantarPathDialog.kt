package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier

/**
 * Word-by-Word Karaoke Highlighting & Parallel Side-by-Side Translation Reader ("Samantar Path").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SamantarPathDialog(
    shayari: Shayari,
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val activeWordIdx by audioReciter.activeWordIndex.collectAsState()
    val isSpeaking by audioReciter.isSpeaking.collectAsState()
    var parallelLang by remember { mutableStateOf("en") }

    val wordLines = remember(shayari.lines) {
        var runningIndex = 0
        shayari.lines.lines().filter { it.isNotBlank() }.map { line ->
            val words = Regex("\\S+").findAll(line).map { m ->
                val idx = runningIndex++
                idx to m.value
            }.toList()
            words
        }
    }

    val parallelMeaning = remember(shayari, parallelLang) {
        when (parallelLang) {
            "hi" -> shayari.translationHindi?.takeIf { it.isNotBlank() } ?: shayari.lines
            "or" -> shayari.translationOdia?.takeIf { it.isNotBlank() } ?: shayari.lines
            else -> shayari.translationEnglish?.takeIf { it.isNotBlank() }
                ?: "A soulful expression of longing, grace, and inner stillness."
        }
    }

    DisposableEffect(Unit) {
        onDispose { audioReciter.stop() }
    }

    Dialog(
        onDismissRequest = {
            audioReciter.stop()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("samantar_path_dialog"),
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
                            text = "🎶 Samantar Karaoke Reader",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Word-by-word synchronized recitation & parallel meaning",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        audioReciter.stop()
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close Samantar Karaoke")
                    }
                }

                // Original Script Karaoke Highlighting Card
                val origFont = remember(shayari.language) { resolveScriptFontFamily(shayari.language, "serif") }
                val origLh = remember(shayari.language) { resolveScriptLineHeightMultiplier(shayari.language, 1.55f) }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "ORIGINAL VERSE • ${shayari.author.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AntiqueGold
                        )
                        wordLines.forEach { tokens ->
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tokens.forEach { (globalIdx, word) ->
                                    val isActive = globalIdx == activeWordIdx
                                    val bg by animateColorAsState(
                                        targetValue = if (isActive) AntiqueGold else Color.Transparent,
                                        label = "karaokeWordBg"
                                    )
                                    val fg by animateColorAsState(
                                        targetValue = if (isActive) Color.Black else MaterialTheme.colorScheme.onSurface,
                                        label = "karaokeWordFg"
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = bg
                                    ) {
                                        Text(
                                            text = word,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = origFont,
                                                lineHeight = (19f * origLh).sp,
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = fg,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Parallel Translation Selector
                Text(
                    text = "Parallel Meaning Language",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("en" to "English", "hi" to "हिन्दी", "or" to "ଓଡ଼ିଆ").forEach { (code, label) ->
                        FilterChip(
                            selected = parallelLang == code,
                            onClick = { parallelLang = code },
                            label = { Text(label) }
                        )
                    }
                }

                val targetFont = remember(parallelLang) { resolveScriptFontFamily(parallelLang, "serif") }
                val targetLh = remember(parallelLang) { resolveScriptLineHeightMultiplier(parallelLang, 1.55f) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, EmeraldSage.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PARALLEL TRANSLATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSage
                        )
                        HorizontalDivider(color = EmeraldSage.copy(alpha = 0.25f))
                        Text(
                            text = parallelMeaning,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = targetFont,
                                lineHeight = (16f * targetLh).sp,
                                fontStyle = FontStyle.Italic
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isSpeaking) {
                            audioReciter.stop()
                        } else {
                            audioReciter.speakWithKaraoke(shayari.lines, shayari.language)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSpeaking) VelvetRose else AntiqueGold,
                        contentColor = if (isSpeaking) Color.White else Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("samantar_karaoke_play_btn")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(if (isSpeaking) "Stop Karaoke Recitation" else "Start Word-by-Word Karaoke")
                }
            }
        }
    }
}
