package com.example.ui.components

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.JawabNamaManager
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import com.example.widget.JawabNamaWidgetProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JawabNamaDialog(
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val room by JawabNamaManager.state.collectAsState()
    var roomCodeInput by remember(room.roomCode) { mutableStateOf(room.roomCode) }
    var partnerInput by remember(room.partnerName) { mutableStateOf(room.partnerName) }
    var replyText by remember { mutableStateOf("") }
    var selectedLang by remember { mutableStateOf("hindi") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("jawab_nama_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "💌 Jawab-Nama Paired Widget",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Exchange daily couplets with a friend or partner right on your home screen",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Jawab-Nama")
                    }
                }

                // Pair Code & Pin Widget Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = roomCodeInput,
                                onValueChange = { roomCodeInput = it.uppercase().take(8) },
                                label = { Text("Pair Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = partnerInput,
                                onValueChange = { partnerInput = it },
                                label = { Text("Partner Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    JawabNamaManager.updatePairing(context, roomCodeInput, partnerInput)
                                    Toast.makeText(context, "Paired with room $roomCodeInput", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save Pair Code")
                            }
                            Button(
                                onClick = {
                                    JawabNamaWidgetProvider.pinWidgetToHomeScreen(context) { ok ->
                                        Toast.makeText(
                                            context,
                                            if (ok) "Pin Jawab-Nama Widget to Home Screen!" else "Long-press launcher to add Jawab-Nama widget",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(5.dp))
                                Text("Pin Widget", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Compose Jawab Reply
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Send a new couplet / Jawab") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("jawab_reply_input")
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("hindi" to "हिन्दी", "odia" to "ଓଡ଼ିଆ", "english" to "English").forEach { (code, lbl) ->
                        FilterChip(
                            selected = selectedLang == code,
                            onClick = { selectedLang = code },
                            label = { Text(lbl) }
                        )
                    }
                }

                Button(
                    enabled = replyText.isNotBlank(),
                    onClick = {
                        JawabNamaManager.sendJawab(context, "You", replyText, selectedLang)
                        replyText = ""
                        Toast.makeText(context, "Jawab sent & home widget updated!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage),
                    modifier = Modifier.fillMaxWidth().testTag("send_jawab_btn")
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Send to Paired Widget")
                }

                Text("Recent Exchanges", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                room.exchanges.take(6).forEach { ex ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(
                            1.dp,
                            if (ex.isFromPartner) VelvetRose.copy(alpha = 0.45f) else AntiqueGold.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (ex.isFromPartner) "💐 ${ex.senderName}" else "🖋️ ${ex.senderName}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ex.isFromPartner) VelvetRose else AntiqueGold
                                )
                                Row {
                                    IconButton(
                                        onClick = { audioReciter.speak(ex.lines, ex.language) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = "Recite", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            val link = JawabNamaManager.encodeShareLink(ex)
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "💌 Jawab-Nama (${ex.roomCode}):\n${ex.lines}\n\nReply in Kavya Setu:\n$link"
                                                )
                                            }
                                            context.startActivity(
                                                Intent.createChooser(share, "Share Jawab-Nama Link").apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "Share Link", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Text(
                                text = ex.lines,
                                fontFamily = resolveScriptFontFamily(ex.language, "serif"),
                                fontSize = 14.sp,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
