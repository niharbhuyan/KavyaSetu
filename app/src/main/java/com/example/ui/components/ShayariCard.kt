package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownloadDone
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ContentTranslationEntity
import com.example.data.model.Emotion
import com.example.data.model.Language
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.emotionAccentColor
import com.example.ui.theme.gildedCornerFiligree
import com.example.util.AppLocaleManager
import com.example.util.PoetryScriptOption
import com.example.util.ScriptTransliterator
import com.example.util.UiLocale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Target scale, elevation (dp), and border glow boost for interactive poetry cards
 * when hovered, focused, or pressed in the main feed.
 */
data class PoetryCardHoverMetrics(
    val targetScale: Float,
    val targetElevationDp: Float,
    val targetBorderAlphaBoost: Float
)

fun resolvePoetryCardHoverMetrics(
    isHoveredOrFocused: Boolean,
    isPressed: Boolean,
    isDailyPick: Boolean = false
): PoetryCardHoverMetrics {
    val baseElevation = if (isDailyPick) 6f else 2f
    return when {
        isPressed -> PoetryCardHoverMetrics(
            targetScale = 1.014f,
            targetElevationDp = if (isDailyPick) 14f else 10f,
            targetBorderAlphaBoost = 0.25f
        )
        isHoveredOrFocused -> PoetryCardHoverMetrics(
            targetScale = 1.024f,
            targetElevationDp = if (isDailyPick) 16f else 12f,
            targetBorderAlphaBoost = 0.35f
        )
        else -> PoetryCardHoverMetrics(
            targetScale = 1.0f,
            targetElevationDp = baseElevation,
            targetBorderAlphaBoost = 0f
        )
    }
}

/**
 * Tactile spring parameters applied when a user clicks/taps a poetry card:
 * brief physical press-in scale dip + soft elevation lift followed by a bouncy spring rebound.
 */
data class PoetryCardClickSpringSpec(
    val clickPressScale: Float,
    val reboundScale: Float,
    val clickElevationLiftDp: Float,
    val pressStiffness: Float,
    val reboundDampingRatio: Float,
    val reboundStiffness: Float
)

fun resolvePoetryCardClickSpringSpec(isDailyPick: Boolean = false): PoetryCardClickSpringSpec =
    PoetryCardClickSpringSpec(
        clickPressScale = 0.974f,
        reboundScale = 1.0f,
        clickElevationLiftDp = if (isDailyPick) 8f else 6f,
        pressStiffness = Spring.StiffnessHigh,
        reboundDampingRatio = Spring.DampingRatioMediumBouncy,
        reboundStiffness = Spring.StiffnessMedium
    )

/**
 * Configuration for spring-based staggered entry animations of poetry cards in the main feed.
 */
data class PoetryCardStaggeredEntrySpec(
    val staggerDelayMs: Long,
    val initialOffsetYDp: Float,
    val initialScale: Float,
    val initialAlpha: Float,
    val dampingRatio: Float,
    val stiffness: Float
)

