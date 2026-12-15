package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.QafiyaChakraManager
import com.example.data.local.SilsilaPoetNode
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SilsilaLineageDialog(
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val poets = remember { QafiyaChakraManager.getLineagePoets() }
    var leftPoet by remember { mutableStateOf(poets[1]) } // Mirza Ghalib
    var rightPoet by remember { mutableStateOf(poets[5]) } // Kabisurya Baladeva Ratha

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("silsila_lineage_dialog"),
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
                            text = "🌳 Silsila-e-Sukhan • Poet Lineage",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Trace poetic lineages & compare masters across Hindi, Urdu, Odia & English",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Silsila Lineage")
                    }
                }

                // Literary Lineage Timelines
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Hindi / Urdu Silsila:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AntiqueGold)
                        Text("Mir Taqi Mir (1723) → Mirza Ghalib (1797) → Iqbal (1877) → Faiz (1911)", fontSize = 11.sp)
                        Text("Odia Heritage Silsila:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EmeraldSage)
                        Text("Sarala Das (15c) → Kabisurya Baladeva Ratha (1789) → Gopabandhu (1877)", fontSize = 11.sp)
                    }
                }

                Text("Pick Poet A (Left)", style = MaterialTheme.typography.labelMedium, color = AntiqueGold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    poets.forEach { p ->
                        FilterChip(
                            selected = leftPoet.id == p.id,
                            onClick = { leftPoet = p },
                            label = { Text(p.name.substringBefore(" "), fontSize = 11.sp) }
                        )
                    }
                }

                Text("Pick Poet B (Right)", style = MaterialTheme.typography.labelMedium, color = VelvetRose)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    poets.forEach { p ->
                        FilterChip(
                            selected = rightPoet.id == p.id,
                            onClick = { rightPoet = p },
                            label = { Text(p.name.substringBefore(" "), fontSize = 11.sp) }
                        )
                    }
                }

                // Side-by-Side Comparison Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PoetCompareColumn(poet = leftPoet, accent = AntiqueGold, audioReciter = audioReciter, modifier = Modifier.weight(1f))
                    PoetCompareColumn(poet = rightPoet, accent = VelvetRose, audioReciter = audioReciter, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PoetCompareColumn(
    poet: SilsilaPoetNode,
    accent: androidx.compose.ui.graphics.Color,
    audioReciter: AudioReciter,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(poet.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = accent)
            Text(
                text = poet.nativeName,
                fontFamily = resolveScriptFontFamily(poet.sampleLang, "serif"),
                fontSize = 12.sp
            )
            Text("${poet.era} • ${poet.city}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(poet.tradition, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MysticTeal)

            HorizontalDivider(color = accent.copy(alpha = 0.25f))

            Text("Lexicon Richness (${poet.vocabRichnessScore}/100)", fontSize = 10.sp)
            LinearProgressIndicator(
                progress = { poet.vocabRichnessScore / 100f },
                color = accent,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Themes:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(poet.signatureThemes.joinToString(" • "), fontSize = 11.sp)

            Text("Signature Metaphors:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(poet.favoriteMetaphors.joinToString(", "), fontSize = 11.sp)

            HorizontalDivider(color = accent.copy(alpha = 0.25f))

            Text(
                text = poet.sampleCouplet,
                fontFamily = resolveScriptFontFamily(poet.sampleLang, "serif"),
                fontSize = 12.sp,
                lineHeight = 19.sp
            )
            IconButton(
                onClick = { audioReciter.speak(poet.sampleCouplet, poet.sampleLang) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.VolumeUp, contentDescription = "Recite ${poet.name}", tint = accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}
