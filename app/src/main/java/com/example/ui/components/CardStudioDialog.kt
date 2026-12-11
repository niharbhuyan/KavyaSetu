package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.annotation.FontRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.Shayari
import com.example.data.remote.GeminiClient
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.NotoSansOriyaFontFamily
import com.example.ui.theme.NotoSerifDevanagariFontFamily
import com.example.ui.theme.NotoSerifOriyaFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.detectScriptCode
import com.example.util.SocialShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CardBackgroundTheme(
    val title: String,
    val gradientHexColors: List<Int>,
    val textColor: Color,
    val accentColor: Color
) {
    MIDNIGHT_GOLD(
        title = "Midnight Gold",
        gradientHexColors = listOf(0xFF0F0C1B.toInt(), 0xFF1B152A.toInt(), 0xFF281E3B.toInt()),
        textColor = Color(0xFFFFFDF8),
        accentColor = AntiqueGold
    ),
    VELVET_CRIMSON(
        title = "Velvet Crimson",
        gradientHexColors = listOf(0xFF2B0716.toInt(), 0xFF4A0E26.toInt(), 0xFF1F0510.toInt()),
        textColor = Color(0xFFFFFAF0),
        accentColor = Color(0xFFFF8DA1)
    ),
    MYSTIC_TEAL(
        title = "Mystic Indigo",
        gradientHexColors = listOf(0xFF081B24.toInt(), 0xFF0F303F.toInt(), 0xFF07141B.toInt()),
        textColor = Color(0xFFF0FDF8),
        accentColor = Color(0xFF57CC99)
    ),
    ANTIQUE_PARCHMENT(
        title = "Warm Parchment",
        gradientHexColors = listOf(0xFFF9F4EB.toInt(), 0xFFEFE6D5.toInt(), 0xFFE5DAC6.toInt()),
        textColor = Color(0xFF281F19),
        accentColor = Color(0xFF9E6E24)
    ),
    ROYAL_AMETHYST(
        title = "Royal Amethyst",
        gradientHexColors = listOf(0xFF1A0926.toInt(), 0xFF2D1242.toInt(), 0xFF12051B.toInt()),
        textColor = Color(0xFFFFF8F0),
        accentColor = Color(0xFFE5C158)
    );

    val brush: Brush
        get() = Brush.linearGradient(gradientHexColors.map { Color(it) })
}

/**
 * Bundled custom typography choices supporting Latin, Devanagari (Hindi), and Odia scripts.
 */
enum class CardFontChoice(
    val title: String,
    val scriptBadge: String,
    val fontFamily: FontFamily,
    @FontRes val fontResId: Int,
    val lineHeightMultiplier: Float
) {
    PLAYFAIR_SERIF(
        title = "Playfair Editorial",
        scriptBadge = "EN • Display",
        fontFamily = PlayfairDisplayFontFamily,
        fontResId = R.font.playfair_display,
        lineHeightMultiplier = 1.48f
    ),
    CORMORANT_CLASSIC(
        title = "Cormorant Classical",
        scriptBadge = "EN • Literary",
        fontFamily = CormorantGaramondFontFamily,
        fontResId = R.font.cormorant_garamond,
        lineHeightMultiplier = 1.52f
    ),
    JAKARTA_SANS(
        title = "Jakarta Modern",
        scriptBadge = "EN • Clean",
        fontFamily = PlusJakartaSansFontFamily,
        fontResId = R.font.plus_jakarta_sans,
        lineHeightMultiplier = 1.45f
    ),
    JETBRAINS_MONO(
        title = "Typewriter Mono",
        scriptBadge = "EN • Verse",
        fontFamily = JetBrainsMonoFontFamily,
        fontResId = R.font.jetbrains_mono,
        lineHeightMultiplier = 1.50f
    ),
    NOTO_SERIF_HINDI(
        title = "Noto Serif Devanagari",
        scriptBadge = "हिन्दी • साहित्यिक",
        fontFamily = NotoSerifDevanagariFontFamily,
        fontResId = R.font.noto_serif_devanagari,
        lineHeightMultiplier = 1.62f
    ),
    NOTO_SANS_HINDI(
        title = "Noto Sans Devanagari",
        scriptBadge = "हिन्दी • आधुनिक",
        fontFamily = NotoSansDevanagariFontFamily,
        fontResId = R.font.noto_sans_devanagari,
        lineHeightMultiplier = 1.58f
    ),
    NOTO_SERIF_ODIA(
        title = "Noto Serif Odia",
        scriptBadge = "ଓଡ଼ିଆ • କ୍ଲାସିକ୍",
        fontFamily = NotoSerifOriyaFontFamily,
        fontResId = R.font.noto_serif_oriya,
        lineHeightMultiplier = 1.68f
    ),
    NOTO_SANS_ODIA(
        title = "Noto Sans Odia",
        scriptBadge = "ଓଡ଼ିଆ • ଆଧୁନିକ",
        fontFamily = NotoSansOriyaFontFamily,
        fontResId = R.font.noto_sans_oriya,
        lineHeightMultiplier = 1.64f
    );
}

