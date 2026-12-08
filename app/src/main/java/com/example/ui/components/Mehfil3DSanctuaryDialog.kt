package com.example.ui.components

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import org.json.JSONObject

/**
 * Interactive 3D Mehfil Sanctuary powered by Three.js inside a full-bleed WebView,
 * synchronized bidirectionally with Kavya Setu's Room poetry catalog and AudioReciter TTS.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Mehfil3DSanctuaryDialog(
    allShayaris: List<Shayari>,
    audioReciter: AudioReciter,
    onDismiss: () -> Unit
) {
    val playlist = remember(allShayaris) {
        if (allShayaris.isNotEmpty()) allShayaris
        else listOf(
            Shayari(
                id = "default_3d",
                lines = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले",
                author = "Mirza Ghalib",
                language = "hindi",
                emotion = "ishq"
            )
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPageReady by remember { mutableStateOf(false) }

    val activePoem = playlist[currentIndex % playlist.size]

    fun pushPoemToWebView(webView: WebView?, poem: Shayari) {
        if (webView == null) return
        val linesJs = JSONObject.quote(poem.lines)
        val authorJs = JSONObject.quote(poem.author)
        val langJs = JSONObject.quote(poem.language.replaceFirstChar { it.uppercase() })
        webView.evaluateJavascript(
            "window.updateMehfilPoem && window.updateMehfilPoem($linesJs, $authorJs, $langJs);",
            null
        )
    }

    LaunchedEffect(currentIndex, isPageReady) {
        if (isPageReady) {
            pushPoemToWebView(webViewRef, activePoem)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioReciter.stop()
            webViewRef?.destroy()
        }
    }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("mehfil_3d_sanctuary_dialog"),
            color = DeepMidnight
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = true
                            settings.allowContentAccess = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            setBackgroundColor(android.graphics.Color.parseColor("#070A14"))

                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun nextPoem() {
                                        mainHandler.post {
                                            currentIndex = (currentIndex + 1) % playlist.size
                                        }
                                    }

                                    @JavascriptInterface
                                    fun prevPoem() {
                                        mainHandler.post {
                                            currentIndex = if (currentIndex == 0) playlist.size - 1 else currentIndex - 1
                                        }
                                    }

                                    @JavascriptInterface
                                    fun reciteCurrent() {
                                        mainHandler.post {
                                            val poem = playlist[currentIndex % playlist.size]
                                            audioReciter.speak(poem.lines, poem.language)
                                        }
                                    }
                                },
                                "AndroidMehfilBridge"
                            )

                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    isPageReady = true
                                    pushPoemToWebView(view, activePoem)
                                }
                            }
                            webViewRef = this
                            loadUrl("file:///android_asset/mehfil_3d.html")
                        }
                    }
                )

                // Top-Right Native Close & Verse Counter Overlay
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 40.dp, end = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xBF0B0F1C),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${(currentIndex % playlist.size) + 1} / ${playlist.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC0B0F1C),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_3d_mehfil_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close 3D Mehfil Sanctuary",
                                tint = AntiqueGold
                            )
                        }
                    }
                }
            }
        }
    }
}
