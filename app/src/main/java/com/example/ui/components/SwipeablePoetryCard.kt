package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class PoetrySwipeDirection {
    NONE,
    LIKE_RIGHT,
    SAVE_LEFT
}

data class PoetrySwipeVisualState(
    val direction: PoetrySwipeDirection,
    val progress: Float,
    val thresholdReached: Boolean,
    val tiltDegrees: Float
)

/**
 * Pure helper computing visual swipe state (direction, normalized 0..1 progress, threshold status, and card tilt).
 */
fun resolvePoetrySwipeVisualState(
    offsetXPx: Float,
    thresholdPx: Float,
    maxSwipePx: Float
): PoetrySwipeVisualState {
    val safeThreshold = thresholdPx.coerceAtLeast(1f)
    val safeMax = maxSwipePx.coerceAtLeast(safeThreshold)
    val direction = when {
        offsetXPx > 6f -> PoetrySwipeDirection.LIKE_RIGHT
        offsetXPx < -6f -> PoetrySwipeDirection.SAVE_LEFT
        else -> PoetrySwipeDirection.NONE
    }
    val absOffset = abs(offsetXPx)
    val progress = (absOffset / safeThreshold).coerceIn(0f, 1f)
    val thresholdReached = absOffset >= safeThreshold
    val normalizedTilt = (offsetXPx / safeMax).coerceIn(-1f, 1f)
    val tiltDegrees = normalizedTilt * 2.4f
    return PoetrySwipeVisualState(
        direction = direction,
        progress = progress,
        thresholdReached = thresholdReached,
        tiltDegrees = tiltDegrees
    )
}

/**
 * Evaluates whether a released horizontal swipe gesture should trigger Like (right) or Save (left).
 */
fun evaluateSwipeGestureRelease(
    offsetXPx: Float,
    thresholdPx: Float
): PoetrySwipeDirection {
    return when {
        offsetXPx >= thresholdPx -> PoetrySwipeDirection.LIKE_RIGHT
        offsetXPx <= -thresholdPx -> PoetrySwipeDirection.SAVE_LEFT
        else -> PoetrySwipeDirection.NONE
    }
}

/**
 * Interactive bidirectional swipe container for feed poetry cards:
 * - Swipe Right -> Toggle Like / Appreciate (VelvetRose backdrop + haptic detent)
 * - Swipe Left -> Toggle Save to Vault (AntiqueGold backdrop + haptic detent)
 * Uses detectHorizontalDragGestures so vertical LazyColumn scrolling stays fluid.
 */
