package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.QafiyaChakraManager
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.resolveScriptFontFamily

@Composable
fun PronunciationFlashcardDialog(
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val deck = remember { QafiyaChakraManager.getPronunciationDeck() }
    val learnedIds by QafiyaChakraManager.learnedFlashcardIds.collectAsState()
    var index by remember { mutableIntStateOf(0) }
    val card = deck[index % deck.size]
    val isMastered = card.id in learnedIds

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("pronunciation_flashcard_dialog"),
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
                            text = "🗣️ Pronunciation & Nuance Cards",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${learnedIds.size} of ${deck.size} poetic words mastered",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSage
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Flashcards")
                    }
                }

                LinearProgressIndicator(
                    progress = { learnedIds.size.toFloat() / deck.size.coerceAtLeast(1) },
                    color = EmeraldSage,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${card.scriptTag} • Card ${index + 1}/${deck.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticTeal
                        )
                        Text(
                            text = card.word,
                            fontFamily = resolveScriptFontFamily(card.languageCode, "serif"),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = card.transliteration,
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    audioReciter.setVoiceParameters(rate = 0.60f, pitchVal = 0.95f)
                                    audioReciter.speak(card.word, card.languageCode)
                                },
                                modifier = Modifier.weight(1f).testTag("flashcard_slow_play_btn")
                            ) {
                                Icon(Icons.Default.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(5.dp))
                                Text("Slow 0.6x", fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    audioReciter.setVoiceParameters(rate = 0.92f, pitchVal = 0.95f)
                                    audioReciter.speak(card.sampleLine, card.languageCode)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                modifier = Modifier.weight(1f).testTag("flashcard_line_play_btn")
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(5.dp))
                                Text("Sample Line", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        HorizontalDivider(color = AntiqueGold.copy(alpha = 0.25f))

                        Text(
                            text = "Meaning: ${card.literalMeaning}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = card.poeticUsageNote,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = card.sampleLine,
                                fontFamily = resolveScriptFontFamily(card.languageCode, "serif"),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { index = if (index - 1 < 0) deck.size - 1 else index - 1 },
                        modifier = Modifier.weight(0.8f)
                    ) { Text("Prev") }

                    Button(
                        onClick = { QafiyaChakraManager.toggleFlashcardLearned(context, card.id) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMastered) EmeraldSage else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.weight(1.4f).testTag("flashcard_mastered_btn")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(5.dp))
                        Text(if (isMastered) "Mastered ✓" else "Mark Mastered")
                    }

                    OutlinedButton(
                        onClick = { index = (index + 1) % deck.size },
                        modifier = Modifier.weight(0.8f)
                    ) { Text("Next") }
                }
            }
        }
    }
}
