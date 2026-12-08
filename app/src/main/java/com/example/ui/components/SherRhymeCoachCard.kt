package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.OfflineDraftHistoryManager
import com.example.data.remote.GeminiClient
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.MysticTealSoft
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.VelvetRose
import com.example.util.RhymeCoachEngine
import kotlinx.coroutines.launch

/**
 * Interactive Sher Completion & Rhyme Coach (Qafiya & Radif Live Matcher):
 * Highlights Qafiya/Radif patterns and syllable balance in real time while the poet writes
 * Misra-e-Ula and Misra-e-Sani, and invokes Gemini AI for tailored second-line completions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SherRhymeCoachCard(
    language: String,
    emotion: String,
    audioReciter: AudioReciter,
    onInsertCompleteSher: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var line1 by remember { mutableStateOf("") }
    var line2 by remember { mutableStateOf("") }
    var isLoadingAi by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var coachResult by remember { mutableStateOf<GeminiClient.SherCompletionCoachResult?>(null) }

    val liveAnalysis = remember(line1, line2) {
        RhymeCoachEngine.analyzeCouple(line1, line2)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sher_rhyme_coach_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Interactive Sher & Rhyme Coach",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                    Text(
                        text = "Live Qafiya • Radif matcher & AI Misra-e-Sani co-writer",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AntiqueGold.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "⚖️ ${liveAnalysis.meterBalanceScore}% Match",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = line1,
                onValueChange = { line1 = it },
                label = { Text("Misra-e-Ula (Line 1)") },
                placeholder = { Text("e.g. हम ने माना कि तग़ाफ़ुल न करोगे लेकिन...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rhyme_coach_line1_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AntiqueGold,
                    focusedLabelColor = AntiqueGold
                ),
                singleLine = false,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = line2,
                onValueChange = { line2 = it },
                label = { Text("Misra-e-Sani (Line 2 Draft)") },
                placeholder = { Text("Optional start, or tap Suggest Completions below") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rhyme_coach_line2_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MysticTealSoft,
                    focusedLabelColor = MysticTealSoft
                ),
                singleLine = false,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Live Qafiya & Radif Badges
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = (if (liveAnalysis.radifAligned) EmeraldSage else AntiqueGold).copy(alpha = 0.15f),
                    border = BorderStroke(0.8.dp, (if (liveAnalysis.radifAligned) EmeraldSage else AntiqueGold).copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "Radif: ${liveAnalysis.detectedRadif}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (liveAnalysis.radifAligned) EmeraldSage else AntiqueGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = (if (liveAnalysis.rhymeAligned) EmeraldSage else MysticTealSoft).copy(alpha = 0.15f),
                    border = BorderStroke(0.8.dp, (if (liveAnalysis.rhymeAligned) EmeraldSage else MysticTealSoft).copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "Qafiya: ${liveAnalysis.qafiyaLine1} ↔ ${liveAnalysis.qafiyaLine2}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (liveAnalysis.rhymeAligned) EmeraldSage else MysticTealSoft,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "Matra/Syl: ${liveAnalysis.line1Syllables} vs ${liveAnalysis.line2Syllables}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = liveAnalysis.coachTip,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontStyle = FontStyle.Italic
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (line1.isBlank()) {
                            Toast.makeText(context, "Enter Misra-e-Ula first", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        OfflineDraftHistoryManager.recordRevision(
                            context = context,
                            draftKey = "sher_coach",
                            content = listOf(line1.trim(), line2.trim()).filter { it.isNotBlank() }.joinToString("\n"),
                            language = language,
                            note = "Before AI Suggestion"
                        )
                        isLoadingAi = true
                        aiError = null
                        scope.launch {
                            val res = GeminiClient.suggestSecondLineCompletions(
                                firstLine = line1.trim(),
                                partialSecondLine = line2.trim(),
                                language = language,
                                emotion = emotion
                            )
                            isLoadingAi = false
                            res.onSuccess { payload ->
                                coachResult = payload
                            }.onFailure { err ->
                                aiError = err.localizedMessage ?: "Could not generate suggestions"
                            }
                        }
                    },
                    enabled = !isLoadingAi,
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("suggest_misra_sani_button")
                ) {
                    if (isLoadingAi) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = DeepMidnight
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = DeepMidnight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isLoadingAi) "Coaching..." else "Suggest Line 2",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = DeepMidnight
                    )
                }

                OutlinedButton(
                    onClick = {
                        val combined = listOf(line1.trim(), line2.trim()).filter { it.isNotBlank() }.joinToString("\n")
                        if (combined.isBlank()) {
                            Toast.makeText(context, "Draft at least one line first", Toast.LENGTH_SHORT).show()
                        } else {
                            OfflineDraftHistoryManager.recordRevision(
                                context = context,
                                draftKey = "sher_coach",
                                content = combined,
                                language = language,
                                note = "Applied Sher"
                            )
                            onInsertCompleteSher(combined)
                            Toast.makeText(context, "Couplet loaded into Composer", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MysticTealSoft.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MysticTealSoft,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Use Sher", fontSize = 12.sp, color = MysticTealSoft, fontWeight = FontWeight.SemiBold)
                }
            }

            if (aiError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = aiError!!, color = VelvetRose, fontSize = 11.sp)
            }

            AnimatedVisibility(visible = coachResult != null) {
                val res = coachResult
                if (res != null) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "AI Coach: Qafiya '${res.detectedQafiya}' • Radif '${res.detectedRadif}'",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SaffronAmber
                        )
                        res.suggestions.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                border = BorderStroke(0.9.dp, AntiqueGold.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.misraSani,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { audioReciter.speak("${line1}\n${item.misraSani}", language) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VolumeUp,
                                                contentDescription = "Hear Couplet",
                                                tint = AntiqueGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    if (item.craftNote.isNotBlank()) {
                                        Text(
                                            text = "${item.qafiyaUsed.ifBlank { "Rhyme" }} — ${item.craftNote}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            line2 = item.misraSani
                                            OfflineDraftHistoryManager.recordRevision(
                                                context = context,
                                                draftKey = "sher_coach",
                                                content = "$line1\n${item.misraSani}",
                                                language = language,
                                                note = "AI Qafiya: ${item.qafiyaUsed}"
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.5f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddCircleOutline,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Apply Line 2", fontSize = 11.sp, color = AntiqueGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Integrated Conflict-Free Offline Draft Versioning right below the coach
            OfflineDraftVersioningCard(
                draftKey = "sher_coach",
                currentContent = listOf(line1.trim(), line2.trim()).filter { it.isNotBlank() }.joinToString("\n"),
                language = language,
                onRestoreRevision = { restored ->
                    val parts = restored.split("\n", limit = 2)
                    line1 = parts.getOrNull(0) ?: ""
                    line2 = parts.getOrNull(1) ?: ""
                }
            )
        }
    }
}
