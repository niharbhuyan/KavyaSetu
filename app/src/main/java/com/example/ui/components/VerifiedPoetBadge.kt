package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldSage

/**
 * Configuration parameters governing the subtle scale entrance and breathing pulse
 * of verified poet badges when scrolled into the viewport.
 */
data class VerifiedBadgePulseSpec(
    val entryStartScale: Float,
    val restingScale: Float,
    val pulsePeakScale: Float,
    val haloMinAlpha: Float,
    val haloMaxAlpha: Float,
    val haloRingExpansionScale: Float,
    val pulseDurationMs: Int
)

/**
 * Resolved frame values for verified poet badge scale & glow animations.
 */
data class VerifiedBadgeMotionState(
    val scale: Float,
    val haloAlpha: Float,
    val haloRingScale: Float
)

fun resolveVerifiedBadgePulseSpec(isHeroBadge: Boolean): VerifiedBadgePulseSpec =
    if (isHeroBadge) {
        VerifiedBadgePulseSpec(
            entryStartScale = 0.80f,
            restingScale = 1.0f,
            pulsePeakScale = 1.065f,
            haloMinAlpha = 0.14f,
            haloMaxAlpha = 0.42f,
            haloRingExpansionScale = 1.32f,
            pulseDurationMs = 1700
        )
    } else {
        VerifiedBadgePulseSpec(
            entryStartScale = 0.84f,
            restingScale = 1.0f,
            pulsePeakScale = 1.055f,
            haloMinAlpha = 0.10f,
            haloMaxAlpha = 0.34f,
            haloRingExpansionScale = 1.24f,
            pulseDurationMs = 1900
        )
    }

/**
 * Pure computation combining viewport entry progress (`0f..1f+` with spring overshoot) and
 * subtle pulse progress (`0f..1f`) into badge scale and aura halo properties.
 */
fun resolveVerifiedBadgeAnimatedValues(
    entryProgress: Float,
    pulseFraction: Float,
    spec: VerifiedBadgePulseSpec
): VerifiedBadgeMotionState {
    val clampedPulse = pulseFraction.coerceIn(0f, 1f)
    val baseScale = spec.entryStartScale + (spec.restingScale - spec.entryStartScale) * entryProgress
    val pulseWeight = entryProgress.coerceIn(0f, 1f)
    val pulseScaleBoost = (spec.pulsePeakScale - spec.restingScale) * clampedPulse * pulseWeight
    val finalScale = (baseScale + pulseScaleBoost).coerceIn(0.75f, 1.16f)

    val haloAlpha = ((spec.haloMinAlpha + (spec.haloMaxAlpha - spec.haloMinAlpha) * clampedPulse) * pulseWeight)
        .coerceIn(0f, 0.65f)
    val haloRingScale = 1f + (spec.haloRingExpansionScale - 1f) * clampedPulse * pulseWeight

    return VerifiedBadgeMotionState(
        scale = finalScale,
        haloAlpha = haloAlpha,
        haloRingScale = haloRingScale
    )
}

fun isLazyItemVisible(visibleKeys: Set<Any>, itemKey: Any): Boolean =
    visibleKeys.contains(itemKey)

@Composable
private fun rememberVerifiedBadgeMotionState(
    isVisibleInViewport: Boolean,
    isHeroBadge: Boolean
): VerifiedBadgeMotionState {
    val spec = remember(isHeroBadge) { resolveVerifiedBadgePulseSpec(isHeroBadge) }

    val entryProgress by animateFloatAsState(
        targetValue = if (isVisibleInViewport) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "verified_badge_entry_scale"
    )

    val pulseFraction = if (isVisibleInViewport) {
        val infiniteTransition = rememberInfiniteTransition(label = "verified_badge_pulse_loop")
        val animValue by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = spec.pulseDurationMs,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "verified_badge_pulse_fraction"
        )
        animValue
    } else {
        0f
    }

    return remember(entryProgress, pulseFraction, spec) {
        resolveVerifiedBadgeAnimatedValues(
            entryProgress = entryProgress,
            pulseFraction = pulseFraction,
            spec = spec
        )
    }
}

