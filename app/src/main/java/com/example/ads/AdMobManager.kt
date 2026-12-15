package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Live Google AdMob Manager for Kavya Setu (काव्यसेतु).
 *
 * Configures:
 * - AdMob App ID: ca-app-pub-4880243637225183~8845456827
 * - Banner Production Unit ID: ca-app-pub-4880243637225183/2356459074
 * - Interstitial Production Unit ID: ca-app-pub-4880243637225183/5518129837
 *
 * Automatically serves Google's official test ad units in debug/emulator builds to protect
 * the publisher account from invalid clicks, and gracefully falls back to an unobtrusive
 * house banner if offline, in Compose Preview, or during Robolectric JVM tests.
 */
object AdMobManager {
    private const val TAG = "AdMobManager"

    const val APP_ID = "ca-app-pub-4880243637225183~8845456827"
    const val PUBLISHER_ID = "ca-app-pub-4880243637225183"

    // Google Official Test Ad Unit IDs (used automatically in DEBUG & Emulator builds)
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    // Kavya Setu Production Ad Unit IDs
    const val PRODUCTION_BANNER_AD_UNIT_ID = "ca-app-pub-4880243637225183/2356459074"
    const val PRODUCTION_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-4880243637225183/5518129837"

    // Respectful interstitial cadence: at most once every 4 poem detail views AND 3-minute cooldown
    const val INTERSTITIAL_FREQUENCY_INTERVAL = 4
    const val INTERSTITIAL_MIN_COOLDOWN_MS = 180_000L

    private val isInitialized = AtomicBoolean(false)
    private val isLoadingInterstitial = AtomicBoolean(false)
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    @Volatile
    private var loadedInterstitialAd: InterstitialAd? = null

    @Volatile
    private var poemDetailDismissCount: Int = 0

    @Volatile
    private var lastInterstitialShownMs: Long = 0L