fun resolvePoetryCardStaggeredEntrySpec(
    index: Int,
    maxStaggeredItems: Int = 8,
    perItemDelayMs: Long = 45L,
    maxDelayMs: Long = 270L
): PoetryCardStaggeredEntrySpec {
    val clampedIndex = index.coerceAtLeast(0).coerceAtMost(maxStaggeredItems)
    val delayMs = (clampedIndex * perItemDelayMs).coerceAtMost(maxDelayMs)
    return PoetryCardStaggeredEntrySpec(
        staggerDelayMs = delayMs,
        initialOffsetYDp = 28f,
        initialScale = 0.94f,
        initialAlpha = 0f,
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Computes (alpha, translationYDp, scale) from a spring progress value (0f -> 1f, with slight spring overshoot).
 */
fun resolveStaggeredEntryTransform(
    progress: Float,
    spec: PoetryCardStaggeredEntrySpec
): Triple<Float, Float, Float> {
    val alpha = (spec.initialAlpha + (1f - spec.initialAlpha) * progress).coerceIn(0f, 1f)
    val translationYDp = (1f - progress) * spec.initialOffsetYDp
    val scale = (spec.initialScale + (1f - spec.initialScale) * progress).coerceIn(0.85f, 1.05f)
    return Triple(alpha, translationYDp, scale)
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ShayariCard(
    shayari: Shayari,
    onLikeClick: () -> Unit,
    onSaveClick: () -> Unit,
    onReciteClick: (String, String) -> Unit,
    onOpenCardStudio: (Shayari) -> Unit,
    onAnalyzeWithGemini: (Shayari) -> Unit,
    onDownloadClick: (() -> Unit)? = null,
    onCardClick: (() -> Unit)? = null,
    onAuthorClick: ((Shayari) -> Unit)? = null,
    onOpenMushairaStudio: ((Shayari) -> Unit)? = null,
    poetryFontSizeSp: Float = 20f,
    poetryLineHeightMult: Float = 1.6f,
    poetryFontFamilyType: String = "serif",
    onEditCategoryClick: ((Shayari) -> Unit)? = null,
    cachedTranslations: List<ContentTranslationEntity> = emptyList(),
    activeLangOverride: String? = null,
    isTranslatingLangCode: String? = null,
    onRequestTranslation: ((String) -> Unit)? = null,
    isAnalyzing: Boolean = false,
    staggerIndex: Int = 0,
    entryAnimationKey: Any = shayari.id,
    enableStaggeredEntry: Boolean = true,
    onDoubleTapLike: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    var showTranslations by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var selectedScript by remember(shayari.id) { mutableStateOf(PoetryScriptOption.ORIGINAL) }
    var renderedLines by remember(shayari.id, shayari.lines) { mutableStateOf(shayari.lines) }
    var scriptHints by remember(shayari.id, shayari.lines) {
        mutableStateOf(ScriptTransliterator.extractLocalHints(shayari.lines))
    }
    var isTransliterating by remember(shayari.id) { mutableStateOf(false) }
    var showTapToDefineWords by remember(shayari.id) { mutableStateOf(false) }
    var selectedLookupWord by remember(shayari.id) { mutableStateOf<String?>(null) }
    var showDoubleTapHeartBurst by remember(shayari.id) { mutableStateOf(false) }

    LaunchedEffect(showDoubleTapHeartBurst) {
        if (showDoubleTapHeartBurst) {
            delay(650L)
            showDoubleTapHeartBurst = false
        }
    }

    val emotion = Emotion.fromCode(shayari.emotion)
    val lang = Language.fromCode(shayari.language)
    val category = shayari.getCategoryEnum()
    val emotionAccent = remember(emotion) { emotionAccentColor(emotion) }
    val primaryAccent = MaterialTheme.colorScheme.primary
    val activeUiLocale by com.example.util.AppLocaleManager.currentLocale.collectAsState()
    val autoAdaptToLocale by com.example.util.AppLocaleManager.autoAdaptContentToLocale.collectAsState()

    val likeScale by animateFloatAsState(
        targetValue = if (shayari.isLiked) 1.18f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "like_bounce"
    )
    val saveScale by animateFloatAsState(
        targetValue = if (shayari.isSaved) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "save_bounce"
    )

    val likePillBgColor by animateColorAsState(
        targetValue = if (shayari.isLiked) VelvetRose.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
        animationSpec = tween(200),
        label = "like_pill_bg"
    )
    val likePillBorderColor by animateColorAsState(
        targetValue = if (shayari.isLiked) VelvetRose.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
        animationSpec = tween(200),
        label = "like_pill_border"
    )

    val cardInteractionSource = remember { MutableInteractionSource() }
    val isHovered by cardInteractionSource.collectIsHoveredAsState()
    val isFocused by cardInteractionSource.collectIsFocusedAsState()
    val isPressed by cardInteractionSource.collectIsPressedAsState()
    var isPointerHovered by remember { mutableStateOf(false) }

    val hoverMetrics = remember(isHovered, isPointerHovered, isFocused, isPressed, shayari.isDailyPick) {
        resolvePoetryCardHoverMetrics(
            isHoveredOrFocused = isHovered || isPointerHovered || isFocused,
            isPressed = isPressed,
            isDailyPick = shayari.isDailyPick
        )
    }

    val haptic = LocalHapticFeedback.current
    val clickSpringSpec = remember(shayari.isDailyPick) {
        resolvePoetryCardClickSpringSpec(isDailyPick = shayari.isDailyPick)
    }
    val clickScaleAnim = remember(shayari.id) { Animatable(1f) }
    val clickElevationAnim = remember(shayari.id) { Animatable(0f) }

    fun triggerClickSpringFeedback(onAction: () -> Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            launch {
                clickScaleAnim.animateTo(
                    targetValue = clickSpringSpec.clickPressScale,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = clickSpringSpec.pressStiffness
                    )
                )
                clickScaleAnim.animateTo(
                    targetValue = clickSpringSpec.reboundScale,
                    animationSpec = spring(
                        dampingRatio = clickSpringSpec.reboundDampingRatio,
                        stiffness = clickSpringSpec.reboundStiffness
                    )
                )
            }
            launch {
                clickElevationAnim.animateTo(
                    targetValue = clickSpringSpec.clickElevationLiftDp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = clickSpringSpec.pressStiffness
                    )
                )
                clickElevationAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = clickSpringSpec.reboundStiffness
                    )
                )
            }
        }
        onAction()
    }

    val animatedCardScale by animateFloatAsState(
        targetValue = if (isPressed) clickSpringSpec.clickPressScale else hoverMetrics.targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "shayari_card_hover_scale"
    )
    val animatedCardElevation by animateDpAsState(
        targetValue = hoverMetrics.targetElevationDp.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "shayari_card_hover_elevation"
    )
    val animatedBorderBoost by animateFloatAsState(
        targetValue = hoverMetrics.targetBorderAlphaBoost,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "shayari_card_hover_border_boost"
    )
    val effectiveCardElevation = (animatedCardElevation + clickElevationAnim.value.dp).coerceAtLeast(0.dp)

    val entrySpec = remember(staggerIndex) {
        resolvePoetryCardStaggeredEntrySpec(index = staggerIndex)
    }
    var hasEntered by remember(shayari.id, entryAnimationKey, enableStaggeredEntry) {
        mutableStateOf(!enableStaggeredEntry)
    }
    LaunchedEffect(shayari.id, entryAnimationKey, enableStaggeredEntry) {
        if (enableStaggeredEntry && !hasEntered) {
            if (entrySpec.staggerDelayMs > 0L) {
                delay(entrySpec.staggerDelayMs)
            }
            hasEntered = true
        }
    }
    val entryProgress by animateFloatAsState(
        targetValue = if (hasEntered) 1f else 0f,
        animationSpec = spring(
            dampingRatio = entrySpec.dampingRatio,
            stiffness = entrySpec.stiffness
        ),
        label = "shayari_card_staggered_entry"
    )
    val (entryAlpha, entryTranslationYDp, entryScale) = remember(entryProgress, entrySpec) {
        resolveStaggeredEntryTransform(entryProgress, entrySpec)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val combinedScale = animatedCardScale * clickScaleAnim.value * entryScale
                scaleX = combinedScale
                scaleY = combinedScale
                translationY = entryTranslationYDp.dp.toPx()
                alpha = entryAlpha
            }
            .hoverable(interactionSource = cardInteractionSource)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        when (event.type) {
                            PointerEventType.Enter -> isPointerHovered = true
                            PointerEventType.Exit -> isPointerHovered = false
                            else -> Unit
                        }
                    }
                }
            }
            .then(
                if (onDoubleTapLike != null && onCardClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = cardInteractionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = { triggerClickSpringFeedback { onCardClick() } },
                        onDoubleClick = {
                            showDoubleTapHeartBurst = true
                            triggerClickSpringFeedback { onDoubleTapLike() }
                        }
                    )
                } else if (onCardClick != null) {
                    Modifier.clickable(
                        interactionSource = cardInteractionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = { triggerClickSpringFeedback { onCardClick() } }
                    )
                } else {
                    Modifier
                }
            )
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("shayari_card_${shayari.id}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(
            width = if (shayari.isDailyPick || animatedBorderBoost > 0.05f || clickElevationAnim.value > 0.5f) 1.5.dp else 1.dp,
            brush = if (shayari.isDailyPick) {
                Brush.linearGradient(
                    listOf(
                        primaryAccent,
                        VelvetRose.copy(alpha = (0.65f + animatedBorderBoost).coerceAtMost(1f)),
                        primaryAccent
                    )
                )
            } else {
                Brush.linearGradient(
                    listOf(
                        emotionAccent.copy(alpha = ((if (isDark) 0.42f else 0.35f) + animatedBorderBoost).coerceAtMost(0.95f)),
                        MaterialTheme.colorScheme.outline.copy(alpha = (0.35f + animatedBorderBoost * 0.6f).coerceAtMost(0.85f))
                    )
                )
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = effectiveCardElevation,
            hoveredElevation = effectiveCardElevation,
            pressedElevation = effectiveCardElevation,
            focusedElevation = effectiveCardElevation
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                emotionAccent.copy(alpha = if (isDark) 0.08f else 0.05f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.92f, size.height * 0.08f),
                            radius = size.width * 0.7f
                        )
                    )
                }
                .then(
                    if (shayari.isDailyPick) {
                        Modifier.gildedCornerFiligree(color = primaryAccent.copy(alpha = 0.4f))
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Header: Daily Pick, Emotion Pill, Moderation & Script Language Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (shayari.isDailyPick) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = primaryAccent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("☀️", fontSize = 11.sp)
                                Text(
                                    text = com.example.util.localizedStringResource(com.example.R.string.card_morning_pick),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryAccent
                                )
                            }
                        }
                    }

                    // Emotion Badge tinted with its poetic pigment
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = emotionAccent.copy(alpha = if (isDark) 0.14f else 0.11f),
                        border = BorderStroke(0.75.dp, emotionAccent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "${emotion.emoji} ${emotion.getLocalizedName(activeUiLocale)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans")
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    // Moderation Status Badge if pending or flagged
                    if (shayari.moderationStatus == "FLAGGED") {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = VelvetRose.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, VelvetRose.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = VelvetRose,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    "Auto-Flagged",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VelvetRose
                                )
                            }
                        }
                    } else if (shayari.moderationStatus == "PENDING") {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SaffronAmber.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, SaffronAmber.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "⏳ Review",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SaffronAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Script Language Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "${lang.scriptSample} ${lang.getLocalizedName(activeUiLocale)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans")
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Resolve active translation override or auto-adapted UI locale translation
            val activeTranslationEntity = remember(activeLangOverride, cachedTranslations) {
                if (activeLangOverride.isNullOrBlank()) null
                else cachedTranslations.firstOrNull { it.languageCode.equals(activeLangOverride, ignoreCase = true) }
            }
            val autoAdaptedText = remember(shayari, activeUiLocale, autoAdaptToLocale, cachedTranslations, renderedLines) {
                if (selectedScript != PoetryScriptOption.ORIGINAL) {
                    renderedLines
                } else {
                    resolveAdaptedShayariText(
                        shayari = shayari,
                        activeLocale = activeUiLocale,
                        autoAdapt = autoAdaptToLocale,
                        cachedTranslations = cachedTranslations
                    )
                }
            }
            val displayedText = activeTranslationEntity?.body?.takeIf { it.isNotBlank() } ?: autoAdaptedText
            val detectedScript = remember(displayedText, activeLangOverride, shayari.language) {
                com.example.ui.theme.detectScriptCode(
                    text = displayedText,
                    fallbackLanguage = activeLangOverride ?: shayari.language
                )
            }
            val resolvedFontFamily = remember(detectedScript, poetryFontFamilyType) {
                com.example.ui.theme.resolveScriptFontFamily(
                    scriptOrLanguage = detectedScript,
                    styleType = poetryFontFamilyType
                )
            }
            val scriptAwareLineHeightMult = remember(detectedScript, poetryLineHeightMult) {
                com.example.ui.theme.resolveScriptLineHeightMultiplier(
                    scriptOrLanguage = detectedScript,
                    baseMultiplier = poetryLineHeightMult
                )
            }

            if (activeTranslationEntity != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✨ ${activeTranslationEntity.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = primaryAccent.copy(alpha = 0.14f),
                        border = BorderStroke(0.5.dp, primaryAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (activeTranslationEntity.isMachineTranslated) {
                                "AI • ${activeTranslationEntity.languageCode.uppercase()}"
                            } else {
                                "Vault • ${activeTranslationEntity.languageCode.uppercase()}"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Editorial Verse Canvas with Emotion Spine & Decorative Quote Mark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    emotionAccent,
                                    primaryAccent.copy(alpha = 0.7f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.FormatQuote,
                        contentDescription = null,
                        tint = primaryAccent.copy(alpha = 0.4f),
                        modifier = Modifier.size(22.dp)
                    )
                    val resolvedTextDirection = remember(displayedText, activeLangOverride, shayari.language) {
                        com.example.ui.theme.resolveScriptTextDirection(
                            text = displayedText,
                            fallbackLanguage = activeLangOverride ?: shayari.language
                        )
                    }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AnimatedContent(
                            targetState = displayedText,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 8 })
                                    .togetherWith(fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 8 })
                            },
                            label = "verse_text_transition"
                        ) { animatedVerseText ->
                            Text(
                                text = animatedVerseText,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = (poetryFontSizeSp + 1f).sp,
                                    lineHeight = ((poetryFontSizeSp + 1f) * scriptAwareLineHeightMult).sp,
                                    letterSpacing = if (detectedScript == "en") 0.35.sp else 0.15.sp,
                                    fontFamily = resolvedFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    textDirection = resolvedTextDirection
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp, bottom = 6.dp)
                                    .testTag("shayari_lines_text")
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showDoubleTapHeartBurst,
                            enter = fadeIn(tween(120)) + scaleIn(
                                initialScale = 0.4f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ),
                            exit = fadeOut(tween(220)) + scaleOut(targetScale = 1.35f),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = VelvetRose.copy(alpha = 0.22f),
                                border = BorderStroke(1.5.dp, VelvetRose.copy(alpha = 0.7f)),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Double-tap Liked",
                                        tint = VelvetRose,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Author Signature & Takhallus Seal
            val userSeal by com.example.data.local.TakhallusSealManager.currentSeal.collectAsState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (shayari.author.equals("You", ignoreCase = true) || shayari.penName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(userSeal.inkColorHex).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color(userSeal.inkColorHex).copy(alpha = 0.55f)),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = "🪶 ${userSeal.takhallus.ifBlank { "شاعر" }}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(userSeal.inkColorHex),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                val resolvedAuthor = remember(shayari.author, shayari.penName) {
                    com.example.data.model.AuthorDirectory.resolveAuthorProfile(
                        authorNameOrId = shayari.author,
                        penNameHint = shayari.penName
                    )
                }
                Surface(
                    onClick = { onAuthorClick?.invoke(shayari) },
                    enabled = onAuthorClick != null,
                    shape = RoundedCornerShape(999.dp),
                    color = if (onAuthorClick != null) primaryAccent.copy(alpha = 0.11f) else Color.Transparent,
                    border = if (onAuthorClick != null) BorderStroke(0.8.dp, primaryAccent.copy(alpha = 0.35f)) else null,
                    modifier = Modifier.testTag("author_profile_link_${shayari.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val localizedAuthorName = resolvedAuthor.localizedDisplayName(activeUiLocale)
                        val authorScript = com.example.ui.theme.detectScriptCode(
                            localizedAuthorName,
                            activeUiLocale.code
                        )
                        Text(
                            text = "— $localizedAuthorName${if (shayari.penName.isNotBlank() && !localizedAuthorName.contains(shayari.penName, ignoreCase = true)) " '${shayari.penName}'" else ""}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = com.example.ui.theme.resolveScriptFontFamily(
                                    authorScript,
                                    "serif",
                                    isDisplayHeading = true
                                ),
                                fontStyle = if (authorScript == "en") FontStyle.Italic else FontStyle.Normal,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            ),
                            color = primaryAccent
                        )
                        if (resolvedAuthor.isVerified) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verified Poet",
                                tint = com.example.ui.theme.EmeraldSage,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Multi-Language Schema Switcher (Orig • EN • हिन्दी • ଓଡ଼ିଆ)
            if (onRequestTranslation != null) {
                val cachedCodes = remember(cachedTranslations) {
                    cachedTranslations.map { it.languageCode.lowercase() }.toSet()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    val langOptions = listOf(
                        Triple("orig", "Orig", "Original"),
                        Triple("en", "EN", "English"),
                        Triple("hi", "हिन्दी", "Hindi"),
                        Triple("or", "ଓଡ଼ିଆ", "Odia")
                    )
                    langOptions.forEach { (code, badge, _) ->
                        val isActive = (code == "orig" && activeLangOverride == null) ||
                                (activeLangOverride.equals(code, ignoreCase = true))
                        val isCached = code == "orig" || cachedCodes.contains(code)
                        val isBusy = isTranslatingLangCode.equals(code, ignoreCase = true)
                        Surface(
                            onClick = { onRequestTranslation(code) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isActive) primaryAccent else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            border = BorderStroke(
                                1.dp,
                                if (isActive) primaryAccent else if (isCached) primaryAccent.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.testTag("schema_lang_${shayari.id}_$code")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(10.dp),
                                        strokeWidth = 1.5.dp,
                                        color = if (isActive) MaterialTheme.colorScheme.onPrimary else primaryAccent
                                    )
                                }
                                Text(
                                    text = if (isCached && code != "orig") "$badge ✓" else badge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = com.example.ui.theme.resolveScriptFontFamily(
                                            if (code == "orig") "en" else code,
                                            "sans"
                                        )
                                    ),
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Multi-Script Instant Transliteration & Nuqta/Izafat Hints
            ScriptTransliterationControls(
                shayariId = shayari.id,
                selectedScript = selectedScript,
                isLoadingScript = isTransliterating,
                hints = scriptHints,
                languageCode = shayari.language,
                onSelectScript = { targetScript ->
                    selectedScript = targetScript
                    val instant = ScriptTransliterator.instantFallbackTransliterate(shayari.lines, targetScript)
                    renderedLines = instant.lines
                    if (instant.hints.isNotEmpty()) scriptHints = instant.hints
                    if (targetScript != PoetryScriptOption.ORIGINAL) {
                        scope.launch {
                            isTransliterating = true
                            val aiResult = ScriptTransliterator.transliterateWithAi(
                                shayariId = shayari.id,
                                originalLines = shayari.lines,
                                target = targetScript
                            )
                            if (selectedScript == targetScript) {
                                renderedLines = aiResult.lines
                                if (aiResult.hints.isNotEmpty()) scriptHints = aiResult.hints
                            }
                            isTransliterating = false
                        }
                    } else {
                        isTransliterating = false
                    }
                },
                onPronounceHint = { word, langCode ->
                    onReciteClick(word, langCode)
                }
            )

            // Interactive Word-by-Word Tap-to-Define Lexicon Strip
            AnimatedVisibility(visible = showTapToDefineWords) {
                val words = remember(displayedText) {
                    com.example.util.WordLookupEngine.extractTappableWords(displayedText)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .background(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Tap any word for pronunciation & etymology:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryAccent
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        words.forEach { w ->
                            val isBuiltIn = com.example.util.WordLookupEngine.quickOfflineMatch(w) != null
                            Surface(
                                onClick = { selectedLookupWord = w },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isBuiltIn) primaryAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (isBuiltIn) primaryAccent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.testTag("tap_word_${shayari.id}_$w")
                            ) {
                                Text(
                                    text = if (isBuiltIn) "$w •" else w,
                                    fontSize = 12.sp,
                                    color = if (isBuiltIn) primaryAccent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Category & Hashtag Row
            val activeUiLocale by AppLocaleManager.currentLocale.collectAsState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = primaryAccent.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, primaryAccent.copy(alpha = 0.35f)),
                    onClick = { onEditCategoryClick?.invoke(shayari) },
                    modifier = Modifier.testTag("category_tag_badge_${shayari.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(category.emoji, fontSize = 11.sp)
                        Text(
                            text = when (activeUiLocale) {
                                UiLocale.HINDI -> category.hindiName
                                UiLocale.ODIA -> category.odiaName
                                UiLocale.ENGLISH -> category.displayName
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryAccent
                        )
                        if (onEditCategoryClick != null) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Category",
                                tint = primaryAccent.copy(alpha = 0.7f),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }

                if (shayari.tags.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        shayari.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(2).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "#$tag",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Multilingual Translations Drawer
            if (shayari.translationEnglish.isNotBlank() || shayari.translationHindi.isNotBlank() || shayari.translationOdia.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = { showTranslations = !showTranslations },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = "Translations",
                            tint = primaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (showTranslations) "Hide Translations" else "Read Translations (EN • हिंदी • ଓଡ଼ିଆ)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showTranslations,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .background(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (shayari.translationEnglish.isNotBlank()) {
                            Text(
                                text = "🇬🇧 English: ${shayari.translationEnglish}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    lineHeight = 19.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (shayari.translationHindi.isNotBlank()) {
                            Text(
                                text = "🇮🇳 हिन्दी: ${shayari.translationHindi}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = com.example.ui.theme.NotoSerifDevanagariFontFamily,
                                    lineHeight = 22.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (shayari.translationOdia.isNotBlank()) {
                            Text(
                                text = "🇮🇳 ଓଡ଼ିଆ: ${shayari.translationOdia}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = com.example.ui.theme.NotoSerifOriyaFontFamily,
                                    lineHeight = 24.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Poetic Analysis Highlight if present
            if (shayari.poeticAnalysis.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(0.8.dp, primaryAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(11.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = shayari.poeticAnalysis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
            Spacer(modifier = Modifier.height(10.dp))

            // Primary Action Row (Spacious & Accessible — never cramped on narrow screens)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Like Pill with spring bounce & rolling counter
                Surface(
                    onClick = onLikeClick,
                    shape = RoundedCornerShape(999.dp),
                    color = likePillBgColor,
                    border = BorderStroke(1.dp, likePillBorderColor),
                    modifier = Modifier.testTag("like_button_${shayari.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (shayari.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (shayari.isLiked) VelvetRose else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(18.dp)
                                .scale(likeScale)
                        )
                        AnimatedContent(
                            targetState = shayari.likesCount,
                            transitionSpec = {
                                (fadeIn(tween(150)) + slideInVertically(tween(150)) { -it / 2 })
                                    .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(120)) { it / 2 })
                            },
                            label = "like_count_roll"
                        ) { count ->
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (shayari.isLiked) VelvetRose else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Listen / Recite Pill
                Surface(
                    onClick = { onReciteClick(shayari.lines, shayari.language) },
                    shape = RoundedCornerShape(999.dp),
                    color = primaryAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("recite_button_${shayari.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Recite Shayari",
                            tint = primaryAccent,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = com.example.util.localizedStringResource(com.example.R.string.action_recite),
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryAccent
                        )
                    }
                }

                // Save Bookmark with spring bounce
                IconButton(
                    onClick = onSaveClick,
                    modifier = Modifier.testTag("save_button_${shayari.id}")
                ) {
                    Icon(
                        imageVector = if (shayari.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save to favorites",
                        tint = if (shayari.isSaved) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.scale(saveScale)
                    )
                }

                // Social Share
                IconButton(
                    onClick = { showShareDialog = true },
                    modifier = Modifier.testTag("share_button_${shayari.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share to Social Media",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Secondary Studio & Utility Action Strip (Horizontally scrollable, crisp pills)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShayariUtilityPill(
                    icon = Icons.Default.Palette,
                    label = "Card Art",
                    tint = primaryAccent,
                    onClick = { onOpenCardStudio(shayari) },
                    testTag = "card_studio_button_${shayari.id}"
                )

                if (onOpenMushairaStudio != null) {
                    ShayariUtilityPill(
                        icon = Icons.Default.Mic,
                        label = "Recital Mic",
                        tint = VelvetRose,
                        onClick = { onOpenMushairaStudio(shayari) },
                        testTag = "mushaira_button_${shayari.id}"
                    )
                }

                if (onDownloadClick != null) {
                    ShayariUtilityPill(
                        icon = if (shayari.isDownloaded) Icons.Default.FileDownloadDone else Icons.Default.Download,
                        label = if (shayari.isDownloaded) "Saved Offline" else "Offline",
                        tint = if (shayari.isDownloaded) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = {
                            onDownloadClick()
                            val msg = if (shayari.isDownloaded) "Removed from offline storage" else "Downloaded for offline access"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        testTag = "download_button_${shayari.id}"
                    )
                }

                ShayariUtilityPill(
                    icon = Icons.Default.ContentCopy,
                    label = com.example.util.localizedStringResource(com.example.R.string.action_copy),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val textToCopy = "🖋️ *Kavya Setu • काव्यसेतु*\n\n${shayari.lines}\n\n— ${shayari.author}\n— Watermark: Kavya Setu (Built by Nihar Sales)\n#KavyaSetu #Poetry #Shayari"
                        clipboard.setPrimaryClip(ClipData.newPlainText("Shayari", textToCopy))
                        Toast.makeText(context, "Shayari copied with Kavya Setu watermark", Toast.LENGTH_SHORT).show()
                    },
                    testTag = "copy_button_${shayari.id}"
                )

                ShayariUtilityPill(
                    icon = Icons.Default.AutoAwesome,
                    label = if (isAnalyzing) "Analyzing..." else "AI Insight",
                    tint = primaryAccent,
                    onClick = { onAnalyzeWithGemini(shayari) },
                    testTag = "analyze_ai_button_${shayari.id}"
                )

                ShayariUtilityPill(
                    icon = Icons.Default.Translate,
                    label = if (showTapToDefineWords) "Hide Words" else "Define Words",
                    tint = if (showTapToDefineWords) VelvetRose else primaryAccent,
                    onClick = { showTapToDefineWords = !showTapToDefineWords },
                    testTag = "define_words_button_${shayari.id}"
                )
            }
        }
    }

    if (selectedLookupWord != null) {
        WordLookupPopoverDialog(
            word = selectedLookupWord!!,
            verseContext = shayari.lines,
            languageCode = shayari.language,
            onPronounce = { w, langCode -> onReciteClick(w, langCode) },
            onDismiss = { selectedLookupWord = null }
        )
    }

    if (showShareDialog) {
        FormattedSocialShareDialog(
            lines = shayari.lines,
            author = shayari.author,
            language = shayari.language,
            emotion = shayari.emotion,
            style = shayari.category,
            penName = shayari.penName,
            id = shayari.id,
            onDismiss = { showShareDialog = false }
        )
    }
}

@Composable
private fun ShayariUtilityPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
