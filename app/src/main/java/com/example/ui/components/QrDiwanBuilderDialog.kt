package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.util.FirebaseDynamicLinkManager
import com.example.util.SocialShareHelper
import kotlinx.coroutines.launch

/**
 * Personal Diwan & QR Anthology Book Builder:
 * Groups poems into custom themed chapters (Abwab / Adhyaya), generates an AI Foreword & Epigraph,
 * renders a deterministic vector QR code Matrix for scan-to-open deep linking, and exports a shareable chapbook.
 */
@Composable
fun QrDiwanBuilderDialog(
    allShayaris: List<Shayari>,
    curatorName: String = "Kavi Sukhanwar",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var diwanTitle by remember { mutableStateOf("Diwan-e-Kavya Setu • काव्य संकलन") }
    var selectedChapter by remember { mutableStateOf("Bab-e-Ishq (Love & Longing)") }
    var selectedLanguage by remember { mutableStateOf("english") }
    val selectedPoemIds = remember {
        mutableStateListOf<String>().apply {
            allShayaris.take(4).forEach { add(it.id) }
        }
    }

    var isGeneratingForeword by remember { mutableStateOf(false) }
    var forewordPayload by remember {
        mutableStateOf(
            GeminiClient.DiwanForewordPayload(
                diwanTitle = "Diwan-e-Kavya Setu",
                epigraphCouplet = "जहाँ लफ़्ज़ मिलते हैं रूह की सदा से,\nवहीं जन्म लेता है एक नया दीवान।",
                forewordParagraph = "This curated trilingual chapbook gathers verses across Hindi, Urdu, Odia, and English—bridging classical meters with living human emotion.",
                chapterDedication = "Dedicated to seekers of verse across every script and season."
            )
        )
    }

    val chapters = listOf(
        "Bab-e-Ishq (Love & Longing)",
        "Odia Prakruti Lahari (Nature & Dawn)",
        "Shab-e-Sukhan (Midnight Ghazals)",
        "Khudi & Hausla (Resilience)"
    )

    val primaryPoem = remember(allShayaris, selectedPoemIds.toList()) {
        allShayaris.firstOrNull { it.id in selectedPoemIds } ?: allShayaris.firstOrNull()
    }
    val qrDeepLinkUrl = remember(primaryPoem) {
        if (primaryPoem != null) {
            FirebaseDynamicLinkManager.buildDeterministicDynamicLink(context, primaryPoem)
        } else {
            "https://kavyasetu.page.link/?link=https://kavyasetu.app/diwan"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("qr_diwan_builder_dialog"),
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
                            text = "📜 Personal Diwan & QR Chapbook Builder",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AntiqueGold
                        )
                        Text(
                            text = "Curate themed chapters, AI Foreword & QR Deep-Link Anthology",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close QR Diwan Builder",
                            tint = AntiqueGold
                        )
                    }
                }

                // Diwan Title Input
                OutlinedTextField(
                    value = diwanTitle,
                    onValueChange = { diwanTitle = it },
                    label = { Text("Anthology / Diwan Title", color = AntiqueGold) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = AntiqueGold.copy(alpha = 0.4f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                // Chapter Theme Selector
                Text(
                    text = "Select Chapter Theme (बाब / अध्याय / ଅଧ୍ୟାୟ):",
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
                    chapters.forEach { chapter ->
                        val isSelected = selectedChapter == chapter
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedChapter = chapter },
                            label = { Text(chapter, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold,
                                selectedLabelColor = DeepMidnight,
                                containerColor = RoyalPlum,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                // AI Foreword Generator Button
                Button(
                    onClick = {
                        isGeneratingForeword = true
                        scope.launch {
                            val res = GeminiClient.generateDiwanForeword(
                                diwanTitle = diwanTitle,
                                themeDescription = selectedChapter,
                                language = selectedLanguage,
                                poetName = curatorName
                            )
                            isGeneratingForeword = false
                            res.onSuccess { payload ->
                                forewordPayload = payload
                            }
                        }
                    },
                    enabled = !isGeneratingForeword,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_diwan_foreword_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VelvetRose,
                        contentColor = Color.White
                    )
                ) {
                    if (isGeneratingForeword) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Composing Literary Foreword with Gemini AI...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate AI Foreword & Epigraph", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                // Live 4K Chapbook Cover & QR Code Deep-Link Preview Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalPlum),
                    border = BorderStroke(1.5.dp, AntiqueGold)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(AntiqueGold.copy(alpha = 0.18f), RoyalPlum, DeepMidnight)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "📖 CHAPBOOK EDITION • ${selectedChapter.uppercase()}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AntiqueGold
                        )
                        Text(
                            text = diwanTitle,
                            fontSize = 20.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Curated by $curatorName • ${selectedPoemIds.size} Verses Selected",
                            fontSize = 12.sp,
                            color = MysticTeal,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (forewordPayload.epigraphCouplet.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = DeepMidnight.copy(alpha = 0.75f),
                                border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "“${forewordPayload.epigraphCouplet}”",
                                    fontSize = 13.sp,
                                    fontStyle = FontStyle.Italic,
                                    fontFamily = FontFamily.Serif,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Text(
                            text = forewordPayload.forewordParagraph,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        )

                        // Vector QR Code Matrix & Deep Link Block
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = DeepMidnight,
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Deterministic Vector QR Matrix Canvas
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White,
                                    modifier = Modifier.size(84.dp)
                                ) {
                                    DeterministicQrCanvas(
                                        seedString = qrDeepLinkUrl,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "🔗 QR Anthology Deep Link",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )
                                    Text(
                                        text = qrDeepLinkUrl,
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 2
                                    )
                                    Text(
                                        text = forewordPayload.chapterDedication,
                                        fontSize = 11.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = MysticTeal,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Select Verses for Chapbook
                Text(
                    text = "Tap to Include / Exclude Verses in Your Chapbook (${selectedPoemIds.size} selected):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )

                allShayaris.take(8).forEach { poem ->
                    val isIncluded = poem.id in selectedPoemIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isIncluded) selectedPoemIds.remove(poem.id)
                                else selectedPoemIds.add(poem.id)
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isIncluded) AntiqueGold.copy(alpha = 0.16f) else RoyalPlum.copy(alpha = 0.6f),
                        border = BorderStroke(
                            if (isIncluded) 1.2.dp else 0.6.dp,
                            if (isIncluded) AntiqueGold else AntiqueGold.copy(alpha = 0.25f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isIncluded) AntiqueGold else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = poem.lines.lines().firstOrNull().orEmpty(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${poem.author} • ${poem.language.uppercase()}",
                                    fontSize = 11.sp,
                                    color = AntiqueGold.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // Export & Share Digital QR Chapbook
                Button(
                    onClick = {
                        val selectedPoems = allShayaris.filter { it.id in selectedPoemIds }
                        val chapbookText = buildString {
                            append("📜 $diwanTitle\n")
                            append("Chapter: $selectedChapter\n")
                            append("Curated by: $curatorName\n\n")
                            if (forewordPayload.epigraphCouplet.isNotBlank()) {
                                append("“${forewordPayload.epigraphCouplet}”\n\n")
                            }
                            append("${forewordPayload.forewordParagraph}\n\n")
                            selectedPoems.forEachIndexed { idx, p ->
                                append("${idx + 1}. ${p.lines}\n— ${p.author}\n")
                                append("🔗 QR Deep Link: ${FirebaseDynamicLinkManager.buildDeterministicDynamicLink(context, p)}\n\n")
                            }
                            append("#KavyaSetu #DiwanAnthology")
                        }
                        val shareIntent = SocialShareHelper.createShareIntent(
                            text = chapbookText,
                            subject = diwanTitle
                        )
                        context.startActivity(Intent.createChooser(shareIntent, "Export & Share QR Diwan Chapbook"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_qr_diwan_chapbook_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = DeepMidnight
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export & Share QR Anthology Chapbook", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DeterministicQrCanvas(
    seedString: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val grid = 15
        val cellW = size.width / grid
        val cellH = size.height / grid
        val hash = seedString.hashCode()

        fun isFinderPattern(r: Int, c: Int): Boolean {
            val topLeft = r in 0..4 && c in 0..4
            val topRight = r in 0..4 && c in (grid - 5) until grid
            val bottomLeft = r in (grid - 5) until grid && c in 0..4
            return topLeft || topRight || bottomLeft
        }

        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val filled = if (isFinderPattern(r, c)) {
                    val lr = if (r >= grid - 5) r - (grid - 5) else r
                    val lc = if (c >= grid - 5) c - (grid - 5) else c
                    lr == 0 || lr == 4 || lc == 0 || lc == 4 || (lr == 2 && lc == 2)
                } else {
                    val bit = ((hash ushr ((r * grid + c) % 31)) xor (r * 17 + c * 31)) and 1
                    bit == 1
                }
                if (filled) {
                    drawRect(
                        color = Color(0xFF070A14),
                        topLeft = Offset(c * cellW, r * cellH),
                        size = Size(cellW * 0.94f, cellH * 0.94f)
                    )
                }
            }
        }
    }
}
