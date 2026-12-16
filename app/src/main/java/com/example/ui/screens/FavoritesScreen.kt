package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Language
import com.example.data.model.Shayari
import com.example.ui.MainViewModel
import com.example.ui.components.AudioReciter
import com.example.ui.components.CardStudioDialog
import com.example.ui.components.CategorizePoemDialog
import com.example.ui.components.KavyaToastTone
import com.example.ui.components.ShayariCard
import com.example.ui.components.SwipeablePoetryCard
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.KavyaEmptyStateCard
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.util.AppLocaleManager
import com.example.util.localizedStringResource

enum class FavoritesFilterMode {
    ALL_FAVORITES,
    BOOKMARKED,
    LIKED,
    OFFLINE_READY
}

/**
 * Pure, testable filter for the dedicated Offline Favorites screen.
 * Combines bookmarked and liked poetry items from Room with offline search and language filters.
 */
fun filterFavoriteShayaris(
    allShayaris: List<Shayari>,
    filterMode: FavoritesFilterMode,
    language: Language,
    query: String
): List<Shayari> {
    val baseFavorites = when (filterMode) {
        FavoritesFilterMode.ALL_FAVORITES -> allShayaris.filter { it.isSaved || it.isLiked }
        FavoritesFilterMode.BOOKMARKED -> allShayaris.filter { it.isSaved }
        FavoritesFilterMode.LIKED -> allShayaris.filter { it.isLiked }
        FavoritesFilterMode.OFFLINE_READY -> allShayaris.filter { (it.isSaved || it.isLiked) && it.isDownloaded }
    }
    val languageFiltered = if (language == Language.ALL) {
        baseFavorites
    } else {
        baseFavorites.filter { it.language.equals(language.code, ignoreCase = true) }
    }
    val trimmed = query.trim()
    val queryFiltered = if (trimmed.isEmpty()) {
        languageFiltered
    } else {
        languageFiltered.filter { item ->
            item.lines.contains(trimmed, ignoreCase = true) ||
                item.author.contains(trimmed, ignoreCase = true) ||
                item.penName.contains(trimmed, ignoreCase = true) ||
                item.emotion.contains(trimmed, ignoreCase = true) ||
                item.category.contains(trimmed, ignoreCase = true) ||
                item.tags.contains(trimmed, ignoreCase = true) ||
                item.translationEnglish.contains(trimmed, ignoreCase = true) ||
                item.translationHindi.contains(trimmed, ignoreCase = true) ||
                item.translationOdia.contains(trimmed, ignoreCase = true)
        }
    }
    return queryFiltered.sortedWith(
        compareByDescending<Shayari> { it.isSaved }
            .thenByDescending { it.isDownloaded }
            .thenByDescending { it.isLiked }
            .thenByDescending { it.likesCount }
    )
}

