package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SemanticMatchItem
import com.example.data.model.SemanticSearchHistoryEntry
import com.example.data.model.SemanticSearchResponse
import com.example.data.model.Shayari
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.VelvetRose

/**
 * SMART SEARCH & MATCH:
 * Cross-lingual Gemini AI semantic search and similarity matcher across the local Room SQLite catalog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SemanticSearchSection(
    currentQuery: String,
    isSearching: Boolean,
    response: SemanticSearchResponse?,
    errorMessage: String?,
    recentSemanticSearches: List<SemanticSearchHistoryEntry>,
    onTriggerSemanticSearch: (String) -> Unit,
    onClearSemanticSearch: () -> Unit,
    onOpenShayari: (Shayari) -> Unit,
    onReciteShayari: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sampleIntents = listOf(
        "longing in monsoon rain",
        "fearless courage against storms",
        "Sufi devotion & inner peace",
        "quiet midnight heartbreak"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("semantic_search_section")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        color = AntiqueGold.copy(alpha = 0.2f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Psychology,
                                contentDescription = "Smart Semantic Search",
                                tint = AntiqueGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Smart Semantic Match (Gemini AI)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = AntiqueGold
                        )
                        Text(
                            text = "Matches feelings, metaphors & imagery across Urdu, Hindi, Odia & English",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (response != null) {
                    IconButton(onClick = onClearSemanticSearch) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Clear semantic results",
                            tint = VelvetRose
                        )
                    }
                }
            }

            // Trigger Button using current Explore search query
            Button(
                onClick = {
                    val q = currentQuery.ifBlank { sampleIntents.first() }
                    onTriggerSemanticSearch(q)
                },
                enabled = !isSearching,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AntiqueGold,
                    contentColor = DeepMidnight
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("run_semantic_search_btn")
            ) {
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = DeepMidnight,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Matching poetic similarity...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (currentQuery.isNotBlank()) "AI Semantic Match for \"$currentQuery\"" else "Try AI Semantic Match",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }

            // Natural-language semantic intent chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sampleIntents) { prompt ->
                    SuggestionChip(
                        onClick = { onTriggerSemanticSearch(prompt) },
                        label = { Text("✨ $prompt", fontSize = 11.sp) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = AntiqueGold
                        ),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f))
                    )
                }
            }

            // Recent SQLite Semantic Search History
            if (recentSemanticSearches.isNotEmpty() && response == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Saved Semantic Queries (SQLite + Cloud):",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(recentSemanticSearches.take(5), key = { it.id }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MysticTeal.copy(alpha = 0.16f),
                            modifier = Modifier.clickable { onTriggerSemanticSearch(entry.query) }
                        ) {
                            Text(
                                text = "${entry.query} (${entry.topMatchScore}%)",
                                fontSize = 11.sp,
                                color = Color(0xFF80CBC4),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Real Error Feedback
            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VelvetRose.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, VelvetRose),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = VelvetRose, modifier = Modifier.size(18.dp))
                        Text(text = errorMessage, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            // Ranked Semantic Matches
            if (response != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AntiqueGold.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Intent: ${response.intentSummary}",
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        color = AntiqueGold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (response.matches.isEmpty()) {
                    Text(
                        text = "No closely matching poems found for that description. Try another theme or mood.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    response.matches.forEachIndexed { idx, item ->
                        SemanticMatchCard(
                            rank = idx + 1,
                            item = item,
                            onOpen = { onOpenShayari(item.shayari) },
                            onRecite = { onReciteShayari(item.shayari.lines, item.shayari.language) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SemanticMatchCard(
    rank: Int,
    item: SemanticMatchItem,
    onOpen: () -> Unit,
    onRecite: () -> Unit
) {
    val scoreColor = when {
        item.similarityScore >= 85 -> Color(0xFF4ADE80)
        item.similarityScore >= 65 -> AntiqueGold
        else -> VelvetRose
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("semantic_match_card_${item.shayari.id}")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = scoreColor.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "#$rank • ${item.similarityScore}% Match",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scoreColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = item.shayari.author,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                }

                IconButton(
                    onClick = onRecite,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Recite matched verse",
                        tint = AntiqueGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = item.shayari.lines,
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Why it matches: ${item.matchReason}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )

            if (item.matchedThemes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item.matchedThemes.forEach { theme ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AntiqueGold.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "#$theme",
                                fontSize = 10.sp,
                                color = AntiqueGold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
