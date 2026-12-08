package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.data.local.OfflineDraftHistoryManager
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.MysticTealSoft
import kotlin.math.roundToInt

/**
 * Conflict-Free Offline Draft Versioning Card:
 * Lets poets snapshot couplet drafts offline, scrub across local revisions via slider,
 * preview word counts & timestamps, and restore any revision without losing work.
 */
@Composable
fun OfflineDraftVersioningCard(
    draftKey: String,
    currentContent: String,
    language: String,
    onRestoreRevision: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val revisionsMap by OfflineDraftHistoryManager.revisionsByDraft.collectAsState()
    val revisions = revisionsMap[draftKey].orEmpty()

    var sliderIndex by remember(revisions.size) {
        mutableFloatStateOf((revisions.size - 1).coerceAtLeast(0).toFloat())
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
        border = BorderStroke(1.dp, MysticTeal.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_draft_versioning_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MysticTealSoft,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Offline Draft Versioning",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${revisions.size} conflict-free local snapshots",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (currentContent.isBlank()) {
                            Toast.makeText(context, "Write couplet lines before saving a snapshot", Toast.LENGTH_SHORT).show()
                        } else {
                            OfflineDraftHistoryManager.recordRevision(
                                context = context,
                                draftKey = draftKey,
                                content = currentContent,
                                language = language,
                                note = "Draft #${revisions.size + 1}"
                            )
                            Toast.makeText(context, "Saved local revision snapshot", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MysticTealSoft.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("save_draft_snapshot_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = null,
                        tint = MysticTealSoft,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Snapshot", fontSize = 11.sp, color = MysticTealSoft, fontWeight = FontWeight.SemiBold)
                }
            }

            AnimatedVisibility(visible = revisions.isNotEmpty()) {
                val safeIdx = sliderIndex.roundToInt().coerceIn(0, (revisions.size - 1).coerceAtLeast(0))
                val selectedRev = revisions.getOrNull(safeIdx)

                Column(modifier = Modifier.padding(top = 10.dp)) {
                    if (revisions.size > 1) {
                        Slider(
                            value = safeIdx.toFloat(),
                            onValueChange = { sliderIndex = it },
                            valueRange = 0f..(revisions.size - 1).toFloat(),
                            steps = (revisions.size - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = MysticTealSoft,
                                activeTrackColor = MysticTealSoft
                            ),
                            modifier = Modifier.testTag("draft_revision_slider")
                        )
                    }

                    if (selectedRev != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "v${safeIdx + 1} • ${selectedRev.formattedTime()}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )
                                    Text(
                                        text = "${selectedRev.wordCount()} words",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = selectedRev.content,
                                    fontSize = 12.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = {
                                            onRestoreRevision(selectedRev.content)
                                            Toast.makeText(context, "Restored draft v${safeIdx + 1}", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                        modifier = Modifier.testTag("restore_draft_revision_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Restore,
                                            contentDescription = null,
                                            tint = DeepMidnight,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Restore v${safeIdx + 1}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepMidnight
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
