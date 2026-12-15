package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.QafiyaChakraManager
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import com.example.util.SocialShareHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QafiyaChakraDialog(
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clusters by QafiyaChakraManager.clusters.collectAsState()
    val dailyPick by QafiyaChakraManager.dailyFeaturedCluster.collectAsState()

    var selectedIdx by remember(clusters) {
        mutableIntStateOf(clusters.indexOfFirst { it.id == dailyPick.id }.coerceAtLeast(0))
    }
    val rotation = remember { Animatable(0f) }
    val activeCluster = clusters.getOrNull(selectedIdx) ?: dailyPick

    val sectorColors = listOf(
        Color(0xFF9E1B32),
        Color(0xFF1F4E5F),
        Color(0xFF7B4B12),
        Color(0xFF2D5E40),
        Color(0xFF47306B),
        Color(0xFF8E4A24),
        Color(0xFF2B4C7E)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("qafiya_chakra_dialog"),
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
                            text = "🎡 Qafiya Chakra Rhyme Wheel",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Spin for multilingual Qafiya rhymes, meter hints & Radif pairings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Qafiya Chakra")
                    }
                }

                // Interactive Spinning Rhyme Chakra Wheel
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(
                            modifier = Modifier
                                .size(196.dp)
                                .rotate(rotation.value)
                                .clickable {
                                    val next = (selectedIdx + 1 + (0 until clusters.size.coerceAtLeast(1)).random()) % clusters.size.coerceAtLeast(1)
                                    selectedIdx = next
                                    scope.launch {
                                        rotation.animateTo(
                                            targetValue = rotation.value + 360f + (next * 45f),
                                            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
                                        )
                                    }
                                }
                        ) {
                            val count = clusters.size.coerceAtLeast(1)
                            val sweep = 360f / count
                            for (i in 0 until count) {
                                val col = sectorColors[i % sectorColors.size]
                                drawArc(
                                    color = if (i == selectedIdx) col else col.copy(alpha = 0.65f),
                                    startAngle = i * sweep,
                                    sweepAngle = sweep - 2f,
                                    useCenter = true,
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, size.height)
                                )
                            }
                            drawCircle(color = AntiqueGold, radius = size.minDimension * 0.49f, style = Stroke(4f))
                            drawCircle(color = DeepMidnight, radius = size.minDimension * 0.2f)
                            drawCircle(color = AntiqueGold, radius = size.minDimension * 0.2f, style = Stroke(3f))
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = activeCluster.endingSound,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                            Text("TAP SPIN", fontSize = 9.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }

                Button(
                    onClick = {
                        val next = (selectedIdx + 1) % clusters.size.coerceAtLeast(1)
                        selectedIdx = next
                        scope.launch {
                            rotation.animateTo(
                                targetValue = rotation.value + 410f,
                                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = DeepMidnight),
                    modifier = Modifier.fillMaxWidth().testTag("spin_qafiya_chakra_btn")
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Spin Qafiya Chakra", fontWeight = FontWeight.Bold)
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    clusters.forEachIndexed { idx, cl ->
                        FilterChip(
                            selected = idx == selectedIdx,
                            onClick = { selectedIdx = idx },
                            label = { Text(cl.endingSound, fontSize = 11.sp) }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(activeCluster.title, fontWeight = FontWeight.Bold, color = AntiqueGold, fontSize = 15.sp)
                        Text(
                            text = "🎼 Meter: ${activeCluster.meterHint} • Radif: \"${activeCluster.sampleRadif}\"",
                            fontSize = 12.sp,
                            color = MysticTeal
                        )
                        Text("Tap any rhyme word to pronounce & copy:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val scriptFont = resolveScriptFontFamily(activeCluster.language, "serif")
                            activeCluster.words.forEach { word ->
                                Surface(
                                    onClick = {
                                        audioReciter.speak(word, activeCluster.language)
                                        SocialShareHelper.copyToClipboard(context, "$word ${activeCluster.sampleRadif}", "Qafiya Rhyme")
                                        Toast.makeText(context, "Copied: $word ${activeCluster.sampleRadif}", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = VelvetRose.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, VelvetRose.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(word, fontFamily = scriptFont, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(13.dp), tint = AntiqueGold)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        val bundleText = "${activeCluster.title}\nWords: ${activeCluster.words.joinToString(", ")}\nSample Radif: ${activeCluster.sampleRadif}"
                        SocialShareHelper.copyToClipboard(context, bundleText, "Qafiya Bundle")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldSage)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Copy Full Rhyme Set", color = EmeraldSage)
                }
            }
        }
    }
}