enum class CardFontScale(val label: String, val scaleFactor: Float) {
    COMPACT("Compact", 0.88f),
    CLASSIC("Classic", 1.0f),
    EDITORIAL("Editorial", 1.14f),
    GRAND("Grand", 1.26f)
}

enum class CardTextAlignment(
    val label: String,
    val composeAlign: TextAlign,
    val staticLayoutAlign: Layout.Alignment
) {
    CENTER("Center", TextAlign.Center, Layout.Alignment.ALIGN_CENTER),
    LEFT("Left", TextAlign.Start, Layout.Alignment.ALIGN_NORMAL),
    RIGHT("Right", TextAlign.End, Layout.Alignment.ALIGN_OPPOSITE)
}

enum class CardAspectRatio(
    val title: String,
    val ratio: Float,
    val tag: String,
    val exportWidthPx: Int,
    val exportHeightPx: Int
) {
    SQUARE("1:1 Square", 1f, "Post", 1080, 1080),
    STORY("9:16 Story", 9f / 16f, "Reels / Stories", 1080, 1920),
    PORTRAIT("4:5 Portrait", 4f / 5f, "Feed", 1080, 1350)
}

enum class OrnamentalFrame(val title: String, val borderWidth: Float) {
    MINIMAL_GOLD("Minimal Gold", 1.5f),
    ROYAL_DOUBLE("Royal Double", 3f),
    MUGHAL_ARCH("Mughal Border", 4f),
    VELVET_GLOW("Velvet Glow", 2f)
}

/**
 * Resolves the recommended custom [CardFontChoice] based on detected Unicode script
 * (Devanagari, Odia, or Latin) and preferred serif/sans style.
 */
fun resolveDefaultCardFontChoice(
    text: String,
    fallbackLanguage: String = "hindi",
    preferSans: Boolean = false
): CardFontChoice {
    return when (detectScriptCode(text, fallbackLanguage)) {
        "hi" -> if (preferSans) CardFontChoice.NOTO_SANS_HINDI else CardFontChoice.NOTO_SERIF_HINDI
        "or" -> if (preferSans) CardFontChoice.NOTO_SANS_ODIA else CardFontChoice.NOTO_SERIF_ODIA
        else -> if (preferSans) CardFontChoice.JAKARTA_SANS else CardFontChoice.PLAYFAIR_SERIF
    }
}

/**
 * Resolves the localized verse lines for a poetry card given a language selector (`orig`, `en`, `hi`, `or`).
 */
fun resolveCardExportVerseLines(
    shayari: Shayari,
    languageOption: String
): String {
    return when (languageOption.lowercase()) {
        "en", "english" -> shayari.localizedLines("en")
        "hi", "hindi" -> shayari.localizedLines("hi")
        "or", "odia" -> shayari.localizedLines("or")
        else -> shayari.lines
    }
}

/**
 * Renders a high-resolution styled poetry card [Bitmap] with custom bundled typography,
 * ornamental framing, takhallus seal, and Kavya Setu branding ready for social media image sharing.
 */
