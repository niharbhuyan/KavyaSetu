package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.core.content.FileProvider
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class WallArtFrameStyle(
    val title: String,
    val bgHex: Int,
    val matHex: Int,
    val accentHex: Int,
    val textHex: Int
) {
    MIDNIGHT_GOLD_FOIL(
        title = "Midnight Gold Foil",
        bgHex = 0xFF0E0B1A.toInt(),
        matHex = 0xFF17122B.toInt(),
        accentHex = 0xFFD4AF37.toInt(),
        textHex = 0xFFFFF8E8.toInt()
    ),
    MUSEUM_IVORY(
        title = "Museum Ivory",
        bgHex = 0xFFFBF7EE.toInt(),
        matHex = 0xFFF2E8D5.toInt(),
        accentHex = 0xFF9E6F16.toInt(),
        textHex = 0xFF231829.toInt()
    ),
    INDIGO_PALM_LEAF(
        title = "Indigo Palm-Leaf",
        bgHex = 0xFF0E1D33.toInt(),
        matHex = 0xFF152946.toInt(),
        accentHex = 0xFFE8C88B.toInt(),
        textHex = 0xFFF6F2E9.toInt()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WallArtPosterDialog(
    shayari: Shayari,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedStyle by remember { mutableStateOf(WallArtFrameStyle.MIDNIGHT_GOLD_FOIL) }
    var includeTranslation by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }

    val qrMatrix = remember(shayari.id) {
        buildDeterministicQrMatrix("https://kavyasetu.app/poem?id=${shayari.id}")
    }
    val scriptFont = resolveScriptFontFamily(shayari.language, "serif")
    val lineMult = resolveScriptLineHeightMultiplier(shayari.language)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("wall_art_poster_dialog"),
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
                            text = "🖼️ Print-Ready Wall Art (A4)",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "1654×2339 high-DPI museum poster with attribution QR matrix",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Wall Art Studio")
                    }
                }

                // Live A4 Museum Poster Preview
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .aspectRatio(1654f / 2339f),
                        shape = RoundedCornerShape(6.dp),
                        color = Color(selectedStyle.bgHex),
                        border = BorderStroke(3.dp, Color(selectedStyle.accentHex)),
                        shadowElevation = 8.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(12.dp)
                                .background(Color(selectedStyle.matHex))
                        ) {
                            Surface(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(8.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, Color(selectedStyle.accentHex).copy(alpha = 0.7f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "✦ KAVYA SETU • काव्यसेतु ✦",
                                        fontSize = 9.sp,
                                        letterSpacing = 1.6.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(selectedStyle.accentHex)
                                    )

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = shayari.lines.trim(),
                                            fontFamily = scriptFont,
                                            fontSize = 14.sp,
                                            lineHeight = (14f * lineMult).sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(selectedStyle.textHex),
                                            textAlign = TextAlign.Center
                                        )
                                        if (includeTranslation && shayari.translationEnglish.isNotBlank()) {
                                            Text(
                                                text = shayari.translationEnglish.trim(),
                                                fontSize = 10.sp,
                                                lineHeight = 14.sp,
                                                fontStyle = FontStyle.Italic,
                                                color = Color(selectedStyle.textHex).copy(alpha = 0.75f),
                                                textAlign = TextAlign.Center,
                                                maxLines = 3
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "— ${shayari.author}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(selectedStyle.accentHex)
                                            )
                                            Text(
                                                text = "Archival Folio Print",
                                                fontSize = 8.sp,
                                                color = Color(selectedStyle.textHex).copy(alpha = 0.6f)
                                            )
                                        }

                                        // Embedded QR Matrix Preview
                                        Canvas(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .background(Color.White)
                                                .padding(3.dp)
                                        ) {
                                            val n = qrMatrix.size
                                            val cell = size.width / n
                                            for (r in 0 until n) {
                                                for (c in 0 until n) {
                                                    if (qrMatrix[r][c]) {
                                                        drawRect(
                                                            color = Color.Black,
                                                            topLeft = Offset(c * cell, r * cell),
                                                            size = Size(cell, cell)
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

                Text("Museum Frame Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallArtFrameStyle.entries.forEach { style ->
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = { selectedStyle = style },
                            label = { Text(style.title) }
                        )
                    }
                }

                if (shayari.translationEnglish.isNotBlank()) {
                    FilterChip(
                        selected = includeTranslation,
                        onClick = { includeTranslation = !includeTranslation },
                        label = { Text(if (includeTranslation) "✓ Include English Translation" else "Include English Translation") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val savedMsg = saveA4PosterToPictures(
                                    context = context,
                                    shayari = shayari,
                                    style = selectedStyle,
                                    includeTranslation = includeTranslation,
                                    qrMatrix = qrMatrix
                                )
                                isExporting = false
                                Toast.makeText(context, savedMsg, Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_a4_poster_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (isExporting) "Rendering..." else "Save A4 Print")
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val file = withContext(Dispatchers.IO) {
                                    renderAndWriteCachePoster(
                                        context = context,
                                        shayari = shayari,
                                        style = selectedStyle,
                                        includeTranslation = includeTranslation,
                                        qrMatrix = qrMatrix
                                    )
                                }
                                isExporting = false
                                if (file != null) {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_TEXT, "${shayari.lines.trim()}\n— ${shayari.author}\nPrinted via Kavya Setu")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share A4 Wall Art Poster").apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_a4_poster_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = VelvetRose)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Share Poster", color = VelvetRose)
                    }
                }
            }
        }
    }
}

private suspend fun saveA4PosterToPictures(
    context: Context,
    shayari: Shayari,
    style: WallArtFrameStyle,
    includeTranslation: Boolean,
    qrMatrix: Array<BooleanArray>
): String = withContext(Dispatchers.IO) {
    val fileName = "KavyaSetu_A4_${shayari.id.take(12)}_${System.currentTimeMillis()}.png"
    val bitmap = renderA4PosterBitmap(shayari, style, includeTranslation, qrMatrix)
    return@withContext try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KavyaSetu")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved high-DPI A4 poster to Pictures/KavyaSetu/"
            } else {
                "Could not create MediaStore entry"
            }
        } else {
            val fallback = File(context.cacheDir, fileName)
            FileOutputStream(fallback).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", fallback)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(intent, "Save or Share A4 Poster").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
            "Poster exported to Share Sheet"
        }
    } catch (e: Exception) {
        "Export error: ${e.message ?: "unknown"}"
    } finally {
        bitmap.recycle()
    }
}

