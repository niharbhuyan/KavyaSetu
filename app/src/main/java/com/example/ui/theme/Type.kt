package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.util.UiLocale

// =========================================================================
// Bundled Editorial & Multilingual Typography Families (local res/font/*.ttf)
// =========================================================================

val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val CormorantGaramondFontFamily = FontFamily(
    Font(R.font.cormorant_garamond, FontWeight.Normal),
    Font(R.font.cormorant_garamond, FontWeight.Medium),
    Font(R.font.cormorant_garamond, FontWeight.SemiBold),
    Font(R.font.cormorant_garamond, FontWeight.Bold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

// Devanagari (Hindi) bundled script families
val NotoSerifDevanagariFontFamily = FontFamily(
    Font(R.font.noto_serif_devanagari, FontWeight.Normal),
    Font(R.font.noto_serif_devanagari, FontWeight.Medium),
    Font(R.font.noto_serif_devanagari, FontWeight.SemiBold),
    Font(R.font.noto_serif_devanagari, FontWeight.Bold)
)

val NotoSansDevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari, FontWeight.Bold)
)

// Odia (Oriya) bundled script families
val NotoSerifOriyaFontFamily = FontFamily(
    Font(R.font.noto_serif_oriya, FontWeight.Normal),
    Font(R.font.noto_serif_oriya, FontWeight.Medium),
    Font(R.font.noto_serif_oriya, FontWeight.SemiBold),
    Font(R.font.noto_serif_oriya, FontWeight.Bold)
)

val NotoSansOriyaFontFamily = FontFamily(
    Font(R.font.noto_sans_oriya, FontWeight.Normal),
    Font(R.font.noto_sans_oriya, FontWeight.Medium),
    Font(R.font.noto_sans_oriya, FontWeight.SemiBold),
    Font(R.font.noto_sans_oriya, FontWeight.Bold)
)

/**
 * Inspects rendered text Unicode blocks first, falling back to language metadata,
 * so Devanagari (`hi`) and Odia (`or`) text ALWAYS receives its native bundled script font.
 */
fun detectScriptCode(text: String, fallbackLanguage: String? = null): String {
    var hasDevanagari = false
    var hasOdia = false
    var hasArabicUrdu = false
    for (ch in text) {
        val code = ch.code
        if (code in 0x0B00..0x0B7F) {
            hasOdia = true
            break
        }
        if (code in 0x0900..0x097F) {
            hasDevanagari = true
        }
        if (code in 0x0600..0x06FF || code in 0x0750..0x077F || code in 0xFB50..0xFDFF || code in 0xFE70..0xFEFF) {
            hasArabicUrdu = true
        }
    }
    if (hasOdia) return "or"
    if (hasDevanagari) return "hi"
    if (hasArabicUrdu) return "ur"
    return when (fallbackLanguage?.trim()?.lowercase()) {
        "hi", "hindi", "deva", "devanagari" -> "hi"
        "or", "odia", "oriya", "orya" -> "or"
        "ur", "urdu", "ar", "arabic", "arab" -> "ur"
        else -> "en"
    }
}

/**
 * Dynamically determines the reading [TextDirection] for rendered poetry or UI copy:
 * RTL for Perso-Arabic/Urdu script lines, and LTR for English, Hindi (Devanagari), and Odia scripts.
 */
fun resolveScriptTextDirection(
    text: String,
    fallbackLanguage: String? = null
): TextDirection {
    val script = detectScriptCode(text, fallbackLanguage)
    return if (script == "ur") TextDirection.Rtl else TextDirection.Ltr
}

/**
 * Resolves the appropriate bundled [FontFamily] for poetry or UI text based on script (`en`, `hi`, `or`)
 * and user-selected typographic style (`serif`, `sans`, `mono`, `cursive`).
 */
