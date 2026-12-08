package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.VelvetRose
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class NetworkTransportType(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Mobile Data"),
    ETHERNET("Ethernet"),
    OFFLINE("Offline")
}

enum class SyncTaskKind(val label: String) {
    LIKE("Like"),
    BOOKMARK("Bookmark"),
    DOWNLOAD("Vault Download"),
    VAULT_SYNC("Cloud Vault")
}

data class OfflineSyncTask(
    val id: String = UUID.randomUUID().toString(),
    val targetId: String,
    val label: String,
    val kind: SyncTaskKind,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ConnectivityDashboardState(
    val isSystemOnline: Boolean = true,
    val isOfflineSimulated: Boolean = false,
    val transportType: NetworkTransportType = NetworkTransportType.WIFI,
    val pendingQueue: List<OfflineSyncTask> = emptyList(),
    val isSyncing: Boolean = false,
    val syncProgress: Float = 0f,
    val syncStatusText: String? = null,
    val justReconnected: Boolean = false,
    val lastSyncedAtMillis: Long? = null
) {
    val isEffectivelyOnline: Boolean
        get() = isSystemOnline && !isOfflineSimulated

    val queuedCount: Int
        get() = pendingQueue.size
}

/**
 * Real-time connectivity status banner and interactive offline sync queue indicator
 * rendered across the Kavya Setu dashboard beneath the top app bar.
 */
@Composable
fun ConnectivityStatusBanner(
    state: ConnectivityDashboardState,
    downloadedVaultCount: Int,
    onSyncNow: () -> Unit,
    onOpenVault: () -> Unit,
    onToggleOfflineSimulation: () -> Unit,
    onRemoveSyncTask: (String) -> Unit,
    onClearSyncQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var queueExpanded by remember { mutableStateOf(false) }

    val isOnline = state.isEffectivelyOnline
    val isSyncing = state.isSyncing
    val queuedCount = state.queuedCount

    val accentColor by animateColorAsState(
        targetValue = when {
            !isOnline -> VelvetRose
            isSyncing -> MysticTeal
            queuedCount > 0 -> SaffronAmber
            state.justReconnected -> EmeraldSage
            else -> EmeraldSage
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "connectivity_accent_color"
    )

    val containerBg by animateColorAsState(
        targetValue = when {
            !isOnline -> VelvetRose.copy(alpha = 0.13f)
            isSyncing -> MysticTeal.copy(alpha = 0.13f)
            queuedCount > 0 -> SaffronAmber.copy(alpha = 0.12f)
            state.justReconnected -> EmeraldSage.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "connectivity_bg_color"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "connectivity_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beacon_pulse_scale"
    )
    val syncRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_icon_rotation"
    )

    val statusIcon: ImageVector = when {
        !isOnline -> Icons.Rounded.WifiOff
        isSyncing -> Icons.Rounded.CloudSync
        queuedCount > 0 -> Icons.Rounded.CloudQueue
        state.transportType == NetworkTransportType.CELLULAR -> Icons.Rounded.SignalCellularAlt
        else -> Icons.Rounded.Wifi
    }

    val primaryHeadline = when {
        !isOnline && state.isOfflineSimulated -> "Offline Mode (Simulated)"
        !isOnline -> "No Internet Connection"
        isSyncing -> state.syncStatusText ?: "Syncing Offline Queue..."
        state.justReconnected -> "Back Online • ${state.transportType.label}"
        queuedCount > 0 -> "Online (${state.transportType.label}) • Queue Ready"
        else -> "Live • ${state.transportType.label}"
    }

    val secondarySubline = when {
        !isOnline && queuedCount > 0 -> "$queuedCount pending change${if (queuedCount == 1) "" else "s"} will sync automatically"
        !isOnline -> "$downloadedVaultCount cached verse${if (downloadedVaultCount == 1) "" else "s"} ready offline"
        isSyncing -> "${(state.syncProgress * 100).toInt().coerceIn(0, 100)}% synchronized with cloud"
        queuedCount > 0 -> "$queuedCount item${if (queuedCount == 1) "" else "s"} waiting in offline sync queue"
        state.lastSyncedAtMillis != null -> "Synced ${formatShortSyncTime(state.lastSyncedAtMillis)} • $downloadedVaultCount in vault"
        else -> "Cloud sync active • $downloadedVaultCount in offline vault"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("connectivity_status_banner"),
        shape = RoundedCornerShape(16.dp),
        color = containerBg,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    accentColor.copy(alpha = 0.55f),
                    accentColor.copy(alpha = 0.18f),
                    AntiqueGold.copy(alpha = 0.30f)
                )
            )
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = { queueExpanded = !queueExpanded })
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Beacon + Transport Icon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .scale(if (!isOnline || isSyncing || queuedCount > 0) pulseScale else 1f)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.18f))
                    )
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = primaryHeadline,
                        tint = accentColor,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(if (isSyncing) syncRotation else 0f)
                    )
                }

                // Connectivity headline & subtle telemetry
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = primaryHeadline,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = secondarySubline,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 10.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Offline Sync Queue Indicator Pill
                Surface(
                    onClick = {
                        if (isOnline && queuedCount > 0 && !isSyncing) {
                            onSyncNow()
                        } else if (!isOnline && state.isOfflineSimulated) {
                            onToggleOfflineSimulation()
                        } else {
                            queueExpanded = !queueExpanded
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.50f)),
                    modifier = Modifier.testTag("offline_sync_queue_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isSyncing -> Icons.Rounded.Sync
                                !isOnline && state.isOfflineSimulated -> Icons.Rounded.Wifi
                                queuedCount > 0 -> Icons.Rounded.CloudSync
                                else -> Icons.Rounded.CloudDone
                            },
                            contentDescription = "Offline Sync Queue Status",
                            tint = accentColor,
                            modifier = Modifier
                                .size(13.dp)
                                .rotate(if (isSyncing) syncRotation else 0f)
                        )
                        Text(
                            text = when {
                                isSyncing -> "${(state.syncProgress * 100).toInt()}%"
                                !isOnline && state.isOfflineSimulated -> "Go Online"
                                queuedCount > 0 && isOnline -> "Sync ($queuedCount)"
                                queuedCount > 0 -> "$queuedCount queued"
                                else -> "Queue 0"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = accentColor,
                            maxLines = 1
                        )
                    }
                }

                Icon(
                    imageVector = if (queueExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (queueExpanded) "Collapse sync queue" else "Expand sync queue",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Live animated progress bar while syncing
            AnimatedVisibility(
                visible = isSyncing,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                LinearProgressIndicator(
                    progress = { state.syncProgress.coerceIn(0.06f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round
                )
            }

            // Expandable Offline Sync Queue Inspector Drawer
            AnimatedVisibility(
                visible = queueExpanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                        .testTag("offline_sync_queue_drawer"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = accentColor.copy(alpha = 0.22f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OFFLINE SYNC QUEUE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (queuedCount > 0) {
                            Text(
                                text = "Clear All",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = VelvetRose,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onClearSyncQueue)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("sync_queue_clear_all")
                            )
                        }
                    }

                    if (state.pendingQueue.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSage,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isOnline) {
                                    "All actions synced. Offline changes queue here automatically."
                                } else {
                                    "No pending mutations yet. Likes, saves & downloads queue safely offline."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        state.pendingQueue.take(4).forEach { task ->
                            SyncQueueTaskRow(
                                task = task,
                                accentColor = accentColor,
                                onRemove = { onRemoveSyncTask(task.id) }
                            )
                        }
                        if (state.pendingQueue.size > 4) {
                            Text(
                                text = "+${state.pendingQueue.size - 4} more queued actions",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }

                    // Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (!isOnline && state.isOfflineSimulated) {
                                    onToggleOfflineSimulation()
                                } else {
                                    onSyncNow()
                                }
                            },
                            enabled = !isSyncing && (isOnline || state.isOfflineSimulated),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("sync_queue_primary_action")
                        ) {
                            Icon(
                                imageVector = if (!isOnline && state.isOfflineSimulated) Icons.Rounded.Wifi else Icons.Rounded.CloudSync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isSyncing -> "Syncing..."
                                    !isOnline && state.isOfflineSimulated -> "Reconnect & Sync"
                                    !isOnline -> "Waiting for Network"
                                    else -> "Sync Now"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                queueExpanded = false
                                onOpenVault()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sync_queue_open_vault")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Vault ($downloadedVaultCount)",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncQueueTaskRow(
    task: OfflineSyncTask,
    accentColor: Color,
    onRemove: () -> Unit
) {
    val taskIcon = when (task.kind) {
        SyncTaskKind.LIKE -> Icons.Rounded.Favorite
        SyncTaskKind.BOOKMARK -> Icons.Rounded.Bookmark
        SyncTaskKind.DOWNLOAD -> Icons.Rounded.CloudDownload
        SyncTaskKind.VAULT_SYNC -> Icons.Rounded.CloudOff
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = taskIcon,
            contentDescription = task.kind.label,
            tint = accentColor,
            modifier = Modifier.size(15.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${task.kind.label} • Queued ${formatShortSyncTime(task.createdAtMillis)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove queued item",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

private fun formatShortSyncTime(timestampMillis: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 15L -> "just now"
        diffSec < 60L -> "${diffSec}s ago"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        else -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestampMillis))
    }
}
