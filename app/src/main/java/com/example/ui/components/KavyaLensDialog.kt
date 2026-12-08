package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.GeminiClient
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.launch

enum class KavyaLensPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultMode: String
) {
    MONSOON_DIYA(
        id = "monsoon_diya",
        title = "🌧️ Monsoon Window & Diya",
        subtitle = "Raindrops, brass lamp & twilight longing",
        defaultMode = "SCENE_TO_POETRY"
    ),
    KONARK_CHAKRA(
        id = "konark_chakra",
        title = "☀️ Konark Sun Wheel (Odisha)",
        subtitle = "Sandstone chariot wheel & golden dawn",
        defaultMode = "SCENE_TO_POETRY"
    ),
    MUGHAL_COURTYARD(
        id = "mughal_courtyard",
        title = "🌙 Moonlit Haveli Courtyard",
        subtitle = "Full moon over arches & marble fountain",
        defaultMode = "SCENE_TO_POETRY"
    ),
    MANUSCRIPT_LEAF(
        id = "manuscript_leaf",
        title = "📜 Classical Manuscript Leaf",
        subtitle = "Devanagari & Odia calligraphy folio for OCR",
        defaultMode = "MANUSCRIPT_OCR"
    )
}

object KavyaLensBitmapHelper {
    fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    /**
     * Renders a rich, deterministic artistic bitmap for instant testing of Kavya Lens
     * multimodal vision and manuscript OCR.
     */
    fun renderPresetBitmap(preset: KavyaLensPreset): Bitmap {
        val width = 720
        val height = 440
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (preset) {
            KavyaLensPreset.MONSOON_DIYA -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    intArrayOf(0xFF0A1128.toInt(), 0xFF1C2541.toInt(), 0xFF3A506B.toInt()),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                // Rain streaks
                val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x66A9D6E5
                    strokeWidth = 2.5f
                }
                for (i in 0..40) {
                    val x = (i * 23) % width
                    val y = (i * 37) % (height - 90)
                    canvas.drawLine(x.toFloat(), y.toFloat(), (x - 14).toFloat(), (y + 45).toFloat(), rainPaint)
                }

                // Glowing brass diya flame
                val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.5f, height * 0.72f, 130f,
                        intArrayOf(0xFFFFD166.toInt(), 0x88F77F00.toInt(), 0x00000000),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(width * 0.5f, height * 0.72f, 130f, glowPaint)
            }

            KavyaLensPreset.KONARK_CHAKRA -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(0xFF3D1E08.toInt(), 0xFF8C4A15.toInt(), 0xFFD98A2B.toInt()),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                val wheelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFE082.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 8f
                }
                val cx = width * 0.5f
                val cy = height * 0.5f
                canvas.drawCircle(cx, cy, 135f, wheelPaint)
                canvas.drawCircle(cx, cy, 36f, wheelPaint)
                for (spoke in 0 until 12) {
                    val angle = Math.toRadians((spoke * 30).toDouble())
                    val x2 = cx + (135f * Math.cos(angle)).toFloat()
                    val y2 = cy + (135f * Math.sin(angle)).toFloat()
                    canvas.drawLine(cx, cy, x2, y2, wheelPaint)
                }
            }

            KavyaLensPreset.MUGHAL_COURTYARD -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    intArrayOf(0xFF070A14.toInt(), 0xFF1B1438.toInt(), 0xFF2D1E4A.toInt()),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                // Full moon
                val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFF8E7.toInt()
                }
                canvas.drawCircle(width * 0.75f, height * 0.26f, 46f, moonPaint)

                // Courtyard arch silhouette
                val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFD4AF37.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 5f
                }
                canvas.drawRect(110f, 80f, width - 110f, height - 40f, archPaint)
            }

            KavyaLensPreset.MANUSCRIPT_LEAF -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(0xFF3E2723.toInt(), 0xFF4E342E.toInt(), 0xFF271815.toInt()),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFD4AF37.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                }
                canvas.drawRect(28f, 28f, width - 28f, height - 28f, borderPaint)

                val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFF3E0.toInt()
                    textSize = 28f
                    isFakeBoldText = true
                }
                canvas.drawText("हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले", 64f, 150f, inkPaint)
                canvas.drawText("बहुत निकले मिरे अरमान लेकिन फिर भी कम निकले", 64f, 210f, inkPaint)
                val odiaPaint = Paint(inkPaint).apply {
                    color = 0xFFFFD54F.toInt()
                    textSize = 26f
                }
                canvas.drawText("ମଙ୍ଗଳ ଅଇଲା ଉଷା ବିଶ୍ବ-ବିନୋଦିନୀ", 64f, 295f, odiaPaint)
                canvas.drawText("— मिर्ज़ा ग़ालिब • ଗଙ୍ଗାଧର ମେହେର", 64f, 360f, odiaPaint)
            }
        }
        return bmp
    }
}

