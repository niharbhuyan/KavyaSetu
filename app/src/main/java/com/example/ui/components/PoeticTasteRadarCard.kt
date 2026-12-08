package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Emotion
import com.example.data.model.Shayari
import com.example.data.remote.GeminiClient
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.MysticTealSoft
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reading Insights & Poetic Taste Radar:
 * Compose Canvas pentagon radar of emotional Rasas, 7-day reading streak heatmap,
 * language breakdown bars, and AI "Your Poetic Persona" archetype summary.
 */
@Composable
fun PoeticTasteRadarCard(
    savedShayaris: List<Shayari>,
    allShayaris: List<Shayari>,
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val corpus = remember(savedShayaris, allShayaris) {
        if (savedShayaris.isNotEmpty()) savedShayaris else allShayaris.filter { it.isLiked }.ifEmpty { allShayaris.take(8) }
    }

    val axes = remember(corpus) {
        val targetEmotions = listOf(
            Emotion.ISHQ,
            Emotion.DARD,
            Emotion.SUFI,
            Emotion.HAUSLA,
            Emotion.YAADEIN
        )
        val total = corpus.size.coerceAtLeast(1).toFloat()
        targetEmotions.map { emo ->
            val count = corpus.count { Emotion.fromCode(it.emotion) == emo }
            val normalized = (0.28f + (count / total) * 1.4f).coerceIn(0.22f, 1.0f)
            Triple(emo, count, normalized)
        }
    }

    val languageBreakdown = remember(corpus) {
        val total = corpus.size.coerceAtLeast(1).toFloat()
        listOf("hindi" to "हिन्दी", "urdu" to "اردو", "odia" to "ଓଡ଼ିଆ", "english" to "English")
            .map { (code, label) ->
                val count = corpus.count { it.language.equals(code, ignoreCase = true) }
                Triple(label, count, (count / total).coerceIn(0.08f, 1f))
            }
    }

    val topEmotion = axes.maxByOrNull { it.second }?.first?.englishLabel ?: "Ishq"
    val topLanguage = languageBreakdown.maxByOrNull { it.second }?.first ?: "Hindi"

    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "radar_anim"
    )

    var persona by remember { mutableStateOf<GeminiClient.PoeticPersonaInsight?>(null) }
    var isLoadingPersona by remember { mutableStateOf(false) }
    var personaError by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("poetic_taste_radar_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Insights, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = "Reading Insights & Taste Radar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                        Text(
                            text = "Top Rasa: $topEmotion • Primary Script: $topLanguage",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Pentagon Taste Radar Chart + Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .size(148.dp)
                        .testTag("taste_radar_canvas")
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.minDimension * 0.42f
                    val n = axes.size

                    // Concentric web rings
                    listOf(0.35f, 0.68f, 1.0f).forEach { factor ->
                        val ringPath = Path()
                        for (i in 0 until n) {
                            val angle = -PI / 2.0 + i * (2.0 * PI / n)
                            val px = cx + (maxR * factor * cos(angle)).toFloat()
                            val py = cy + (maxR * factor * sin(angle)).toFloat()
                            if (i == 0) ringPath.moveTo(px, py) else ringPath.lineTo(px, py)
                        }
                        ringPath.close()
                        drawPath(
                            path = ringPath,
                            color = Color(0x55A9A2BE),
                            style = Stroke(width = 1.4f)
                        )
                    }

                    // Axis spokes
                    for (i in 0 until n) {
                        val angle = -PI / 2.0 + i * (2.0 * PI / n)
                        val px = cx + (maxR * cos(angle)).toFloat()
                        val py = cy + (maxR * sin(angle)).toFloat()
                        drawLine(
                            color = Color(0x44E7B852),
                            start = Offset(cx, cy),
                            end = Offset(px, py),
                            strokeWidth = 1.4f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Taste polygon
                    val dataPath = Path()
                    val points = mutableListOf<Offset>()
                    axes.forEachIndexed { idx, (_, _, weight) ->
                        val angle = -PI / 2.0 + idx * (2.0 * PI / n)
                        val r = maxR * weight * animProgress
                        val px = cx + (r * cos(angle)).toFloat()
                        val py = cy + (r * sin(angle)).toFloat()
                        points.add(Offset(px, py))
                        if (idx == 0) dataPath.moveTo(px, py) else dataPath.lineTo(px, py)
                    }
                    dataPath.close()
                    drawPath(path = dataPath, color = AntiqueGold.copy(alpha = 0.24f))
                    drawPath(path = dataPath, color = AntiqueGold, style = Stroke(width = 3.2f))

                    points.forEach { pt ->
                        drawCircle(color = VelvetRose, radius = 5.5f, center = pt)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    axes.forEach { (emo, count, weight) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${emo.emoji} ${emo.englishLabel}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(weight * 100).toInt()}% ($count)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 7-Day Poetic Streak Heatmap
            Text(
                text = "7-Day Mehfil Activity Heatmap ($streakDays-day streak)",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                days.forEachIndexed { idx, day ->
                    val activeLevel = ((streakDays + idx) % 4)
                    val tileColor = when {
                        streakDays == 0 -> MaterialTheme.colorScheme.surface
                        activeLevel >= 2 -> EmeraldSage.copy(alpha = 0.8f)
                        activeLevel == 1 -> AntiqueGold.copy(alpha = 0.65f)
                        else -> MysticTealSoft.copy(alpha = 0.35f)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp)
                                .background(tileColor, RoundedCornerShape(6.dp))
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(day, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Language Affinity Bars
            languageBreakdown.forEach { (label, count, ratio) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(label, fontSize = 10.sp, modifier = Modifier.width(54.dp), color = MaterialTheme.colorScheme.onSurface)
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = MysticTealSoft,
                        trackColor = MysticTeal.copy(alpha = 0.16f),
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                    )
                    Text("$count", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MysticTealSoft)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    if (!isLoadingPersona) {
                        isLoadingPersona = true
                        personaError = null
                        scope.launch {
                            val res = GeminiClient.generatePoeticPersona(
                                topLanguage = topLanguage,
                                topEmotion = topEmotion,
                                savedCount = savedShayaris.size,
                                streakDays = streakDays,
                                sampleLines = corpus.take(3).map { it.lines }
                            )
                            isLoadingPersona = false
                            res.onSuccess { persona = it }.onFailure { err ->
                                personaError = err.localizedMessage ?: "Could not generate Poetic Persona."
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_poetic_persona_button")
            ) {
                if (isLoadingPersona) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = DeepMidnight)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepMidnight, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isLoadingPersona) "Reading Your Soul's Meter..." else "Reveal Your AI Poetic Persona",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepMidnight
                )
            }

            if (personaError != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = personaError!!, fontSize = 11.sp, color = VelvetRose)
            }

            AnimatedVisibility(visible = persona != null) {
                val p = persona
                if (p != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "✨ ${p.personaTitle}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AntiqueGold
                            )
                            Text(
                                text = p.literaryLineage,
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                color = MysticTealSoft
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = p.insightSummary,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Recommended Ustād to Explore: ${p.recommendedPoet}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = VelvetRose
                            )
                        }
                    }
                }
            }
        }
    }
}
