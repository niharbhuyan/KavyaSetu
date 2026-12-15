package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.R
import com.example.notification.ShayariFirebaseMessagingService
import com.example.sync.DailyTrendingBatchManager
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.VelvetRose
import com.example.util.AppLocaleManager
import com.example.util.localizedStringResource

@Composable
fun FcmNotificationDialog(
    fcmToken: String?,
    onDismiss: () -> Unit,
    onSendFcmPush: () -> Unit,
    onSendLocalAlarm: () -> Unit,
    onOpenDetailsDirectly: () -> Unit,
    onDeliverFreshBatchAndPush: (() -> Unit)? = null,
    communityUpdatesEnabled: Boolean = true,
    dailyRemindersEnabled: Boolean = true,
    onToggleCommunityUpdates: ((Boolean) -> Unit)? = null,
    onToggleDailyReminders: ((Boolean) -> Unit)? = null,
    onSendCommunityPush: (() -> Unit)? = null,
    onSendDailyReminderPush: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activeLocale by AppLocaleManager.currentLocale.collectAsState()
    val batchState by DailyTrendingBatchManager.batchState.collectAsState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 20.dp)
                .testTag("fcm_control_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = DeepMidnight,
            border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.6f)),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AntiqueGold.copy(alpha = 0.2f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = localizedStringResource(R.string.fcm_dialog_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AntiqueGold
                            )
                            Text(
                                text = localizedStringResource(R.string.fcm_dialog_subtitle),
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Automated Morning Content Update Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localizedStringResource(R.string.morning_batch_auto_update_title),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = localizedStringResource(R.string.morning_batch_auto_update_sub),
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                            Switch(
                                checked = batchState.autoMorningUpdateEnabled,
                                onCheckedChange = { enabled ->
                                    DailyTrendingBatchManager.setAutoMorningUpdateEnabled(context, enabled)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = DeepMidnight,
                                    checkedTrackColor = AntiqueGold
                                ),
                                modifier = Modifier.testTag("fcm_dialog_auto_batch_switch")
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localizedStringResource(R.string.fcm_daily_push_title),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = localizedStringResource(R.string.fcm_daily_push_sub),
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                            Switch(
                                checked = batchState.fcmDailyPushEnabled,
                                onCheckedChange = { enabled ->
                                    DailyTrendingBatchManager.setFcmDailyPushEnabled(context, enabled)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = DeepMidnight,
                                    checkedTrackColor = VelvetRose
                                ),
                                modifier = Modifier.testTag("fcm_dialog_push_switch")
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localizedStringResource(R.string.fcm_daily_reminders_title),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = localizedStringResource(R.string.fcm_daily_reminders_sub),
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                            Switch(
                                checked = dailyRemindersEnabled,
                                onCheckedChange = { enabled ->
                                    onToggleDailyReminders?.invoke(enabled)
                                        ?: ShayariFirebaseMessagingService.setDailyRemindersEnabled(context, enabled)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = DeepMidnight,
                                    checkedTrackColor = AntiqueGold
                                ),
                                modifier = Modifier.testTag("fcm_dialog_reminders_switch")
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localizedStringResource(R.string.fcm_community_updates_title),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = localizedStringResource(R.string.fcm_community_updates_sub),
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                            Switch(
                                checked = communityUpdatesEnabled,
                                onCheckedChange = { enabled ->
                                    onToggleCommunityUpdates?.invoke(enabled)
                                        ?: ShayariFirebaseMessagingService.setCommunityUpdatesEnabled(context, enabled)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = DeepMidnight,
                                    checkedTrackColor = EmeraldSage
                                ),
                                modifier = Modifier.testTag("fcm_dialog_community_switch")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Morning Delivery Time Selector
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = AntiqueGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${localizedStringResource(R.string.fcm_delivery_time_label)} (${batchState.formattedDeliveryTime})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AntiqueGold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple(6, 30, "6:30"),
                        Triple(7, 30, "7:30"),
                        Triple(8, 0, "8:00"),
                        Triple(9, 0, "9:00")
                    ).forEach { (hour, minute, label) ->
                        val selected = batchState.deliveryHour == hour && batchState.deliveryMinute == minute
                        FilterChip(
                            selected = selected,
                            onClick = {
                                DailyTrendingBatchManager.setDeliveryTime(context, hour, minute)
                            },
                            label = { Text("$label AM", fontSize = 11.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.28f),
                                selectedLabelColor = AntiqueGold,
                                labelColor = Color.White.copy(alpha = 0.8f)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = if (selected) AntiqueGold else Color.White.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fcm_time_${hour}_${minute}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Topic Subscription Status (General + Language-Scoped Topic)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSage.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldSage.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSage,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            val localeFont = com.example.ui.theme.resolveScriptFontFamily(activeLocale.code, "sans")
                            Text(
                                text = localizedStringResource(R.string.fcm_topics_label),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = localeFont,
                                color = EmeraldSage
                            )
                            val communityStatus = if (communityUpdatesEnabled) "Subscribed" else "Muted"
                            val reminderStatus = if (dailyRemindersEnabled) "Subscribed" else "Muted"
                            Text(
                                text = "• ${ShayariFirebaseMessagingService.TOPIC_DAILY_SHAYARI} (All Users)\n" +
                                    "• ${activeLocale.fcmTopicName} (${activeLocale.nativeLabel})\n" +
                                    "• ${ShayariFirebaseMessagingService.TOPIC_COMMUNITY_UPDATES} ($communityStatus)\n" +
                                    "• ${ShayariFirebaseMessagingService.TOPIC_DAILY_REMINDERS} ($reminderStatus)\n" +
                                    "• ${localizedStringResource(R.string.backend_nightly_refresh_label)}",
                                fontSize = 11.sp,
                                fontFamily = localeFont,
                                color = Color.White.copy(alpha = 0.78f),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Deep Link Route Info
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Deep Link • ${batchState.lastDeliveryStatus}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AntiqueGold
                            )
                            Text(
                                text = "shayari://detail?id={top_trending_id}",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Device Registration Token Box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1B1528),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VpnKey,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "FCM Device Token",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AntiqueGold
                                )
                            }

                            if (!fcmToken.isNullOrBlank()) {
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("FCM Token", fcmToken))
                                        Toast.makeText(context, "FCM Token copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy Token",
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = if (fcmToken.isNullOrBlank()) "Connecting to Firebase Messaging..." else fcmToken,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.75f),
                            lineHeight = 16.sp,
                            maxLines = 2
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))

                // Deliver Fresh Morning Batch + FCM Push Now
                if (onDeliverFreshBatchAndPush != null) {
                    Button(
                        onClick = {
                            onDeliverFreshBatchAndPush()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueGold,
                            contentColor = DeepMidnight
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fcm_deliver_fresh_batch_push_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            localizedStringResource(R.string.morning_batch_deliver_push),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Trigger Top Trending FCM Push
                Button(
                    onClick = {
                        onSendFcmPush()
                        Toast.makeText(context, "Top Trending FCM Push dispatched!", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VelvetRose),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_fcm_test_push_button")
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(localizedStringResource(R.string.fcm_test_top_trending), fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Secondary Trigger: Local Morning Alarm Notification
                OutlinedButton(
                    onClick = {
                        onSendLocalAlarm()
                        Toast.makeText(context, "Morning Batch Notification sent!", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(localizedStringResource(R.string.fcm_test_local_alarm), color = AntiqueGold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Community Digest Push & Daily Poetry Reminder Push Triggers
                if (onSendCommunityPush != null || onSendDailyReminderPush != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onSendDailyReminderPush != null) {
                            OutlinedButton(
                                onClick = {
                                    onSendDailyReminderPush()
                                    Toast.makeText(context, "Daily Poetry Reminder sent!", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fcm_test_reminder_push_btn")
                            ) {
                                Text(
                                    text = localizedStringResource(R.string.fcm_test_reminder_push),
                                    fontSize = 11.sp,
                                    color = AntiqueGold,
                                    maxLines = 2
                                )
                            }
                        }
                        if (onSendCommunityPush != null) {
                            OutlinedButton(
                                onClick = {
                                    onSendCommunityPush()
                                    Toast.makeText(context, "Community Digest Push sent!", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldSage.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fcm_test_community_push_btn")
                            ) {
                                Text(
                                    text = localizedStringResource(R.string.fcm_test_community_push),
                                    fontSize = 11.sp,
                                    color = EmeraldSage,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Open Top Trending Shayari Directly
                FilledTonalButton(
                    onClick = {
                        onOpenDetailsDirectly()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(localizedStringResource(R.string.fcm_open_top_trending))
                }
            }
        }
    }
}
