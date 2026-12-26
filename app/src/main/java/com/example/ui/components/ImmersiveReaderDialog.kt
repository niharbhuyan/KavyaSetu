package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.Emotion
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.emotionAccentColor
import com.example.util.AppLocaleManager
import com.example.util.localizedStringResource
import kotlin.math.abs

/**
 * Pure helper to resolve the initial HorizontalPager index when opening Reader Mode.
 */
fun resolveReaderPageIndex(initialShayariId: String?, poems: List<Shayari>): Int {
    if (poems.isEmpty() || initialShayariId.isNullOrBlank()) return 0
    val found = poems.indexOfFirst { it.id == initialShayariId }
    return if (found >= 0) found else 0
}

/**
 * Full-screen, distraction-free swipeable poetry reader using HorizontalPager.
 * Supports tap-to-toggle chrome, font size quick adjustment, TTS recitation,
 * instant Like, Bookmark (auto-cached offline), and Share.
 */
@Composable
fun ImmersiveReaderDialog(
    poems: List<Shayari>,
    initialShayariId: String? = null,
    initialFontSizeSp: Float = 24f,
    onLikeClick: (Shayari) -> Unit,
    onSaveClick: (Shayari) -> Unit,
    onReciteClick: (String, String) -> Unit,
    onStopRecite: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current
    val activeLocale = AppLocaleManager.currentLocale.value

    var chromeVisible by remember { mutableStateOf(true) }
    var readerFontSizeSp by remember(initialFontSizeSp) {
        mutableFloatStateOf(initialFontSizeSp.coerceIn(18f, 34f))
    }
    var isReciting by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (isReciting) {
                runCatching { onStopRecite() }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        if (poems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isDark) DeepMidnight else MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = localizedStringResource(R.string.reader_mode_empty),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        color = AntiqueGold,
                        modifier = Modifier.testTag("reader_close_empty_btn")
                    ) {
                        Text(
                            text = localizedStringResource(R.string.reader_mode_close),
                            color = DeepMidnight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                }
            }
            return@Dialog
        }

        val initialIndex = remember(initialShayariId, poems.size) {
            resolveReaderPageIndex(initialShayariId, poems)
        }
        val pagerState = rememberPagerState(
            initialPage = initialIndex,
            pageCount = { poems.size }
        )
        val currentPoem = poems[pagerState.currentPage.coerceIn(0, poems.lastIndex)]
        val currentEmotion = Emotion.fromCode(currentPoem.emotion)
        val accentColor by animateColorAsState(
            targetValue = emotionAccentColor(currentEmotion),
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "reader_emotion_accent"
        )
        val baseBg = if (isDark) Color(0xFF0A0E1A) else Color(0xFFFDF8EE)
        val primaryTextColor = if (isDark) Color(0xFFF8F4EA) else Color(0xFF1F1A14)
        val mutedTextColor = if (isDark) Color(0xFFB7AE9B) else Color(0xFF6B5D4D)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(baseBg)
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.38f),
                            radius = size.maxDimension * 0.65f
                        )
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    chromeVisible = !chromeVisible
                }
                .testTag("immersive_reader_root")
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val poem = poems[page]
                val emotion = Emotion.fromCode(poem.emotion)
                val poemAccent = emotionAccentColor(emotion)
                val translation = when (activeLocale.code) {
                    "hi" -> poem.translationHindi.ifBlank { poem.translationEnglish }
                    "or" -> poem.translationOdia.ifBlank { poem.translationEnglish }
                    else -> poem.translationEnglish
                }.takeIf { it.isNotBlank() && !it.equals(poem.lines, ignoreCase = true) }

                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                            alpha = lerp(1f, 0.45f, absOffset)
                            val scale = lerp(1f, 0.93f, absOffset)
                            scaleX = scale
                            scaleY = scale
                        }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 96.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Subtle emotion & language pill
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = poemAccent.copy(alpha = if (isDark) 0.16f else 0.12f),
                            border = BorderStroke(1.dp, poemAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${emotion.getLocalizedName(activeLocale)}  •  ${poem.language.replaceFirstChar { it.uppercase() }}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = poemAccent,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.FormatQuote,
                            contentDescription = null,
                            tint = AntiqueGold.copy(alpha = 0.55f),
                            modifier = Modifier.size(34.dp)
                        )

                        // Hero Poem Typography (script-aware font, line-height & RTL/LTR direction)
                        val poemScript = com.example.ui.theme.detectScriptCode(poem.lines, poem.language)
                        val poemFont = com.example.ui.theme.resolveScriptFontFamily(poemScript, styleType = "serif", isDisplayHeading = true)
                        val poemLineMult = com.example.ui.theme.resolveScriptLineHeightMultiplier(poemScript, baseMultiplier = 1.62f)
                        val poemDirection = com.example.ui.theme.resolveScriptTextDirection(poem.lines, poem.language)

                        Text(
                            text = poem.lines,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = poemFont,
                                fontSize = readerFontSizeSp.sp,
                                lineHeight = (readerFontSizeSp * poemLineMult).sp,
                                fontWeight = FontWeight.SemiBold,
                                textDirection = poemDirection
                            ),
                            color = primaryTextColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (translation != null) {
                            val transScript = com.example.ui.theme.detectScriptCode(translation, activeLocale.code)
                            val transFont = com.example.ui.theme.resolveScriptFontFamily(transScript, styleType = "sans")
                            val transLineMult = com.example.ui.theme.resolveScriptLineHeightMultiplier(transScript, baseMultiplier = 1.5f)
                            val transDirection = com.example.ui.theme.resolveScriptTextDirection(translation, activeLocale.code)
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(1.dp)
                                    .background(AntiqueGold.copy(alpha = 0.45f))
                            )
                            Text(
                                text = translation,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = transFont,
                                    fontStyle = if (transScript == "en") FontStyle.Italic else FontStyle.Normal,
                                    lineHeight = (16f * transLineMult).sp,
                                    textDirection = transDirection
                                ),
                                color = mutedTextColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "— ${poem.poet}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AntiqueGold,
                            textAlign = TextAlign.Center
                        )

                        if (poem.isDownloaded) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EmeraldSage.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, EmeraldSage.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = localizedStringResource(R.string.favorites_offline_ready_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSage,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Top Chrome Bar (tap anywhere to hide/show)
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("reader_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = localizedStringResource(R.string.reader_mode_close),
                                tint = primaryTextColor
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f),
                        border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${poems.size}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    // Quick A- / A+ font stepper (48dp touch targets)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { readerFontSizeSp = (readerFontSizeSp - 2f).coerceAtLeast(18f) },
                            shape = CircleShape,
                            color = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_font_decrease_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("A-", fontWeight = FontWeight.Bold, color = primaryTextColor, fontSize = 13.sp)
                            }
                        }
                        Surface(
                            onClick = { readerFontSizeSp = (readerFontSizeSp + 2f).coerceAtMost(34f) },
                            shape = CircleShape,
                            color = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_font_increase_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("A+", fontWeight = FontWeight.Bold, color = primaryTextColor, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Bottom Action Dock (Like, Save Offline, Recite, Share)
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = localizedStringResource(R.string.reader_mode_swipe_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) Color(0xFF141B2D).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                        shadowElevation = 8.dp
                    ) {
                        val likeScale by animateFloatAsState(
                            targetValue = if (currentPoem.isLiked) 1.18f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "reader_like_scale"
                        )
                        val saveScale by animateFloatAsState(
                            targetValue = if (currentPoem.isSaved) 1.16f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "reader_save_scale"
                        )

                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onLikeClick(currentPoem)
                                },
                                modifier = Modifier.testTag("reader_like_button")
                            ) {
                                Icon(
                                    imageVector = if (currentPoem.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Like",
                                    tint = if (currentPoem.isLiked) VelvetRose else primaryTextColor,
                                    modifier = Modifier.scale(likeScale)
                                )
                            }

                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSaveClick(currentPoem)
                                },
                                modifier = Modifier.testTag("reader_save_button")
                            ) {
                                Icon(
                                    imageVector = if (currentPoem.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Save Offline",
                                    tint = if (currentPoem.isSaved) AntiqueGold else primaryTextColor,
                                    modifier = Modifier.scale(saveScale)
                                )
                            }

                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isReciting) {
                                        isReciting = false
                                        onStopRecite()
                                    } else {
                                        isReciting = true
                                        onReciteClick(currentPoem.lines, currentPoem.language)
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isReciting) VelvetRose else AntiqueGold,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reader_recite_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isReciting) Icons.Default.Stop else Icons.Default.VolumeUp,
                                        contentDescription = null,
                                        tint = if (isReciting) Color.White else DeepMidnight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = localizedStringResource(
                                            if (isReciting) R.string.reader_mode_stop else R.string.reader_mode_recite
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isReciting) Color.White else DeepMidnight
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    val shareText = "${currentPoem.lines}\n\n— ${currentPoem.poet}\nShared via Kavya Setu"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(intent, "Share Verse"))
                                    }
                                },
                                modifier = Modifier.testTag("reader_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share",
                                    tint = primaryTextColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