@Composable
fun SwipeablePoetryCard(
    shayariId: String,
    isLiked: Boolean,
    isSaved: Boolean,
    onSwipeLike: () -> Unit,
    onSwipeSave: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val thresholdPx = with(density) { 88.dp.toPx() }
    val maxSwipePx = with(density) { 148.dp.toPx() }
    val offsetX = remember(shayariId) { Animatable(0f) }
    var wasThresholdCrossed by remember(shayariId) { mutableStateOf(false) }

    val visualState = remember(offsetX.value, thresholdPx, maxSwipePx) {
        resolvePoetrySwipeVisualState(offsetX.value, thresholdPx, maxSwipePx)
    }

    val revealScale by animateFloatAsState(
        targetValue = if (visualState.thresholdReached) 1.16f else 0.88f + (visualState.progress * 0.16f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipe_reveal_icon_scale"
    )

    val revealTint by animateColorAsState(
        targetValue = when (visualState.direction) {
            PoetrySwipeDirection.LIKE_RIGHT -> if (visualState.thresholdReached) VelvetRose else VelvetRose.copy(alpha = 0.65f)
            PoetrySwipeDirection.SAVE_LEFT -> if (visualState.thresholdReached) AntiqueGold else AntiqueGold.copy(alpha = 0.65f)
            PoetrySwipeDirection.NONE -> Color.Transparent
        },
        animationSpec = tween(160),
        label = "swipe_reveal_tint"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("swipeable_poetry_card_$shayariId")
    ) {
        // Directional action reveal canvas behind the card
        if (visualState.direction != PoetrySwipeDirection.NONE) {
            val isRight = visualState.direction == PoetrySwipeDirection.LIKE_RIGHT
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = if (isRight) {
                                listOf(
                                    revealTint.copy(alpha = 0.24f * visualState.progress),
                                    revealTint.copy(alpha = 0.08f * visualState.progress),
                                    Color.Transparent
                                )
                            } else {
                                listOf(
                                    Color.Transparent,
                                    revealTint.copy(alpha = 0.08f * visualState.progress),
                                    revealTint.copy(alpha = 0.24f * visualState.progress)
                                )
                            }
                        )
                    )
                    .padding(horizontal = 22.dp),
                contentAlignment = if (isRight) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .alpha(visualState.progress.coerceIn(0.15f, 1f))
                        .scale(revealScale)
                ) {
                    if (!isRight) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = revealTint.copy(alpha = if (visualState.thresholdReached) 0.28f else 0.16f),
                            border = BorderStroke(1.dp, revealTint.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = when {
                                    isSaved && visualState.thresholdReached -> "Remove Save"
                                    isSaved -> "Saved"
                                    visualState.thresholdReached -> "Release to Save"
                                    else -> "Save"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = revealTint,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = revealTint,
                        shadowElevation = if (visualState.thresholdReached) 8.dp else 2.dp,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    isRight && isLiked -> Icons.Default.FavoriteBorder
                                    isRight -> Icons.Default.Favorite
                                    isSaved -> Icons.Default.BookmarkBorder
                                    else -> Icons.Default.Bookmark
                                },
                                contentDescription = if (isRight) "Swipe Like" else "Swipe Save",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (isRight) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = revealTint.copy(alpha = if (visualState.thresholdReached) 0.28f else 0.16f),
                            border = BorderStroke(1.dp, revealTint.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = when {
                                    isLiked && visualState.thresholdReached -> "Unlike"
                                    isLiked -> "Liked"
                                    visualState.thresholdReached -> "Release to Like"
                                    else -> "Like"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = revealTint,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Draggable Poetry Card foreground
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(shayariId, isLiked, isSaved) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            wasThresholdCrossed = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val damped = if (abs(offsetX.value) >= thresholdPx) dragAmount * 0.45f else dragAmount
                            val target = (offsetX.value + damped).coerceIn(-maxSwipePx, maxSwipePx)
                            val crossedNow = abs(target) >= thresholdPx
                            if (crossedNow && !wasThresholdCrossed) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                wasThresholdCrossed = true
                            } else if (!crossedNow && wasThresholdCrossed) {
                                wasThresholdCrossed = false
                            }
                            scope.launch {
                                offsetX.snapTo(target)
                            }
                        },
                        onDragEnd = {
                            val result = evaluateSwipeGestureRelease(offsetX.value, thresholdPx)
                            when (result) {
                                PoetrySwipeDirection.LIKE_RIGHT -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSwipeLike()
                                }
                                PoetrySwipeDirection.SAVE_LEFT -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSwipeSave()
                                }
                                PoetrySwipeDirection.NONE -> Unit
                            }
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    )
                }
                .graphicsLayer {
                    translationX = offsetX.value
                    rotationZ = visualState.tiltDegrees
                },
            content = content
        )
    }
}

/**
 * Compact interactive swipe hint banner displayed in the main feed above poetry cards.
 */
@Composable
fun FeedSwipeGestureHintPill(
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("feed_swipe_hint_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = VelvetRose,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "Swipe Right to Like  •  Double-Tap Verse  •  Swipe Left to Save",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(5.dp))
            Icon(
                imageVector = Icons.Default.Bookmark,
                contentDescription = null,
                tint = AntiqueGold,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
