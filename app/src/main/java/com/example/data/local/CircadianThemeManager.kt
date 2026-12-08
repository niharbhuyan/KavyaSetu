package com.example.data.local

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

/**
 * Smart Circadian Sanctuary Phases that dynamically tune Kavya Setu's poetic atmosphere
 * (primary accent warmth, surface undertones, and suggested ambient soundscape) across the day.
 */
enum class CircadianPhase(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val darkPrimary: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkSurfaceVariant: Color,
    val lightPrimary: Color,
    val lightBackground: Color,
    val lightSurface: Color,
    val lightSurfaceVariant: Color,
    val suggestedAmbientId: String
) {
    SUBAH_BANARAS(
        id = "subah",
        title = "Subah-e-Banaras",
        subtitle = "Dawn Saffron & Morning Breeze (5 AM – 11 AM)",
        emoji = "🌅",
        darkPrimary = Color(0xFFF2B84B),
        darkBackground = Color(0xFF0E0B14),
        darkSurface = Color(0xFF171221),
        darkSurfaceVariant = Color(0xFF20192D),
        lightPrimary = Color(0xFFB5690E),
        lightBackground = Color(0xFFFAF3E3),
        lightSurface = Color(0xFFFFF8EC),
        lightSurfaceVariant = Color(0xFFF3E6CC),
        suggestedAmbientId = "TANPURA"
    ),
    DOPHAHAR_AWADH(
        id = "dophahar",
        title = "Dophahar Sanctuary",
        subtitle = "Sunlit Sandstone & Brass (11 AM – 5 PM)",
        emoji = "☀️",
        darkPrimary = Color(0xFFD9AE4C),
        darkBackground = Color(0xFF0B0D14),
        darkSurface = Color(0xFF131622),
        darkSurfaceVariant = Color(0xFF1B1F2E),
        lightPrimary = Color(0xFF8C5A08),
        lightBackground = Color(0xFFF6EFE2),
        lightSurface = Color(0xFFFCF7EE),
        lightSurfaceVariant = Color(0xFFEDE2CE),
        suggestedAmbientId = "TEMPLE_BELL"
    ),
    SHAAM_AWADH(
        id = "shaam",
        title = "Shaam-e-Awadh",
        subtitle = "Twilight Rosewood & Copper (5 PM – 9 PM)",
        emoji = "🌇",
        darkPrimary = Color(0xFFE89868),
        darkBackground = Color(0xFF120B16),
        darkSurface = Color(0xFF1C1222),
        darkSurfaceVariant = Color(0xFF26192D),
        lightPrimary = Color(0xFF9C3D52),
        lightBackground = Color(0xFFF8ECEB),
        lightSurface = Color(0xFFFFF6F5),
        lightSurfaceVariant = Color(0xFFF0DCDA),
        suggestedAmbientId = "MONSOON_RAIN"
    ),
    SHAB_MEHFIL(
        id = "shab",
        title = "Shab-e-Mehfil",
        subtitle = "Midnight Indigo & Antique Gold (9 PM – 5 AM)",
        emoji = "🌙",
        darkPrimary = Color(0xFFD4AF37),
        darkBackground = Color(0xFF090810),
        darkSurface = Color(0xFF120F1F),
        darkSurfaceVariant = Color(0xFF1A162B),
        lightPrimary = Color(0xFF7B5B13),
        lightBackground = Color(0xFFF2EDE4),
        lightSurface = Color(0xFFFAF6EE),
        lightSurfaceVariant = Color(0xFFE7DFCF),
        suggestedAmbientId = "NIGHT_WHISPERS"
    )
}

data class CircadianThemeState(
    val autoEnabled: Boolean = true,
    val selectedOverridePhase: CircadianPhase? = null,
    val activePhase: CircadianPhase = CircadianPhase.SHAB_MEHFIL,
    val lastUpdatedHour: Int = 0
)

object CircadianThemeManager {
    private const val PREFS_NAME = "kavya_circadian_theme_prefs"
    private const val KEY_AUTO_ENABLED = "circadian_auto_enabled"
    private const val KEY_OVERRIDE_ID = "circadian_override_id"

    private val _themeState = MutableStateFlow(computeInitialState())
    val themeState: StateFlow<CircadianThemeState> = _themeState.asStateFlow()

    private fun computeInitialState(): CircadianThemeState {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return CircadianThemeState(
            autoEnabled = true,
            selectedOverridePhase = null,
            activePhase = phaseForHour(hour),
            lastUpdatedHour = hour
        )
    }

    fun phaseForHour(hour: Int): CircadianPhase = when (hour) {
        in 5..10 -> CircadianPhase.SUBAH_BANARAS
        in 11..16 -> CircadianPhase.DOPHAHAR_AWADH
        in 17..20 -> CircadianPhase.SHAAM_AWADH
        else -> CircadianPhase.SHAB_MEHFIL
    }

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val autoEnabled = prefs.getBoolean(KEY_AUTO_ENABLED, true)
        val overrideId = prefs.getString(KEY_OVERRIDE_ID, null)
        val overridePhase = CircadianPhase.entries.firstOrNull { it.id == overrideId }
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val active = if (!autoEnabled && overridePhase != null) overridePhase else phaseForHour(hour)
        _themeState.value = CircadianThemeState(
            autoEnabled = autoEnabled,
            selectedOverridePhase = overridePhase,
            activePhase = active,
            lastUpdatedHour = hour
        )
    }

    fun setAutoMode(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_ENABLED, enabled).apply()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val override = _themeState.value.selectedOverridePhase
        val active = if (enabled || override == null) phaseForHour(hour) else override
        _themeState.value = _themeState.value.copy(
            autoEnabled = enabled,
            activePhase = active,
            lastUpdatedHour = hour
        )
    }

    fun selectManualPhase(context: Context, phase: CircadianPhase) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_AUTO_ENABLED, false)
            .putString(KEY_OVERRIDE_ID, phase.id)
            .apply()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        _themeState.value = CircadianThemeState(
            autoEnabled = false,
            selectedOverridePhase = phase,
            activePhase = phase,
            lastUpdatedHour = hour
        )
    }

    fun refreshCurrentPhase() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val current = _themeState.value
        val active = if (current.autoEnabled || current.selectedOverridePhase == null) {
            phaseForHour(hour)
        } else {
            current.selectedOverridePhase
        }
        _themeState.value = current.copy(
            activePhase = active,
            lastUpdatedHour = hour
        )
    }
}
