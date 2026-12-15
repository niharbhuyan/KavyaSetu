package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class TalapatraSurface(val label: String, val bgHex: Int, val grainHex: Int) {
    PALM_LEAF("Talapatra Palm-Leaf", 0xFFE6CE9A.toInt(), 0xFFC5A869.toInt()),
    COTTON_PARCHMENT("Cotton Parchment", 0xFFFBF6EA.toInt(), 0xFFDCD0B8.toInt()),
    OBSIDIAN_SLATE("Midnight Slate", 0xFF131122.toInt(), 0xFF282242.toInt())
}

enum class ReedInkColor(val label: String, val hex: Int) {
    LAMPBLACK("Kajal Ink", 0xFF1B1614.toInt()),
    VERMILION("Sindoor Red", 0xFFB01E31.toInt()),
    GOLD("Antique Gold", 0xFFD4AF37.toInt()),
    INDIGO("Neel Ink", 0xFF1F3A7A.toInt())
}

private data class InkStroke(
    val points: List<Offset>,
    val colorHex: Int,
    val widthPx: Float
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TalapatraSketchDialog(
    initialPrompt: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedSurface by remember { mutableStateOf(TalapatraSurface.PALM_LEAF) }
    var selectedInk by remember { mutableStateOf(ReedInkColor.LAMPBLACK) }
    var showGuideLines by remember { mutableStateOf(true) }
    var nibWidth by remember { mutableStateOf(7f) }
    var canvasSize by remember { mutableStateOf(IntSize(900, 560)) }

    val strokes = remember { mutableStateListOf<InkStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .testTag("talapatra_sketch_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🪶 Talapatra & Kalam Manuscript",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 19.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Handwrite Devanagari, Odia & Nastaliq verses on textured palm-leaf or parchment",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Talapatra Manuscript")
                    }
                }

                // Surface & Ink Controls
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TalapatraSurface.entries.forEach { surf ->
                        FilterChip(
                            selected = selectedSurface == surf,
                            onClick = {
                                selectedSurface = surf
                                if (surf == TalapatraSurface.OBSIDIAN_SLATE && selectedInk == ReedInkColor.LAMPBLACK) {
                                    selectedInk = ReedInkColor.GOLD
                                }
                            },
                            label = { Text(surf.label, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReedInkColor.entries.forEach { ink ->
                            Surface(
                                onClick = { selectedInk = ink },
                                shape = CircleShape,
                                color = Color(ink.hex),
                                border = BorderStroke(
                                    if (selectedInk == ink) 2.5.dp else 1.dp,
                                    if (selectedInk == ink) AntiqueGold else Color.Gray.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.size(32.dp)
                            ) {}
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = showGuideLines,
                            onClick = { showGuideLines = !showGuideLines },
                            label = { Text("Guides", fontSize = 11.sp) }
                        )
                        IconButton(
                            onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo stroke")
                        }
                        IconButton(onClick = { strokes.clear() }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Clear manuscript")
                        }
                    }
                }

                // Interactive Freehand Reed Calligraphy Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(selectedSurface.bgHex))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(selectedInk, nibWidth) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    activePoints = listOf(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activePoints = activePoints + change.position
                                },
                                onDragEnd = {
                                    if (activePoints.size >= 2) {
                                        strokes.add(InkStroke(activePoints, selectedInk.hex, nibWidth))
                                    }
                                    activePoints = emptyList()
                                },
                                onDragCancel = {
                                    activePoints = emptyList()
                                }
                            )
                        }
                        .testTag("talapatra_canvas")
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        // Subtle palm-leaf grain & ruled guidelines
                        val grainColor = Color(selectedSurface.grainHex)
                        if (selectedSurface == TalapatraSurface.PALM_LEAF) {
                            // Classic Talapatra binding holes left & right
                            drawCircle(color = grainColor, radius = 14f, center = Offset(44f, size.height / 2f))
                            drawCircle(color = grainColor, radius = 14f, center = Offset(size.width - 44f, size.height / 2f))
                        }
                        if (showGuideLines) {
                            val step = size.height / 5f
                            for (i in 1..4) {
                                drawLine(
                                    color = grainColor.copy(alpha = 0.55f),
                                    start = Offset(28f, step * i),
                                    end = Offset(size.width - 28f, step * i),
                                    strokeWidth = 1.5f
                                )
                            }
                        }

                        fun drawStroke(pts: List<Offset>, col: Color, width: Float) {
                            if (pts.size < 2) return
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    val prev = pts[i - 1]
                                    val cur = pts[i]
                                    quadraticTo(prev.x, prev.y, (prev.x + cur.x) / 2f, (prev.y + cur.y) / 2f)
                                }
                            }
                            drawPath(
                                path = path,
                                color = col,
                                style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        strokes.forEach { st ->
                            drawStroke(st.points, Color(st.colorHex), st.widthPx)
                        }
                        if (activePoints.isNotEmpty()) {
                            drawStroke(activePoints, Color(selectedInk.hex), nibWidth)
                        }
                    }

                    if (strokes.isEmpty() && activePoints.isEmpty()) {
                        Text(
                            text = if (initialPrompt.isNotBlank()) {
                                "Trace or write: ${initialPrompt.lines().firstOrNull().orEmpty()}"
                            } else {
                                "Draw with your finger or stylus..."
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(selectedSurface.grainHex),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5f to "Fine Kalam", 8f to "Medium Reed", 13f to "Bold Brush").forEach { (w, lbl) ->
                        FilterChip(
                            selected = nibWidth == w,
                            onClick = { nibWidth = w },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            scope.launch {
                                val msg = saveManuscriptPng(context, canvasSize, selectedSurface, strokes.toList())
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage),
                        modifier = Modifier.weight(1f).testTag("save_talapatra_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Save Manuscript")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val file = exportManuscriptCacheFile(context, canvasSize, selectedSurface, strokes.toList())
                                if (file != null) {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(share, "Share Manuscript").apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = VelvetRose)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Share Ink Art", color = VelvetRose)
                    }
                }
            }
        }
    }
}