    private val isRobolectric: Boolean
        get() = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    /**
     * Detects virtualized Android emulators (Cuttlefish, Goldfish, Ranchu, Genymotion, AVD)
     * independently of BuildConfig.DEBUG so debug builds on real phones still load live test ads,
     * while virtualized emulators avoid Chromium WebView variations_seed_loader errors.
     */
    val isEmulatorDevice: Boolean by lazy {
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.FINGERPRINT.contains("emulator", ignoreCase = true) ||
            Build.FINGERPRINT.contains("cuttlefish", ignoreCase = true) ||
            Build.FINGERPRINT.equals("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("google_sdk", ignoreCase = true) ||
            Build.MODEL.contains("sdk_gphone", ignoreCase = true) ||
            Build.MODEL.contains("Emulator", ignoreCase = true) ||
            Build.MODEL.contains("Android SDK built for", ignoreCase = true) ||
            Build.MODEL.contains("Cuttlefish", ignoreCase = true) ||
            Build.MANUFACTURER.contains("Genymotion", ignoreCase = true) ||
            Build.HARDWARE.contains("goldfish", ignoreCase = true) ||
            Build.HARDWARE.contains("ranchu", ignoreCase = true) ||
            Build.HARDWARE.contains("cutf", ignoreCase = true) ||
            Build.HARDWARE.contains("vsoc", ignoreCase = true) ||
            Build.HARDWARE.contains("emu", ignoreCase = true) ||
            Build.HARDWARE.contains("qemu", ignoreCase = true) ||
            Build.PRODUCT.contains("sdk", ignoreCase = true) ||
            Build.PRODUCT.contains("google_sdk", ignoreCase = true) ||
            Build.PRODUCT.contains("cf_", ignoreCase = true) ||
            Build.PRODUCT.contains("cvd", ignoreCase = true) ||
            Build.PRODUCT.contains("aosp_", ignoreCase = true) ||
            Build.PRODUCT.contains("vbox", ignoreCase = true) ||
            Build.PRODUCT.contains("emulator", ignoreCase = true) ||
            Build.BOARD.contains("goldfish", ignoreCase = true) ||
            Build.BOARD.contains("cutf", ignoreCase = true) ||
            Build.BOARD.contains("vsoc", ignoreCase = true) ||
            Build.BRAND.startsWith("generic", ignoreCase = true) ||
            Build.DEVICE.startsWith("generic", ignoreCase = true) ||
            Build.DEVICE.contains("vsoc", ignoreCase = true) ||
            Build.DEVICE.contains("emulator", ignoreCase = true) ||
            Build.DEVICE.contains("emu", ignoreCase = true) ||
            Build.HOST.contains("android-build", ignoreCase = true)
    }

    val isRunningInEmulator: Boolean
        get() = BuildConfig.DEBUG || isEmulatorDevice

    val useTestAds: Boolean
        get() = BuildConfig.DEBUG || isEmulatorDevice

    val activeBannerAdUnitId: String
        get() = resolveBannerAdUnitId(useTestAds)

    val activeInterstitialAdUnitId: String
        get() = resolveInterstitialAdUnitId(useTestAds)

    fun resolveBannerAdUnitId(useTestAds: Boolean): String =
        if (useTestAds) TEST_BANNER_AD_UNIT_ID else PRODUCTION_BANNER_AD_UNIT_ID

    fun resolveInterstitialAdUnitId(useTestAds: Boolean): String =
        if (useTestAds) TEST_INTERSTITIAL_AD_UNIT_ID else PRODUCTION_INTERSTITIAL_AD_UNIT_ID

    /**
     * Native WebView-backed AdMob SDK calls run on real physical Android hardware and are
     * bypassed on virtualized emulators / Robolectric to prevent Chromium WebView seed errors.
     */
    fun shouldUseNativeAdsSdk(isEmulator: Boolean, isRobolectric: Boolean): Boolean =
        !isEmulator && !isRobolectric

    private val useNativeAdsSdk: Boolean
        get() = shouldUseNativeAdsSdk(isEmulator = isEmulatorDevice, isRobolectric = isRobolectric)

    /**
     * Pure frequency-capping policy for non-intrusive interstitial placement.
     * Fires only on every [INTERSTITIAL_FREQUENCY_INTERVAL]th natural content transition
     * and respects a minimum cooldown of [INTERSTITIAL_MIN_COOLDOWN_MS].
     */
    fun shouldShowInterstitial(
        interactionCount: Int,
        lastShownMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (interactionCount <= 0) return false
        if (interactionCount % INTERSTITIAL_FREQUENCY_INTERVAL != 0) return false
        if (lastShownMillis <= 0L) return true
        return (nowMillis - lastShownMillis) >= INTERSTITIAL_MIN_COOLDOWN_MS
    }

    /**
     * Initializes Google Mobile Ads SDK off the main thread on physical hardware and warms
     * the first interstitial. Virtualized emulators stay on the zero-WebView house banner path.
     */
    fun initialize(context: Context) {
        if (!isInitialized.compareAndSet(false, true)) return
        if (!useNativeAdsSdk) {
            Log.d(TAG, "AdMobManager using zero-WebView emulator/test fallback mode.")
            return
        }
        val appContext = context.applicationContext
        backgroundScope.launch {
            runCatching {
                MobileAds.initialize(appContext) {
                    Log.d(
                        TAG,
                        "MobileAds initialized (testMode=$useTestAds, banner=$activeBannerAdUnitId, interstitial=$activeInterstitialAdUnitId)"
                    )
                    preloadInterstitial(appContext)
                }
            }.onFailure { err ->
                Log.w(TAG, "MobileAds initialization skipped or failed safely: ${err.message}")
            }
        }
    }

    /**
     * Preloads a single InterstitialAd on the main thread so transitions stay instant.
     */
    fun preloadInterstitial(context: Context) {
        if (!useNativeAdsSdk) return
        if (loadedInterstitialAd != null) return
        if (!isLoadingInterstitial.compareAndSet(false, true)) return

        val appContext = context.applicationContext
        val adUnitId = activeInterstitialAdUnitId
        mainHandler.post {
            runCatching {
                val request = AdRequest.Builder().build()
                InterstitialAd.load(
                    appContext,
                    adUnitId,
                    request,
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            loadedInterstitialAd = ad
                            isLoadingInterstitial.set(false)
                            Log.d(TAG, "Interstitial ad preloaded successfully ($adUnitId)")
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            loadedInterstitialAd = null
                            isLoadingInterstitial.set(false)
                            Log.d(TAG, "Interstitial ad failed to load: ${loadAdError.message}")
                        }
                    }
                )
            }.onFailure { err ->
                isLoadingInterstitial.set(false)
                Log.w(TAG, "Interstitial preload error: ${err.message}")
            }
        }
    }

    /**
     * Records a natural reading transition (such as closing a poem detail sheet) and shows a
     * preloaded interstitial only when frequency & cooldown caps allow.
     */
    fun recordInteractionAndMaybeShowInterstitial(activity: Activity) {
        if (!useNativeAdsSdk || activity.isFinishing || activity.isDestroyed) return

        poemDetailDismissCount += 1
        val now = System.currentTimeMillis()
        val eligible = shouldShowInterstitial(
            interactionCount = poemDetailDismissCount,
            lastShownMillis = lastInterstitialShownMs,
            nowMillis = now
        )
        if (!eligible) {
            if (loadedInterstitialAd == null) {
                preloadInterstitial(activity.applicationContext)
            }
            return
        }

        val adToShow = loadedInterstitialAd
        if (adToShow == null) {
            preloadInterstitial(activity.applicationContext)
            return
        }

        val appContext = activity.applicationContext
        loadedInterstitialAd = null
        lastInterstitialShownMs = now

        runCatching {
            adToShow.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadInterstitial(appContext)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.d(TAG, "Interstitial failed to show: ${adError.message}")
                    preloadInterstitial(appContext)
                }
            }
            adToShow.show(activity)
        }.onFailure { err ->
            Log.w(TAG, "Interstitial show error: ${err.message}")
            preloadInterstitial(appContext)
        }
    }

    /**
     * Live AdMob Banner Composable with automatic lifecycle cleanup and a seamless
     * Kavya Setu house-banner fallback while loading, offline, or in Preview/Robolectric.
     */
    @Composable
    fun BannerAd(
        modifier: Modifier = Modifier,
        adUnitId: String = activeBannerAdUnitId
    ) {
        val inPreview = LocalInspectionMode.current
        if (inPreview || !useNativeAdsSdk) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp, horizontal = 12.dp)
                    .testTag("kavya_banner_ad"),
                contentAlignment = Alignment.Center
            ) {
                KavyaHouseBanner(modifier = Modifier.fillMaxWidth())
            }
            return
        }

        var adLoaded by remember(adUnitId) { mutableStateOf(false) }
        var adFailedToLoad by remember(adUnitId) { mutableStateOf(false) }
        var adViewRef by remember(adUnitId) { mutableStateOf<AdView?>(null) }

        DisposableEffect(adUnitId) {
            onDispose {
                runCatching { adViewRef?.destroy() }
                adViewRef = null
            }
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 12.dp)
                .testTag("kavya_banner_ad"),
            contentAlignment = Alignment.Center
        ) {
            if (!adFailedToLoad) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        AdView(ctx).apply {
                            setAdSize(AdSize.BANNER)
                            this.adUnitId = adUnitId
                            adListener = object : AdListener() {
                                override fun onAdLoaded() {
                                    adLoaded = true
                                    adFailedToLoad = false
                                }

                                override fun onAdFailedToLoad(error: LoadAdError) {
                                    Log.d(TAG, "Banner ad failed to load ($adUnitId): ${error.message}")
                                    adLoaded = false
                                    adFailedToLoad = true
                                }
                            }
                            runCatching {
                                loadAd(AdRequest.Builder().build())
                            }.onFailure {
                                adFailedToLoad = true
                            }
                        }.also { createdView ->
                            adViewRef = createdView
                        }
                    }
                )
            }

            if (!adLoaded || adFailedToLoad) {
                KavyaHouseBanner(modifier = Modifier.fillMaxWidth())
            }
        }
    }

    @Composable
    private fun KavyaHouseBanner(modifier: Modifier = Modifier) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .border(
                    BorderStroke(0.5.dp, Color(0xFFD4AF37).copy(alpha = 0.3f)),
                    RoundedCornerShape(8.dp)
                ),
            color = Color(0xFF0F172A)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "✨ Kavya Setu • Rekhta, Ghalib & Odia Classics",
                    color = Color(0xFFD4AF37),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "AD",
                    color = Color.Gray,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun AdMobBanner(
    modifier: Modifier = Modifier,
    adUnitId: String = AdMobManager.activeBannerAdUnitId
) {
    AdMobManager.BannerAd(modifier = modifier, adUnitId = adUnitId)
}
