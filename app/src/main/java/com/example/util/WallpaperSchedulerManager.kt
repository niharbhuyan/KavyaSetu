package com.example.util

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.ShayariEntity
import com.example.data.model.Shayari
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class KavyaWallpaperTheme(
    val code: String,
    val label: String,
    val subtitle: String,
    val innerHex: String,
    val midHex: String,
    val outerHex: String,
    val accentHex: String
) {
    AUTO_TIME_OF_DAY(
        code = "auto",
        label = "Auto Time-of-Day",
        subtitle = "Prabhat dawn, Shaam dusk & Raat midnight shift automatically",
        innerHex = "#180D26",
        midHex = "#0C0614",
        outerHex = "#000000",
        accentHex = "#D4AF37"
    ),
    PRABHAT_MORNING(
        code = "prabhat",
        label = "Prabhat Dawn",
        subtitle = "Warm saffron-violet sunrise aura",
        innerHex = "#3A1C35",
        midHex = "#1D0E21",
        outerHex = "#09040C",
        accentHex = "#F5C26B"
    ),
    SHAAM_GHAZAL(
        code = "shaam",
        label = "Shaam-e-Ghazal",
        subtitle = "Crimson rose & molten amber twilight",
        innerHex = "#38121E",
        midHex = "#1D0910",
        outerHex = "#050204",
        accentHex = "#E8B968"
    ),
    RAAT_MEHFIL(
        code = "raat",
        label = "Raat Ki Mehfil",
        subtitle = "4K True-Black AMOLED midnight sapphire",
        innerHex = "#180D26",
        midHex = "#0C0614",
        outerHex = "#000000",
        accentHex = "#D4AF37"
    );

    companion object {
        fun fromCode(code: String?): KavyaWallpaperTheme =
            entries.firstOrNull { it.code == code } ?: AUTO_TIME_OF_DAY
    }
}

/**
 * Automated 4K Kavya Lock-Screen & Home-Screen Wallpaper Scheduler.
 * Renders 1440x3200 QHD+/4K calligraphy wallpapers matching the poet's chosen or time-of-day theme.
 */
object WallpaperSchedulerManager {
    private const val TAG = "WallpaperScheduler"
    private const val PREFS_NAME = "kavya_wallpaper_scheduler_prefs"
    private const val KEY_ENABLED = "auto_wallpaper_enabled"
    private const val KEY_THEME = "wallpaper_theme_mode"
    private const val KEY_TARGET_FLAG = "wallpaper_target_flag"
    private const val KEY_LAST_APPLIED_MS = "last_wallpaper_applied_ms"
    private const val KEY_LAST_THEME_RESOLVED = "last_wallpaper_theme_resolved"
    private const val KEY_LAST_POET = "last_wallpaper_poet"

    private const val WIDTH_4K = 1440
    private const val HEIGHT_4K = 3200
    private const val MIN_ROTATION_INTERVAL_MS = 6L * 60L * 60L * 1000L // 6 hours

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isAutoScheduleEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setAutoScheduleEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getThemeMode(context: Context): KavyaWallpaperTheme =
        KavyaWallpaperTheme.fromCode(prefs(context).getString(KEY_THEME, KavyaWallpaperTheme.AUTO_TIME_OF_DAY.code))

    fun setThemeMode(context: Context, theme: KavyaWallpaperTheme) {
        prefs(context).edit().putString(KEY_THEME, theme.code).apply()
    }

    fun getTargetFlag(context: Context): Int =
        prefs(context).getInt(KEY_TARGET_FLAG, WallpaperManager.FLAG_LOCK)

    fun setTargetFlag(context: Context, flag: Int) {
        prefs(context).edit().putInt(KEY_TARGET_FLAG, flag).apply()
    }

    fun getLastAppliedSummary(context: Context): String {
        val p = prefs(context)
        val ts = p.getLong(KEY_LAST_APPLIED_MS, 0L)
        if (ts == 0L) return "Not auto-applied yet"
        val poet = p.getString(KEY_LAST_POET, "Classical") ?: "Classical"
        val theme = p.getString(KEY_LAST_THEME_RESOLVED, "4K Mehfil") ?: "4K Mehfil"
        return "Last set: $theme • $poet"
    }