/**
 * Circular Verified Poet shield overlay (for avatar medallions) that scales in with spring physics
 * and emits a subtle breathing halo pulse whenever scrolled into view.
 */
@Composable
fun VerifiedPoetShieldBadge(
    isVisibleInViewport: Boolean,
    contentDescription: String,
    accentColor: Color = EmeraldSage,
    size: Dp = 24.dp,
    iconSize: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val motion = rememberVerifiedBadgeMotionState(
        isVisibleInViewport = isVisibleInViewport,
        isHeroBadge = true
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .drawBehind {
                if (motion.haloAlpha > 0.01f) {
                    val ringRadius = (this.size.minDimension / 2f) * motion.haloRingScale
                    drawCircle(
                        color = accentColor.copy(alpha = motion.haloAlpha * 0.48f),
                        radius = ringRadius
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = motion.haloAlpha * 0.85f),
                        radius = ringRadius,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }
            .graphicsLayer {
                scaleX = motion.scale
                scaleY = motion.scale
            }
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, accentColor),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = contentDescription,
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Credential pill badge (`✓ Verified Poet`) with scroll-triggered spring scale entrance
 * and subtle radiating aura glow.
 */
@Composable
fun VerifiedPoetCredentialPill(
    text: String,
    isVisibleInViewport: Boolean,
    accentColor: Color = EmeraldSage,
    modifier: Modifier = Modifier
) {
    val motion = rememberVerifiedBadgeMotionState(
        isVisibleInViewport = isVisibleInViewport,
        isHeroBadge = true
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = 0.16f + (motion.haloAlpha * 0.15f)),
        border = BorderStroke(1.dp, accentColor.copy(alpha = (0.45f + motion.haloAlpha * 0.65f).coerceIn(0f, 1f))),
        modifier = modifier
            .drawBehind {
                if (motion.haloAlpha > 0.01f) {
                    val pad = 3.dp.toPx() * (motion.haloRingScale - 0.9f).coerceAtLeast(0.1f)
                    drawRoundRect(
                        color = accentColor.copy(alpha = motion.haloAlpha * 0.45f),
                        topLeft = androidx.compose.ui.geometry.Offset(-pad, -pad),
                        size = androidx.compose.ui.geometry.Size(
                            width = size.width + pad * 2f,
                            height = size.height + pad * 2f
                        ),
                        cornerRadius = CornerRadius(size.height, size.height),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
            .graphicsLayer {
                // Subtle pill scale keeps layout tidy while icon inside breathes slightly stronger
                val subtlePillScale = 1f + (motion.scale - 1f) * 0.55f
                scaleX = subtlePillScale
                scaleY = subtlePillScale
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        scaleX = motion.scale
                        scaleY = motion.scale
                    }
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

/**
 * Compact verified checkmark badge for TopBar, Related Poet cards, and Directory items
 * that subtly scales and pulses when scrolled into view.
 */
@Composable
fun VerifiedPoetIconPulse(
    isVisibleInViewport: Boolean,
    contentDescription: String?,
    tint: Color = EmeraldSage,
    iconSize: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    val motion = rememberVerifiedBadgeMotionState(
        isVisibleInViewport = isVisibleInViewport,
        isHeroBadge = false
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .drawBehind {
                if (motion.haloAlpha > 0.01f) {
                    drawCircle(
                        color = tint.copy(alpha = motion.haloAlpha * 0.55f),
                        radius = (this.size.minDimension / 2f) * motion.haloRingScale
                    )
                }
            }
            .graphicsLayer {
                scaleX = motion.scale
                scaleY = motion.scale
            }
    ) {
        Icon(
            imageVector = Icons.Default.Verified,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}
