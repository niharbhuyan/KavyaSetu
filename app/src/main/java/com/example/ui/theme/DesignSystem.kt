package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Emotion

/**
 * Adds a subtle, atmospheric radial sanctuary glow behind main screens so
 * surfaces feel warm and dimensional in both Obsidian Dark and Parchment Light themes.
 */
fun Modifier.sanctuaryAtmosphere(isDark: Boolean): Modifier = this.drawBehind {
    val primaryGlow = if (isDark) AntiqueGold.copy(alpha = 0.08f) else DarkGold.copy(alpha = 0.06f)
    val secondaryGlow = if (isDark) VelvetRose.copy(alpha = 0.06f) else MysticTeal.copy(alpha = 0.05f)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(primaryGlow, Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.08f),
            radius = size.width * 0.95f
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(secondaryGlow, Color.Transparent),
            center = Offset(size.width * 0.12f, size.height * 0.65f),
            radius = size.width * 0.85f
        )
    )
}

/**
 * Draws delicate gilded corner brackets on royal literary cards (Daily Pick, featured poems).
 */
fun Modifier.gildedCornerFiligree(
    color: Color = AntiqueGold.copy(alpha = 0.45f),
    cornerLength: Dp = 14.dp,
    inset: Dp = 10.dp,
    strokeWidth: Dp = 1.25.dp
): Modifier = this.drawBehind {
    val len = cornerLength.toPx()
    val pad = inset.toPx()
    val sw = strokeWidth.toPx()

    // Top-left bracket
    drawLine(color, Offset(pad, pad), Offset(pad + len, pad), sw, StrokeCap.Round)
    drawLine(color, Offset(pad, pad), Offset(pad, pad + len), sw, StrokeCap.Round)

    // Top-right bracket
    drawLine(color, Offset(size.width - pad - len, pad), Offset(size.width - pad, pad), sw, StrokeCap.Round)
    drawLine(color, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), sw, StrokeCap.Round)

    // Bottom-left bracket
    drawLine(color, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), sw, StrokeCap.Round)
    drawLine(color, Offset(pad, size.height - pad - len), Offset(pad, size.height - pad), sw, StrokeCap.Round)

    // Bottom-right bracket
    drawLine(color, Offset(size.width - pad - len, size.height - pad), Offset(size.width - pad, size.height - pad), sw, StrokeCap.Round)
    drawLine(color, Offset(size.width - pad, size.height - pad - len), Offset(size.width - pad, size.height - pad), sw, StrokeCap.Round)
}

object ModifierFiligreeHelper {
    fun dailyPickFiligree(): Modifier = Modifier.gildedCornerFiligree(
        color = AntiqueGold.copy(alpha = 0.45f),
        cornerLength = 15.dp,
        inset = 10.dp,
        strokeWidth = 1.25.dp
    )
}

/**
 * Semantic pigment per poetic emotion for subtle left-edge editorial accents.
 */
fun emotionAccentColor(emotion: Emotion): Color {
    return when (emotion.code.lowercase()) {
        "ishq", "love", "romance", "mohabbat" -> VelvetRose
        "dard", "sad", "melancholy", "viraha", "gham" -> RoyalIndigo
        "sukoon", "peace", "hope", "tranquility", "nature" -> MysticTealSoft
        "bhakti", "devotion", "spiritual", "sufi" -> SaffronAmber
        "motivation", "courage", "patriotism", "josh" -> EmeraldSage
        else -> AntiqueGold
    }
}

/**
 * Cohesive editorial section header with Playfair Display title and optional action pill.
 */
@Composable
fun KavyaSectionHeader(
    title: String,
    subtitle: String? = null,
    trailingActionLabel: String? = null,
    onTrailingActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = PlayfairDisplayFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!trailingActionLabel.isNullOrBlank() && onTrailingActionClick != null) {
            Surface(
                onClick = onTrailingActionClick,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Text(
                    text = trailingActionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Refined editorial empty state card showcasing the bespoke gilded scroll artwork.
 */
@Composable
fun KavyaEmptyStateCard(
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_scroll_1796751956928),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(148.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = PlayfairDisplayFontFamily,
                    fontSize = 20.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!primaryActionLabel.isNullOrBlank() && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onPrimaryAction,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = primaryActionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
