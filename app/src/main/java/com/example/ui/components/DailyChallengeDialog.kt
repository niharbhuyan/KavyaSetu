package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.PoeticChallengeManager
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTealSoft
import com.example.ui.theme.VelvetRose
import com.example.util.RhymeCoachEngine

@Composable
fun DailyChallengeDialog(
    poetDisplayName: String,
    poetPenName: String,
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val challengeState by PoeticChallengeManager.state.collectAsState()
    val prompt = challengeState.currentPrompt
    var entryDraft by remember { mutableStateOf("") }

    val draftLines = remember(entryDraft) { entryDraft.trim().split("\n") }
    val liveCheck = remember(entryDraft) {
        RhymeCoachEngine.analyzeCouple(
            draftLines.getOrNull(0).orEmpty(),
            draftLines.getOrNull(1).orEmpty()
        )
    }
    val hasTargetRadif = remember(entryDraft, prompt.targetRadif) {
        entryDraft.contains(prompt.targetRadif, ignoreCase = true)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 18.dp)
                .testTag("daily_challenge_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp,
            border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.5f))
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
                                color = AntiqueGold.copy(alpha = 0.16f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AntiqueGold)
                                }
                            }
                            Column {
                                Text(
                                    text = "Daily Poetic Challenge",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = VelvetRose, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "${PoeticChallengeManager.hoursUntilReset()}h left • Radif '${prompt.targetRadif}'",
                                        fontSize = 11.sp,
                                        color = VelvetRose,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close Challenge", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Today's Prompt Card
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AntiqueGold.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "${prompt.emoji} ${prompt.title}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AntiqueGold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = prompt.themeDescription,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "Target Radif: ${prompt.targetRadif} • Meter Check: ${liveCheck.meterBalanceScore}%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasTargetRadif) EmeraldSage else MysticTealSoft,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Submission Input
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = entryDraft,
                            onValueChange = { entryDraft = it },
                            label = { Text("Enter Your 2-Line Couplet Entry") },
                            placeholder = { Text("Line 1...\nLine 2 ending with '${prompt.targetRadif}'") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("daily_challenge_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AntiqueGold,
                                focusedLabelColor = AntiqueGold
                            )
                        )
                        Button(
                            onClick = {
                                if (entryDraft.isBlank()) {
                                    Toast.makeText(context, "Write your couplet before submitting", Toast.LENGTH_SHORT).show()
                                } else {
                                    PoeticChallengeManager.submitCouplet(
                                        context = context,
                                        poetName = poetDisplayName,
                                        penName = poetPenName,
                                        couplet = entryDraft
                                    )
                                    entryDraft = ""
                                    Toast.makeText(context, "Couplet entered in today's Mehfil Leaderboard!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("daily_challenge_submit_btn")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, tint = DeepMidnight, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Submit to Ranked Leaderboard", color = DeepMidnight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                item {
                    Text(
                        text = "🏆 Ranked Shayar Leaderboard (${challengeState.leaderboard.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = AntiqueGold
                    )
                }

                itemsIndexed(challengeState.leaderboard, key = { _, item -> item.id }) { index, entry ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
                        border = BorderStroke(
                            0.9.dp,
                            if (index == 0) AntiqueGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = when (index) {
                                            0 -> "🥇 #1"
                                            1 -> "🥈 #2"
                                            2 -> "🥉 #3"
                                            else -> "#${index + 1}"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = AntiqueGold
                                    )
                                    Text(
                                        text = "${entry.poetName} '${entry.penName}'",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MysticTealSoft.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = entry.badge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MysticTealSoft,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = entry.couplet,
                                fontSize = 13.sp,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { audioReciter.speak(entry.couplet, prompt.targetLanguage) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = "Recite entry", tint = AntiqueGold, modifier = Modifier.size(16.dp))
                                }

                                Surface(
                                    onClick = { PoeticChallengeManager.toggleUpvote(context, entry.id) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (entry.isUpvotedByMe) VelvetRose.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (entry.isUpvotedByMe) VelvetRose else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier.testTag("challenge_upvote_${entry.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (entry.isUpvotedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "Upvote couplet",
                                            tint = if (entry.isUpvotedByMe) VelvetRose else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${entry.upvotes} Wah!",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (entry.isUpvotedByMe) VelvetRose else MaterialTheme.colorScheme.onSurface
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
}
