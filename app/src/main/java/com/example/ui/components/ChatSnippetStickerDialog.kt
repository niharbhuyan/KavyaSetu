package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEmotions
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
import com.example.util.SocialFormatPreset
import com.example.util.SocialShareHelper
import java.io.File
import java.io.FileOutputStream

enum class StickerThemeStyle(val label: String, val bgTop: Int, val bgBottom: Int, val accent: Int) {
    ROYAL_PLUM("Royal Midnight", 0xFF1F1133.toInt(), 0xFF0E091A.toInt(), 0xFFD4AF37.toInt()),
    CRIMSON_ISHQ("Velvet Rose", 0xFF3E0F24.toInt(), 0xFF1A0712.toInt(), 0xFFFFB4C6.toInt()),
    SAFFRON_DAWN("Saffron Gold", 0xFF3A2408.toInt(), 0xFF1D1204.toInt(), 0xFFFFCA62.toInt()),
    TEAL_SUKOON("Mystic Teal", 0xFF0A2E2E.toInt(), 0xFF06191A.toInt(), 0xFF7CE8E2.toInt())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatSnippetStickerDialog(
    shayari: Shayari,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedPreset by remember { mutableStateOf(SocialFormatPreset.WHATSAPP_MARKDOWN) }
    var selectedStickerTheme by remember { mutableStateOf(StickerThemeStyle.ROYAL_PLUM) }

    val formattedSnippet = remember(shayari, selectedPreset) {
        buildChatSnippetText(shayari, selectedPreset)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("chat_snippet_sticker_dialog"),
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
                            text = "💬 Chat Snippet & WebP Sticker",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Export crisp 512×512 WebP stickers or formatted WhatsApp quotes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Sticker & Snippet Studio")
                    }
                }

                // Live 512x512 Sticker Preview
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(2.dp, Color(selectedStickerTheme.accent)),
                        modifier = Modifier.size(220.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(selectedStickerTheme.bgTop),
                                            Color(selectedStickerTheme.bgBottom)
                                        )
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "✦ KAVYA SETU ✦",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(selectedStickerTheme.accent),
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                text = shayari.lines.trim(),
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 5
                            )
                            Text(
                                text = "— ${shayari.author}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(selectedStickerTheme.accent)
                            )
                        }
                    }
                }

                Text("Sticker Palette", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StickerThemeStyle.entries.forEach { style ->
                        FilterChip(
                            selected = selectedStickerTheme == style,
                            onClick = { selectedStickerTheme = style },
                            label = { Text(style.label) }
                        )
                    }
                }

                Button(
                    onClick = { shareWebpSticker(context, shayari, selectedStickerTheme) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage),
                    modifier = Modifier.fillMaxWidth().testTag("export_webp_sticker_btn")
                ) {
                    Icon(Icons.Default.EmojiEmotions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Export & Share 512×512 WebP Sticker")
                }

                Text("Chat Snippet Format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SocialFormatPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset },
                            label = { Text("${preset.iconEmoji} ${preset.title}") }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formattedSnippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { SocialShareHelper.copyToClipboard(context, formattedSnippet, "Kavya Snippet") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Copy Snippet")
                    }
                    Button(
                        onClick = {
                            SocialShareHelper.shareToTargetApp(
                                context = context,
                                text = formattedSnippet,
                                packageName = "com.whatsapp",
                                appName = "WhatsApp"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VelvetRose),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("WhatsApp")
                    }
                }
            }
        }
    }
}

private fun buildChatSnippetText(shayari: Shayari, preset: SocialFormatPreset): String {
    val lines = shayari.lines.trim()
    return when (preset) {
        SocialFormatPreset.WHATSAPP_MARKDOWN ->
            "*${lines}*\n\n_— ${shayari.author}_\n✦ _Shared via Kavya Setu_"
        SocialFormatPreset.INSTAGRAM_CAPTION ->
            "❝\n$lines\n❞\n\n— ${shayari.author}\n\n#KavyaSetu #Shayari #Poetry #HindiPoetry #OdiaPoetry"
        SocialFormatPreset.TWITTER_X ->
            "$lines\n— ${shayari.author}\n#KavyaSetu"
        SocialFormatPreset.ROYAL_PARCHMENT ->
            "╔══ ✦ काव्य सेतु ✦ ══╗\n$lines\n╚══ — ${shayari.author} ══╝"
        SocialFormatPreset.MINIMALIST ->
            "$lines\n— ${shayari.author}"
    }
}

private fun shareWebpSticker(context: Context, shayari: Shayari, theme: StickerThemeStyle) {
    val size = 512
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            theme.bgTop, theme.bgBottom,
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    val rect = RectF(16f, 16f, size - 16f, size - 16f)
    canvas.drawRoundRect(rect, 72f, 72f, bgPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = theme.accent
    }
    canvas.drawRoundRect(rect, 72f, 72f, borderPaint)

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        textSize = 22f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText("✦ KAVYA SETU ✦", size / 2f, 66f, headerPaint)

    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 32f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val maxWidth = size - 88
    val staticLayout = StaticLayout.Builder.obtain(
        shayari.lines.trim(), 0, shayari.lines.trim().length, bodyPaint, maxWidth
    )
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(6f, 1.15f)
        .setMaxLines(7)
        .build()

    canvas.save()
    val textY = ((size - staticLayout.height) / 2f).coerceIn(92f, 220f)
    canvas.translate(44f, textY)
    staticLayout.draw(canvas)
    canvas.restore()

    val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accent
        textSize = 25f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    }
    canvas.drawText("— ${shayari.author}", size / 2f, size - 48f, authorPaint)

    val outFile = File(context.cacheDir, "kavya_sticker_${shayari.id.take(12)}.webp")
    FileOutputStream(outFile).use { fos ->
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        bitmap.compress(format, 92, fos)
    }
    bitmap.recycle()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/webp"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(shareIntent, "Share Poetry Sticker").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    )
}
