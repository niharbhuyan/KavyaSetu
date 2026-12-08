package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Shayari
import com.example.firebase.MehfilRoom
import com.example.ui.MainViewModel
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class LiveReactionParticle(
    val id: Long = Random.nextLong(),
    val label: String,
    val initialX: Float,
    val animProgress: Animatable<Float, *> = Animatable(0f)
)

@Composable
fun LiveMehfilRoomsDialog(
    viewModel: MainViewModel,
    allShayaris: List<Shayari>,
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isSignedIn = viewModel.isSignedInWithGoogle
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val cloudRooms by viewModel.liveMehfilRooms.collectAsStateWithLifecycle()

    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    // Local/Guest salons seamlessly mirror live multi-room Mehfil experience when guest or no cloud rooms exist yet
    val defaultGuestRooms = remember(allShayaris) {
        val v1 = allShayaris.firstOrNull { it.language == "hindi" }?.lines
            ?: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले,\nबहुत निकले मिरे अरमाँ लेकिन फिर भी कम निकले।"
        val p1 = allShayaris.firstOrNull { it.language == "hindi" }?.author ?: "Mirza Ghalib"
        val v2 = allShayaris.firstOrNull { it.language == "odia" }?.lines
            ?: "ନୀରବ ରାତିର ଜ୍ୟୋତ୍ସ୍ନା ଛାଇରେ ମନ ଖୋଜେ ଆଜି ପ୍ରେମର ସୁର,\nଶବ୍ଦ ବିନା ବି ହୃଦୟ ବୁଝେ ସେ ଅକୁହା କଥା କେତେ ମଧୁର।"
        val p2 = allShayaris.firstOrNull { it.language == "odia" }?.author ?: "Kabisurya Salon"

        listOf(
            MehfilRoom(
                id = "guest_shaam_e_ghazal",
                hostUid = viewModel.currentUserId,
                hostName = "Ustaad Faiz",
                title = "Shaam-e-Ghazal • शाम-ए-ग़ज़ल",
                language = "hindi",
                currentVerse = v1,
                currentPoet = p1,
                wahWahCount = 42,
                irshadCount = 19,
                mukarrarCount = 11,
                speakerQueue = listOf("Ustaad Faiz", "Meera K."),
                live = true,
                updatedAtMillis = System.currentTimeMillis()
            ),
            MehfilRoom(
                id = "guest_odia_kabita",
                hostUid = "local_host_odia",
                hostName = "Soumya Das",
                title = "Odia Kabita Sabha • ଓଡିଆ କବିତା",
                language = "odia",
                currentVerse = v2,
                currentPoet = p2,
                wahWahCount = 27,
                irshadCount = 14,
                mukarrarCount = 8,
                speakerQueue = listOf("Soumya Das"),
                live = true,
                updatedAtMillis = System.currentTimeMillis() - 60000
            )
        )
    }

    val guestMutableRooms = remember { mutableStateListOf<MehfilRoom>().apply { addAll(defaultGuestRooms) } }
    val activeRooms = if (isSignedIn && cloudRooms.isNotEmpty()) cloudRooms else guestMutableRooms

    var selectedRoomId by remember(activeRooms.size) {
        mutableStateOf(activeRooms.firstOrNull()?.id ?: "")
    }
    val activeRoom = activeRooms.firstOrNull { it.id == selectedRoomId } ?: activeRooms.firstOrNull()

    var showCreateForm by remember { mutableStateOf(false) }
    var newRoomTitle by remember { mutableStateOf("") }
    var newRoomLang by remember { mutableStateOf("hindi") }
    var newRoomVerse by remember {
        mutableStateOf(allShayaris.firstOrNull()?.lines ?: "सितारों से आगे जहाँ और भी हैं,\nअभी इश्क़ के इम्तिहाँ और भी हैं।")
    }
    var guestVerseIndex by remember { mutableIntStateOf(0) }
    val floatingParticles = remember { mutableStateListOf<LiveReactionParticle>() }

    val infiniteTransition = rememberInfiniteTransition(label = "live_flame")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(animation = tween(550, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "pulse"
    )

    fun spawnFloatingBadge(label: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }
        val p = LiveReactionParticle(label = label, initialX = Random.nextFloat() * 200f - 100f)
        floatingParticles.add(p)
        scope.launch {
            p.animProgress.animateTo(1f, animationSpec = tween(1400, easing = LinearEasing))
            floatingParticles.remove(p)
        }
    }

    fun triggerApplause(field: String, label: String) {
        val room = activeRoom ?: return
        spawnFloatingBadge(label)
        if (field == "mukarrarCount") {
            audioReciter.speak(room.currentVerse, room.language)
        }
        if (isSignedIn && !room.id.startsWith("guest_")) {
            viewModel.sendLiveMehfilApplause(room.id, field)
        } else {
            val idx = guestMutableRooms.indexOfFirst { it.id == room.id }
            if (idx >= 0) {
                val cur = guestMutableRooms[idx]
                guestMutableRooms[idx] = when (field) {
                    "irshadCount" -> cur.copy(irshadCount = cur.irshadCount + 1)
                    "mukarrarCount" -> cur.copy(mukarrarCount = cur.mukarrarCount + 1)
                    else -> cur.copy(wahWahCount = cur.wahWahCount + 1)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { audioReciter.stop() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.94f)
                .clip(RoundedCornerShape(24.dp))
                .testTag("live_mehfil_rooms_dialog"),
            color = DeepMidnight,
            border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.55f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("🕯️", fontSize = 20.sp)
                                Text(
                                    text = "Live Mehfil Rooms • रियल-टाइम महफ़िल",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = AntiqueGold
                                )
                            }
                            Text(
                                text = if (isSignedIn) {
                                    "Connected to Firestore Live Salons (${cloudRooms.size} live)"
                                } else {
                                    "Local Salon Preview • Sign in with Google for Cloud Sync"
                                },
                                fontSize = 11.sp,
                                color = if (isSignedIn) Color(0xFF4ADE80) else Color.LightGray
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { showCreateForm = !showCreateForm },
                                border = BorderStroke(1.dp, AntiqueGold),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("mehfil_host_room_toggle")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Host", color = AntiqueGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_live_mehfil_rooms")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Host New Room Collapsible Card
                    AnimatedVisibility(visible = showCreateForm) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Open a New Mehfil Room", fontWeight = FontWeight.Bold, color = AntiqueGold, fontSize = 13.sp)
                                OutlinedTextField(
                                    value = newRoomTitle,
                                    onValueChange = { newRoomTitle = it },
                                    label = { Text("Room Title (e.g., Monsoon Mushaira)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("mehfil_new_title_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AntiqueGold,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("hindi" to "Hindi", "urdu" to "Urdu", "odia" to "Odia", "english" to "English").forEach { (code, lbl) ->
                                        FilterChip(
                                            selected = newRoomLang == code,
                                            onClick = { newRoomLang = code },
                                            label = { Text(lbl, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AntiqueGold,
                                                selectedLabelColor = DeepMidnight
                                            )
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = newRoomVerse,
                                    onValueChange = { newRoomVerse = it },
                                    label = { Text("Opening Couplet") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AntiqueGold,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )
                                Button(
                                    onClick = {
                                        val title = newRoomTitle.ifBlank { "Evening Mushaira Room" }
                                        val poet = userProfile.penName.ifBlank { userProfile.displayName }
                                        if (isSignedIn) {
                                            viewModel.createLiveMehfilRoom(
                                                title = title,
                                                language = newRoomLang,
                                                initialVerse = newRoomVerse,
                                                initialPoet = poet
                                            ) { ok, msg ->
                                                if (ok) {
                                                    selectedRoomId = msg
                                                    showCreateForm = false
                                                    newRoomTitle = ""
                                                    Toast.makeText(context, "Live Mehfil Room opened in Cloud!", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        } else {
                                            val localId = "guest_${System.currentTimeMillis()}"
                                            guestMutableRooms.add(
                                                0,
                                                MehfilRoom(
                                                    id = localId,
                                                    hostUid = viewModel.currentUserId,
                                                    hostName = poet,
                                                    title = title,
                                                    language = newRoomLang,
                                                    currentVerse = newRoomVerse,
                                                    currentPoet = poet,
                                                    wahWahCount = 1,
                                                    irshadCount = 0,
                                                    mukarrarCount = 0,
                                                    speakerQueue = listOf(poet),
                                                    live = true,
                                                    updatedAtMillis = System.currentTimeMillis()
                                                )
                                            )
                                            selectedRoomId = localId
                                            showCreateForm = false
                                            newRoomTitle = ""
                                            Toast.makeText(context, "Local Preview Mehfil opened!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = DeepMidnight),
                                    modifier = Modifier.fillMaxWidth().testTag("mehfil_create_submit_btn")
                                ) {
                                    Text("Launch Live Salon", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Active Room Switcher Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeRooms.forEach { room ->
                            val isSelected = room.id == activeRoom?.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) AntiqueGold.copy(alpha = 0.2f) else CharcoalElevated,
                                border = BorderStroke(1.dp, if (isSelected) AntiqueGold else Color.Gray.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .clickable { selectedRoomId = room.id }
                                    .testTag("mehfil_room_chip_${room.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF4ADE80))
                                    )
                                    Text(
                                        text = room.title,
                                        color = if (isSelected) AntiqueGold else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (activeRoom != null) {
                        // Main Shama Stage
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF281026), Color(0xFF1A1438), Color(0xFF0E0B1C))
                                        )
                                    )
                                    .padding(16.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Hosted by ${activeRoom.hostName} • ${activeRoom.language.uppercase()}",
                                            fontSize = 11.sp,
                                            color = AntiqueGold,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "🕯️",
                                            fontSize = 20.sp,
                                            modifier = Modifier.scale(pulse)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = activeRoom.currentVerse,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            lineHeight = 28.sp
                                        ),
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "— ${activeRoom.currentPoet}",
                                        fontSize = 12.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = AntiqueGold
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { audioReciter.speak(activeRoom.currentVerse, activeRoom.language) },
                                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = DeepMidnight),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("live_mehfil_recite_btn")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Recite verse", modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Recite", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        val isHost = activeRoom.hostUid == viewModel.currentUserId || activeRoom.id.startsWith("guest_")
                                        if (isHost && allShayaris.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = {
                                                    guestVerseIndex = (guestVerseIndex + 1) % allShayaris.size
                                                    val next = allShayaris[guestVerseIndex]
                                                    if (isSignedIn && !activeRoom.id.startsWith("guest_")) {
                                                        viewModel.advanceLiveMehfilVerse(activeRoom.id, next.lines, next.author, next.language)
                                                    } else {
                                                        val idx = guestMutableRooms.indexOfFirst { it.id == activeRoom.id }
                                                        if (idx >= 0) {
                                                            guestMutableRooms[idx] = guestMutableRooms[idx].copy(
                                                                currentVerse = next.lines,
                                                                currentPoet = next.author,
                                                                language = next.language
                                                            )
                                                        }
                                                    }
                                                },
                                                border = BorderStroke(1.dp, VelvetRose),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("live_mehfil_next_verse_btn")
                                            ) {
                                                Icon(Icons.Default.SkipNext, contentDescription = "Next Couplet", tint = VelvetRose, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Next Couplet", fontSize = 12.sp, color = VelvetRose)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Real-Time Applause Counters
                        Text("Live Audience Daad (داد):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AntiqueGold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CharcoalElevated,
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { triggerApplause("wahWahCount", "वाह-वाह! ✨") }
                                    .testTag("live_mehfil_wah_btn")
                            ) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("👏 Wah-Wah!", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AntiqueGold)
                                    Text("${activeRoom.wahWahCount}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CharcoalElevated,
                                border = BorderStroke(1.dp, VelvetRose.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { triggerApplause("irshadCount", "इरशाद! 🌹") }
                                    .testTag("live_mehfil_irshad_btn")
                            ) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🌹 Irshad!", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = VelvetRose)
                                    Text("${activeRoom.irshadCount}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CharcoalElevated,
                                border = BorderStroke(1.dp, MysticTeal.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { triggerApplause("mukarrarCount", "मुकर्रर! 🕯️") }
                                    .testTag("live_mehfil_mukarrar_btn")
                            ) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🔁 Mukarrar!", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MysticTeal)
                                    Text("${activeRoom.mukarrarCount}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Speaker Queue ("Take Mic")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Speaker Queue (${activeRoom.speakerQueue.size}/25):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AntiqueGold)
                            Button(
                                onClick = {
                                    val speaker = userProfile.penName.ifBlank { userProfile.displayName }.ifBlank { "Sukhanwar" }
                                    if (isSignedIn && !activeRoom.id.startsWith("guest_")) {
                                        viewModel.joinLiveMehfilQueue(activeRoom.id, speaker)
                                    } else {
                                        val idx = guestMutableRooms.indexOfFirst { it.id == activeRoom.id }
                                        if (idx >= 0) {
                                            val cur = guestMutableRooms[idx]
                                            if (!cur.speakerQueue.contains(speaker) && cur.speakerQueue.size < 25) {
                                                guestMutableRooms[idx] = cur.copy(speakerQueue = cur.speakerQueue + speaker)
                                            }
                                        }
                                    }
                                    Toast.makeText(context, "You joined the Mehfil mic queue!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VelvetRose),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("live_mehfil_take_mic_btn")
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Take Mic", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(activeRoom.speakerQueue) { speaker ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CharcoalElevated.copy(alpha = 0.7f),
                                    border = BorderStroke(0.5.dp, AntiqueGold.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = "🎙️ $speaker", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text(text = "In Mushaira Queue", color = AntiqueGold, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Praise Particles
                for (particle in floatingParticles) {
                    val progress = particle.animProgress.value
                    val yOffset = -((progress * 380).dp)
                    val alpha = (1f - progress).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset { IntOffset(x = particle.initialX.dp.roundToPx(), y = yOffset.roundToPx()) }
                            .alpha(alpha)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AntiqueGold.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = particle.label,
                                color = DeepMidnight,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
