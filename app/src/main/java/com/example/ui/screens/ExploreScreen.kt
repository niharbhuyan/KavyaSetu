package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdMobBanner
import com.example.data.model.Emotion
import com.example.data.model.Language
import com.example.data.model.SearchScope
import com.example.data.model.Shayari
import com.example.util.AppLocaleManager
import com.example.util.localizedStringResource
import com.example.ui.MainViewModel
import com.example.ui.components.AudioReciter
import com.example.ui.components.CardStudioDialog
import com.example.ui.components.CategorizePoemDialog
import com.example.ui.components.SemanticSearchSection
import com.example.ui.components.ShayariCard
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.VelvetRose

/**
 * Universal Local Database Search & Literary Discovery Studio for Kavya Setu (काव्यसेतु).
 *
 * Facilitates multi-attribute search across:
 * - Couplet / Poem Title & Verses (Devanagari, Nastaliq, Odia, English)
 * - Poet Name (Mirza Ghalib, Faiz, Meer, Iqbal, Rahat Indori, Jaun Elia, Kabisurya, etc.)
 * - Language (Urdu, Hindi, Odia, English)
 * - Emotional realms & categories
 *
 * Real-time reactive auto-updates directly powered by Room DB.
 */
@Composable
fun ExploreScreen(
    viewModel: MainViewModel,
    audioReciter: AudioReciter,
    onNavigateToAiStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchScope by viewModel.searchScope.collectAsStateWithLifecycle()
    val selectedSearchPoet by viewModel.selectedSearchPoet.collectAsStateWithLifecycle()
    val selectedSearchLanguage by viewModel.selectedSearchLanguage.collectAsStateWithLifecycle()
    val distinctPoets by viewModel.distinctPoets.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()

    val shayaris by viewModel.displayedShayaris.collectAsStateWithLifecycle()
    val selectedEmotion by viewModel.selectedEmotion.collectAsStateWithLifecycle()
    val poetryFontSizeSp by viewModel.poetryFontSizeSp.collectAsStateWithLifecycle()
    val poetryLineHeightMult by viewModel.poetryLineHeightMult.collectAsStateWithLifecycle()
    val poetryFontFamilyType by viewModel.poetryFontFamilyType.collectAsStateWithLifecycle()
    val isSemanticSearching by viewModel.isSemanticSearching.collectAsStateWithLifecycle()
    val semanticSearchResponse by viewModel.semanticSearchResponse.collectAsStateWithLifecycle()
    val semanticSearchError by viewModel.semanticSearchError.collectAsStateWithLifecycle()
    val recentSemanticSearches by viewModel.recentSemanticSearches.collectAsStateWithLifecycle()
    val activeUiLocale by AppLocaleManager.currentLocale.collectAsStateWithLifecycle()

    var cardStudioShayari by remember { mutableStateOf<Shayari?>(null) }
    var categorizeShayari by remember { mutableStateOf<Shayari?>(null) }
    var showKaviDarbar by remember { mutableStateOf(false) }
    var showKavyaJugalbandi by remember { mutableStateOf(false) }
    var showVoiceSearch by remember { mutableStateOf(false) }
    var jugalbandiPersona by remember { mutableStateOf("Mirza Ghalib") }
    var jugalbandiLang by remember { mutableStateOf("hindi") }
    val focusManager = LocalFocusManager.current

    if (showKaviDarbar) {
        com.example.ui.components.KaviDarbarDialog(
            allShayaris = shayaris,
            audioReciter = audioReciter,
            onSelectPoetFilter = { poetTakhallus ->
                viewModel.onSearchPoetSelected(poetTakhallus)
            },
            onOpenJugalbandiWithPoet = { poetProfile ->
                showKaviDarbar = false
                jugalbandiPersona = poetProfile.fullName
                jugalbandiLang = poetProfile.languageCode
                showKavyaJugalbandi = true
            },
            onDismiss = { showKaviDarbar = false }
        )
    }

    if (showKavyaJugalbandi) {
        val initialSeed = shayaris.firstOrNull()?.lines ?: ""
        com.example.ui.components.KavyaJugalbandiDialog(
            initialSeedLines = initialSeed,
            initialLanguage = jugalbandiLang,
            initialPersona = jugalbandiPersona,
            audioReciter = audioReciter,
            onPublishJugalbandi = { combinedLines, en, hi, or, lang, persona ->
                viewModel.publishJugalbandiShayari(
                    combinedLines = combinedLines,
                    translationEn = en,
                    translationHi = hi,
                    translationOr = or,
                    language = lang,
                    persona = persona
                )
            },
            onDismiss = { showKavyaJugalbandi = false }
        )
    }

    if (categorizeShayari != null) {
        CategorizePoemDialog(
            shayari = categorizeShayari!!,
            onDismiss = { categorizeShayari = null },
            onSaveCategory = { newCategory, newTags ->
                viewModel.updatePoemCategoryAndTags(categorizeShayari!!.id, newCategory, newTags)
                categorizeShayari = null
            }
        )
    }

    if (cardStudioShayari != null) {
        CardStudioDialog(
            shayari = cardStudioShayari!!,
            onDismiss = { cardStudioShayari = null }
        )
    }

    if (showVoiceSearch) {
        com.example.ui.components.VoiceSearchDialog(
            shayariPool = shayaris,
            audioReciter = audioReciter,
            onSelectAndOpen = { chosen ->
                showVoiceSearch = false
                viewModel.onSearchQueryChanged(chosen.author)
                viewModel.openShayariDetail(chosen)
                audioReciter.speak(chosen.lines, chosen.language)
            },
            onDismiss = { showVoiceSearch = false }
        )
    }

    val isFilterActive = searchQuery.isNotBlank() ||
            selectedSearchPoet != null ||
            selectedSearchLanguage != "all" ||
            selectedEmotion != null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("explore_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Editorial Header, Pill Search Bar & Scope Selector
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                com.example.ui.theme.KavyaSectionHeader(
                    title = com.example.util.localizedStringResource(com.example.R.string.explore_title),
                    subtitle = com.example.util.localizedStringResource(com.example.R.string.explore_subtitle)
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        viewModel.onSearchQueryChanged(it)
                    },
                    placeholder = {
                        Text(
                            text = searchScope.getHint(activeUiLocale),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search poetry",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showVoiceSearch = true },
                                modifier = Modifier.testTag("explore_voice_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Voice Search",
                                    tint = AntiqueGold
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        viewModel.onSearchQueryChanged("")
                                    },
                                    modifier = Modifier.testTag("clear_search_query_btn")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear Search", tint = VelvetRose)
                                }
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (searchQuery.isNotBlank()) {
                                viewModel.addRecentSearch(searchQuery)
                            }
                            focusManager.clearFocus()
                        }
                    ),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_bar"),
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )

                // Search Scope Chips (All, Poet Name, Title/Verse, Language)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().testTag("search_scope_chips_row")
                ) {
                    items(SearchScope.entries) { scope ->
                        val isSelected = searchScope == scope
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.onSearchScopeSelected(scope) },
                            label = { Text("${scope.icon} ${scope.getDisplayName(activeUiLocale)}", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.22f),
                                selectedLabelColor = AntiqueGold
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = AntiqueGold
                            ),
                            modifier = Modifier.testTag("scope_chip_${scope.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 1.5 Smart Semantic Search & Match (Gemini AI)
        item {
            SemanticSearchSection(
                currentQuery = searchQuery,
                isSearching = isSemanticSearching,
                response = semanticSearchResponse,
                errorMessage = semanticSearchError,
                recentSemanticSearches = recentSemanticSearches,
                onTriggerSemanticSearch = { q ->
                    viewModel.onSearchQueryChanged(q)
                    viewModel.runSmartSemanticSearch(q)
                    focusManager.clearFocus()
                },
                onClearSemanticSearch = { viewModel.clearSemanticSearch() },
                onOpenShayari = { poem -> viewModel.openShayariDetail(poem) },
                onReciteShayari = { lines, lang -> audioReciter.speak(lines, lang) }
            )
        }

        // 2. Language Quick Filter Chips (Urdu, Hindi, Odia, English)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "🌐 ${localizedStringResource(com.example.R.string.explore_filter_language_title)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                    if (selectedSearchLanguage != "all") {
                        TextButton(
                            onClick = { viewModel.onSearchLanguageSelected("all") },
                            modifier = Modifier.testTag("reset_language_filter_btn")
                        ) {
                            Text(
                                localizedStringResource(com.example.R.string.action_reset_short),
                                color = VelvetRose,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().testTag("language_filter_chips_row")
                ) {
                    val uiScriptFont = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans")
                    items(Language.entries) { lang ->
                        val isSelected = selectedSearchLanguage.equals(lang.code, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.onSearchLanguageSelected(lang.code) },
                            label = {
                                Text(
                                    "${lang.scriptSample} ${lang.getLocalizedName(activeUiLocale)}",
                                    fontSize = 12.sp,
                                    fontFamily = uiScriptFont
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VelvetRose.copy(alpha = 0.25f),
                                selectedLabelColor = VelvetRose
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = VelvetRose
                            ),
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        )
                    }
                }
            }
        }

        // 2b. Multilingual Emotion Categorization Filter Chips (Love, Sadness, Motivation, Friendship, Mystic, Nostalgia)
        item {
            val uiScriptFont = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans")
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "🎭 ${localizedStringResource(com.example.R.string.explore_filter_emotion_title)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = uiScriptFont),
                        fontWeight = FontWeight.Bold,
                        color = VelvetRose
                    )
                    if (selectedEmotion != null) {
                        TextButton(
                            onClick = { viewModel.onEmotionSelected(null) },
                            modifier = Modifier.testTag("reset_emotion_filter_btn")
                        ) {
                            Text(
                                localizedStringResource(com.example.R.string.action_reset_short),
                                color = VelvetRose,
                                fontSize = 11.sp,
                                fontFamily = uiScriptFont
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_emotion_filter_chips_row")
                ) {
                    item {
                        FilterChip(
                            selected = selectedEmotion == null,
                            onClick = { viewModel.onEmotionSelected(null) },
                            label = {
                                Text(
                                    "✨ ${localizedStringResource(com.example.R.string.emotion_all_moods)}",
                                    fontSize = 12.sp,
                                    fontFamily = uiScriptFont
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VelvetRose.copy(alpha = 0.25f),
                                selectedLabelColor = VelvetRose
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedEmotion == null,
                                selectedBorderColor = VelvetRose
                            ),
                            modifier = Modifier.testTag("explore_emotion_chip_all")
                        )
                    }
                    items(com.example.data.model.Emotion.entries) { emotion ->
                        val isSelected = selectedEmotion == emotion
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                viewModel.onEmotionSelected(if (isSelected) null else emotion)
                            },
                            label = {
                                Text(
                                    "${emotion.emoji} ${emotion.getLocalizedName(activeUiLocale)}",
                                    fontSize = 12.sp,
                                    fontFamily = uiScriptFont
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VelvetRose.copy(alpha = 0.25f),
                                selectedLabelColor = VelvetRose
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = VelvetRose
                            ),
                            modifier = Modifier.testTag("explore_emotion_chip_${emotion.code}")
                        )
                    }
                }
            }
        }

        // 3. Popular Poet Filter Chips (Mirza Ghalib, Faiz, Meer, Iqbal, Kabisurya, Meher, etc.)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "✍️ ${localizedStringResource(com.example.R.string.explore_filter_poet_title)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { viewModel.openVerifiedPoetsDirectory() },
                            modifier = Modifier.testTag("explore_verified_poets_btn")
                        ) {
                            Text(
                                "✓ ${localizedStringResource(com.example.R.string.author_verified_poets_title)}",
                                color = com.example.ui.theme.EmeraldSage,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { showKaviDarbar = true },
                            modifier = Modifier.testTag("explore_open_kavi_darbar_btn")
                        ) {
                            Text(
                                "🏛️ ${localizedStringResource(com.example.R.string.explore_kavi_darbar_btn)}",
                                color = AntiqueGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (selectedSearchPoet != null) {
                            TextButton(
                                onClick = { viewModel.onSearchPoetSelected(null) },
                                modifier = Modifier.testTag("reset_poet_filter_btn")
                            ) {
                                Text(
                                    localizedStringResource(com.example.R.string.explore_all_poets),
                                    color = VelvetRose,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().testTag("poet_filter_chips_row")
                ) {
                    val popularPoets = listOf(
                        "Mirza Ghalib", "Kabisurya Baladev Rath", "Faiz Ahmad Faiz", "Gangadhar Meher",
                        "Meer Taqi Meer", "Allama Iqbal", "Gopabandhu Das", "Rabindranath Tagore",
                        "Rahat Indori", "Jaun Elia", "Dushyant Kumar", "Parveen Shakir", "Sahir Ludhianvi"
                    )
                    items(popularPoets) { poetName ->
                        val isSelected = selectedSearchPoet == poetName
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.onSearchPoetSelected(poetName) },
                            label = { Text("✒️ $poetName", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.28f),
                                selectedLabelColor = AntiqueGold
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = AntiqueGold
                            ),
                            modifier = Modifier.testTag("poet_chip_${poetName.replace(" ", "_").lowercase()}")
                        )
                    }
                }
            }
        }

        // 4. Recent Search Queries
        if (recentSearches.isNotEmpty() && searchQuery.isBlank() && !isFilterActive) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Recent Searches",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = localizedStringResource(com.example.R.string.explore_recent_searches),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { viewModel.clearRecentSearches() },
                            modifier = Modifier.testTag("clear_recent_searches_btn")
                        ) {
                            Text(
                                localizedStringResource(com.example.R.string.action_clear_short),
                                color = VelvetRose,
                                fontSize = 11.sp
                            )
                        }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(recentSearches) { term ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .clickable {
                                        viewModel.onSearchQueryChanged(term)
                                    }
                                    .testTag("recent_search_chip_$term")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = term, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $term",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { viewModel.removeRecentSearch(term) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Active Search Summary Banner
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isFilterActive) AntiqueGold.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                border = BorderStroke(0.5.dp, if (isFilterActive) AntiqueGold.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth().testTag("search_summary_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = com.example.util.localizedStringResource(
                                com.example.R.string.explore_verses_count,
                                shayaris.size
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val filterDescriptions = mutableListOf<String>()
                        if (searchQuery.isNotBlank()) filterDescriptions.add("\"$searchQuery\" (${searchScope.getDisplayName(activeUiLocale)})")
                        if (selectedSearchPoet != null) filterDescriptions.add("✍️ $selectedSearchPoet")
                        if (selectedSearchLanguage != "all") filterDescriptions.add("🌐 ${Language.fromCode(selectedSearchLanguage).getLocalizedName(activeUiLocale)}")
                        if (selectedEmotion != null) filterDescriptions.add("${selectedEmotion!!.emoji} ${selectedEmotion!!.getLocalizedName(activeUiLocale)}")

                        if (filterDescriptions.isNotEmpty()) {
                            Text(
                                text = filterDescriptions.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        } else {
                            Text(
                                text = com.example.util.localizedStringResource(com.example.R.string.explore_default_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isFilterActive) {
                        TextButton(
                            onClick = { viewModel.clearAllSearchFilters() },
                            modifier = Modifier.testTag("clear_all_search_filters_btn")
                        ) {
                            Text(
                                com.example.util.localizedStringResource(com.example.R.string.explore_reset_all),
                                color = VelvetRose,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 6. Illustrated Empty State when no results match
        if (shayaris.isEmpty()) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.testTag("search_empty_state_card")
                ) {
                    com.example.ui.theme.KavyaEmptyStateCard(
                        title = com.example.util.localizedStringResource(com.example.R.string.explore_empty_title),
                        subtitle = com.example.util.localizedStringResource(com.example.R.string.explore_empty_subtitle),
                        primaryActionLabel = com.example.util.localizedStringResource(com.example.R.string.explore_reset_filters),
                        onPrimaryAction = { viewModel.clearAllSearchFilters() },
                        modifier = Modifier.testTag("empty_state_reset_btn")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Mirza Ghalib", "Faiz", "Ishq", "Odia").forEach { term ->
                            OutlinedButton(
                                onClick = { viewModel.onSearchQueryChanged(term) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(term, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 7. Search Results list
        itemsIndexed(
            items = shayaris,
            key = { _, it -> it.id }
        ) { index, shayari ->
            val context = androidx.compose.ui.platform.LocalContext.current
            val cachedMap by viewModel.cachedTranslationsMap.collectAsStateWithLifecycle()
            val activeOverrides by viewModel.activeCardLanguageOverride.collectAsStateWithLifecycle()
            val translatingKeys by viewModel.translatingCardKeys.collectAsStateWithLifecycle()
            val cardTranslations = cachedMap[shayari.id].orEmpty()
            val cardLangOverride = activeOverrides[shayari.id]
            val busyLang = listOf("en", "hi", "or").firstOrNull { code ->
                translatingKeys.contains("${shayari.id}_$code")
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ShayariCard(
                    shayari = shayari,
                    onLikeClick = { viewModel.toggleLike(shayari) },
                    onSaveClick = { viewModel.toggleSave(shayari) },
                    onDownloadClick = { viewModel.toggleDownload(shayari) },
                    onCardClick = { viewModel.openShayariDetail(shayari) },
                    onAuthorClick = { clickedShayari ->
                        viewModel.openAuthorProfile(clickedShayari.author, clickedShayari.penName)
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
                    }
                )

                // Inline AdMob Banner every 4 cards
                if (index > 0 && (index + 1) % 4 == 0) {
                    AdMobBanner(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}
