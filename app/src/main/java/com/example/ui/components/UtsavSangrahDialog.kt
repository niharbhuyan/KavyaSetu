package com.example.ui.components

import android.content.Intent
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
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.UtsavCalendarManager
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UtsavSangrahDialog(
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activeDrop by UtsavCalendarManager.activeDrop.collectAsState()
    var selectedDrop by remember(activeDrop) { mutableStateOf(activeDrop) }
    var selectedLang by remember { mutableStateOf("hindi") }

    val activeVerse = remember(selectedDrop, selectedLang) {
        when (selectedLang) {
            "odia" -> selectedDrop.coupletOr
            "english" -> selectedDrop.coupletEn
            else -> selectedDrop.coupletHi
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("utsav_sangrah_dialog"),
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
                            text = "🪔 Utsav Sangrah • Cultural Drops",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Auto-updated Indian & Odia literary calendar collections",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Utsav Sangrah")
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UtsavCalendarManager.allDrops.forEach { drop ->
                        val isCurrentMonth = drop.id == activeDrop.id
                        FilterChip(
                            selected = selectedDrop.id == drop.id,
                            onClick = { selectedDrop = drop },
                            label = {
                                Text(
                                    text = if (isCurrentMonth) "${drop.emoji} ${drop.title.substringBefore(" &")} ★"
                                    else "${drop.emoji} ${drop.title.substringBefore(" &")}",
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }

                val accentColor = Color(selectedDrop.accentHex)
                val fontFam = remember(selectedLang) { resolveScriptFontFamily(selectedLang, "serif") }
                val lhMult = remember(selectedLang) { resolveScriptLineHeightMultiplier(selectedLang, 1.55f) }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedDrop.emoji} ${selectedDrop.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = accentColor
                            )
                            if (selectedDrop.id == activeDrop.id) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EmeraldSage.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "ACTIVE NOW",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSage,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(selectedDrop.dateWindowLabel, style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                        Text(selectedDrop.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("hindi" to "हिन्दी", "odia" to "ଓଡ଼ିଆ", "english" to "English").forEach { (c, lbl) ->
                                FilterChip(
                                    selected = selectedLang == c,
                                    onClick = { selectedLang = c },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = activeVerse,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = fontFam,
                                    lineHeight = (18f * lhMult).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { audioReciter.speak(activeVerse, selectedLang) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Recite")
                            }
                            Button(
                                onClick = {
                                    val msg = "${selectedDrop.emoji} ${selectedDrop.title}\n\n$activeVerse\n\n— Shared via Kavya Setu"
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg)
                                            },
                                            "Share Utsav Greeting"
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Share Greeting")
                            }
                        }
                    }
                }
            }
        }
    }
}
