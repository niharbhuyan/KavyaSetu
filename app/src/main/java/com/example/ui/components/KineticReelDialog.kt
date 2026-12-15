package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.math.roundToInt

enum class KineticReelTheme(
    val title: String,
    val bgTop: Int,
    val bgBottom: Int,
    val accentHex: Int,
    val textHex: Int
) {
    GOLD_TYPEWRITER("Gold Ink Reveal", 0xFF0E091A.toInt(), 0xFF211234.toInt(), 0xFFD4AF37.toInt(), 0xFFFFF8E8.toInt()),
    VELVET_DUSK("Velvet Dusk", 0xFF2C091B.toInt(), 0xFF12040B.toInt(), 0xFFFFB4C6.toInt(), 0xFFFFFFFF.toInt()),
    PARCHMENT_SCROLL("Royal Parchment", 0xFFFBF5E7.toInt(), 0xFFEADBC0.toInt(), 0xFF8C5D12.toInt(), 0xFF231829.toInt())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KineticReelDialog(
    shayari: Shayari,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTheme by remember { mutableStateOf(KineticReelTheme.GOLD_TYPEWRITER) }
    var isRendering by remember { mutableStateOf(false) }
    var renderProgress by remember { mutableFloatStateOf(0f) }

    val anim = rememberInfiniteTransition(label = "kinetic_preview")
    val progress by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "kinetic_progress"
    )

    val words = remember(shayari.lines) { shayari.lines.trim().split(Regex("\\s+")).filter { it.isNotBlank() } }
    val visibleWordCount = (words.size * (progress * 1.15f).coerceIn(0.08f, 1f)).roundToInt().coerceIn(1, words.size.coerceAtLeast(1))
    val animatedText = words.take(visibleWordCount).joinToString(" ")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("kinetic_reel_dialog"),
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
                            text = "🎬 Kinetic Typography Reel (MP4)",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "9:16 vertical animated poetry video ready for Reels, Status & Shorts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Kinetic Reel Studio")
                    }
                }

                // Live 9:16 Kinetic Preview
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .aspectRatio(9f / 16f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(2.dp, Color(selectedTheme.accentHex))
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(selectedTheme.bgTop), Color(selectedTheme.bgBottom))
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "✦ KAVYA SETU ✦",
                                fontSize = 9.sp,
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(selectedTheme.accentHex)
                            )

                            Text(
                                text = animatedText,
                                fontFamily = resolveScriptFontFamily(shayari.language, "serif"),
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(selectedTheme.textHex),
                                textAlign = TextAlign.Center
                            )

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "— ${shayari.author}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(selectedTheme.accentHex)
                                )
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = Color(selectedTheme.accentHex),
                                    trackColor = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth(0.6f)
                                        .padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KineticReelTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = selectedTheme == theme,
                            onClick = { selectedTheme = theme },
                            label = { Text(theme.title) }
                        )
                    }
                }

                if (isRendering) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { renderProgress },
                            color = AntiqueGold,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Encoding 720×1280 MP4 video (${(renderProgress * 100).roundToInt()}%)...",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        enabled = !isRendering,
                        onClick = {
                            scope.launch {
                                isRendering = true
                                renderProgress = 0f
                                val outFile = renderKineticMp4(
                                    context = context,
                                    shayari = shayari,
                                    theme = selectedTheme,
                                    onProgress = { renderProgress = it }
                                )
                                isRendering = false
                                if (outFile != null && outFile.exists()) {
                                    val savedMsg = saveMp4ToMovies(context, outFile)
                                    Toast.makeText(context, savedMsg, Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "MP4 encoder unavailable on this device.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage),
                        modifier = Modifier.weight(1f).testTag("export_kinetic_mp4_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Save MP4 Reel")
                    }

                    OutlinedButton(
                        enabled = !isRendering,
                        onClick = {
                            scope.launch {
                                isRendering = true
                                renderProgress = 0f
                                val outFile = renderKineticMp4(
                                    context = context,
                                    shayari = shayari,
                                    theme = selectedTheme,
                                    onProgress = { renderProgress = it }
                                )
                                isRendering = false
                                if (outFile != null && outFile.exists()) {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_TEXT, "${shayari.lines.trim()}\n— ${shayari.author}\n#KavyaSetu #PoetryReel")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(share, "Share Poetry Reel (MP4)").apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("share_kinetic_mp4_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = VelvetRose)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Share Reel", color = VelvetRose)
                    }
                }
            }
        }
    }
}

private suspend fun renderKineticMp4(
    context: Context,
    shayari: Shayari,
    theme: KineticReelTheme,
    onProgress: (Float) -> Unit
): File? = withContext(Dispatchers.Default) {
    val width = 720
    val height = 1280
    val fps = 24
    val totalFrames = 96 // 4.0 seconds crisp loop
    val outFile = File(context.cacheDir, "kavya_reel_${shayari.id.take(10)}.mp4")
    if (outFile.exists()) outFile.delete()

    var codec: MediaCodec? = null
    var muxer: MediaMuxer? = null
    var inputSurface: android.view.Surface? = null

    try {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 2_200_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        inputSurface = codec.createInputSurface()
        codec.start()

        muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        val words = shayari.lines.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                theme.bgTop, theme.bgBottom, android.graphics.Shader.TileMode.CLAMP
            )
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = theme.accentHex
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentHex
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textHex
            textSize = 44f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentHex
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) codec.signalEndOfInputStream()
            while (true) {
                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                } else if (outIdx >= 0) {
                    val encodedData = codec.getOutputBuffer(outIdx)
                    if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }

        for (frame in 0 until totalFrames) {
            val canvas = inputSurface.lockCanvas(null)
            try {
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
                canvas.drawRoundRect(36f, 36f, width - 36f, height - 36f, 36f, 36f, borderPaint)
                canvas.drawText("✦ KAVYA SETU ✦", width / 2f, 150f, headerPaint)

                val frac = (frame.toFloat() / (totalFrames * 0.78f)).coerceIn(0.05f, 1f)
                val shownCount = (words.size * frac).roundToInt().coerceIn(1, words.size.coerceAtLeast(1))
                val snippet = words.take(shownCount).joinToString(" ")
                val layout = StaticLayout.Builder.obtain(snippet, 0, snippet.length, bodyPaint, width - 120)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(10f, 1.25f)
                    .build()
                canvas.save()
                val textY = ((height - layout.height) / 2f).coerceIn(240f, 700f)
                canvas.translate(60f, textY)
                layout.draw(canvas)
                canvas.restore()

                canvas.drawText("— ${shayari.author}", width / 2f, height - 150f, authorPaint)
            } finally {
                inputSurface.unlockCanvasAndPost(canvas)
            }
            drainEncoder(false)
            if (frame % 8 == 0) {
                withContext(Dispatchers.Main) {
                    onProgress(frame.toFloat() / totalFrames)
                }
            }
        }
        drainEncoder(true)
        withContext(Dispatchers.Main) { onProgress(1f) }
        outFile
    } catch (_: Exception) {
        null
    } finally {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        runCatching { inputSurface?.release() }
        runCatching { muxer?.stop() }
        runCatching { muxer?.release() }
    }
}

private suspend fun saveMp4ToMovies(context: Context, cacheFile: File): String = withContext(Dispatchers.IO) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, cacheFile.name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/KavyaSetu")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(cacheFile).use { input ->
                    input.copyTo(out)
                }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return@withContext "Saved MP4 Reel to Movies/KavyaSetu/"
        }
    }
    return@withContext "MP4 rendered and ready to share!"
}
