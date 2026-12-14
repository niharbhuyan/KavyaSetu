package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ContentTranslationEntity
import com.example.data.model.Shayari
import com.example.sync.DailyTrendingBatchState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.detectScriptCode
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier
import com.example.util.AppLocaleManager
import com.example.util.UiLocale
import com.example.util.localizedStringResource

/**
 * Resolves the adapted verse text for a [Shayari] according to the active UI locale
 * (`en` / `hi` / `or`) using Room cached translations and embedded fields.
 */
fun resolveAdaptedShayariText(
    shayari: Shayari,
    activeLocale: UiLocale,
    autoAdapt: Boolean,
    cachedTranslations: List<ContentTranslationEntity> = emptyList()
): String {
    if (!autoAdapt) return shayari.lines
    val targetCode = activeLocale.code.lowercase()
    val origCode = when (shayari.language.lowercase()) {
        "hindi", "hi" -> "hi"
        "odia", "oriya", "or" -> "or"
        "english", "en" -> "en"
        else -> shayari.language.lowercase()
    }
    if (origCode == targetCode) return shayari.lines

    val roomCached = cachedTranslations.firstOrNull {
        it.languageCode.equals(targetCode, ignoreCase = true) && it.body.isNotBlank()
    }?.body
    if (!roomCached.isNullOrBlank()) return roomCached

    return when (targetCode) {
        "en" -> shayari.translationEnglish.takeIf { it.isNotBlank() } ?: shayari.lines
        "hi" -> shayari.translationHindi.takeIf { it.isNotBlank() } ?: shayari.lines
        "or" -> shayari.translationOdia.takeIf { it.isNotBlank() } ?: shayari.lines
        else -> shayari.lines
    }
}

