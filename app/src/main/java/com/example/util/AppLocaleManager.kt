package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.Language
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Supported UI and content primary languages (`en`, `hi`, `or`) with script metadata
 * and script-aware line-height scaling to avoid clipping Devanagari matras or Odia conjuncts.
 */
enum class UiLocale(
    val code: String,
    val nativeLabel: String,
    val shortBadge: String,
    val isoScript: String,
    val lineHeightMultiplier: Float,
    val contentLanguage: Language
) {
    ENGLISH(
        code = "en",
        nativeLabel = "English",
        shortBadge = "EN",
        isoScript = "Latn",
        lineHeightMultiplier = 1.38f,
        contentLanguage = Language.ENGLISH
    ),
    HINDI(
        code = "hi",
        nativeLabel = "हिन्दी",
        shortBadge = "हि",
        isoScript = "Deva",
        lineHeightMultiplier = 1.58f,
        contentLanguage = Language.HINDI
    ),
    ODIA(
        code = "or",
        nativeLabel = "ଓଡ଼ିଆ",
        shortBadge = "ଓ",
        isoScript = "Orya",
        lineHeightMultiplier = 1.64f,
        contentLanguage = Language.ODIA
    );

    companion object {
        fun fromCode(code: String?): UiLocale {
            return entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: ENGLISH
        }
    }
}

/**
 * Finds the hosting [Activity] safely by unwrapping any [ContextWrapper] chain.
 */
fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Manages instant, zero-restart UI localization across English (`en`), Hindi (`hi`), and Odia (`or`).
 * Keeps the hosting `Activity` intact inside `LocalContext` (so Jetpack Compose Dialogs, Windows,
 * and CredentialManager never fail with "Unable to add window -- token null") while resolving
 * localized strings from `res/values`, `res/values-hi`, and `res/values-or`.
 */
object AppLocaleManager {
    private const val PREFS_NAME = "kavya_setu_locale_prefs"
    private const val KEY_UI_LOCALE = "selected_ui_locale_code"

    private val _currentLocale = MutableStateFlow(UiLocale.ENGLISH)
    val currentLocale: StateFlow<UiLocale> = _currentLocale.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedCode = prefs.getString(KEY_UI_LOCALE, null)
        val initial = if (savedCode != null) {
            UiLocale.fromCode(savedCode)
        } else {
            val sysLang = Locale.getDefault().language
            UiLocale.fromCode(sysLang)
        }
        _currentLocale.value = initial
    }

    fun setUiLocale(context: Context, locale: UiLocale) {
        _currentLocale.value = locale
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_UI_LOCALE, locale.code)
            .apply()
    }

    fun cycleNextLocale(context: Context): UiLocale {
        val all = UiLocale.entries
        val nextIndex = (all.indexOf(_currentLocale.value) + 1) % all.size
        val next = all[nextIndex]
        setUiLocale(context, next)
        return next
    }

    /**
     * Creates a configuration-wrapped Context for resolving localized string resources
     * from `values`, `values-hi`, or `values-or` without replacing the Activity window context.
     */
    fun createLocalizedContext(baseContext: Context, locale: UiLocale): Context {
        val javaLocale = Locale.forLanguageTag(locale.code)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(javaLocale)
        return baseContext.createConfigurationContext(config)
    }

    fun getString(context: Context, @StringRes resId: Int, locale: UiLocale = _currentLocale.value): String {
        return runCatching {
            createLocalizedContext(context, locale).resources.getString(resId)
        }.getOrElse {
            context.resources.getString(resId)
        }
    }
}

/**
 * Reactive Composable helper that resolves `@StringRes` from `values`, `values-hi`, or `values-or`
 * immediately when [AppLocaleManager.currentLocale] changes, while keeping `LocalContext.current`
 * bound to the hosting `MainActivity` window token.
 */
@Composable
fun localizedStringResource(@StringRes id: Int): String {
    val context = LocalContext.current
    val locale by AppLocaleManager.currentLocale.collectAsState()
    return remember(context, locale, id) {
        AppLocaleManager.getString(context, id, locale)
    }
}