    fun resolveEffectiveTheme(mode: KavyaWallpaperTheme): KavyaWallpaperTheme {
        if (mode != KavyaWallpaperTheme.AUTO_TIME_OF_DAY) return mode
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> KavyaWallpaperTheme.PRABHAT_MORNING
            in 12..18 -> KavyaWallpaperTheme.SHAAM_GHAZAL
            else -> KavyaWallpaperTheme.RAAT_MEHFIL
        }
    }

    fun renderThemed4KWallpaper(shayari: Shayari, mode: KavyaWallpaperTheme): Bitmap {
        val effective = resolveEffectiveTheme(mode)
        val bitmap = Bitmap.createBitmap(WIDTH_4K, HEIGHT_4K, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint().apply {
            shader = RadialGradient(
                WIDTH_4K / 2f,
                HEIGHT_4K * 0.42f,
                HEIGHT_4K * 0.68f,
                intArrayOf(
                    Color.parseColor(effective.innerHex),
                    Color.parseColor(effective.midHex),
                    Color.parseColor(effective.outerHex)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH_4K.toFloat(), HEIGHT_4K.toFloat(), bgPaint)

        val accentInt = Color.parseColor(effective.accentHex)
        val borderPaint = Paint().apply {
            color = accentInt
            style = Paint.Style.STROKE
            strokeWidth = 4f
            isAntiAlias = true
        }
        val innerBorderPaint = Paint().apply {
            color = accentInt
            alpha = 110
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        val mOuter = 56f
        val mInner = 78f
        canvas.drawRoundRect(RectF(mOuter, mOuter, WIDTH_4K - mOuter, HEIGHT_4K - mOuter), 32f, 32f, borderPaint)
        canvas.drawRoundRect(RectF(mInner, mInner, WIDTH_4K - mInner, HEIGHT_4K - mInner), 22f, 22f, innerBorderPaint)

        val crestPaint = TextPaint().apply {
            color = accentInt
            textSize = 44f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("✦  K A V Y A   S E T U  •  4K  ✦", WIDTH_4K / 2f, 220f, crestPaint)

        val subCrestPaint = TextPaint().apply {
            color = Color.parseColor("#C7B596")
            textSize = 30f
            typeface = Typeface.SERIF
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(effective.label, WIDTH_4K / 2f, 276f, subCrestPaint)

        val textPaint = TextPaint().apply {
            color = Color.parseColor("#FFF8E7")
            textSize = 76f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(12f, 0f, 6f, Color.parseColor("#99000000"))
        }
        val contentWidth = WIDTH_4K - 260
        val textLayout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(shayari.lines, 0, shayari.lines.length, textPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(30f, 1.4f)
                .setIncludePad(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            StaticLayout(shayari.lines, textPaint, contentWidth, Layout.Alignment.ALIGN_CENTER, 1.4f, 30f, true)
        }
        val textTop = HEIGHT_4K * 0.40f - (textLayout.height / 2f)
        canvas.save()
        canvas.translate(130f, textTop)
        textLayout.draw(canvas)
        canvas.restore()

        val poetPaint = TextPaint().apply {
            color = accentInt
            textSize = 54f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val poetY = textTop + textLayout.height + 92f
        canvas.drawText("— ${shayari.poet} —", WIDTH_4K / 2f, poetY, poetPaint)

        if (shayari.translationEnglish.isNotBlank()) {
            val transPaint = TextPaint().apply {
                color = Color.parseColor("#E0D6C5")
                textSize = 40f
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                isAntiAlias = true
            }
            val transLayout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                StaticLayout.Builder.obtain(shayari.translationEnglish, 0, shayari.translationEnglish.length, transPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(18f, 1.3f)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                StaticLayout(shayari.translationEnglish, transPaint, contentWidth, Layout.Alignment.ALIGN_CENTER, 1.3f, 18f, true)
            }
            canvas.save()
            canvas.translate(130f, poetY + 68f)
            transLayout.draw(canvas)
            canvas.restore()
        }

        val sealY = HEIGHT_4K - 280f
        canvas.drawCircle(WIDTH_4K / 2f, sealY, 72f, borderPaint)
        val sealTextPaint = TextPaint().apply {
            color = accentInt
            textSize = 26f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("शाही मोहर", WIDTH_4K / 2f, sealY - 4f, sealTextPaint)
        canvas.drawText("काव्यसेतु", WIDTH_4K / 2f, sealY + 30f, sealTextPaint)

        return bitmap
    }

    suspend fun applyScheduledWallpaperNow(
        context: Context,
        shayari: Shayari,
        mode: KavyaWallpaperTheme = getThemeMode(context),
        targetFlag: Int = getTargetFlag(context)
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val effective = resolveEffectiveTheme(mode)
            val bitmap = renderThemed4KWallpaper(shayari, mode)
            val success = ShayariWallpaperHelper.applyWallpaper(context, bitmap, targetFlag)
            if (success) {
                prefs(context).edit()
                    .putLong(KEY_LAST_APPLIED_MS, System.currentTimeMillis())
                    .putString(KEY_LAST_THEME_RESOLVED, effective.label)
                    .putString(KEY_LAST_POET, shayari.poet)
                    .apply()
            }
            success
        } catch (e: Exception) {
            Log.w(TAG, "Scheduled wallpaper apply note: ${e.message}")
            false
        }
    }

    suspend fun runScheduledWallpaperUpdate(
        context: Context,
        database: AppDatabase,
        force: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        if (!force && !isAutoScheduleEnabled(context)) return@withContext false

        val p = prefs(context)
        val lastMs = p.getLong(KEY_LAST_APPLIED_MS, 0L)
        val mode = getThemeMode(context)
        val effective = resolveEffectiveTheme(mode)
        val lastResolved = p.getString(KEY_LAST_THEME_RESOLVED, "")
        val isDue = force ||
            (System.currentTimeMillis() - lastMs >= MIN_ROTATION_INTERVAL_MS) ||
            (lastResolved != effective.label)

        if (!isDue) return@withContext false

        val entities = database.shayariDao().getAllApprovedShayaris().first()
        val chosen = if (entities.isNotEmpty()) {
            val hourBucket = (System.currentTimeMillis() / (1000L * 60L * 60L)).toInt()
            entities[kotlin.math.abs(hourBucket) % entities.size].toDomain()
        } else {
            Shayari(
                id = "sched_default",
                lines = "सितारों से आगे जहाँ और भी हैं,\nअभी इश्क़ के इम्तिहाँ और भी हैं।",
                author = "Allama Iqbal",
                language = "hindi",
                emotion = "hausla",
                translationEnglish = "Beyond the stars lie worlds unseen; more trials of passion still remain."
            )
        }
        applyScheduledWallpaperNow(context, chosen, mode, getTargetFlag(context))
    }
}