fun resolveScriptFontFamily(
    scriptOrLanguage: String?,
    styleType: String = "serif",
    isDisplayHeading: Boolean = false
): FontFamily {
    val script = when (scriptOrLanguage?.trim()?.lowercase()) {
        "hi", "hindi", "deva", "devanagari" -> "hi"
        "or", "odia", "oriya", "orya" -> "or"
        else -> "en"
    }
    val normalizedStyle = styleType.trim().lowercase()
    return when (script) {
        "hi" -> when (normalizedStyle) {
            "sans" -> NotoSansDevanagariFontFamily
            "mono" -> NotoSansDevanagariFontFamily
            else -> NotoSerifDevanagariFontFamily
        }
        "or" -> when (normalizedStyle) {
            "sans" -> NotoSansOriyaFontFamily
            "mono" -> NotoSansOriyaFontFamily
            else -> NotoSerifOriyaFontFamily
        }
        else -> when (normalizedStyle) {
            "sans" -> PlusJakartaSansFontFamily
            "mono" -> JetBrainsMonoFontFamily
            "cursive" -> FontFamily.Cursive
            else -> if (isDisplayHeading) PlayfairDisplayFontFamily else CormorantGaramondFontFamily
        }
    }
}

/**
 * Ensures generous vertical line height for Devanagari matras and Odia conjunct loops.
 */
fun resolveScriptLineHeightMultiplier(
    scriptOrLanguage: String?,
    baseMultiplier: Float = 1.45f
): Float {
    return when (scriptOrLanguage?.trim()?.lowercase()) {
        "or", "odia", "oriya", "orya" -> maxOf(baseMultiplier, 1.66f)
        "hi", "hindi", "deva", "devanagari" -> maxOf(baseMultiplier, 1.58f)
        else -> baseMultiplier
    }
}

/**
 * Produces a complete Material 3 [Typography] table tailored for English (Latin),
 * Hindi (Devanagari), or Odia (Oriya) with proper line-heights and zero glyph clipping.
 */
fun typographyForLocale(locale: UiLocale): Typography {
    val displayFont = when (locale) {
        UiLocale.HINDI -> NotoSerifDevanagariFontFamily
        UiLocale.ODIA -> NotoSerifOriyaFontFamily
        UiLocale.ENGLISH -> PlayfairDisplayFontFamily
    }
    val poemBodyFont = when (locale) {
        UiLocale.HINDI -> NotoSerifDevanagariFontFamily
        UiLocale.ODIA -> NotoSerifOriyaFontFamily
        UiLocale.ENGLISH -> CormorantGaramondFontFamily
    }
    val uiSansFont = when (locale) {
        UiLocale.HINDI -> NotoSansDevanagariFontFamily
        UiLocale.ODIA -> NotoSansOriyaFontFamily
        UiLocale.ENGLISH -> PlusJakartaSansFontFamily
    }
    val lhScale = when (locale) {
        UiLocale.ODIA -> 1.18f
        UiLocale.HINDI -> 1.12f
        UiLocale.ENGLISH -> 1.0f
    }

    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = (42f * lhScale).sp,
            letterSpacing = if (locale == UiLocale.ENGLISH) (-0.25).sp else 0.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = (38f * lhScale).sp,
            letterSpacing = if (locale == UiLocale.ENGLISH) (-0.2).sp else 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 23.sp,
            lineHeight = (32f * lhScale).sp,
            letterSpacing = 0.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = (28f * lhScale).sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = (27f * lhScale).sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = uiSansFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = (22f * lhScale).sp,
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontFamily = uiSansFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = (19f * lhScale).sp,
            letterSpacing = 0.15.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = poemBodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            lineHeight = (30f * lhScale).sp,
            letterSpacing = if (locale == UiLocale.ENGLISH) 0.35.sp else 0.15.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = uiSansFont,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = (21f * lhScale).sp,
            letterSpacing = 0.15.sp
        ),
        bodySmall = TextStyle(
            fontFamily = uiSansFont,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = (18f * lhScale).sp,
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontFamily = uiSansFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = (19f * lhScale).sp,
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = uiSansFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = (16f * lhScale).sp,
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = uiSansFont,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            lineHeight = (15f * lhScale).sp,
            letterSpacing = 0.25.sp
        )
    )
}

val Typography = typographyForLocale(UiLocale.ENGLISH)
