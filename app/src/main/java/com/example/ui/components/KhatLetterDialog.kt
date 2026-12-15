package com.example.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.KhatLetter
import com.example.data.local.KhatLetterManager
import com.example.data.local.KhatSealStyle
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KhatLetterDialog(
    initialShayari: Shayari? = null,
    initialFocusedKhatId: String? = null,
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val letters by KhatLetterManager.letters.collectAsState()
    var activeTab by remember { mutableIntStateOf(0) }
    var focusedKhatId by remember(initialFocusedKhatId) { mutableStateOf(initialFocusedKhatId) }

    // Compose fields
    var recipient by remember { mutableStateOf("") }
    var sender by remember { mutableStateOf("Sukhanwar") }
    var occasion by remember { mutableStateOf("Birthday & Warm Wishes") }
    var couplet by remember(initialShayari) { mutableStateOf(initialShayari?.lines ?: "") }
    var selectedLang by remember(initialShayari) { mutableStateOf(initialShayari?.language ?: "hindi") }
    var selectedSeal by remember { mutableStateOf(KhatSealStyle.CRIMSON_WAX) }
    var unlockOffsetDays by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("khat_letter_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "✉️ Poetic Letters (ख़त / ଚିଠି)",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Wax-sealed & time-locked verses • Auto-unlocks on schedule",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Poetic Letters")
                    }
                }

                TabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Inbox & Vault (${letters.size})") },
                        modifier = Modifier.testTag("khat_tab_inbox")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Seal New Khat") },
                        modifier = Modifier.testTag("khat_tab_compose")
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (activeTab == 0) {
                        if (letters.isEmpty()) {
                            Text(
                                text = "No poetic letters yet. Tap 'Seal New Khat' to craft a wax-sealed gift!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        } else {
                            letters.forEach { khat ->
                                KhatEnvelopeCard(
                                    khat = khat,
                                    isInitiallyExpanded = khat.id == focusedKhatId,
                                    onOpenSeal = {
                                        KhatLetterManager.markKhatOpened(context, khat.id)
                                        focusedKhatId = khat.id
                                    },
                                    onRecite = { audioReciter.speak(khat.coupletLines, khat.language) },
                                    onShareLink = {
                                        val link = KhatLetterManager.encodeKhatDeepLink(khat)
                                        val shareText = "✉️ A wax-sealed Kavya Khat for ${khat.recipientName} (${khat.occasion}):\nOpen in Kavya Setu:\n$link"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Poetic Khat for ${khat.recipientName}")
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Send Poetic Khat"))
                                    },
                                    onDelete = { KhatLetterManager.deleteKhat(context, khat.id) }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { recipient = it },
                            label = { Text("Recipient Name") },
                            placeholder = { Text("e.g., Ananya, Maa, Kabir") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("khat_recipient_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = sender,
                                onValueChange = { sender = it },
                                label = { Text("Your Signature") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = occasion,
                                onValueChange = { occasion = it },
                                label = { Text("Occasion") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = couplet,
                            onValueChange = { couplet = it },
                            label = { Text("Poetic Verse (EN / HI / OR)") },
                            placeholder = { Text("Write a timeless couplet or greeting…") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("khat_couplet_input")
                        )

                        Text(
                            text = "Script & Language",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("hindi" to "हिन्दी", "odia" to "ଓଡ଼ିଆ", "english" to "English").forEach { (code, label) ->
                                FilterChip(
                                    selected = selectedLang == code,
                                    onClick = { selectedLang = code },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Text(
                            text = "Wax Seal (Mohar)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KhatSealStyle.entries.forEach { seal ->
                                FilterChip(
                                    selected = selectedSeal == seal,
                                    onClick = { selectedSeal = seal },
                                    label = { Text("${seal.emoji} ${seal.title}") }
                                )
                            }
                        }

                        Text(
                            text = "Time-Lock Unlock Schedule",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                0 to "Unlock Now",
                                1 to "Tomorrow 8 AM",
                                3 to "In 3 Days",
                                7 to "In 7 Days"
                            ).forEach { (days, label) ->
                                FilterChip(
                                    selected = unlockOffsetDays == days,
                                    onClick = { unlockOffsetDays = days },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (couplet.isBlank()) {
                                    Toast.makeText(context, "Please write a verse for your Khat", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val unlockAt = if (unlockOffsetDays <= 0) {
                                    System.currentTimeMillis()
                                } else {
                                    Calendar.getInstance().apply {
                                        add(Calendar.DAY_OF_YEAR, unlockOffsetDays)
                                        set(Calendar.HOUR_OF_DAY, 8)
                                        set(Calendar.MINUTE, 0)
                                    }.timeInMillis
                                }
                                val created = KhatLetterManager.createKhat(
                                    context = context,
                                    recipientName = recipient,
                                    senderName = sender,
                                    occasion = occasion,
                                    coupletLines = couplet,
                                    language = selectedLang,
                                    sealStyle = selectedSeal,
                                    unlockAtMillis = unlockAt
                                )
                                focusedKhatId = created.id
                                activeTab = 0
                                Toast.makeText(context, "✉️ Wax-sealed Khat saved!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VelvetRose),
                            modifier = Modifier.fillMaxWidth().testTag("khat_seal_submit_btn")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Seal & Save Poetic Khat")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KhatEnvelopeCard(
    khat: KhatLetter,
    isInitiallyExpanded: Boolean,
    onOpenSeal: () -> Unit,
    onRecite: () -> Unit,
    onShareLink: () -> Unit,
    onDelete: () -> Unit
) {
    val unlocked = khat.isUnlocked()
    var revealed by remember(khat.id, khat.isOpened, isInitiallyExpanded) {
        mutableStateOf(unlocked && (khat.isOpened || isInitiallyExpanded))
    }
    val sealScale by animateFloatAsState(
        targetValue = if (revealed) 0.85f else 1.04f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "waxSealScale"
    )
    val sealColor = Color(khat.sealStyle.hexColor)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.2.dp, sealColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "To: ${khat.recipientName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${khat.occasion} • From ${khat.senderName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .scale(sealScale)
                        .background(sealColor.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(khat.sealStyle.emoji, fontSize = 19.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (unlocked) EmeraldSage.copy(alpha = 0.14f) else AntiqueGold.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (unlocked) EmeraldSage else AntiqueGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (unlocked) "Unlocked • ${khat.formattedUnlockDate()}" else "${khat.remainingTimeLabel()} (${khat.formattedUnlockDate()})",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (unlocked) EmeraldSage else AntiqueGold
                    )
                }
            }

            AnimatedVisibility(visible = revealed && unlocked) {
                val fontFamily = remember(khat.coupletLines, khat.language) {
                    resolveScriptFontFamily(khat.language, "serif")
                }
                val lhMult = remember(khat.language) {
                    resolveScriptLineHeightMultiplier(khat.language, 1.55f)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1A1426),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.verticalGradient(listOf(Color(0xFF281936), Color(0xFF151022))))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = khat.coupletLines,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = fontFamily,
                                lineHeight = (18f * lhMult).sp,
                                textAlign = TextAlign.Center
                            ),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = AntiqueGold.copy(alpha = 0.25f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "— Sealed with love by ${khat.senderName}",
                            style = MaterialTheme.typography.labelMedium.copy(fontStyle = FontStyle.Italic),
                            color = AntiqueGold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (unlocked && !revealed) {
                    Button(
                        onClick = {
                            revealed = true
                            onOpenSeal()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = sealColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.MarkEmailRead, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Break Wax Seal")
                    }
                } else if (revealed && unlocked) {
                    OutlinedButton(onClick = onRecite, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Recite")
                    }
                }
                OutlinedButton(onClick = onShareLink) {
                    Icon(Icons.Default.Share, contentDescription = "Share Khat Link", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Send Link")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete Khat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
