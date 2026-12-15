package com.example.ui.components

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.YaadMemorizerManager
import com.example.data.local.YaadReviewGrade
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YaadMemorizerDialog(
    shayariPool: List<Shayari>,
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val stats by YaadMemorizerManager.deckStats.collectAsState()
    val quizzes = remember(shayariPool) { YaadMemorizerManager.buildDueQuizzes(shayariPool) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember(currentIndex) { mutableStateOf<String?>(null) }
    var revealed by remember(currentIndex) { mutableStateOf(false) }

    val currentQuiz = quizzes.getOrNull(currentIndex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("yaad_memorizer_dialog"),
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
                            text = "🧠 Yaad-e-Sukhan Memorizer",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Spaced-repetition Qafiya recall • ${stats.masteredCount} mastered • ${stats.dueNowCount} due",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Memorizer")
                    }
                }

                if (quizzes.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = { ((currentIndex + 1).toFloat() / quizzes.size.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = AntiqueGold
                    )
                }

                if (currentQuiz == null) {
                    Text(
                        text = "Add or save verses in your feed to start building your memorization deck.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val shayari = currentQuiz.shayari
                    val scriptFont = remember(shayari.language) {
                        resolveScriptFontFamily(shayari.language, "serif")
                    }
                    val lhMult = remember(shayari.language) {
                        resolveScriptLineHeightMultiplier(shayari.language, 1.55f)
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Card ${currentIndex + 1} of ${quizzes.size} • ${shayari.author}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AntiqueGold
                            )
                            Text(
                                text = if (revealed) shayari.lines else currentQuiz.maskedVerse,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = scriptFont,
                                    lineHeight = (19f * lhMult).sp,
                                    textAlign = TextAlign.Center
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (revealed && !shayari.translationEnglish.isNullOrBlank()) {
                                Text(
                                    text = shayari.translationEnglish,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Text(
                        text = "Pick the missing Qafiya / word:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        currentQuiz.options.forEach { option ->
                            val isSelected = selectedAnswer == option
                            val isCorrect = option == currentQuiz.missingWord
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedAnswer = option
                                    revealed = true
                                },
                                leadingIcon = if (isSelected && isCorrect) {
                                    {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSage,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = {
                                    Text(
                                        text = option,
                                        color = when {
                                            isSelected && isCorrect -> EmeraldSage
                                            isSelected && !isCorrect -> VelvetRose
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { revealed = !revealed },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (revealed) "Hide Word" else "Reveal")
                        }
                        OutlinedButton(
                            onClick = { audioReciter.speak(shayari.lines, shayari.language) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Listen")
                        }
                    }

                    Text(
                        text = "Schedule Next Review",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        YaadReviewGrade.entries.forEach { grade ->
                            Button(
                                onClick = {
                                    YaadMemorizerManager.recordGrade(
                                        context = context,
                                        shayariId = shayari.id,
                                        grade = grade,
                                        pool = shayariPool
                                    )
                                    currentIndex = (currentIndex + 1) % quizzes.size
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when (grade) {
                                        YaadReviewGrade.MASTERED -> EmeraldSage
                                        YaadReviewGrade.GOOD -> AntiqueGold
                                        YaadReviewGrade.HARD -> MaterialTheme.colorScheme.secondary
                                        YaadReviewGrade.AGAIN -> Color(0xFF475569)
                                    },
                                    contentColor = if (grade == YaadReviewGrade.GOOD) Color.Black else Color.White
                                )
                            ) {
                                Text(grade.label, fontSize = 12.sp)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { currentIndex = (currentIndex + 1) % quizzes.size },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Next Couplet")
                    }
                }
            }
        }
    }
}