@Composable
fun FavoritesScreen(
    viewModel: MainViewModel,
    audioReciter: AudioReciter,
    onBrowseFeed: () -> Unit,
    onNavigateToAiStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allShayaris by viewModel.allShayaris.collectAsStateWithLifecycle()
    val cachedTranslationsMap by viewModel.cachedTranslationsMap.collectAsStateWithLifecycle()
    val activeCardLangOverrides by viewModel.activeCardLanguageOverride.collectAsStateWithLifecycle()
    val translatingCardKeys by viewModel.translatingCardKeys.collectAsStateWithLifecycle()
    val poetryFontSizeSp by viewModel.poetryFontSizeSp.collectAsStateWithLifecycle()
    val poetryLineHeightMult by viewModel.poetryLineHeightMult.collectAsStateWithLifecycle()
    val poetryFontFamilyType by viewModel.poetryFontFamilyType.collectAsStateWithLifecycle()
    val activeUiLocale by AppLocaleManager.currentLocale.collectAsStateWithLifecycle()

    var filterMode by remember { mutableStateOf(FavoritesFilterMode.ALL_FAVORITES) }
    var selectedLanguage by remember { mutableStateOf(Language.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var cardStudioShayari by remember { mutableStateOf<Shayari?>(null) }
    var categorizeShayari by remember { mutableStateOf<Shayari?>(null) }

    val totalFavorites = remember(allShayaris) { allShayaris.filter { it.isSaved || it.isLiked } }
    val bookmarkedCount = remember(totalFavorites) { totalFavorites.count { it.isSaved } }
    val likedCount = remember(totalFavorites) { totalFavorites.count { it.isLiked } }
    val offlineCachedCount = remember(totalFavorites) { totalFavorites.count { it.isDownloaded } }

    val displayedFavorites = remember(allShayaris, filterMode, selectedLanguage, searchQuery) {
        filterFavoriteShayaris(
            allShayaris = allShayaris,
            filterMode = filterMode,
            language = selectedLanguage,
            query = searchQuery
        )
    }

    val filterAnimationKey = remember(filterMode, selectedLanguage, activeUiLocale) {
        "fav_${filterMode.name}_${selectedLanguage.code}_${activeUiLocale.code}"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("favorites_screen_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Offline Favorites Hero Sanctuary Card
            item(key = "favorites_hero_header") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                AntiqueGold.copy(alpha = 0.65f),
                                VelvetRose.copy(alpha = 0.45f),
                                EmeraldSage.copy(alpha = 0.45f)
                            )
                        )
                    ),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorites_hero_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        AntiqueGold.copy(alpha = 0.12f),
                                        VelvetRose.copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(18.dp),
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
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Bookmark,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = localizedStringResource(R.string.favorites_title),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = PlayfairDisplayFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = localizedStringResource(R.string.favorites_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EmeraldSage.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, EmeraldSage.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OfflinePin,
                                        contentDescription = null,
                                        tint = EmeraldSage,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = localizedStringResource(R.string.favorites_offline_ready_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSage
                                    )
                                }
                            }
                        }

                        // Compact stats strip + Cache All Offline CTA
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FavoriteStatPill(
                                icon = Icons.Default.Bookmark,
                                value = "$bookmarkedCount",
                                label = localizedStringResource(R.string.favorites_filter_bookmarked),
                                tint = AntiqueGold,
                                modifier = Modifier.weight(1f)
                            )
                            FavoriteStatPill(
                                icon = Icons.Default.Favorite,
                                value = "$likedCount",
                                label = localizedStringResource(R.string.favorites_filter_liked),
                                tint = VelvetRose,
                                modifier = Modifier.weight(1f)
                            )
                            FavoriteStatPill(
                                icon = Icons.Default.CloudDone,
                                value = "$offlineCachedCount",
                                label = localizedStringResource(R.string.favorites_filter_offline),
                                tint = EmeraldSage,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (totalFavorites.isNotEmpty() && offlineCachedCount < totalFavorites.size) {
                            FilledTonalButton(
                                onClick = { viewModel.downloadAllFavorites() },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AntiqueGold.copy(alpha = 0.22f),
                                    contentColor = AntiqueGold
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("favorites_cache_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DownloadForOffline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = localizedStringResource(R.string.favorites_cache_all_btn),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Offline Search & Filter Controls
            if (totalFavorites.isNotEmpty()) {
                item(key = "favorites_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = localizedStringResource(R.string.favorites_search_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = AntiqueGold
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.testTag("favorites_clear_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AntiqueGold,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("favorites_search_input")
                        )

                        // Filter Mode Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val modeItems = listOf(
                                FavoritesFilterMode.ALL_FAVORITES to "${localizedStringResource(R.string.favorites_filter_all)} (${totalFavorites.size})",
                                FavoritesFilterMode.BOOKMARKED to "${localizedStringResource(R.string.favorites_filter_bookmarked)} ($bookmarkedCount)",
                                FavoritesFilterMode.LIKED to "${localizedStringResource(R.string.favorites_filter_liked)} ($likedCount)",
                                FavoritesFilterMode.OFFLINE_READY to "${localizedStringResource(R.string.favorites_filter_offline)} ($offlineCachedCount)"
                            )
                            modeItems.forEach { (mode, label) ->
                                val selected = filterMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { filterMode = mode },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AntiqueGold.copy(alpha = 0.22f),
                                        selectedLabelColor = AntiqueGold
                                    ),
                                    modifier = Modifier.testTag("favorites_filter_${mode.name.lowercase()}")
                                )
                            }
                        }

                        // Language Filter Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Language.entries.forEach { lang ->
                                val selected = selectedLanguage == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedLanguage = lang },
                                    label = {
                                        Text(
                                            text = lang.getLocalizedName(activeUiLocale),
                                            fontSize = 12.sp
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VelvetRose.copy(alpha = 0.18f),
                                        selectedLabelColor = VelvetRose
                                    ),
                                    modifier = Modifier.testTag("favorites_lang_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Empty States or Spring-Animated Favorite Poetry Cards
            if (totalFavorites.isEmpty()) {
                item(key = "favorites_empty_all") {
                    KavyaEmptyStateCard(
                        title = localizedStringResource(R.string.favorites_empty_title),
                        subtitle = localizedStringResource(R.string.favorites_empty_subtitle),
                        primaryActionLabel = localizedStringResource(R.string.favorites_empty_action),
                        onPrimaryAction = onBrowseFeed
                    )
                }
            } else if (displayedFavorites.isEmpty()) {
                item(key = "favorites_empty_filtered") {
                    KavyaEmptyStateCard(
                        title = localizedStringResource(R.string.favorites_no_matches_title),
                        subtitle = localizedStringResource(R.string.favorites_no_matches_subtitle),
                        primaryActionLabel = localizedStringResource(R.string.favorites_clear_filters),
                        onPrimaryAction = {
                            filterMode = FavoritesFilterMode.ALL_FAVORITES
                            selectedLanguage = Language.ALL
                            searchQuery = ""
                        }
                    )
                }
            } else {
                itemsIndexed(
                    items = displayedFavorites,
                    key = { _, item -> item.id }
                ) { index, shayari ->
                    val cardTranslations = cachedTranslationsMap[shayari.id].orEmpty()
                    val cardLangOverride = activeCardLangOverrides[shayari.id]
                    val busyLang = listOf("en", "hi", "or").firstOrNull { code ->
                        translatingCardKeys.contains("${shayari.id}_$code")
                    }
                    Box(
                        modifier = Modifier.animateItem(
                            fadeInSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            fadeOutSpec = spring(stiffness = Spring.StiffnessMedium)
                        )
                    ) {
                        SwipeablePoetryCard(
                            shayariId = shayari.id,
                            isLiked = shayari.isLiked,
                            isSaved = shayari.isSaved,
                            onSwipeLike = { viewModel.toggleLike(shayari) },
                            onSwipeSave = { viewModel.toggleSave(shayari) },
                            onSwipeShare = {
                                val shareText = "${shayari.lines}\n\n— ${shayari.author}\nShared via Kavya Setu"
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Verse"))
                                }
                                viewModel.showToast(
                                    message = "↗ Sharing verse by ${shayari.author}",
                                    tone = KavyaToastTone.SUCCESS
                                )
                            }
                        ) {
                            ShayariCard(
                                shayari = shayari,
                                onLikeClick = { viewModel.toggleLike(shayari) },
                                onSaveClick = { viewModel.toggleSave(shayari) },
                                onDownloadClick = { viewModel.toggleDownload(shayari) },
                                onCardClick = { viewModel.openShayariDetail(shayari) },
                                onAuthorClick = { clicked ->
                                    viewModel.openAuthorProfile(clicked.author, clicked.penName)
                                },
                                onReciteClick = { lines, lang -> audioReciter.speak(lines, lang) },
                                onOpenCardStudio = { cardStudioShayari = it },
                                poetryFontSizeSp = poetryFontSizeSp,
                                poetryLineHeightMult = poetryLineHeightMult,
                                poetryFontFamilyType = poetryFontFamilyType,
                                onEditCategoryClick = { categorizeShayari = it },
                                cachedTranslations = cardTranslations,
                                activeLangOverride = cardLangOverride,
                                isTranslatingLangCode = busyLang,
                                onRequestTranslation = { targetCode ->
                                    viewModel.requestOnDemandTranslation(shayari, targetCode, context)
                                },
                                onAnalyzeWithGemini = {
                                    viewModel.analyzeWithHighThinking(it.lines, it.language)
                                    onNavigateToAiStudio()
                                },
                                staggerIndex = index,
                                entryAnimationKey = filterAnimationKey,
                                onDoubleTapLike = {
                                    if (!shayari.isLiked) {
                                        viewModel.toggleLike(shayari)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            item(key = "favorites_bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        if (cardStudioShayari != null) {
            CardStudioDialog(
                shayari = cardStudioShayari!!,
                onDismiss = { cardStudioShayari = null }
            )
        }

        if (categorizeShayari != null) {
            val target = categorizeShayari!!
            CategorizePoemDialog(
                shayari = target,
                onDismiss = { categorizeShayari = null },
                onSaveCategory = { newCategory, newTags ->
                    viewModel.updatePoemCategoryAndTags(target.id, newCategory, newTags)
                    categorizeShayari = null
                }
            )
        }
    }
}

@Composable
private fun FavoriteStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
