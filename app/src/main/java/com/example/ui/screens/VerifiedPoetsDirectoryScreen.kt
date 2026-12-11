package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AuthorDirectory
import com.example.data.model.VerifiedAuthorProfile
import com.example.ui.MainViewModel
import com.example.ui.components.VerifiedPoetIconPulse
import com.example.ui.components.isLazyItemVisible
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.sanctuaryAtmosphere
import com.example.util.AppLocaleManager
import com.example.util.localizedStringResource

/**
 * Full-screen Verified Poets Directory showcasing all verified poets across Hindi, Odia, and English
 * with live published shayari totals, per-language follower counts, and 1-tap profile exploration.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifiedPoetsDirectoryScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onSelectAuthor: (VerifiedAuthorProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    val allShayaris by viewModel.allShayaris.collectAsStateWithLifecycle()
    val followedIds by viewModel.followedAuthorIds.collectAsStateWithLifecycle()
    val activeUiLocale by AppLocaleManager.currentLocale.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var selectedLangFilter by remember { mutableStateOf("all") }

    val filteredPoets = remember(query, selectedLangFilter) {
        AuthorDirectory.verifiedPoets.filter { poet ->
            val matchesLang = selectedLangFilter == "all" || poet.primaryLanguageCode == selectedLangFilter
            val matchesQuery = query.isBlank() ||
                poet.fullName.contains(query, ignoreCase = true) ||
                poet.englishName.contains(query, ignoreCase = true) ||
                poet.hindiName.contains(query, ignoreCase = true) ||
                poet.odiaName.contains(query, ignoreCase = true) ||
                poet.penName.contains(query, ignoreCase = true)
            matchesLang && matchesQuery
        }
    }

    val totalPublishedAcrossAll = remember(filteredPoets, allShayaris, followedIds) {
        filteredPoets.sumOf {
            AuthorDirectory.computeAuthorStats(it, allShayaris, followedIds).totalPublishedShayaris
        }
    }
    val totalFollowersAcrossAll = remember(filteredPoets, allShayaris, followedIds) {
        filteredPoets.sumOf {
            AuthorDirectory.computeAuthorStats(it, allShayaris, followedIds).totalFollowers
        }
    }

    val brandAccent = MaterialTheme.colorScheme.primary
    val directoryListState = rememberLazyListState()
    val visibleDirectoryKeys by remember {
        derivedStateOf {
            directoryListState.layoutInfo.visibleItemsInfo.map { it.key }.toSet()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .sanctuaryAtmosphere(true)
            .testTag("verified_poets_directory_screen"),
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                modifier = Modifier.statusBarsPadding(),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("directory_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = brandAccent
                        )
                    }
                },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = localizedStringResource(R.string.author_verified_poets_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = brandAccent
                        )
                        Text(
                            text = localizedStringResource(R.string.author_verified_poets_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = directoryListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Aggregate Trilingual Directory Summary
            item(key = "directory_summary") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${filteredPoets.size}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = PlayfairDisplayFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = EmeraldSage
                                )
                                Text(
                                    text = localizedStringResource(R.string.author_verified_poets_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$totalPublishedAcrossAll",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = PlayfairDisplayFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = AntiqueGold
                                )
                                Text(
                                    text = localizedStringResource(R.string.author_published_shayaris),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = AuthorDirectory.formatCompactCount(totalFollowersAcrossAll),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = PlayfairDisplayFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MysticTeal
                                )
                                Text(
                                    text = localizedStringResource(R.string.author_followers),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search poet name or takhallus...") },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = brandAccent)
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = VelvetRose)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = brandAccent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("directory_search_field")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "all" to "All Scripts",
                                "hi" to "🇮🇳 हिन्दी Hindi",
                                "or" to "🇮🇳 ଓଡ଼ିଆ Odia",
                                "en" to "🌐 English"
                            ).forEach { (code, label) ->
                                val selected = selectedLangFilter == code
                                Surface(
                                    onClick = { selectedLangFilter = code },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) brandAccent else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) brandAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.testTag("directory_lang_filter_$code")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Poet Profile Cards
            items(
                items = filteredPoets,
                key = { it.id }
            ) { poet ->
                val stats = remember(poet, allShayaris, followedIds) {
                    AuthorDirectory.computeAuthorStats(poet, allShayaris, followedIds)
                }
                val accent = Color(poet.accentHex)

                Card(
                    onClick = { onSelectAuthor(poet) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_poet_card_${poet.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.6.dp, accent),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = poet.englishName.take(1).uppercase(),
                                        fontFamily = PlayfairDisplayFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = poet.localizedDisplayName(activeUiLocale),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = resolveScriptFontFamily(activeUiLocale.code, "serif"),
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (poet.isVerified) {
                                        VerifiedPoetIconPulse(
                                            isVisibleInViewport = isLazyItemVisible(visibleDirectoryKeys, poet.id),
                                            contentDescription = localizedStringResource(R.string.author_verified_badge),
                                            tint = EmeraldSage,
                                            iconSize = 16.dp,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .testTag("directory_verified_badge_${poet.id}")
                                        )
                                    }
                                }
                                Text(
                                    text = "'${poet.penName}' • ${poet.tradition}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = accent
                                )
                            }

                            Surface(
                                onClick = { viewModel.toggleFollowAuthor(context, poet) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (stats.isFollowedByUser) EmeraldSage.copy(alpha = 0.16f) else accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, if (stats.isFollowedByUser) EmeraldSage else accent),
                                modifier = Modifier.testTag("directory_follow_btn_${poet.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (stats.isFollowedByUser) Icons.Default.Check else Icons.Default.PersonAdd,
                                        contentDescription = null,
                                        tint = if (stats.isFollowedByUser) EmeraldSage else accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (stats.isFollowedByUser) {
                                            localizedStringResource(R.string.author_following)
                                        } else {
                                            localizedStringResource(R.string.author_follow)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (stats.isFollowedByUser) EmeraldSage else accent
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

                        // Per-Language Shayari Count & Follower Stats Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "📚 ${stats.totalPublishedShayaris} published",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                            Text(
                                text = "👥 ${AuthorDirectory.formatCompactCount(stats.totalFollowers)} total followers",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MysticTeal
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LanguageStatBadge(
                                text = "हिन्दी: ${stats.hindiPublishedCount} • ${AuthorDirectory.formatCompactCount(stats.hindiFollowers)}",
                                tint = AntiqueGold
                            )
                            LanguageStatBadge(
                                text = "ଓଡ଼ିଆ: ${stats.odiaPublishedCount} • ${AuthorDirectory.formatCompactCount(stats.odiaFollowers)}",
                                tint = MysticTeal
                            )
                            LanguageStatBadge(
                                text = "EN: ${stats.englishPublishedCount} • ${AuthorDirectory.formatCompactCount(stats.englishFollowers)}",
                                tint = VelvetRose
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun LanguageStatBadge(
    text: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(0.7.dp, tint.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