@Composable
fun KavyaLensDialog(
    initialLanguage: String = "hindi",
    audioReciter: AudioReciter,
    onPublishLensPoem: (
        lines: String,
        translationEn: String,
        translationHi: String,
        translationOr: String,
        language: String,
        craftNote: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPreset by remember { mutableStateOf(KavyaLensPreset.MONSOON_DIYA) }
    var activeBitmap by remember {
        mutableStateOf(KavyaLensBitmapHelper.renderPresetBitmap(KavyaLensPreset.MONSOON_DIYA))
    }
    var selectedMode by remember { mutableStateOf("SCENE_TO_POETRY") }
    var selectedLanguage by remember { mutableStateOf(initialLanguage.lowercase()) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lensResult by remember { mutableStateOf<GeminiClient.KavyaLensResult?>(null) }

    // Zero-permission Android Photo Picker per Google Play policy
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = KavyaLensBitmapHelper.decodeUriToBitmap(context, uri)
            if (decoded != null) {
                activeBitmap = decoded
                lensResult = null
                Toast.makeText(context, "Photo loaded into Kavya Lens!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Unable to decode selected image.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val modes = listOf(
        "SCENE_TO_POETRY" to "🎨 Scene-to-Poetry",
        "MANUSCRIPT_OCR" to "📜 Manuscript OCR & Translate"
    )
    val languages = listOf(
        "hindi" to "हिन्दी",
        "odia" to "ଓଡ଼ିଆ",
        "urdu" to "उर्दू",
        "english" to "English"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("kavya_lens_dialog"),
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
                            text = "📸 Kavya Lens • काव्य लेंस • କାବ୍ୟ ଲେନ୍ସ",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AntiqueGold
                        )
                        Text(
                            text = "Multimodal Image-to-Poetry & Manuscript OCR Scanner (Zero-Permission Photo Picker)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Kavya Lens",
                            tint = AntiqueGold
                        )
                    }
                }

                // Image Preview & Photo Picker Bar
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            bitmap = activeBitmap.asImageBitmap(),
                            contentDescription = "Kavya Lens Visual Subject",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DeepMidnight.copy(alpha = 0.82f),
                            border = BorderStroke(0.8.dp, AntiqueGold),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = if (selectedMode == "MANUSCRIPT_OCR") "OCR Mode" else "Visual Muse Mode",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Zero-Permission Android Photo Picker Button + Sample Canvases
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueGold,
                            contentColor = DeepMidnight
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("kavya_lens_pick_photo_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo from Gallery", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Preset Canvases Row for 1-Tap Emulator Testing
                Text(
                    text = "Or try an instant 4K Poetic Scene / Manuscript Folio:",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KavyaLensPreset.entries.forEach { preset ->
                        val isSelected = selectedPreset == preset
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedPreset = preset
                                selectedMode = preset.defaultMode
                                activeBitmap = KavyaLensBitmapHelper.renderPresetBitmap(preset)
                                lensResult = null
                            },
                            label = {
                                Text(preset.title, fontSize = 11.sp)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.25f),
                                selectedLabelColor = AntiqueGold,
                                containerColor = RoyalPlum,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                // Mode & Language Selectors
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modes.forEach { (modeCode, label) ->
                        val isSelected = selectedMode == modeCode
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedMode = modeCode },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VelvetRose,
                                selectedLabelColor = Color.White,
                                containerColor = RoyalPlum,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    languages.forEach { (code, label) ->
                        val isSelected = selectedLanguage == code
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedLanguage = code },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MysticTeal,
                                selectedLabelColor = Color.White,
                                containerColor = RoyalPlum,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                // Run Multimodal Gemini Vision Analysis Button
                Button(
                    onClick = {
                        isAnalyzing = true
                        errorMessage = null
                        scope.launch {
                            val res = GeminiClient.analyzeImageWithKavyaLens(
                                bitmap = activeBitmap,
                                mode = selectedMode,
                                targetLanguage = selectedLanguage
                            )
                            isAnalyzing = false
                            res.onSuccess { payload ->
                                lensResult = payload
                            }.onFailure { err ->
                                errorMessage = err.localizedMessage ?: "Kavya Lens analysis failed."
                            }
                        }
                    },
                    enabled = !isAnalyzing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_kavya_lens_ai_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VelvetRose,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scanning Image with Gemini Multimodal AI...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedMode == "MANUSCRIPT_OCR") {
                                "Digitize & Translate Manuscript with AI"
                            } else {
                                "Compose Visual Poetry from Image"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = VelvetRose.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, VelvetRose)
                    ) {
                        Text(
                            text = "⚠️ $errorMessage",
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                lensResult?.let { result ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "👁️ Visual Mood: ${result.visualMoodAndImagery}",
                                    fontSize = 11.sp,
                                    color = AntiqueGold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        audioReciter.speak(result.primaryLines, result.detectedOrChosenLanguage)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Recite Kavya Lens Poem",
                                        tint = AntiqueGold
                                    )
                                }
                            }

                            Text(
                                text = result.primaryLines,
                                fontSize = 18.sp,
                                lineHeight = 27.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = DeepMidnight.copy(alpha = 0.75f),
                                border = BorderStroke(0.7.dp, AntiqueGold.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (result.translationEnglish.isNotBlank()) {
                                        Text(
                                            text = "EN: ${result.translationEnglish}",
                                            fontSize = 11.sp,
                                            fontStyle = FontStyle.Italic,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                    if (result.translationHindi.isNotBlank()) {
                                        Text(
                                            text = "हि: ${result.translationHindi}",
                                            fontSize = 11.sp,
                                            color = AntiqueGold.copy(alpha = 0.92f)
                                        )
                                    }
                                    if (result.translationOdia.isNotBlank()) {
                                        Text(
                                            text = "ଓ: ${result.translationOdia}",
                                            fontSize = 11.sp,
                                            color = MysticTeal
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "🎼 Craft & Script Note: ${result.meterAndCraftNote}",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.78f)
                            )

                            Button(
                                onClick = {
                                    onPublishLensPoem(
                                        result.primaryLines,
                                        result.translationEnglish,
                                        result.translationHindi,
                                        result.translationOdia,
                                        result.detectedOrChosenLanguage,
                                        result.meterAndCraftNote
                                    )
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AntiqueGold,
                                    contentColor = DeepMidnight
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Publish Kavya Lens Verse to Feed", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
