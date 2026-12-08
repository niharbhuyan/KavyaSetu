package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PoeticRubricResult
import com.example.ui.MainViewModel
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.VelvetRose

/**
 * SORT, SCORE & DECIDE:
 * Structured Gemini AI Rubric Evaluator with calibrated Yes/No editorial checks,
 * mood/category sorting, 4-axis rubric scoring (0-100), and Room SQLite + Firestore persistence.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PoeticRubricSection(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val allShayaris by viewModel.allShayaris.collectAsStateWithLifecycle()
    val isScoring by viewModel.isScoringRubric.collectAsStateWithLifecycle()
    val rubricResult by viewModel.rubricResult.collectAsStateWithLifecycle()
    val rubricError by viewModel.rubricError.collectAsStateWithLifecycle()
    val recentEvaluations by viewModel.recentEvaluations.collectAsStateWithLifecycle()
    val averageScore by viewModel.averageEvaluationScore.collectAsStateWithLifecycle()

    var inputText by remember {
        mutableStateOf(
            allShayaris.firstOrNull()?.lines
                ?: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले"
        )
    }
    var selectedLang by remember { mutableStateOf("hindi") }
    var selectedShayariId by remember { mutableStateOf(allShayaris.firstOrNull()?.id ?: "custom_draft") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("poetic_rubric_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header & Input Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AntiqueGold.copy(alpha = 0.2f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FactCheck,
                                contentDescription = "AI Rubric Evaluator",
                                tint = AntiqueGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sort, Score & Decide (Gemini AI)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                        Text(
                            text = "Calibrated Yes/No checks, mood sorting, 4-axis rubric & SQL/Cloud log",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quick Pick Verses from Local SQLite Catalog
                if (allShayaris.isNotEmpty()) {
                    Text(
                        text = "Quick-load from local SQLite catalog:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allShayaris.take(6), key = { it.id }) { poem ->
                            FilterChip(
                                selected = selectedShayariId == poem.id,
                                onClick = {
                                    inputText = poem.lines
                                    selectedLang = poem.language
                                    selectedShayariId = poem.id
                                },
                                label = {
                                    Text(
                                        text = "${poem.author.substringBefore(" ")} • ${poem.language.replaceFirstChar { it.uppercase() }}",
                                        fontSize = 11.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AntiqueGold.copy(alpha = 0.24f),
                                    selectedLabelColor = AntiqueGold
                                )
                            )
                        }
                    }
                }

                // Language Chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("hindi" to "Hindi", "urdu" to "Urdu", "odia" to "Odia", "english" to "English").forEach { (code, label) ->
                        FilterChip(
                            selected = selectedLang == code,
                            onClick = { selectedLang = code },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VelvetRose.copy(alpha = 0.22f),
                                selectedLabelColor = VelvetRose
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        selectedShayariId = "custom_draft"
                    },
                    label = { Text("Paste couplet, ghazal, or draft to evaluate") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rubric_input_field"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )
                )

                Button(
                    onClick = {
                        viewModel.evaluateWithRubric(inputText, selectedLang, selectedShayariId)
                    },
                    enabled = !isScoring && inputText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = DeepMidnight
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("run_rubric_score_btn")
                ) {
                    if (isScoring) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = DeepMidnight,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scoring with Gemini AI...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Score, Sort & Decide", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Real Error Card
        if (rubricError != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VelvetRose.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, VelvetRose),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = VelvetRose)
                    Text(
                        text = rubricError!!,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Active Rubric Result Card
        rubricResult?.let { result ->
            RubricResultDetailCard(result = result)
        }

        // Saved SQLite + Firestore Evaluation History
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SQL & Cloud Rubric Ledger (${recentEvaluations.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = AntiqueGold
                        )
                        Text(
                            text = "Stored in Room SQLite (`poetic_evaluations`) & synced to Firestore",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (averageScore != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AntiqueGold.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "Avg ${averageScore!!.toInt()}/100",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (recentEvaluations.isEmpty()) {
                    Text(
                        text = "No rubric evaluations saved yet. Tap 'Score, Sort & Decide' above to analyze a verse.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    recentEvaluations.take(6).forEach { saved ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    inputText = saved.excerpt
                                    selectedLang = saved.language
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = verdictColor(saved.verdict).copy(alpha = 0.2f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${saved.overallScore}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = verdictColor(saved.verdict)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = saved.excerpt.replace("\n", " / "),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${saved.verdict} • ${saved.category} • ${saved.mood} • ${saved.recommendedStyle}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deletePoeticEvaluation(saved.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete evaluation",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RubricResultDetailCard(result: PoeticRubricResult) {
    val vColor = verdictColor(result.verdict)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.5.dp, vColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rubric_result_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Verdict + Overall Score Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "EDITORIAL DECISION",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = vColor.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, vColor)
                    ) {
                        Text(
                            text = result.verdict,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = vColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = vColor.copy(alpha = 0.16f),
                    border = BorderStroke(2.dp, vColor),
                    modifier = Modifier.size(64.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${result.overallScore}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = vColor
                        )
                        Text(
                            text = "/100",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Calibrated Yes/No Checks
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                YesNoCheckPill("Publish Ready", result.publishReady)
                YesNoCheckPill("Meter Valid", result.meterValid)
                YesNoCheckPill("Originality Pass", result.originalityPass)
            }

            // Sorted Classification Tags
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SortedMetaBadge("Category", result.category.replaceFirstChar { it.uppercase() }, AntiqueGold)
                SortedMetaBadge("Mood / Ras", result.mood.replaceFirstChar { it.uppercase() }, VelvetRose)
                SortedMetaBadge("Form", result.recommendedStyle, MysticTeal)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // 4-Axis Rubric Bars
            RubricScoreBar("Metaphor & Imagery", result.imageryScore, AntiqueGold)
            RubricScoreBar("Cadence & Meter (Bahr)", result.rhythmScore, Color(0xFF64B5F6))
            RubricScoreBar("Emotional Resonance", result.emotionalDepthScore, VelvetRose)
            RubricScoreBar("Poetic Originality", result.originalityScore, Color(0xFF81C784))

            // Rationale
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = result.rationale,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontStyle = FontStyle.Italic,
                    fontFamily = FontFamily.Serif,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Actionable Improvement Tips
            if (result.improvementTips.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.TipsAndUpdates,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Craft Improvement Suggestions",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                    }
                    result.improvementTips.forEach { tip ->
                        Text(
                            text = "• $tip",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YesNoCheckPill(label: String, passed: Boolean) {
    val tint = if (passed) Color(0xFF4ADE80) else VelvetRose
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (passed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "$label: ${if (passed) "YES" else "NO"}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
    }
}

@Composable
private fun SortedMetaBadge(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = "$label: $value",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun RubricScoreBar(label: String, score: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(text = "$score / 100", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { (score.coerceIn(0, 100)) / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.18f)
        )
    }
}

private fun verdictColor(verdict: String): Color = when (verdict.uppercase()) {
    "FEATURE" -> AntiqueGold
    "APPROVE" -> Color(0xFF4ADE80)
    "REVISE" -> Color(0xFFFFB74D)
    "FLAG" -> VelvetRose
    else -> AntiqueGold
}
