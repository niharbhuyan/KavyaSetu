package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.VelvetRose
import com.example.util.localizedStringResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class PoetrySwipeDirection {
    NONE,
    LIKE_RIGHT,
    SAVE_LEFT
}

enum class PoetrySwipeAction {
    NONE,
    LIKE,
    SAVE,
    SHARE,
    DISMISS
}

enum class PoetrySwipeStage {
    IDLE,
    PREVIEW,
    PRIMARY_READY,
    DEEP_READY
}

data class PoetrySwipeVisualState(
    val direction: PoetrySwipeDirection,
    val progress: Float,
    val thresholdReached: Boolean,
    val tiltDegrees: Float
)

data class PoetrySwipeSpringState(
    val direction: PoetrySwipeDirection,
    val stage: PoetrySwipeStage,
    val progress: Float,
    val deepProgress: Float,
    val tiltDegrees: Float,
    val dragScale: Float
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
 * Computes two-stage spring swipe visual state:
 * - Stage 1 (PRIMARY_READY): Right = Like, Left = Save
 * - Stage 2 (DEEP_READY): Right = Share Verse, Left = Dismiss / Hide from Feed
 */
fun resolvePoetrySwipeSpringState(
    offsetXPx: Float,
    primaryThresholdPx: Float,
    deepThresholdPx: Float,
    maxSwipePx: Float
): PoetrySwipeSpringState {
    val safePrimary = primaryThresholdPx.coerceAtLeast(1f)
    val safeDeep = deepThresholdPx.coerceAtLeast(safePrimary + 1f)
    val safeMax = maxSwipePx.coerceAtLeast(safeDeep)
    val direction = when {
        offsetXPx > 6f -> PoetrySwipeDirection.LIKE_RIGHT
        offsetXPx < -6f -> PoetrySwipeDirection.SAVE_LEFT
        else -> PoetrySwipeDirection.NONE
    }
    val absOffset = abs(offsetXPx)
    val progress = (absOffset / safePrimary).coerceIn(0f, 1f)
    val deepProgress = ((absOffset - safePrimary) / (safeDeep - safePrimary)).coerceIn(0f, 1f)
    val stage = when {
        direction == PoetrySwipeDirection.NONE -> PoetrySwipeStage.IDLE
        absOffset >= safeDeep -> PoetrySwipeStage.DEEP_READY
        absOffset >= safePrimary -> PoetrySwipeStage.PRIMARY_READY
        else -> PoetrySwipeStage.PREVIEW
    }
    val normalizedTilt = (offsetXPx / safeMax).coerceIn(-1f, 1f)
    val tiltDegrees = normalizedTilt * 3.2f
    val dragScale = 1f - (progress * 0.018f) - (deepProgress * 0.012f)
    return PoetrySwipeSpringState(
        direction = direction,
        stage = stage,
        progress = progress,
        deepProgress = deepProgress,
        tiltDegrees = tiltDegrees,
        dragScale = dragScale.coerceIn(0.95f, 1f)
    )
}

/**
 * Velocity-aware two-stage swipe release evaluator:
 * - Deep drag right -> SHARE
 * - Deep drag left -> DISMISS (with spring exit animation & undo)
 * - Primary drag or crisp horizontal flick right -> LIKE
 * - Primary drag or crisp horizontal flick left -> SAVE
 */
fun evaluateSwipeReleaseAction(
    offsetXPx: Float,
    velocityXPxPerSec: Float,
    primaryThresholdPx: Float,
    deepThresholdPx: Float,
    flingVelocityThresholdPxPerSec: Float = 850f
): PoetrySwipeAction {
    val safePrimary = primaryThresholdPx.coerceAtLeast(1f)
    val safeDeep = deepThresholdPx.coerceAtLeast(safePrimary + 1f)
    return when {
        offsetXPx >= safeDeep -> PoetrySwipeAction.SHARE
        offsetXPx <= -safeDeep -> PoetrySwipeAction.DISMISS
        offsetXPx >= safePrimary ||
            (velocityXPxPerSec >= flingVelocityThresholdPxPerSec && offsetXPx >= safePrimary * 0.4f) ->
            PoetrySwipeAction.LIKE
        offsetXPx <= -safePrimary ||
            (velocityXPxPerSec <= -flingVelocityThresholdPxPerSec && offsetXPx <= -safePrimary * 0.4f) ->
            PoetrySwipeAction.SAVE
        else -> PoetrySwipeAction.NONE
    }
}

/**
 * Interactive two-stage bidirectional swipe container with smooth spring enter/exit transitions:
 * - Enter: spring fade + subtle scale + vertical reveal
 * - Swipe Right (Stage 1 / quick flick): Toggle Like (VelvetRose progress ring + haptic detent)
 * - Deep Swipe Right (Stage 2): Share Verse (EmeraldSage bloom + secondary haptic detent)
 * - Swipe Left (Stage 1 / quick flick): Toggle Save to Vault (AntiqueGold progress ring + haptic detent)
 * - Deep Swipe Left (Stage 2): Smooth spring fly-out + collapse exit from feed (with Undo in Feed)
 */
@Composable
fun SwipeablePoetryCard(
    shayariId: String,
    isLiked: Boolean,
    isSaved: Boolean,
    onSwipeLike: () -> Unit,
    onSwipeSave: () -> Unit,
    onSwipeShare: (() -> Unit)? = null,
    onSwipeDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val primaryThresholdPx = with(density) { 84.dp.toPx() }
    val deepThresholdPx = with(density) { 164.dp.toPx() }
    val maxSwipePx = with(density) { 216.dp.toPx() }
    val dismissFlyOutPx = with(density) { 420.dp.toPx() }

    val offsetX = remember(shayariId) { Animatable(0f) }
    val commitScale = remember(shayariId) { Animatable(1f) }
    var isCardVisible by remember(shayariId) { mutableStateOf(true) }
    var isDismissing by remember(shayariId) { mutableStateOf(false) }
    var lastCrossedStage by remember(shayariId) { mutableStateOf(PoetrySwipeStage.IDLE) }
    var confirmationBadge by remember(shayariId) { mutableStateOf<Pair<String, Color>?>(null) }

    LaunchedEffect(confirmationBadge) {
        if (confirmationBadge != null) {
            delay(950L)
            confirmationBadge = null
        }
    }

    val springState = remember(offsetX.value, primaryThresholdPx, deepThresholdPx, maxSwipePx) {
        resolvePoetrySwipeSpringState(
            offsetXPx = offsetX.value,
            primaryThresholdPx = primaryThresholdPx,
            deepThresholdPx = deepThresholdPx,
            maxSwipePx = maxSwipePx
        )
    }

    val errorTint = MaterialTheme.colorScheme.error
    val activeAccent = when (springState.direction) {
        PoetrySwipeDirection.LIKE_RIGHT -> {
            if (springState.stage == PoetrySwipeStage.DEEP_READY && onSwipeShare != null) EmeraldSage
            else VelvetRose
        }
        PoetrySwipeDirection.SAVE_LEFT -> {
            if (springState.stage == PoetrySwipeStage.DEEP_READY && onSwipeDismiss != null) errorTint
            else AntiqueGold
        }
        PoetrySwipeDirection.NONE -> Color.Transparent
    }

    val revealScale by animateFloatAsState(
        targetValue = when (springState.stage) {
            PoetrySwipeStage.DEEP_READY -> 1.24f
            PoetrySwipeStage.PRIMARY_READY -> 1.14f
            PoetrySwipeStage.PREVIEW -> 0.86f + (springState.progress * 0.16f)
            PoetrySwipeStage.IDLE -> 0.85f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipe_reveal_icon_scale"
    )

    val revealTint by animateColorAsState(
        targetValue = when (springState.stage) {
            PoetrySwipeStage.DEEP_READY, PoetrySwipeStage.PRIMARY_READY -> activeAccent
            PoetrySwipeStage.PREVIEW -> activeAccent.copy(alpha = 0.7f)
            PoetrySwipeStage.IDLE -> Color.Transparent
        },
        animationSpec = tween(150),
        label = "swipe_reveal_tint"
    )

    val likeLabel = localizedStringResource(R.string.swipe_action_like)
    val unlikeLabel = localizedStringResource(R.string.swipe_action_unlike)
    val likedLabel = localizedStringResource(R.string.swipe_action_liked)
    val releaseLikeLabel = localizedStringResource(R.string.swipe_action_release_like)
    val releaseShareLabel = localizedStringResource(R.string.swipe_action_release_share)
    val saveLabel = localizedStringResource(R.string.swipe_action_save)
    val savedLabel = localizedStringResource(R.string.swipe_action_saved)
    val removeSaveLabel = localizedStringResource(R.string.swipe_action_remove_save)
    val releaseSaveLabel = localizedStringResource(R.string.swipe_action_release_save)
    val releaseHideLabel = localizedStringResource(R.string.swipe_action_release_hide)

    AnimatedVisibility(
        visible = isCardVisible,
        enter = fadeIn(
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ) + scaleIn(
            initialScale = 0.93f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        exit = fadeOut(
            animationSpec = spring(stiffness = Spring.StiffnessMedium)
        ) + scaleOut(
            targetScale = 0.88f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium)
        ) + shrinkVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .testTag("swipeable_poetry_card_$shayariId")
        ) {
            // Directional two-stage action reveal canvas behind the card
            if (springState.direction != PoetrySwipeDirection.NONE) {
                val isRight = springState.direction == PoetrySwipeDirection.LIKE_RIGHT
                val isDeepStage = springState.stage == PoetrySwipeStage.DEEP_READY &&
                    ((isRight && onSwipeShare != null) || (!isRight && onSwipeDismiss != null))
                val isPrimaryStage = springState.stage == PoetrySwipeStage.PRIMARY_READY ||
                    (springState.stage == PoetrySwipeStage.DEEP_READY && !isDeepStage)

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isRight) {
                                    listOf(
                                        revealTint.copy(alpha = (0.28f * springState.progress).coerceAtMost(0.34f)),
                                        revealTint.copy(alpha = 0.10f * springState.progress),
                                        Color.Transparent
                                    )
                                } else {
                                    listOf(
                                        Color.Transparent,
                                        revealTint.copy(alpha = 0.10f * springState.progress),
                                        revealTint.copy(alpha = (0.28f * springState.progress).coerceAtMost(0.34f))
                                    )
                                }
                            )
                        )
                        .padding(horizontal = 20.dp),
                    contentAlignment = if (isRight) Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    val actionLabel = if (isRight) {
                        when {
                            isDeepStage -> releaseShareLabel
                            isLiked && isPrimaryStage -> unlikeLabel
                            isLiked -> likedLabel
                            isPrimaryStage -> releaseLikeLabel
                            else -> likeLabel
                        }
                    } else {
                        when {
                            isDeepStage -> releaseHideLabel
                            isSaved && isPrimaryStage -> removeSaveLabel
                            isSaved -> savedLabel
                            isPrimaryStage -> releaseSaveLabel
                            else -> saveLabel
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .alpha(springState.progress.coerceIn(0.18f, 1f))
                            .scale(revealScale)
                    ) {
                        if (!isRight) {
                            SwipeActionStatusChip(
                                label = actionLabel,
                                accentColor = revealTint,
                                emphasized = isPrimaryStage || isDeepStage
                            )
                        }

                        // Circular icon badge with live Canvas radial progress ring
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val strokeWidth = 3.dp.toPx()
                                drawArc(
                                    color = revealTint.copy(alpha = 0.22f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth)
                                )
                                drawArc(
                                    color = revealTint,
                                    startAngle = -90f,
                                    sweepAngle = 360f * springState.progress,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                if (isDeepStage) {
                                    drawCircle(
                                        color = revealTint.copy(alpha = 0.32f),
                                        radius = size.minDimension / 2f + 2.dp.toPx(),
                                        style = Stroke(width = 1.5.dp.toPx())
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = revealTint,
                                shadowElevation = if (isDeepStage) 10.dp else if (isPrimaryStage) 6.dp else 2.dp,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = when {
                                            isRight && isDeepStage -> Icons.Default.Share
                                            isRight && isLiked -> Icons.Default.FavoriteBorder
                                            isRight -> Icons.Default.Favorite
                                            isDeepStage -> Icons.Default.VisibilityOff
                                            isSaved -> Icons.Default.BookmarkBorder
                                            else -> Icons.Default.Bookmark
                                        },
                                        contentDescription = actionLabel,
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }

                        if (isRight) {
                            SwipeActionStatusChip(
                                label = actionLabel,
                                accentColor = revealTint,
                                emphasized = isPrimaryStage || isDeepStage
                            )
                        }
                    }
                }
            }

            // Draggable Poetry Card foreground with spring physics
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(shayariId, isLiked, isSaved, onSwipeShare != null, onSwipeDismiss != null) {
                        val velocityTracker = VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                                lastCrossedStage = PoetrySwipeStage.IDLE
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (isDismissing) return@detectHorizontalDragGestures
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val resistance = when {
                                    abs(offsetX.value) >= deepThresholdPx -> 0.28f
                                    abs(offsetX.value) >= primaryThresholdPx -> 0.58f
                                    else -> 1f
                                }
                                val target = (offsetX.value + dragAmount * resistance)
                                    .coerceIn(-maxSwipePx, maxSwipePx)
                                val nextState = resolvePoetrySwipeSpringState(
                                    offsetXPx = target,
                                    primaryThresholdPx = primaryThresholdPx,
                                    deepThresholdPx = deepThresholdPx,
                                    maxSwipePx = maxSwipePx
                                )
                                if (nextState.stage != lastCrossedStage) {
                                    when (nextState.stage) {
                                        PoetrySwipeStage.PRIMARY_READY ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        PoetrySwipeStage.DEEP_READY ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        else -> Unit
                                    }
                                    lastCrossedStage = nextState.stage
                                }
                                scope.launch {
                                    offsetX.snapTo(target)
                                }
                            },
                            onDragEnd = {
                                if (isDismissing) return@detectHorizontalDragGestures
                                val velocityX = velocityTracker.calculateVelocity().x
                                val resolvedAction = evaluateSwipeReleaseAction(
                                    offsetXPx = offsetX.value,
                                    velocityXPxPerSec = velocityX,
                                    primaryThresholdPx = primaryThresholdPx,
                                    deepThresholdPx = deepThresholdPx
                                )
                                val effectiveAction = when {
                                    resolvedAction == PoetrySwipeAction.SHARE && onSwipeShare == null ->
                                        PoetrySwipeAction.LIKE
                                    resolvedAction == PoetrySwipeAction.DISMISS && onSwipeDismiss == null ->
                                        PoetrySwipeAction.SAVE
                                    else -> resolvedAction
                                }

                                when (effectiveAction) {
                                    PoetrySwipeAction.LIKE -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        confirmationBadge = (if (isLiked) unlikeLabel else likedLabel) to VelvetRose
                                        onSwipeLike()
                                        scope.launch {
                                            launch {
                                                offsetX.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )
                                            }
                                            commitScale.animateTo(
                                                targetValue = 1.022f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessHigh
                                                )
                                            )
                                            commitScale.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                    }

                                    PoetrySwipeAction.SAVE -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        confirmationBadge = (if (isSaved) removeSaveLabel else savedLabel) to AntiqueGold
                                        onSwipeSave()
                                        scope.launch {
                                            launch {
                                                offsetX.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )
                                            }
                                            commitScale.animateTo(
                                                targetValue = 1.022f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessHigh
                                                )
                                            )
                                            commitScale.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                    }

                                    PoetrySwipeAction.SHARE -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        confirmationBadge = releaseShareLabel to EmeraldSage
                                        onSwipeShare?.invoke()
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

                                    PoetrySwipeAction.DISMISS -> {
                                        isDismissing = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        scope.launch {
                                            offsetX.animateTo(
                                                targetValue = -dismissFlyOutPx,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                            isCardVisible = false
                                            delay(220L)
                                            onSwipeDismiss?.invoke()
                                        }
                                    }

                                    PoetrySwipeAction.NONE -> {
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
                                }
                            },
                            onDragCancel = {
                                if (isDismissing) return@detectHorizontalDragGestures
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
                        rotationZ = if (isDismissing) -6f else springState.tiltDegrees
                        val combinedScale = springState.dragScale * commitScale.value
                        scaleX = combinedScale
                        scaleY = combinedScale
                        alpha = if (isDismissing) {
                            (1f - (abs(offsetX.value) / dismissFlyOutPx)).coerceIn(0f, 1f)
                        } else {
                            1f
                        }
                    },
                content = content
            )

            // Floating spring confirmation badge after swipe commit
            AnimatedVisibility(
                visible = confirmationBadge != null,
                enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                    scaleIn(
                        initialScale = 0.72f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ),
                exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.85f, animationSpec = tween(220)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 14.dp)
            ) {
                confirmationBadge?.let { (badgeText, badgeColor) ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeColor,
                        shadowElevation = 6.dp
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeActionStatusChip(
    label: String,
    accentColor: Color,
    emphasized: Boolean
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = if (emphasized) 0.26f else 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (emphasized) 0.85f else 0.55f))
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

/**
 * Compact interactive swipe hint banner displayed in the main feed above poetry cards,
 * with a spring-animated Restore button whenever cards have been hidden via deep left swipe.
 */
@Composable
fun FeedSwipeGestureHintPill(
    hiddenCount: Int = 0,
    onRestoreHidden: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val hintText = localizedStringResource(R.string.swipe_hint_bar)
    val restoreLabel = localizedStringResource(R.string.swipe_restore_hidden, hiddenCount)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("feed_swipe_hint_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = VelvetRose,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = hintText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.Bookmark,
                contentDescription = null,
                tint = AntiqueGold,
                modifier = Modifier.size(13.dp)
            )

            AnimatedVisibility(
                visible = hiddenCount > 0,
                enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                    scaleIn(
                        initialScale = 0.8f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ),
                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.8f, animationSpec = tween(180))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onRestoreHidden,
                        shape = RoundedCornerShape(999.dp),
                        color = AntiqueGold.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("feed_restore_hidden_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = restoreLabel,
                                tint = AntiqueGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = restoreLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                        }
                    }
                }
            }
        }
    }
}