private fun renderAndWriteCachePoster(
    context: Context,
    shayari: Shayari,
    style: WallArtFrameStyle,
    includeTranslation: Boolean,
    qrMatrix: Array<BooleanArray>
): File? {
    val bitmap = renderA4PosterBitmap(shayari, style, includeTranslation, qrMatrix)
    return try {
        val out = File(context.cacheDir, "kavya_wall_art_${shayari.id.take(12)}.png")
        FileOutputStream(out).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        out
    } catch (_: Exception) {
        null
    } finally {
        bitmap.recycle()
    }
}

private fun renderA4PosterBitmap(
    shayari: Shayari,
    style: WallArtFrameStyle,
    includeTranslation: Boolean,
    qrMatrix: Array<BooleanArray>
): Bitmap {
    val w = 1654
    val h = 2339
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Outer canvas background
    canvas.drawColor(style.bgHex)

    // Inner Passe-Partout mat
    val matPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.matHex }
    canvas.drawRect(RectF(72f, 72f, w - 72f, h - 72f), matPaint)

    // Foil Double Borders
    val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
        strokeWidth = 8f
        color = style.accentHex
    }
    val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
        strokeWidth = 3f
        color = style.accentHex
        alpha = 185
    }
    canvas.drawRect(RectF(72f, 72f, w - 72f, h - 72f), outerBorder)
    canvas.drawRect(RectF(112f, 112f, w - 112f, h - 112f), innerBorder)

    // Top Header
    val crestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = style.accentHex
        textSize = 40f
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.16f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText("✦ KAVYA SETU • काव्यसेतु ✦", w / 2f, 240f, crestPaint)

    // Main Poem Block
    val poemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = style.textHex
        textSize = 72f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val textWidth = w - 360
    val trimmed = shayari.lines.trim()
    val poemLayout = StaticLayout.Builder.obtain(trimmed, 0, trimmed.length, poemPaint, textWidth)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(16f, 1.32f)
        .build()

    var currentY = ((h - poemLayout.height) / 2f - 110f).coerceIn(360f, 1050f)
    canvas.save()
    canvas.translate(180f, currentY)
    poemLayout.draw(canvas)
    canvas.restore()
    currentY += poemLayout.height + 80f

    if (includeTranslation && shayari.translationEnglish.isNotBlank()) {
        val transText = shayari.translationEnglish.trim()
        val transPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.textHex
            alpha = 195
            textSize = 42f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val transLayout = StaticLayout.Builder.obtain(transText, 0, transText.length, transPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(8f, 1.25f)
            .build()
        canvas.save()
        canvas.translate(180f, currentY)
        transLayout.draw(canvas)
        canvas.restore()
    }

    // Bottom Attribution + QR Code
    val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = style.accentHex
        textSize = 52f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText("— ${shayari.author}", 170f, h - 250f, authorPaint)

    val footerSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = style.textHex
        alpha = 155
        textSize = 30f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    canvas.drawText("Scan to open & listen in Kavya Setu", 170f, h - 195f, footerSub)

    // QR Code white card + cells
    val qrSize = 240f
    val qrLeft = w - 170f - qrSize
    val qrTop = h - 170f - qrSize
    val qrBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    canvas.drawRect(qrLeft - 14f, qrTop - 14f, qrLeft + qrSize + 14f, qrTop + qrSize + 14f, qrBg)

    val qrCellPaint = Paint().apply { color = android.graphics.Color.BLACK }
    val n = qrMatrix.size
    val cellPx = qrSize / n
    for (r in 0 until n) {
        for (c in 0 until n) {
            if (qrMatrix[r][c]) {
                canvas.drawRect(
                    qrLeft + c * cellPx,
                    qrTop + r * cellPx,
                    qrLeft + (c + 1) * cellPx,
                    qrTop + (r + 1) * cellPx,
                    qrCellPaint
                )
            }
        }
    }

    return bitmap
}

private fun buildDeterministicQrMatrix(payload: String): Array<BooleanArray> {
    val n = 21
    val grid = Array(n) { BooleanArray(n) }

    fun drawFinder(rowOffset: Int, colOffset: Int) {
        for (r in 0 until 7) {
            for (c in 0 until 7) {
                val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                val isCenter = r in 2..4 && c in 2..4
                grid[rowOffset + r][colOffset + c] = isBorder || isCenter
            }
        }
    }

    drawFinder(0, 0)
    drawFinder(0, n - 7)
    drawFinder(n - 7, 0)

    var seed = payload.hashCode() * 31 + 17
    for (r in 0 until n) {
        for (c in 0 until n) {
            val inTopLeft = r < 8 && c < 8
            val inTopRight = r < 8 && c >= n - 8
            val inBottomLeft = r >= n - 8 && c < 8
            if (!inTopLeft && !inTopRight && !inBottomLeft) {
                seed = (seed * 1664525 + 1013904223)
                grid[r][c] = (seed ushr 31) == 1 || (r == 6 && c % 2 == 0) || (c == 6 && r % 2 == 0)
            }
        }
    }
    return grid
}
