package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.VelvetRose
import kotlinx.coroutines.launch
import java.util.UUID

enum class KavyaToastTone {
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
    SYNC
}

data class KavyaToastAction(
    val label: String,
    val onClick: () -> Unit
)

data class KavyaToastData(
    val id: String = UUID.randomUUID().toString(),
    val message: String,
    val subtitle: String? = null,
    val tone: KavyaToastTone = KavyaToastTone.INFO,
    val primaryAction: KavyaToastAction? = null,
    val secondaryAction: KavyaToastAction? = null,
    val durationMillis: Long = 4200L
)

/**
 * Bottom-center toast notification host powered by spring physics, swipe-down-to-dismiss,
 * auto-dismiss progress hairline, and customizable primary/secondary action buttons.
 */
@Composable
fun KavyaToastHost(
    toast: KavyaToastData?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var renderedToast by remember { mutableStateOf<KavyaToastData?>(null) }
    var isDragging by remember { mutableStateOf(false) }

    val entryOffsetPx = remember(density) { with(density) { 88.dp.toPx() } }
    val dismissThresholdPx = remember(density) { with(density) { 48.dp.toPx() } }

    val offsetY = remember { Animatable(entryOffsetPx) }
    val scale = remember { Animatable(0.90f) }
    val alpha = remember { Animatable(0f) }
    val progress = remember { Animatable(1f) }

    // Smooth spring entrance & exit transitions whenever toast changes
    LaunchedEffect(toast?.id) {
        if (toast != null) {
            renderedToast = toast
            offsetY.snapTo(entryOffsetPx)
            scale.snapTo(0.88f)
            alpha.snapTo(0f)
            progress.snapTo(1f)

            // Parallel spring physics entrance
            launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                alpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 180)
                )
            }
        } else if (renderedToast != null) {
            // Spring slide-out before unmounting
            val exitJob1 = launch {
                offsetY.animateTo(
                    targetValue = entryOffsetPx,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            val exitJob2 = launch {
                scale.animateTo(
                    targetValue = 0.92f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                )
            }
            val exitJob3 = launch {
                alpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 160)
                )
            }
            exitJob1.join()
            exitJob2.join()
            exitJob3.join()
            renderedToast = null
        }
    }

    // Countdown auto-dismiss timer that pauses while dragging
    LaunchedEffect(renderedToast?.id, isDragging) {
        val active = renderedToast ?: return@LaunchedEffect
        if (toast?.id != active.id) return@LaunchedEffect
        if (isDragging) return@LaunchedEffect
        val remainingMs = (active.durationMillis * progress.value).toLong().coerceAtLeast(250L)
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = remainingMs.toInt(),
                easing = LinearEasing
            )
        )
        if (toast?.id == active.id && !isDragging) {
            onDismiss()
        }
    }

    val current = renderedToast ?: return

    val accentColor = when (current.tone) {
        KavyaToastTone.INFO -> AntiqueGold
        KavyaToastTone.SUCCESS -> EmeraldSage
        KavyaToastTone.WARNING -> SaffronAmber
        KavyaToastTone.ERROR -> VelvetRose
        KavyaToastTone.SYNC -> MysticTeal
    }

    val icon: ImageVector = when (current.tone) {
        KavyaToastTone.INFO -> Icons.Rounded.Info
        KavyaToastTone.SUCCESS -> Icons.Rounded.CheckCircle
        KavyaToastTone.WARNING -> Icons.Rounded.CloudOff
        KavyaToastTone.ERROR -> Icons.Rounded.ErrorOutline
        KavyaToastTone.SYNC -> Icons.Rounded.CloudSync
    }

    val isDarkSurface = MaterialTheme.colorScheme.background.red < 0.3f
    val pillContainerColor = if (isDarkSurface) {
        DeepMidnight.copy(alpha = 0.96f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = pillContainerColor,
            tonalElevation = 10.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(
                width = 1.25.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.72f),
                        accentColor.copy(alpha = 0.28f),
                        AntiqueGold.copy(alpha = 0.48f)
                    )
                )
            ),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = offsetY.value
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            // Allow dragging down freely; subtle elastic resistance when pulling up
                            val next = if (offsetY.value + delta < 0f) {
                                (offsetY.value + delta * 0.25f).coerceAtLeast(-28f)
                            } else {
                                offsetY.value + delta
                            }
                            offsetY.snapTo(next)
                        }
                    },
                    onDragStarted = { isDragging = true },
                    onDragStopped = { velocity ->
                        isDragging = false
                        if (offsetY.value > dismissThresholdPx || velocity > 650f) {
                            onDismiss()
                        } else {
                            scope.launch {
                                offsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                )
                .testTag("kavya_toast_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Glowing tone badge icon
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = current.tone.name,
                            tint = accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Message & optional subtitle
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = current.message,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!current.subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = current.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 11.5.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Inline single action when compact & no secondary action
                    if (current.primaryAction != null && current.secondaryAction == null) {
                        Button(
                            onClick = {
                                val callback = current.primaryAction.onClick
                                onDismiss()
                                callback()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = if (current.tone == KavyaToastTone.INFO || current.tone == KavyaToastTone.WARNING) {
                                    DeepMidnight
                                } else {
                                    Color.White
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("kavya_toast_primary_action")
                        ) {
                            Text(
                                text = current.primaryAction.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("kavya_toast_dismiss")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Dual-action customizable button footer when both primary and secondary actions are supplied
                if (current.primaryAction != null && current.secondaryAction != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 58.dp, end = 12.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                val callback = current.secondaryAction.onClick
                                onDismiss()
                                callback()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("kavya_toast_secondary_action")
                        ) {
                            Text(
                                text = current.secondaryAction.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                val callback = current.primaryAction.onClick
                                onDismiss()
                                callback()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = if (current.tone == KavyaToastTone.INFO || current.tone == KavyaToastTone.WARNING) {
                                    DeepMidnight
                                } else {
                                    Color.White
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("kavya_toast_primary_action")
                        ) {
                            Text(
                                text = current.primaryAction.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // Subtle auto-dismiss countdown hairline
                LinearProgressIndicator(
                    progress = { progress.value.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = accentColor.copy(alpha = 0.8f),
                    trackColor = accentColor.copy(alpha = 0.12f),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}
