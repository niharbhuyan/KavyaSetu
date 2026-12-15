package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.DailyMoodTone
import com.example.data.local.MoodCheckInManager
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier
import com.example.util.AppLocaleManager
import com.example.util.UiLocale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DilKaAainaDialog(
    shayariPool: List<Shayari>,
    audioReciter: AudioReciter,
    onOpenShayari: (Shayari) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val todayMood by MoodCheckInManager.todayMood.collectAsState()
    val entries by MoodCheckInManager.entries.collectAsState()
    val uiLocale by AppLocaleManager.currentLocale.collectAsState()
    var selectedMood by remember(todayMood) { mutableStateOf(todayMood ?: DailyMoodTone.PEACE) }
    val breakdown = remember(entries) { MoodCheckInManager.moodBreakdown() }

    val matchingShayaris = remember(shayariPool, selectedMood) {
        shayariPool
            .filter { it.emotion.lowercase() in selectedMood.emotionCodes }
            .ifEmpty { shayariPool }
            .take(4)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("dil_ka_aaina_dialog"),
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
                            text = "🪞 Dil Ka Aaina • Mood Map",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Log how you feel today & discover matching EN/HI/OR couplets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Mood Map")
                    }
                }

                Text(
                    text = "How is your heart feeling right now?",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DailyMoodTone.entries.forEach { mood ->
                        val label = when (uiLocale) {
                            UiLocale.HINDI -> mood.labelHi
                            UiLocale.ODIA -> mood.labelOr
                            UiLocale.ENGLISH -> mood.label
                        }
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = {
                                selectedMood = mood
                                MoodCheckInManager.logMood(context, mood)
                                Toast.makeText(context, "${mood.emoji} Mood logged: $label", Toast.LENGTH_SHORT).show()
                            },
                            label = { Text("${mood.emoji} $label") },
                            modifier = Modifier.testTag("mood_chip_${mood.id}")
                        )
                    }
                }

                // Monthly Emotion Timeline Bar Visualization
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val maxCount = maxOf(1, breakdown.values.maxOrNull() ?: 1)
                        Text(
                            text = "Monthly Emotional Rhythm (${entries.size} check-ins)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                        ) {
                            val items = DailyMoodTone.entries
                            val slotWidth = size.width / items.size
                            val barWidth = slotWidth * 0.56f
                            items.forEachIndexed { idx, mood ->
                                val count = breakdown[mood] ?: 0
                                val ratio = (count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
                                val barHeight = size.height * ratio
                                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                val y = size.height - barHeight
                                drawRoundRect(
                                    color = Color(mood.colorHex),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            DailyMoodTone.entries.forEach { mood ->
                                Text(
                                    text = "${mood.emoji} ${breakdown[mood] ?: 0}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Matched Verses for ${selectedMood.emoji} ${selectedMood.label}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                matchingShayaris.forEach { shayari ->
                    val fontFamily = remember(shayari.language) { resolveScriptFontFamily(shayari.language, "serif") }
                    val lhMult = remember(shayari.language) { resolveScriptLineHeightMultiplier(shayari.language, 1.5f) }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, Color(selectedMood.colorHex).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = shayari.lines,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = fontFamily,
                                    lineHeight = (16f * lhMult).sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "— ${shayari.author}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AntiqueGold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { audioReciter.speak(shayari.lines, shayari.language) }) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("Recite", fontSize = 11.sp)
                                    }
                                    OutlinedButton(onClick = {
                                        onDismiss()
                                        onOpenShayari(shayari)
                                    }) {
                                        Text("Read", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