private fun renderManuscriptBitmap(
    size: IntSize,
    surface: TalapatraSurface,
    strokes: List<InkStroke>
): Bitmap {
    val w = size.width.coerceAtLeast(800)
    val h = size.height.coerceAtLeast(500)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(surface.bgHex)

    val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = surface.grainHex
        strokeWidth = 2f
    }
    if (surface == TalapatraSurface.PALM_LEAF) {
        canvas.drawCircle(44f, h / 2f, 14f, grainPaint)
        canvas.drawCircle(w - 44f, h / 2f, 14f, grainPaint)
    }

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    strokes.forEach { st ->
        if (st.points.size >= 2) {
            strokePaint.color = st.colorHex
            strokePaint.strokeWidth = st.widthPx
            val p = AndroidPath().apply {
                moveTo(st.points.first().x, st.points.first().y)
                for (i in 1 until st.points.size) {
                    val prev = st.points[i - 1]
                    val cur = st.points[i]
                    quadTo(prev.x, prev.y, (prev.x + cur.x) / 2f, (prev.y + cur.y) / 2f)
                }
            }
            canvas.drawPath(p, strokePaint)
        }
    }
    return bitmap
}

private suspend fun saveManuscriptPng(
    context: Context,
    size: IntSize,
    surface: TalapatraSurface,
    strokes: List<InkStroke>
): String = withContext(Dispatchers.IO) {
    val bitmap = renderManuscriptBitmap(size, surface, strokes)
    val name = "KavyaSetu_Manuscript_${System.currentTimeMillis()}.png"
    return@withContext try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KavyaSetu")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved manuscript to Pictures/KavyaSetu/"
            } else {
                "Could not save manuscript"
            }
        } else {
            "Use Share Ink Art to export on Android 7–9"
        }
    } finally {
        bitmap.recycle()
    }
}

private suspend fun exportManuscriptCacheFile(
    context: Context,
    size: IntSize,
    surface: TalapatraSurface,
    strokes: List<InkStroke>
): File? = withContext(Dispatchers.IO) {
    val bitmap = renderManuscriptBitmap(size, surface, strokes)
    return@withContext try {
        val file = File(context.cacheDir, "kavya_manuscript.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        file
    } finally {
        bitmap.recycle()
    }
}
