package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.example.util.AppLocaleManager
import com.example.util.UiLocale

val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalUiLocale = staticCompositionLocalOf { UiLocale.ENGLISH }

val KavyaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

private val DarkColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = DeepMidnight,
    primaryContainer = Color(0xFF33270F),
    onPrimaryContainer = ChampagneGold,
    secondary = VelvetRose,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF471225),
    onSecondaryContainer = RoseSoft,
    tertiary = MysticTealSoft,
    onTertiary = DeepMidnight,
    tertiaryContainer = Color(0xFF10302E),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = DeepMidnight,
    onBackground = IvoryWhite,
    surface = RoyalPlum,
    onSurface = IvoryWhite,
    surfaceVariant = SurfaceCardDark,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = Color(0xFF07060D),
    surfaceContainerLow = Color(0xFF120F1F),
    surfaceContainer = RoyalPlum,
    surfaceContainerHigh = SurfaceCardDark,
    surfaceContainerHighest = CharcoalElevated,
    outline = SurfaceCardBorder,
    outlineVariant = Color(0xFF27213D)
)

private val LightColorScheme = lightColorScheme(
    primary = DarkGold,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6E7C1),
    onPrimaryContainer = Color(0xFF2D1E03),
    secondary = VelvetRose,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDCE5),
    onSecondaryContainer = Color(0xFF43041A),
    tertiary = MysticTeal,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6F3F2),
    onTertiaryContainer = Color(0xFF0A3636),
    background = ParchmentLight,
    onBackground = ParchmentText,
    surface = ParchmentSurface,
    onSurface = ParchmentText,
    surfaceVariant = ParchmentCard,
    onSurfaceVariant = WarmUmber,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ParchmentLight,
    surfaceContainer = ParchmentSurface,
    surfaceContainerHigh = Color(0xFFECE3D3),
    surfaceContainerHighest = Color(0xFFE4D8C5),
    outline = Color(0xFFD4C6B0),
    outlineVariant = Color(0xFFE6DCCB)
)

@Composable
fun ShayariTheme(
    darkTheme: Boolean = true, // Default to poetic luxury dark mode
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val raatMehfilConfig by com.example.data.local.RaatMehfilManager.themeConfig.collectAsState()
    val circadianState by com.example.data.local.CircadianThemeManager.themeState.collectAsState()
    val activeLocale by AppLocaleManager.currentLocale.collectAsState()
    val localeTypography = remember(activeLocale) { typographyForLocale(activeLocale) }
    val isNocturnal = darkTheme

    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isNocturnal) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isNocturnal -> DarkColorScheme
        else -> LightColorScheme
    }

    val phase = circadianState.activePhase
    val finalColorScheme = when {
        isNocturnal && raatMehfilConfig.amberCandleGlow -> {
            baseScheme.copy(
                primary = Color(0xFFF3D279),
                background = Color(0xFF130D08),
                surface = Color(0xFF1D150F),
                surfaceVariant = Color(0xFF261C15),
                surfaceContainerHigh = Color(0xFF2D2119),
                outline = Color(0xFF473526)
            )
        }
        isNocturnal -> {
            baseScheme.copy(
                primary = phase.darkPrimary,
                background = phase.darkBackground,
                surface = phase.darkSurface,
                surfaceVariant = phase.darkSurfaceVariant
            )
        }
        else -> {
            baseScheme.copy(
                primary = phase.lightPrimary,
                background = phase.lightBackground,
                surface = phase.lightSurface,
                surfaceVariant = phase.lightSurfaceVariant
            )
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides isNocturnal,
        LocalUiLocale provides activeLocale,
        LocalLayoutDirection provides activeLocale.layoutDirection
    ) {
        MaterialTheme(
            colorScheme = finalColorScheme,
            typography = localeTypography,
            shapes = KavyaShapes,
            content = content
        )
    }
}

// Keep alias for compatibility with template
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    ShayariTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