@Composable
fun MorningTrendingBatchCard(
    batchState: DailyTrendingBatchState,
    batchShayaris: List<Shayari>,
    translationsByShayari: Map<String, List<ContentTranslationEntity>>,
    poetryFontFamilyType: String = "serif",
    onOpenShayari: (Shayari) -> Unit,
    onRecite: (String, String) -> Unit,
    onShare: (Shayari) -> Unit,
    onRefreshBatch: () -> Unit,
    onDeliverAndPush: () -> Unit,
    onOpenFcmSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val activeLocale by AppLocaleManager.currentLocale.collectAsState()
    val autoAdapt by AppLocaleManager.autoAdaptContentToLocale.collectAsState()
    val primaryAccent = MaterialTheme.colorScheme.primary

    var selectedSpotlightLocale by remember(activeLocale) { mutableStateOf(activeLocale) }
    val topTrending = remember(batchShayaris, batchState.topTrendingByLanguage, selectedSpotlightLocale) {
        val preferredId = batchState.topTrendingByLanguage[selectedSpotlightLocale.code]
        batchShayaris.firstOrNull { preferredId != null && it.id == preferredId }
            ?: batchShayaris.firstOrNull {
                it.language.equals(selectedSpotlightLocale.contentLanguage.code, ignoreCase = true)
            }
            ?: batchShayaris.firstOrNull()
    }
    val remainingBatch = remember(batchShayaris, topTrending) {
        if (topTrending != null) batchShayaris.filter { it.id != topTrending.id } else emptyList()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("morning_trending_batch_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.2.dp, primaryAccent.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        if (isDark) {
                            listOf(Color(0xFF1D132B), Color(0xFF141022))
                        } else {
                            listOf(Color(0xFFFFF8EC), Color(0xFFF6EFE1))
                        }
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row: Morning Trending Batch Title + Refresh & FCM Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = VelvetRose.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, VelvetRose.copy(alpha = 0.6f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = null,
                                tint = VelvetRose,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = localizedStringResource(R.string.morning_batch_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = primaryAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${localizedStringResource(R.string.morning_batch_schedule_label)}: ${batchState.formattedDeliveryTime} • ${activeLocale.shortBadge}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onRefreshBatch,
                        enabled = !batchState.isRefreshing,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("morning_batch_refresh_button")
                    ) {
                        if (batchState.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = primaryAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = localizedStringResource(R.string.morning_batch_refresh),
                                tint = primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenFcmSettings,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("morning_batch_fcm_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = localizedStringResource(R.string.morning_batch_fcm_settings),
                            tint = VelvetRose,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Status pills row (Fresh batch count + FCM Topic active)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = primaryAccent.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, primaryAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = localizedStringResource(
                            R.string.morning_batch_fresh_count,
                            batchShayaris.size.coerceAtLeast(1)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = primaryAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = EmeraldSage.copy(alpha = 0.15f),
                    border = BorderStroke(0.8.dp, EmeraldSage.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (batchState.fcmDailyPushEnabled) {
                            "FCM • ${activeLocale.fcmTopicName}"
                        } else {
                            "FCM Paused"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldSage,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Per-Language Daily Trending Spotlight Selector (English / हिन्दी / ଓଡ଼ିଆ)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("morning_batch_language_picks_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                UiLocale.entries.forEach { localeChip ->
                    val isSelected = selectedSpotlightLocale == localeChip
                    val chipFont = resolveScriptFontFamily(localeChip.code, "sans")
                    Surface(
                        onClick = { selectedSpotlightLocale = localeChip },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) primaryAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 0.8.dp,
                            color = if (isSelected) primaryAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("morning_spotlight_lang_${localeChip.code}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = localeChip.nativeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = chipFont,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // #1 Top Trending Spotlight
            if (topTrending != null) {
                val topTranslations = translationsByShayari[topTrending.id].orEmpty()
                val adaptedTopText = remember(topTrending, selectedSpotlightLocale, autoAdapt, topTranslations) {
                    resolveAdaptedShayariText(topTrending, selectedSpotlightLocale, autoAdapt, topTranslations)
                }
                val topScriptCode = remember(adaptedTopText, topTrending.language) {
                    detectScriptCode(adaptedTopText, topTrending.language)
                }
                val topFontFamily = remember(topScriptCode, poetryFontFamilyType) {
                    resolveScriptFontFamily(topScriptCode, poetryFontFamilyType)
                }
                val topLineMult = remember(topScriptCode) {
                    resolveScriptLineHeightMultiplier(topScriptCode, 1.5f)
                }
                val topTextDirection = remember(adaptedTopText, topTrending.language) {
                    com.example.ui.theme.resolveScriptTextDirection(adaptedTopText, topTrending.language)
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.92f),
                    border = BorderStroke(1.dp, VelvetRose.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenShayari(topTrending) }
                        .testTag("morning_batch_top_trending_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = VelvetRose
                            ) {
                                Text(
                                    text = "🔥 ${localizedStringResource(R.string.morning_batch_top_badge)} • ${selectedSpotlightLocale.shortBadge}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = resolveScriptFontFamily(activeLocale.code, "sans")
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "❤️ ${topTrending.likesCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = VelvetRose
                            )
                        }

                        Text(
                            text = adaptedTopText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = topFontFamily,
                                fontSize = 18.sp,
                                lineHeight = (18f * topLineMult).sp,
                                fontWeight = FontWeight.Medium,
                                textDirection = topTextDirection
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val topAuthorScript = detectScriptCode(topTrending.author, topTrending.language)
                            Text(
                                text = "— ${topTrending.author}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = resolveScriptFontFamily(topAuthorScript, "sans"),
                                    fontStyle = if (topAuthorScript == "en") FontStyle.Italic else FontStyle.Normal
                                ),
                                color = primaryAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(
                                    onClick = { onRecite(adaptedTopText, activeLocale.contentLanguage.code) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("morning_top_recite_btn")
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(localizedStringResource(R.string.action_recite), style = MaterialTheme.typography.labelSmall)
                                }
                                FilledTonalButton(
                                    onClick = { onShare(topTrending) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("morning_top_share_btn")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(localizedStringResource(R.string.action_share), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Horizontal carousel of the remaining Fresh Morning Batch items (#2..#5)
            if (remainingBatch.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("morning_batch_carousel")
                ) {
                    itemsIndexed(remainingBatch, key = { _, item -> "batch_${item.id}" }) { idx, item ->
                        val itemTranslations = translationsByShayari[item.id].orEmpty()
                        val adaptedText = remember(item, activeLocale, autoAdapt, itemTranslations) {
                            resolveAdaptedShayariText(item, activeLocale, autoAdapt, itemTranslations)
                        }
                        val scriptCode = remember(adaptedText, item.language) {
                            detectScriptCode(adaptedText, item.language)
                        }
                        val fontFamily = remember(scriptCode, poetryFontFamilyType) {
                            resolveScriptFontFamily(scriptCode, poetryFontFamilyType)
                        }
                        val lineMult = remember(scriptCode) {
                            resolveScriptLineHeightMultiplier(scriptCode, 1.48f)
                        }

                        Surface(
                            onClick = { onOpenShayari(item) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.65f else 0.9f),
                            border = BorderStroke(0.9.dp, primaryAccent.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .width(220.dp)
                                .testTag("morning_batch_item_${idx + 2}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val itemLangLabel = com.example.data.model.Language.fromCode(item.language)
                                        .getLocalizedName(activeLocale)
                                    Text(
                                        text = "#${idx + 2} • $itemLangLabel",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = resolveScriptFontFamily(activeLocale.code, "sans")
                                        ),
                                        color = primaryAccent
                                    )
                                    Text(
                                        text = "❤️ ${item.likesCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = adaptedText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = fontFamily,
                                        fontSize = 14.sp,
                                        lineHeight = (14f * lineMult).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val itemAuthorScript = detectScriptCode(item.author, item.language)
                                Text(
                                    text = "— ${item.author}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = resolveScriptFontFamily(itemAuthorScript, "sans"),
                                        fontStyle = if (itemAuthorScript == "en") FontStyle.Italic else FontStyle.Normal
                                    ),
                                    color = primaryAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Row: Deliver Fresh Batch + Push Now & FCM Schedule
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDeliverAndPush,
                    enabled = !batchState.isRefreshing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = DeepMidnight
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("morning_batch_deliver_push_btn")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (batchState.isRefreshing) {
                            localizedStringResource(R.string.morning_batch_refreshing)
                        } else {
                            localizedStringResource(R.string.morning_batch_deliver_push)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenFcmSettings,
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("morning_batch_schedule_btn")
                ) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = localizedStringResource(R.string.morning_batch_fcm_settings),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = primaryAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
