package com.example.ui.components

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import com.example.data.local.GharanaClub
import com.example.data.local.GharanaClubManager
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GharanaClubDialog(
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clubs by GharanaClubManager.clubs.collectAsState()
    var selectedClubId by remember(clubs) { mutableStateOf(clubs.firstOrNull()?.id ?: "") }
    val activeClub: GharanaClub? = clubs.firstOrNull { it.id == selectedClubId } ?: clubs.firstOrNull()

    var postText by remember { mutableStateOf("") }
    var showCreateClub by remember { mutableStateOf(false) }
    var newClubName by remember { mutableStateOf("") }
    var newClubRegion by remember { mutableStateOf("") }
    var newClubLang by remember { mutableStateOf("hindi") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("gharana_club_dialog"),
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
                            text = "🏮 Gharana & Sahitya Sabhas",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Regional poetry circles with weekly auto-rotated prompts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Gharana Clubs")
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    clubs.forEach { club ->
                        FilterChip(
                            selected = club.id == activeClub?.id,
                            onClick = { selectedClubId = club.id },
                            label = { Text("${club.emoji} ${club.name}") }
                        )
                    }
                    FilterChip(
                        selected = showCreateClub,
                        onClick = { showCreateClub = !showCreateClub },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("New Sabha") }
                    )
                }

                if (showCreateClub) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Create Poetry Sabha", style = MaterialTheme.typography.titleSmall, color = AntiqueGold)
                            OutlinedTextField(
                                value = newClubName,
                                onValueChange = { newClubName = it },
                                label = { Text("Club Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newClubRegion,
                                onValueChange = { newClubRegion = it },
                                label = { Text("City / Region") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("hindi" to "हिन्दी", "odia" to "ଓଡ଼ିଆ", "english" to "English").forEach { (c, lbl) ->
                                    FilterChip(
                                        selected = newClubLang == c,
                                        onClick = { newClubLang = c },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (newClubName.isBlank()) return@Button
                                    GharanaClubManager.createClub(context, newClubName, newClubRegion, newClubLang, "")
                                    newClubName = ""
                                    newClubRegion = ""
                                    showCreateClub = false
                                    Toast.makeText(context, "🏮 New Sabha created!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Create Sabha")
                            }
                        }
                    }
                }

                activeClub?.let { club ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${club.emoji} ${club.name}", style = MaterialTheme.typography.titleMedium, color = AntiqueGold)
                                    Text("${club.region} • ${club.memberCount} poets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = { GharanaClubManager.toggleJoin(context, club.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (club.isJoined) EmeraldSage else VelvetRose
                                    )
                                ) {
                                    Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(if (club.isJoined) "Joined ✓" else "Join", fontSize = 12.sp)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AntiqueGold.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "📅 Weekly Anthology Prompt: ${club.weeklyPrompt}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            OutlinedTextField(
                                value = postText,
                                onValueChange = { postText = it },
                                label = { Text("Contribute a couplet to ${club.name}") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (postText.isBlank()) return@Button
                                    GharanaClubManager.postToClub(
                                        context = context,
                                        clubId = club.id,
                                        authorName = "You",
                                        lines = postText,
                                        language = club.primaryLanguage
                                    )
                                    postText = ""
                                    Toast.makeText(context, "✨ Verse added to ${club.name}!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Publish to Sabha Anthology")
                            }
                        }
                    }

                    Text("Club Anthology (${club.posts.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    club.posts.forEach { post ->
                        val fontFam = remember(post.language) { resolveScriptFontFamily(post.language, "serif") }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = post.lines,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFam, fontWeight = FontWeight.Medium)
                                )
                                HorizontalDivider(color = AntiqueGold.copy(alpha = 0.2f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("— ${post.authorName}", style = MaterialTheme.typography.labelMedium, color = AntiqueGold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { audioReciter.speak(post.lines, post.language) }) {
                                            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                        OutlinedButton(onClick = { GharanaClubManager.likeClubPost(context, club.id, post.id) }) {
                                            Icon(Icons.Default.Favorite, contentDescription = null, tint = VelvetRose, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("${post.likes}", fontSize = 12.sp)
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
}
