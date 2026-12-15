package com.example.ui.components

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.sync.AutoFeaturesSyncManager
import com.example.tile.KavyaQuickTileService
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.util.SocialShareHelper
import kotlinx.coroutines.launch

/**
 * Companion dialog for the Android Quick Settings Tile ("Kavya Sher"),
 * Wear OS Glanceable Watch Card preview, and unified Auto-Update Feature Sync hub.
 */
@Composable
fun QuickTileCompanionDialog(
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val syncStatus by AutoFeaturesSyncManager.status.collectAsState()
    var verseSnapshot by remember(syncStatus) { mutableStateOf(AutoFeaturesSyncManager.getQuickTileVerse(context)) }
    var isSyncing by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("quick_tile_companion_dialog"),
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
                            text = "⌚ Quick Tile & Watch Companion",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Auto-synced Quick Settings Tile & glanceable watch verse",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Companion")
                    }
                }

                // Circular Wear OS Tile Preview
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF0B0A16),
                        border = BorderStroke(3.dp, AntiqueGold.copy(alpha = 0.75f)),
                        modifier = Modifier.size(205.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Watch,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "WEAR TILE",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = verseSnapshot.lines,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 4
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "— ${verseSnapshot.author}",
                                fontSize = 10.sp,
                                color = AntiqueGold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { audioReciter.speak(verseSnapshot.lines, verseSnapshot.language) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Listen")
                    }
                    OutlinedButton(
                        onClick = {
                            SocialShareHelper.copyPoem(
                                context,
                                verseSnapshot.lines,
                                verseSnapshot.author
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Copy Sher")
                    }
                }

                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val sbm = context.getSystemService(StatusBarManager::class.java)
                            sbm?.requestAddTileService(
                                ComponentName(context, KavyaQuickTileService::class.java),
                                context.getString(R.string.qs_tile_label),
                                Icon.createWithResource(context, R.drawable.ic_launcher_foreground),
                                context.mainExecutor
                            ) { result ->
                                val msg = if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                                    result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                                ) {
                                    "Quick Settings Tile 'Kavya Sher' is active!"
                                } else {
                                    "You can add 'Kavya Sher' anytime from Quick Settings edit!"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            KavyaQuickTileService.requestTileUpdate(context)
                            Toast.makeText(
                                context,
                                "Swipe down Quick Settings → Edit → drag 'Kavya Sher' tile into your panel!",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MysticTeal),
                    modifier = Modifier.fillMaxWidth().testTag("pin_quick_settings_tile_btn")
                ) {
                    Icon(Icons.Default.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Add Android Quick Settings Tile")
                }

                // Auto-Update Control Card for all 10 Features
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, EmeraldSage.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Update All 10 Features",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Syncs Quick Tile, Utsav drops, Khat unlocks, Yaad deck & Gharana prompts hourly & every morning",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = syncStatus.autoUpdateAllEnabled,
                                onCheckedChange = { AutoFeaturesSyncManager.setAutoUpdateEnabled(context, it) }
                            )
                        }
                        Text(
                            text = "Last synced: ${syncStatus.formattedLastSynced} • ${syncStatus.lastSummary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSage
                        )
                        OutlinedButton(
                            onClick = {
                                if (!isSyncing) {
                                    isSyncing = true
                                    scope.launch {
                                        AutoFeaturesSyncManager.syncAll(context, force = true)
                                        verseSnapshot = AutoFeaturesSyncManager.getQuickTileVerse(context)
                                        isSyncing = false
                                        Toast.makeText(context, "✨ All companion features auto-synced!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                if (isSyncing) Icons.Default.Sync else Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (isSyncing) "Syncing all modules…" else "Sync All Features Now")
                        }
                    }
                }
            }
        }
    }
}
