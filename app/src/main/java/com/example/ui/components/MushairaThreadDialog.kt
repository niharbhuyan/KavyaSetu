package com.example.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.MushairaChainThread
import com.example.data.local.MushairaThreadManager
import com.example.data.model.PoetryStyle
import com.example.data.remote.GeminiClient
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.MysticTealSoft
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.launch

/**
 * Co-Authored Chain Ghazals (Mushaira Thread) Dialog:
 * Start a Matla with a locked Radif & append sequential couplets from human poets or AI Ustād guests.
 */
@Composable
fun MushairaThreadDialog(
    poetName: String,
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val threads by MushairaThreadManager.threads.collectAsState()

    var selectedThreadId by remember { mutableStateOf(threads.firstOrNull()?.id) }
    val activeThread: MushairaChainThread? = threads.firstOrNull { it.id == selectedThreadId } ?: threads.firstOrNull()

    var showCreateForm by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newRadif by remember { mutableStateOf("") }
    var newMatla by remember { mutableStateOf("") }
    var newCoupletInput by remember { mutableStateOf("") }
    var isGeneratingAiTurn by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 18.dp)
                .testTag("mushaira_thread_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp,
            border = BorderStroke(1.2.dp, MysticTealSoft.copy(alpha = 0.5f))
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MysticTealSoft.copy(alpha = 0.16f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Forum, contentDescription = null, tint = MysticTealSoft)
                                }
                            }
                            Column {
                                Text(
                                    text = "Co-Authored Chain Ghazals",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MysticTealSoft
                                )
                                Text(
                                    text = "Mushaira Thread • Collaborative Shared Diwan",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close Thread", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Thread Selector & Start New Toggle
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Active Threads (${threads.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                        OutlinedButton(
                            onClick = { showCreateForm = !showCreateForm },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showCreateForm) "Cancel" else "New Matla", fontSize = 11.sp, color = AntiqueGold)
                        }
                    }
                }

                if (showCreateForm) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newTitle,
                                    onValueChange = { newTitle = it },
                                    label = { Text("Ghazal Thread Title") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = newRadif,
                                    onValueChange = { newRadif = it },
                                    label = { Text("Shared Radif Refrain (e.g. 'सहर')") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = newMatla,
                                    onValueChange = { newMatla = it },
                                    label = { Text("Opening Matla (2 Lines)") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (newTitle.isBlank() || newMatla.isBlank()) {
                                            Toast.makeText(context, "Enter thread title and opening Matla", Toast.LENGTH_SHORT).show()
                                        } else {
                                            val created = MushairaThreadManager.startNewThread(
                                                context = context,
                                                title = newTitle,
                                                radif = newRadif.ifBlank { "Free" },
                                                language = "hindi",
                                                creatorName = poetName,
                                                openingMatla = newMatla
                                            )
                                            selectedThreadId = created.id
                                            newTitle = ""
                                            newRadif = ""
                                            newMatla = ""
                                            showCreateForm = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Launch Chain Ghazal", color = DeepMidnight, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Thread Switcher Pills
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        threads.forEach { thread ->
                            val isSelected = thread.id == activeThread?.id
                            Surface(
                                onClick = { selectedThreadId = thread.id },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MysticTeal.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (isSelected) MysticTealSoft else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(thread.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (isSelected) MysticTealSoft else MaterialTheme.colorScheme.onSurface)
                                        Text("Radif: '${thread.radif}' • ${thread.couplets.size} couplets", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("by ${thread.creatorName}", fontSize = 10.sp, color = AntiqueGold)
                                }
                            }
                        }
                    }
                }

                if (activeThread != null) {
                    item {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }

                    items(activeThread.couplets, key = { it.id }) { couplet ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            border = BorderStroke(
                                0.8.dp,
                                if (couplet.isAiGuest) VelvetRose.copy(alpha = 0.45f) else AntiqueGold.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (couplet.isAiGuest) "✨ ${couplet.authorName}" else "🖋️ ${couplet.authorName}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (couplet.isAiGuest) VelvetRose else AntiqueGold
                                    )
                                    IconButton(
                                        onClick = { audioReciter.speak(couplet.lines, activeThread.language) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = "Recite couplet", tint = AntiqueGold, modifier = Modifier.size(15.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = couplet.lines,
                                    fontSize = 13.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Append Next Sher + Invite AI Ustad Turn + Share Diwan Thread
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newCoupletInput,
                                onValueChange = { newCoupletInput = it },
                                label = { Text("Append Your Sher (Radif: '${activeThread.radif}')") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mushaira_thread_append_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (newCoupletInput.isBlank()) {
                                            Toast.makeText(context, "Write a couplet to append", Toast.LENGTH_SHORT).show()
                                        } else {
                                            MushairaThreadManager.appendCouplet(
                                                context = context,
                                                threadId = activeThread.id,
                                                authorName = poetName,
                                                lines = newCoupletInput,
                                                isAiGuest = false
                                            )
                                            newCoupletInput = ""
                                            Toast.makeText(context, "Couplet stitched into Ghazal thread!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Append Sher", color = DeepMidnight, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (!isGeneratingAiTurn) {
                                            isGeneratingAiTurn = true
                                            scope.launch {
                                                val lastLines = activeThread.couplets.lastOrNull()?.lines ?: ""
                                                val res = GeminiClient.generateShayari(
                                                    topic = "Continue this Chain Ghazal ('${activeThread.title}') keeping the ending Radif '${activeThread.radif}' and responding harmoniously to: $lastLines",
                                                    emotion = "ishq",
                                                    language = activeThread.language,
                                                    authorPenName = "Ustaad AI",
                                                    style = PoetryStyle.GHAZAL
                                                )
                                                isGeneratingAiTurn = false
                                                res.onSuccess { generated ->
                                                    MushairaThreadManager.appendCouplet(
                                                        context = context,
                                                        threadId = activeThread.id,
                                                        authorName = "Ustād Gemini (Guest)",
                                                        lines = generated,
                                                        isAiGuest = true
                                                    )
                                                }.onFailure { err ->
                                                    Toast.makeText(context, err.localizedMessage ?: "AI turn failed", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MysticTealSoft.copy(alpha = 0.6f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isGeneratingAiTurn) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = MysticTealSoft)
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MysticTealSoft, modifier = Modifier.size(14.dp))
                                    }
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(if (isGeneratingAiTurn) "Composing..." else "AI Ustād Turn", fontSize = 11.sp, color = MysticTealSoft)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val fullDiwan = buildString {
                                        appendLine("📜 ${activeThread.title} (Mushaira Thread)")
                                        appendLine("Radif: ${activeThread.radif}")
                                        appendLine()
                                        activeThread.couplets.forEachIndexed { idx, c ->
                                            appendLine("${idx + 1}. ${c.lines}")
                                            appendLine("   — ${c.authorName}")
                                            appendLine()
                                        }
                                        append("Shared via Kavya Setu")
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, fullDiwan)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Co-Authored Ghazal"))
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Complete Diwan Thread", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