fun renderStyledPoetryCardBitmap(
    context: Context,
    lines: String,
    author: String,
    languageLabel: String,
    customSignature: String = "",
    theme: CardBackgroundTheme = CardBackgroundTheme.MIDNIGHT_GOLD,
    fontChoice: CardFontChoice = resolveDefaultCardFontChoice(lines, languageLabel),
    fontScale: CardFontScale = CardFontScale.CLASSIC,
    textAlignment: CardTextAlignment = CardTextAlignment.CENTER,
    aspectRatio: CardAspectRatio = CardAspectRatio.SQUARE,
    frame: OrnamentalFrame = OrnamentalFrame.ROYAL_DOUBLE,
    aiBackgroundBitmap: Bitmap? = null
): Bitmap {
    val width = aspectRatio.exportWidthPx
    val height = aspectRatio.exportHeightPx
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val textColorInt = theme.textColor.toArgb()
    val accentColorInt = theme.accentColor.toArgb()
    val borderColorInt = if (frame == OrnamentalFrame.VELVET_GLOW) VelvetRose.toArgb() else accentColorInt

    // 1. Draw Background (AI Wallpaper with scrim OR Theme Gradient + radial atmospheric glow)
    if (aiBackgroundBitmap != null) {
        val srcRect = android.graphics.Rect(0, 0, aiBackgroundBitmap.width, aiBackgroundBitmap.height)
        val dstRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawBitmap(aiBackgroundBitmap, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))

        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(145, 8, 6, 16)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
    } else {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                theme.gradientHexColors.toIntArray(),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle radial glow in upper right & lower left corners
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.85f,
                height * 0.15f,
                width * 0.65f,
                intArrayOf(
                    theme.accentColor.copy(alpha = 0.16f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)
    }

    // 2. Draw Ornamental Outer & Inner Frames
    val outerMargin = 36f
    val outerRect = RectF(outerMargin, outerMargin, width - outerMargin, height - outerMargin)
    val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColorInt
        style = Paint.Style.STROKE
        strokeWidth = frame.borderWidth * 3.2f
    }
    canvas.drawRoundRect(outerRect, 42f, 42f, outerBorderPaint)

    if (frame == OrnamentalFrame.ROYAL_DOUBLE || frame == OrnamentalFrame.MUGHAL_ARCH) {
        val innerMargin = 56f
        val innerRect = RectF(innerMargin, innerMargin, width - innerMargin, height - innerMargin)
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentColor.copy(alpha = 0.45f).toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(innerRect, 28f, 28f, innerBorderPaint)
    }

    // Load bundled custom Typeface via ResourcesCompat
    val customTypeface: Typeface = runCatching {
        ResourcesCompat.getFont(context, fontChoice.fontResId)
    }.getOrNull() ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)

    val boldCustomTypeface: Typeface = Typeface.create(customTypeface, Typeface.BOLD)
    val italicCustomTypeface: Typeface = Typeface.create(customTypeface, Typeface.ITALIC)

    // 3. Top Editorial Header ("✦ KAVYA SETU • SHAYARI ✦" & Language Badge)
    val contentHorizontalPadding = 104f
    val headerY = 122f
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColorInt
        textSize = 26f
        typeface = boldCustomTypeface
        letterSpacing = 0.14f
    }
    canvas.drawText("✦ KAVYA SETU • SHAYARI ✦", contentHorizontalPadding, headerY, headerPaint)

    val langPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColorInt
        textSize = 26f
        typeface = boldCustomTypeface
        textAlign = Paint.Align.RIGHT
    }
    canvas.drawText(languageLabel.uppercase(), width - contentHorizontalPadding, headerY, langPaint)

    // Decorative Quote Mark
    val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accentColor.copy(alpha = 0.35f).toArgb()
        textSize = 96f
        typeface = boldCustomTypeface
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("❝", width / 2f, headerY + 110f, quotePaint)

    // 4. Center Poetry Verse Block using StaticLayout with Custom Typography
    val lineCount = lines.lines().size.coerceAtLeast(1)
    val baseVerseTextSizePx = when {
        lineCount > 8 -> 38f
        lineCount > 5 -> 44f
        aspectRatio == CardAspectRatio.STORY -> 50f
        else -> 48f
    } * fontScale.scaleFactor

    val verseTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColorInt
        textSize = baseVerseTextSizePx
        typeface = customTypeface
    }

    val textBlockWidth = (width - contentHorizontalPadding * 2).toInt().coerceAtLeast(300)
    val staticLayout = StaticLayout.Builder
        .obtain(lines.trim(), 0, lines.trim().length, verseTextPaint, textBlockWidth)
        .setAlignment(textAlignment.staticLayoutAlign)
        .setLineSpacing(0f, fontChoice.lineHeightMultiplier)
        .setIncludePad(true)
        .build()

    val authorText = "— $author"
    val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColorInt
        textSize = 34f
        typeface = italicCustomTypeface
        textAlign = when (textAlignment) {
            CardTextAlignment.LEFT -> Paint.Align.LEFT
            CardTextAlignment.RIGHT -> Paint.Align.RIGHT
            CardTextAlignment.CENTER -> Paint.Align.CENTER
        }
    }

    val totalCenterBlockHeight = staticLayout.height + 64f
    val availableTop = headerY + 130f
    val availableBottom = height - 150f
    val centerStartY = ((availableTop + availableBottom - totalCenterBlockHeight) / 2f)
        .coerceAtLeast(availableTop)

    canvas.save()
    canvas.translate(contentHorizontalPadding, centerStartY)
    staticLayout.draw(canvas)
    canvas.restore()

    val authorX = when (textAlignment) {
        CardTextAlignment.LEFT -> contentHorizontalPadding
        CardTextAlignment.RIGHT -> width - contentHorizontalPadding
        CardTextAlignment.CENTER -> width / 2f
    }
    val authorY = (centerStartY + staticLayout.height + 54f).coerceAtMost(availableBottom)
    canvas.drawText(authorText, authorX, authorY, authorPaint)

    // 5. Bottom Footer: App Logo, Watermark & Poet's Takhallus Seal
    val footerY = height - 92f
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accentColor.copy(alpha = 0.28f).toArgb()
        strokeWidth = 1.8f
    }
    canvas.drawLine(contentHorizontalPadding, footerY - 46f, width - contentHorizontalPadding, footerY - 46f, dividerPaint)

    var brandTextStartX = contentHorizontalPadding
    runCatching {
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.app_logo)
        if (logoBitmap != null) {
            val logoSize = 42
            val scaledLogo = Bitmap.createScaledBitmap(logoBitmap, logoSize, logoSize, true)
            canvas.drawBitmap(scaledLogo, contentHorizontalPadding, footerY - 32f, null)
            brandTextStartX = contentHorizontalPadding + logoSize + 14f
        }
    }

    val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.textColor.copy(alpha = 0.85f).toArgb()
        textSize = 24f
        typeface = boldCustomTypeface
    }
    canvas.drawText("Kavya Setu • काव्यसेतु", brandTextStartX, footerY, watermarkPaint)

    if (customSignature.isNotBlank()) {
        val sealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColorInt
            textSize = 24f
            typeface = boldCustomTypeface
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("🪶 $customSignature", width - contentHorizontalPadding, footerY, sealPaint)
    }

    return bitmap
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardStudioDialog(
    shayari: Shayari,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedLanguageOption by remember(shayari.id) { mutableStateOf("orig") }
    val activeVerseLines = remember(shayari, selectedLanguageOption) {
        resolveCardExportVerseLines(shayari, selectedLanguageOption)
    }
    val activeLanguageLabel = remember(shayari.language, selectedLanguageOption) {
        when (selectedLanguageOption) {
            "en" -> "ENGLISH"
            "hi" -> "HINDI • हिन्दी"
            "or" -> "ODIA • ଓଡ଼ିଆ"
            else -> shayari.language.uppercase()
        }
    }

    var selectedTheme by remember { mutableStateOf(CardBackgroundTheme.MIDNIGHT_GOLD) }
    var selectedFont by remember(shayari.id) {
        mutableStateOf(resolveDefaultCardFontChoice(shayari.lines, shayari.language))
    }
    var selectedFontScale by remember { mutableStateOf(CardFontScale.CLASSIC) }
    var selectedAlignment by remember { mutableStateOf(CardTextAlignment.CENTER) }
    var selectedRatio by remember { mutableStateOf(CardAspectRatio.SQUARE) }
    var selectedFrame by remember { mutableStateOf(OrnamentalFrame.ROYAL_DOUBLE) }
    var customSignature by remember { mutableStateOf(shayari.penName.ifBlank { shayari.author }) }
    var showSignatureField by remember { mutableStateOf(false) }

    var selectedResolution by remember { mutableStateOf("4K") }
    var aiGeneratedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isGeneratingAiImage by remember { mutableStateOf(false) }
    var isExportingImage by remember { mutableStateOf(false) }
    var aiImageError by remember { mutableStateOf<String?>(null) }

    fun buildShareCaption(): String {
        return "🖋️ *Kavya Setu • Card Studio*\n━━━━━━━━━━━━━━━━━━━━\n\n$activeVerseLines\n\n— ${shayari.author} ($activeLanguageLabel)\n\n#KavyaSetu #ShayariCard #Poetry"
    }

    fun exportAndShareImage(targetPackage: String? = null, targetAppName: String = "Social Media") {
        scope.launch {
            isExportingImage = true
            val rendered = withContext(Dispatchers.Default) {
                renderStyledPoetryCardBitmap(
                    context = context,
                    lines = activeVerseLines,
                    author = shayari.author,
                    languageLabel = activeLanguageLabel,
                    customSignature = customSignature,
                    theme = selectedTheme,
                    fontChoice = selectedFont,
                    fontScale = selectedFontScale,
                    textAlignment = selectedAlignment,
                    aspectRatio = selectedRatio,
                    frame = selectedFrame,
                    aiBackgroundBitmap = aiGeneratedBitmap
                )
            }
            val uri = withContext(Dispatchers.IO) {
                SocialShareHelper.saveCardBitmapToCacheUri(
                    context = context,
                    bitmap = rendered,
                    fileNamePrefix = "KavyaSetu_${shayari.author}"
                )
            }
            isExportingImage = false
            val caption = buildShareCaption()
            if (targetPackage != null) {
                SocialShareHelper.shareCardImageToTargetApp(
                    context = context,
                    imageUri = uri,
                    captionText = caption,
                    packageName = targetPackage,
                    appName = targetAppName
                )
            } else {
                SocialShareHelper.shareCardImageViaChooser(
                    context = context,
                    imageUri = uri,
                    captionText = caption,
                    title = "Share Styled Poetry Card Image"
                )
            }
        }
    }

    fun exportAndSaveToGallery() {
        scope.launch {
            isExportingImage = true
            val rendered = withContext(Dispatchers.Default) {
                renderStyledPoetryCardBitmap(
                    context = context,
                    lines = activeVerseLines,
                    author = shayari.author,
                    languageLabel = activeLanguageLabel,
                    customSignature = customSignature,
                    theme = selectedTheme,
                    fontChoice = selectedFont,
                    fontScale = selectedFontScale,
                    textAlignment = selectedAlignment,
                    aspectRatio = selectedRatio,
                    frame = selectedFrame,
                    aiBackgroundBitmap = aiGeneratedBitmap
                )
            }
            val savedUri = withContext(Dispatchers.IO) {
                SocialShareHelper.saveCardBitmapToGallery(
                    context = context,
                    bitmap = rendered,
                    displayNamePrefix = "KavyaSetu_${shayari.author.replace(" ", "_")}"
                )
            }
            isExportingImage = false
            if (savedUri != null) {
                Toast.makeText(context, "Saved HD Poetry Card to Gallery (Pictures/KavyaSetu)!", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "Unable to save image to gallery.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .testTag("card_studio_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Social Card Studio",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AntiqueGold.copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, AntiqueGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "HD PNG",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AntiqueGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_card_studio_btn")) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live Preview Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(selectedRatio.ratio)
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            selectedFrame.borderWidth.dp,
                            if (selectedFrame == OrnamentalFrame.VELVET_GLOW) VelvetRose else selectedTheme.accentColor.copy(alpha = 0.8f),
                            RoundedCornerShape(20.dp)
                        )
                        .background(selectedTheme.brush)
                        .testTag("preview_card_box"),
                    contentAlignment = Alignment.Center
                ) {
                    if (aiGeneratedBitmap != null) {
                        Image(
                            bitmap = aiGeneratedBitmap!!.asImageBitmap(),
                            contentDescription = "4K AI Artwork Background",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            filterQuality = FilterQuality.High
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f))
                        )
                    }

                    if (selectedFrame == OrnamentalFrame.ROYAL_DOUBLE || selectedFrame == OrnamentalFrame.MUGHAL_ARCH) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .border(1.dp, selectedTheme.accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "✦ SHAYARI ✦",
                                fontSize = 11.sp,
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = selectedTheme.accentColor
                            )
                            Text(
                                text = activeLanguageLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = selectedTheme.accentColor
                            )
                        }

                        val previewFontSize = ((if (selectedRatio == CardAspectRatio.STORY) 17f else 18f) * selectedFontScale.scaleFactor).sp
                        val previewLineHeight = (previewFontSize.value * selectedFont.lineHeightMultiplier).sp

                        Column(
                            horizontalAlignment = when (selectedAlignment) {
                                CardTextAlignment.LEFT -> Alignment.Start
                                CardTextAlignment.RIGHT -> Alignment.End
                                CardTextAlignment.CENTER -> Alignment.CenterHorizontally
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatQuote,
                                contentDescription = null,
                                tint = selectedTheme.accentColor.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .size(28.dp)
                                    .align(Alignment.CenterHorizontally)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = activeVerseLines,
                                fontSize = previewFontSize,
                                lineHeight = previewLineHeight,
                                textAlign = selectedAlignment.composeAlign,
                                fontFamily = selectedFont.fontFamily,
                                fontWeight = FontWeight.Medium,
                                color = selectedTheme.textColor,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "— ${shayari.author}",
                                fontSize = 13.sp,
                                fontStyle = FontStyle.Italic,
                                fontFamily = selectedFont.fontFamily,
                                color = selectedTheme.accentColor
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = DeepMidnight,
                                    border = BorderStroke(0.6.dp, selectedTheme.accentColor.copy(alpha = 0.8f)),
                                    modifier = Modifier.size(16.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.app_logo),
                                        contentDescription = "Kavya Setu Logo",
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                }
                                Text(
                                    text = "Kavya Setu • काव्यसेतु",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = selectedTheme.textColor.copy(alpha = 0.85f)
                                )
                            }

                            if (customSignature.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = selectedTheme.accentColor.copy(alpha = 0.15f),
                                    border = BorderStroke(0.8.dp, selectedTheme.accentColor.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "✍️ $customSignature",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = selectedTheme.accentColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Section: Verse Script / Language Selector
                Text(
                    text = "Card Verse Language & Script",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val langChoices = listOf(
                        "orig" to "✨ Original",
                        "en" to "🇬🇧 English",
                        "hi" to "🇮🇳 हिन्दी (Devanagari)",
                        "or" to "🇮🇳 ଓଡ଼ିଆ (Odia)"
                    )
                    langChoices.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedLanguageOption == code,
                            onClick = {
                                selectedLanguageOption = code
                                val updatedText = resolveCardExportVerseLines(shayari, code)
                                selectedFont = resolveDefaultCardFontChoice(updatedText, code)
                            },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.22f),
                                selectedLabelColor = AntiqueGold
                            ),
                            modifier = Modifier.testTag("card_lang_chip_$code")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Section: Custom Typography Style (Bundled Google Fonts for EN / HI / OR)
                Text(
                    text = "Custom Typography & Script Font",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardFontChoice.entries.forEach { font ->
                        FilterChip(
                            selected = selectedFont == font,
                            onClick = { selectedFont = font },
                            label = {
                                Text(
                                    text = "${font.title} (${font.scriptBadge})",
                                    fontFamily = font.fontFamily,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.22f),
                                selectedLabelColor = AntiqueGold
                            ),
                            modifier = Modifier.testTag("card_font_chip_${font.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Typography Size Scale & Alignment Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CardFontScale.entries.forEach { scaleOption ->
                        FilterChip(
                            selected = selectedFontScale == scaleOption,
                            onClick = { selectedFontScale = scaleOption },
                            label = { Text(scaleOption.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VelvetRose.copy(alpha = 0.22f),
                                selectedLabelColor = VelvetRose
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CardTextAlignment.entries.forEach { alignOption ->
                        FilterChip(
                            selected = selectedAlignment == alignOption,
                            onClick = { selectedAlignment = alignOption },
                            label = { Text("Align: ${alignOption.label}", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                                selectedLabelColor = AntiqueGold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Section: Canvas Format / Aspect Ratio
                Text(
                    text = "Canvas Format & Aspect Ratio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardAspectRatio.entries.forEach { ratio ->
                        FilterChip(
                            selected = selectedRatio == ratio,
                            onClick = { selectedRatio = ratio },
                            label = { Text("${ratio.title} (${ratio.tag})", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                                selectedLabelColor = AntiqueGold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Section: Ornamental Frame Style
                Text(
                    text = "Ornamental Frame Style",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrnamentalFrame.entries.forEach { frame ->
                        FilterChip(
                            selected = selectedFrame == frame,
                            onClick = { selectedFrame = frame },
                            label = { Text(frame.title, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                                selectedLabelColor = AntiqueGold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Section: Custom Pen Name / Takhallis Seal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Poet's Takhallus (Signature Seal)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = { showSignatureField = !showSignatureField }) {
                        Text(if (showSignatureField) "Done" else "Customize", color = AntiqueGold)
                    }
                }
                if (showSignatureField) {
                    OutlinedTextField(
                        value = customSignature,
                        onValueChange = { customSignature = it },
                        label = { Text("Signature Stamp / Pen Name") },
                        placeholder = { Text("e.g. 'Ghalib', 'Kabisurya', Your Name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Section: Card Themes
                Text(
                    text = "Card Theme",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardBackgroundTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = selectedTheme == theme && aiGeneratedBitmap == null,
                            onClick = {
                                selectedTheme = theme
                                aiGeneratedBitmap = null
                            },
                            label = { Text(theme.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                                selectedLabelColor = AntiqueGold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Section: AI Wallpaper Generator
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Gemini AI Ambient Wallpaper (1K / 2K / 4K)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                        }
                        Text(
                            text = "Generate ambient artwork tailored to this couplet's emotion.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Resolution:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            listOf("1K", "2K", "4K").forEach { res ->
                                FilterChip(
                                    selected = selectedResolution == res,
                                    onClick = { selectedResolution = res },
                                    label = { Text(res) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AntiqueGold,
                                        selectedLabelColor = DeepMidnight
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                scope.launch {
                                    isGeneratingAiImage = true
                                    aiImageError = null
                                    val result = GeminiClient.generateCardBackground(
                                        themeDescription = "Poetry background depicting ${shayari.emotion} and mystical warmth",
                                        imageSize = selectedResolution
                                    )
                                    result.onSuccess {
                                        aiGeneratedBitmap = it
                                        Toast.makeText(context, "Generated $selectedResolution aesthetic wallpaper!", Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        aiImageError = it.message ?: "Failed to generate AI image."
                                    }
                                    isGeneratingAiImage = false
                                }
                            },
                            enabled = !isGeneratingAiImage,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = DeepMidnight)
                        ) {
                            if (isGeneratingAiImage) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DeepMidnight, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generating $selectedResolution Artwork...")
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate $selectedResolution Background")
                            }
                        }

                        if (aiImageError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = aiImageError!!,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Primary Image Export & Share Row
                Button(
                    onClick = { exportAndShareImage() },
                    enabled = !isExportingImage,
                    colors = ButtonDefaults.buttonColors(containerColor = VelvetRose, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_share_card_image_btn")
                ) {
                    if (isExportingImage) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Rendering HD Poetry Card...")
                    } else {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export & Share Styled Image Card", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Direct One-Tap Social Media Image Share Launchers
                Text(
                    text = "Direct Share Image Card to Social Apps:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportAndShareImage("com.instagram.android", "Instagram") },
                        enabled = !isExportingImage,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, VelvetRose.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_card_instagram_btn")
                    ) {
                        Text("📸 Insta", fontSize = 11.sp, color = VelvetRose, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { exportAndShareImage("com.whatsapp", "WhatsApp") },
                        enabled = !isExportingImage,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_card_whatsapp_btn")
                    ) {
                        Text("💬 WhatsApp", fontSize = 11.sp, color = Color(0xFF25D366), maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { exportAndShareImage("com.twitter.android", "X (Twitter)") },
                        enabled = !isExportingImage,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_card_twitter_btn")
                    ) {
                        Text("🐦 X", fontSize = 11.sp, color = AntiqueGold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { exportAndShareImage("org.telegram.messenger", "Telegram") },
                        enabled = !isExportingImage,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, Color(0xFF2AABEE).copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_card_telegram_btn")
                    ) {
                        Text("✈️ Telegram", fontSize = 11.sp, color = Color(0xFF2AABEE), maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Save HD PNG to Gallery & Copy Formatted Text Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportAndSaveToGallery() },
                        enabled = !isExportingImage,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_card_gallery_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save HD Image", color = AntiqueGold, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val formatted = "✨ *$activeVerseLines*\n\n— ${shayari.author}\n\n— Watermark: Kavya Setu • काव्यसेतु\n#KavyaSetu #Poetry #${shayari.emotion}"
                            clipboard.setPrimaryClip(ClipData.newPlainText("Formatted Card", formatted))
                            Toast.makeText(context, "Card text copied with Kavya Setu watermark!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_card_text_btn")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Text", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
