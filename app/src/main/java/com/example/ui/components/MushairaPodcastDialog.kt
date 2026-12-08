package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Shayari
import com.example.data.remote.GeminiClient
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.VelvetRose
import com.example.util.SocialShareHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MushairaPodcastDialog(
    allShayaris: List<Shayari>,
    initialShayari: Shayari?,
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val featuredShayaris = remember(allShayaris, initialShayari) {
        val base = allShayaris.take(8)
        if (initialShayari != null && base.none { it.id == initialShayari.id }) {
            listOf(initialShayari) + base
        } else {
            base
        }
    }

    var selectedShayari by remember {
        mutableStateOf(
            initialShayari ?: featuredShayaris.firstOrNull() ?: Shayari(
                id = "podcast_default",
                lines = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले",
                author = "Mirza Ghalib",
                language = "hindi",
                emotion = "ishq"
            )
        )
    }
    var hostLanguage by remember { mutableStateOf("english") }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activeSegmentIndex by remember { mutableIntStateOf(-1) }
    var episode by remember(selectedShayari.id) {
        mutableStateOf(
            GeminiClient.MushairaPodcastEpisode(
                episodeTitle = "Story Behind the Sher: ${selectedShayari.author}",
                adabHostIntro = "Welcome to the Kavya Setu Mushaira Podcast! I'm Aarav, your Adab narrator. Today we step into the poetic world of ${selectedShayari.author}, where longing and philosophy meet in timeless cadence.",
                ustaadCriticCommentary = "And I'm Ustaad Zoya. Listen closely to the imagery in this verse—every pause acts like a breath between unspoken desires and enduring resilience.",
                trilingualSpotlight = "Whether recited in Hindi/Urdu Ghazal tradition, sung as an Odia Chhanda, or read in English lyric, this emotion speaks directly to the universal human heart.",
                closingTarannumCue = "Let the Tanpura drone rise now as we hear ${selectedShayari.author}'s immortal verse in full."
            )
        )
    }

    val hostLangs = listOf(
        "english" to "EN Host",
        "hindi" to "हिन्दी होस्ट",
        "odia" to "ଓଡ଼ିଆ ହୋଷ୍ଟ"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.91f)
                .testTag("mushaira_podcast_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = DeepMidnight,
            border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🎙️ Mushaira Podcast • शेर की दास्तान • ପଦ ପଛର କାହାଣୀ",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AntiqueGold
                        )
                        Text(
                            text = "Dual-Voice AI 'Story Behind the Sher' Audio Episode Generator",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Mushaira Podcast",
                            tint = AntiqueGold
                        )
                    }
                }

                // Poem Selector Row
                Text(
                    text = "Select Featured Couplet for Episode:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    featuredShayaris.forEach { poem ->
                        val isSelected = selectedShayari.id == poem.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedShayari = poem },
                            label = {
                                Text(
                                    text = "${poem.author}: ${poem.lines.lines().firstOrNull()?.take(18).orEmpty()}…",
                                    fontSize = 11.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold,
                                selectedLabelColor = DeepMidnight,
                                containerColor = RoyalPlum,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                // Host Language & AI Regenerate Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        hostLangs.forEach { (code, label) ->
                            val isSelected = hostLanguage == code
                            FilterChip(
                                selected = isSelected,
                                onClick = { hostLanguage = code },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MysticTeal,
                                    selectedLabelColor = Color.White,
                                    containerColor = RoyalPlum,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    Button(
                        onClick = {
                            isGenerating = true
                            errorMessage = null
                            scope.launch {
                                val res = GeminiClient.generateMushairaPodcastEpisode(
                                    shayari = selectedShayari,
                                    hostLanguage = hostLanguage
                                )
                                isGenerating = false
                                res.onSuccess { ep ->
                                    episode = ep
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Episode generation failed."
                                }
                            }
                        },
                        enabled = !isGenerating,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VelvetRose,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI Fresh Script", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = "⚠️ $errorMessage",
                        color = VelvetRose,
                        fontSize = 11.sp
                    )
                }

                // Episode Stage Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                    border = BorderStroke(1.2.dp, AntiqueGold)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(AntiqueGold.copy(alpha = 0.14f), RoyalPlum)
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "🎧 ${episode.episodeTitle}",
                            fontSize = 16.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )

                        // Featured Verse Box
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = DeepMidnight.copy(alpha = 0.85f),
                            border = BorderStroke(0.9.dp, AntiqueGold.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = selectedShayari.lines,
                                    fontSize = 16.sp,
                                    lineHeight = 24.sp,
                                    fontFamily = FontFamily.Serif,
                                    color = Color.White
                                )
                                Text(
                                    text = "— ${selectedShayari.author}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        // Segment 1: Host 1 (Aarav - Adab Narrator)
                        PodcastSegmentCard(
                            speakerBadge = "🎙️ Host 1 • Aarav (Adab Narrator)",
                            text = episode.adabHostIntro,
                            isActive = activeSegmentIndex == 0,
                            accentColor = AntiqueGold,
                            onPlaySegment = {
                                activeSegmentIndex = 0
                                audioReciter.speak(episode.adabHostIntro, hostLanguage)
                            }
                        )

                        // Segment 2: Host 2 (Ustaad Zoya - Literary Critic)
                        PodcastSegmentCard(
                            speakerBadge = "🧐 Host 2 • Ustaad Zoya (Literary Critic)",
                            text = episode.ustaadCriticCommentary,
                            isActive = activeSegmentIndex == 1,
                            accentColor = MysticTeal,
                            onPlaySegment = {
                                activeSegmentIndex = 1
                                audioReciter.speak(episode.ustaadCriticCommentary, hostLanguage)
                            }
                        )

                        // Segment 3: Trilingual Spotlight
                        PodcastSegmentCard(
                            speakerBadge = "🌐 Trilingual Resonance (EN • HI • OR)",
                            text = episode.trilingualSpotlight,
                            isActive = activeSegmentIndex == 2,
                            accentColor = VelvetRose,
                            onPlaySegment = {
                                activeSegmentIndex = 2
                                audioReciter.speak(episode.trilingualSpotlight, hostLanguage)
                            }
                        )

                        // Full Episode Playback & Share Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        activeSegmentIndex = 0
                                        val fullAudioScript = buildString {
                                            append(episode.adabHostIntro).append(". ")
                                            append(episode.ustaadCriticCommentary).append(". ")
                                            append(episode.closingTarannumCue).append(". ")
                                            append(selectedShayari.lines)
                                        }
                                        audioReciter.speak(fullAudioScript, selectedShayari.language)
                                        delay(2500)
                                        activeSegmentIndex = 1
                                        delay(2500)
                                        activeSegmentIndex = 2
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("play_full_podcast_episode_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AntiqueGold,
                                    contentColor = DeepMidnight
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play Full Episode", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    val shareBody = buildString {
                                        append("🎙️ ${episode.episodeTitle}\n\n")
                                        append("“${selectedShayari.lines}”\n— ${selectedShayari.author}\n\n")
                                        append("• Aarav: ${episode.adabHostIntro}\n")
                                        append("• Ustaad Zoya: ${episode.ustaadCriticCommentary}\n\n")
                                        append("#KavyaSetu #MushairaPodcast")
                                    }
                                    val intent = SocialShareHelper.createShareIntent(
                                        text = shareBody,
                                        subject = episode.episodeTitle
                                    )
                                    context.startActivity(android.content.Intent.createChooser(intent, "Share Mushaira Podcast"))
                                },
                                border = BorderStroke(1.dp, AntiqueGold),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share Podcast", tint = AntiqueGold, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PodcastSegmentCard(
    speakerBadge: String,
    text: String,
    isActive: Boolean,
    accentColor: Color,
    onPlaySegment: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) accentColor.copy(alpha = 0.18f) else DeepMidnight.copy(alpha = 0.65f),
        border = BorderStroke(if (isActive) 1.5.dp else 0.7.dp, accentColor)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = speakerBadge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                IconButton(onClick = onPlaySegment, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Play Segment",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = text,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }
}
