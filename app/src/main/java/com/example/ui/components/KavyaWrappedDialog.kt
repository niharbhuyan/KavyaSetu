package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.core.content.FileProvider
import com.example.data.local.KavyaWrappedManager
import com.example.data.local.KavyaWrappedSummary
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import java.io.File
import java.io.FileOutputStream

@Composable
fun KavyaWrappedDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val summary by KavyaWrappedManager.summary.collectAsState()
    var slideIndex by remember { mutableIntStateOf(0) }
    val totalSlides = 4

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("kavya_wrapped_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = DeepMidnight,
            border = BorderStroke(1.4.dp, AntiqueGold.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Story progress segments
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(totalSlides) { idx ->
                        LinearProgressIndicator(
                            progress = { if (idx <= slideIndex) 1f else 0.15f },
                            color = AntiqueGold,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.weight(1f).height(4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "✨ Kavya Wrapped",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 21.sp
                            ),
                            color = AntiqueGold
                        )
                        Text(summary.periodLabel, fontSize = 12.sp, color = Color.LightGray)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Kavya Wrapped", tint = Color.White)
                    }
                }

                // Story Slide Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .background(
                            Brush.verticalGradient(
                                when (slideIndex) {
                                    0 -> listOf(Color(0xFF28123F), Color(0xFF10091E))
                                    1 -> listOf(Color(0xFF3E1025), Color(0xFF14070F))
                                    2 -> listOf(Color(0xFF0E2B2E), Color(0xFF071315))
                                    else -> listOf(Color(0xFF2E2009), Color(0xFF130D04))
                                }
                            ),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (slideIndex) {
                        0 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("👑 YOUR POETIC PERSONA", fontSize = 11.sp, letterSpacing = 1.6.sp, color = AntiqueGold, fontWeight = FontWeight.Bold)
                            Text(
                                text = summary.readerArchetype,
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${summary.totalVersesRead} verses explored",
                                fontSize = 15.sp,
                                color = VelvetRose,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        1 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(summary.topEmotionEmoji, fontSize = 46.sp)
                            Text("HEARTBEAT & SCRIPT", fontSize = 11.sp, letterSpacing = 1.5.sp, color = AntiqueGold, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Top Mood: ${summary.topEmotionTitle}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Favorite Language: ${summary.topLanguageTitle}",
                                fontSize = 14.sp,
                                color = MysticTeal
                            )
                            Text(
                                text = "Most Read Poet: ${summary.favoritePoet}",
                                fontSize = 14.sp,
                                color = AntiqueGold
                            )
                        }

                        2 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("🔥 CONSISTENCY & MASTERY", fontSize = 11.sp, letterSpacing = 1.5.sp, color = EmeraldSage, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${summary.longestStreakDays}-Day Best Streak",
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Active Today: ${summary.currentStreakDays} days • Yaad Mastered: ${summary.memorizerMasteredCount} couplets",
                                fontSize = 13.sp,
                                color = Color.LightGray,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${summary.moodEntriesCount} mood reflections logged",
                                fontSize = 13.sp,
                                color = AntiqueGold
                            )
                        }

                        else -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("✦ YOUR POETIC FORTUNE ✦", fontSize = 11.sp, letterSpacing = 1.6.sp, color = AntiqueGold, fontWeight = FontWeight.Bold)
                            Text(
                                text = "\"${summary.poeticFortune}\"",
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 19.sp,
                                fontStyle = FontStyle.Italic,
                                color = Color(0xFFFFF8E8),
                                textAlign = TextAlign.Center
                            )
                            Text("— Kavya Setu Literary Yearbook", fontSize = 12.sp, color = VelvetRose)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { slideIndex = if (slideIndex - 1 < 0) totalSlides - 1 else slideIndex - 1 },
                        modifier = Modifier.weight(1f)
                    ) { Text("Prev", color = AntiqueGold) }

                    Button(
                        onClick = { slideIndex = (slideIndex + 1) % totalSlides },
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = DeepMidnight),
                        modifier = Modifier.weight(1f).testTag("wrapped_next_slide_btn")
                    ) { Text("Next Slide", fontWeight = FontWeight.Bold) }
                }

                Button(
                    onClick = { shareWrappedKeepsakeCard(context, summary) },
                    colors = ButtonDefaults.buttonColors(containerColor = VelvetRose, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().testTag("share_wrapped_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Share Kavya Wrapped Keepsake Card")
                }
            }
        }
    }
}

private fun shareWrappedKeepsakeCard(context: Context, summary: KavyaWrappedSummary) {
    val w = 1080
    val h = 1350
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            0xFF28123F.toInt(), 0xFF0E091A.toInt(),
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD4AF37.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 44f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText("✦ KAVYA WRAPPED ✦", w / 2f, 160f, goldPaint)

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = 54f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText(summary.readerArchetype, w / 2f, 360f, whitePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE6DCEB.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 36f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    canvas.drawText("Top Mood: ${summary.topEmotionEmoji} ${summary.topEmotionTitle}", w / 2f, 520f, subPaint)
    canvas.drawText("Favorite Language: ${summary.topLanguageTitle}", w / 2f, 600f, subPaint)
    canvas.drawText("Favorite Poet: ${summary.favoritePoet}", w / 2f, 680f, subPaint)
    canvas.drawText("Verses Read: ${summary.totalVersesRead} • Best Streak: ${summary.longestStreakDays}d", w / 2f, 760f, subPaint)

    canvas.drawText("Kavya Setu • ${summary.periodLabel}", w / 2f, 1200f, goldPaint)

    val outFile = File(context.cacheDir, "kavya_wrapped_card.png")
    FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 96, it) }
    bitmap.recycle()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "My Kavya Wrapped: ${summary.readerArchetype} (${summary.totalVersesRead} verses read)! #KavyaSetu")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(share, "Share Kavya Wrapped").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    )
}
