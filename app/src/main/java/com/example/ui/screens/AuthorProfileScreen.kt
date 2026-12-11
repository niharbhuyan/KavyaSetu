package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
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
import com.example.data.model.AuthorProfileStats
import com.example.data.model.Shayari
import com.example.data.model.VerifiedAuthorProfile
import com.example.ui.MainViewModel
import com.example.ui.components.AudioReciter
import com.example.ui.components.CardStudioDialog
import com.example.ui.components.ShayariCard
import com.example.ui.components.VerifiedPoetCredentialPill
import com.example.ui.components.VerifiedPoetIconPulse
import com.example.ui.components.VerifiedPoetShieldBadge
import com.example.ui.components.isLazyItemVisible
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.ModifierFiligreeHelper
import com.example.ui.theme.MysticTeal
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.resolveScriptFontFamily
import com.example.ui.theme.resolveScriptLineHeightMultiplier
import com.example.ui.theme.sanctuaryAtmosphere
import com.example.util.AppLocaleManager
import com.example.util.UiLocale
import com.example.util.localizedStringResource

/**
 * Dedicated full-screen Verified Author Profile showcasing verified badge,
 * localized biography, total published shayari counts, and follower statistics
 * segmented across Hindi, Odia, and English.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorProfileScreen(
    author: VerifiedAuthorProfile,
    viewModel: MainViewModel,
    audioReciter: AudioReciter,
    onNavigateBack: () -> Unit,
    onNavigateToVerifiedDirectory: () -> Unit,
    onSelectOtherAuthor: (VerifiedAuthorProfile) -> Unit,
    onNavigateToAiStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    val allShayaris by viewModel.allShayaris.collectAsStateWithLifecycle()
    val followedIds by viewModel.followedAuthorIds.collectAsStateWithLifecycle()
    val cachedTranslationsMap by viewModel.cachedTranslationsMap.collectAsStateWithLifecycle()
    val activeCardLangOverrides by viewModel.activeCardLanguageOverride.collectAsStateWithLifecycle()
    val translatingCardKeys by viewModel.translatingCardKeys.collectAsStateWithLifecycle()
    val poetryFontSizeSp by viewModel.poetryFontSizeSp.collectAsStateWithLifecycle()
    val poetryLineHeightMult by viewModel.poetryLineHeightMult.collectAsStateWithLifecycle()
    val poetryFontFamilyType by viewModel.poetryFontFamilyType.collectAsStateWithLifecycle()
    val activeUiLocale by AppLocaleManager.currentLocale.collectAsStateWithLifecycle()

    var selectedWorksLang by remember(author.id) { mutableStateOf("all") }
    var cardStudioShayari by remember { mutableStateOf<Shayari?>(null) }

    val stats = remember(author, allShayaris, followedIds) {
        AuthorDirectory.computeAuthorStats(author, allShayaris, followedIds)
    }

    val authorWorks = remember(author, allShayaris, selectedWorksLang) {
        val allMatching = allShayaris.filter { author.matchesShayari(it) }
        when (selectedWorksLang) {
            "hi" -> allMatching.filter {
                it.primaryLanguageCode() == "hi" || it.translationHindi.isNotBlank()
            }
            "or" -> allMatching.filter {
                it.primaryLanguageCode() == "or" || it.translationOdia.isNotBlank()
            }
            "en" -> allMatching.filter {
                it.primaryLanguageCode() == "en" || it.translationEnglish.isNotBlank()
            }
            else -> allMatching
        }
    }

    val peerPoets = remember(author.id) {
        AuthorDirectory.verifiedPoets
            .filter { it.id != author.id }
            .sortedByDescending { it.tradition == author.tradition }
            .take(6)
    }

    if (cardStudioShayari != null) {
        CardStudioDialog(
            shayari = cardStudioShayari!!,
            onDismiss = { cardStudioShayari = null }
        )
    }

    val accentColor = Color(author.accentHex)
    val brandAccent = MaterialTheme.colorScheme.primary
    val localizedName = author.localizedDisplayName(activeUiLocale)

    val listState = rememberLazyListState()
    val peerRowState = rememberLazyListState()
    val visibleAuthorItemKeys by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.map { it.key }.toSet()
        }
    }
    val visiblePeerKeys by remember {
        derivedStateOf {
            peerRowState.layoutInfo.visibleItemsInfo.map { it.key }.toSet()
        }
    }
    val isHeroCardVisible = isLazyItemVisible(visibleAuthorItemKeys, "author_hero_card")
    val isRelatedSectionVisible = isLazyItemVisible(visibleAuthorItemKeys, "related_verified_poets")

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .sanctuaryAtmosphere(true)
            .testTag("author_profile_screen_${author.id}"),
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                modifier = Modifier.statusBarsPadding(),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("author_profile_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = brandAccent
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = localizedName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = resolveScriptFontFamily(activeUiLocale.code, "serif"),
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (author.isVerified) {
                            VerifiedPoetIconPulse(
                                isVisibleInViewport = true,
                                contentDescription = localizedStringResource(R.string.author_verified_badge),
                                tint = EmeraldSage,
                                iconSize = 18.dp,
                                modifier = Modifier
                                    .size(22.dp)
                                    .testTag("author_topbar_verified_badge")
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                append("✍️ $localizedName ('${author.penName}')\n")
                                append("✓ ${author.localizedVerificationTitle(activeUiLocale)}\n")
                                append("📚 ${stats.totalPublishedShayaris} Published Shayaris • ")
                                append("${AuthorDirectory.formatCompactCount(stats.totalFollowers)} Followers\n")
                                append("🇮🇳 हिन्दी: ${stats.hindiPublishedCount} works (${AuthorDirectory.formatCompactCount(stats.hindiFollowers)} followers)\n")
                                append("🇮🇳 ଓଡ଼ିଆ: ${stats.odiaPublishedCount} works (${AuthorDirectory.formatCompactCount(stats.odiaFollowers)} followers)\n")
                                append("🌐 English: ${stats.englishPublishedCount} works (${AuthorDirectory.formatCompactCount(stats.englishFollowers)} followers)\n\n")
                                if (author.signatureCouplet.isNotBlank()) {
                                    append("\"${author.signatureCouplet}\"\n\n")
                                }
                                append("Read on Kavya Setu • काव्य सेतु • କାବ୍ୟ ସେତୁ")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "$localizedName — Verified Poet on Kavya Setu")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Poet Profile"))
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("author_profile_share_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Poet Profile",
                            tint = brandAccent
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
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Verified Author Identity Banner
            item(key = "author_hero_card") {
                AuthorHeroIdentityCard(
                    author = author,
                    stats = stats,
                    activeLocale = activeUiLocale,
                    accentColor = accentColor,
                    isHeroVisibleInViewport = isHeroCardVisible,
                    onToggleFollow = { viewModel.toggleFollowAuthor(context, author) },
                    onBrowseDirectory = onNavigateToVerifiedDirectory
                )
            }

            // 2. Primary Summary Stats Strip (Published Shayaris, Followers, Likes, Following)
            item(key = "author_kpi_strip") {
                AuthorPrimaryKpiCard(
                    author = author,
                    stats = stats,
                    accentColor = accentColor
                )
            }

            // 3. Language-by-Language Reach & Published Breakdown (Hindi • Odia • English)
            item(key = "author_language_breakdown") {
                AuthorTrilingualReachCard(
                    stats = stats,
                    activeLocale = activeUiLocale,
                    selectedWorksLang = selectedWorksLang,
                    onSelectLanguageFilter = { langCode ->
                        selectedWorksLang = if (selectedWorksLang == langCode) "all" else langCode
                    }
                )
            }

            // 4. Localized Poet Biography & Signature Couplet Showcase
            item(key = "author_bio_and_signature") {
                AuthorBioAndSignatureCard(
                    author = author,
                    activeLocale = activeUiLocale,
                    accentColor = accentColor,
                    onRecite = { text, lang -> audioReciter.speak(text, lang) },
                    onOpenCardStudio = {
                        val sigPoem = authorWorks.firstOrNull() ?: Shayari(
                            id = "sig_${author.id}",
                            lines = author.signatureCouplet,
                            author = author.englishName,
                            penName = author.penName,
                            language = when (author.primaryLanguageCode) {
                                "hi" -> "hindi"
                                "or" -> "odia"
                                else -> "english"
                            },
                            emotion = "ishq",
                            translationEnglish = author.signatureTranslation
                        )
                        cardStudioShayari = sigPoem
                    }
                )
            }

            // 5. Filter Header for Author's Published Works
            item(key = "author_works_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = localizedStringResource(R.string.author_works_heading),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PlayfairDisplayFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${authorWorks.size} curated verses available in feed • ${stats.totalPublishedShayaris} in archive",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tabs = listOf(
                            Triple("all", "All", stats.liveFeedVerseCount),
                            Triple("hi", "हिन्दी Hindi", stats.hindiPublishedCount),
                            Triple("or", "ଓଡ଼ିଆ Odia", stats.odiaPublishedCount),
                            Triple("en", "English", stats.englishPublishedCount)
                        )
                        tabs.forEach { (code, label, count) ->
                            val selected = selectedWorksLang == code
                            Surface(
                                onClick = { selectedWorksLang = code },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) brandAccent else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) brandAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.testTag("author_works_filter_$code")
                            ) {
                                Text(
                                    text = "$label ($count)",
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

            // 6. Author's Published Couplets & Nazms
            if (authorWorks.isEmpty()) {
                item(key = "author_works_empty") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Archive Verses Synchronizing",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Switch to All languages or tap 'Compose in AI Studio' to craft a tribute verse inspired by ${author.penName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { selectedWorksLang = "all" },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text("Show All Languages")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = authorWorks,
                    key = { _, item -> "author_work_${item.id}" }
                ) { index, shayari ->
                    val forcedOverride = if (selectedWorksLang != "all" && shayari.primaryLanguageCode() != selectedWorksLang) {
                        selectedWorksLang
                    } else {
                        activeCardLangOverrides[shayari.id]
                    }
                    val cardTranslations = cachedTranslationsMap[shayari.id].orEmpty()
                    val busyLang = listOf("en", "hi", "or").firstOrNull { code ->
                        translatingCardKeys.contains("${shayari.id}_$code")
                    }
                    ShayariCard(
                        shayari = shayari,
                        onLikeClick = { viewModel.toggleLike(shayari) },
                        onSaveClick = { viewModel.toggleSave(shayari) },
                        onDownloadClick = { viewModel.toggleDownload(shayari) },
                        onCardClick = { viewModel.openShayariDetail(shayari) },
                        onReciteClick = { lines, lang -> audioReciter.speak(lines, lang) },
                        onOpenCardStudio = { cardStudioShayari = it },
                        poetryFontSizeSp = poetryFontSizeSp,
                        poetryLineHeightMult = poetryLineHeightMult,
                        poetryFontFamilyType = poetryFontFamilyType,
                        cachedTranslations = cardTranslations,
                        activeLangOverride = forcedOverride,
                        isTranslatingLangCode = busyLang,
                        onRequestTranslation = { targetCode ->
                            viewModel.requestOnDemandTranslation(shayari, targetCode, context)
                        },
                        onAnalyzeWithGemini = {
                            viewModel.analyzeWithHighThinking(it.lines, it.language)
                            onNavigateToAiStudio()
                        },
                        staggerIndex = index,
                        entryAnimationKey = "${author.id}_$selectedWorksLang"
                    )
                }
            }

            // 7. Explore Other Verified Poets Carousel
            item(key = "related_verified_poets") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = localizedStringResource(R.string.author_verified_poets_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            onClick = onNavigateToVerifiedDirectory,
                            shape = RoundedCornerShape(999.dp),
                            color = brandAccent.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, brandAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = localizedStringResource(R.string.author_view_all_poets),
                                style = MaterialTheme.typography.labelSmall,
                                color = brandAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LazyRow(
                        state = peerRowState,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(peerPoets, key = { it.id }) { peer ->
                            val peerStats = remember(peer, allShayaris, followedIds) {
                                AuthorDirectory.computeAuthorStats(peer, allShayaris, followedIds)
                            }
                            val peerAccent = Color(peer.accentHex)
                            val isPeerBadgeInView = isRelatedSectionVisible && isLazyItemVisible(visiblePeerKeys, peer.id)
                            Card(
                                onClick = { onSelectOtherAuthor(peer) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.dp, peerAccent.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .width(196.dp)
                                    .testTag("related_author_card_${peer.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = peerAccent.copy(alpha = 0.18f),
                                            border = BorderStroke(1.2.dp, peerAccent),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = peer.englishName.take(1).uppercase(),
                                                    fontFamily = PlayfairDisplayFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = peerAccent
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = peer.localizedDisplayName(activeUiLocale),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (peer.isVerified) {
                                                    VerifiedPoetIconPulse(
                                                        isVisibleInViewport = isPeerBadgeInView,
                                                        contentDescription = localizedStringResource(R.string.author_verified_badge),
                                                        tint = EmeraldSage,
                                                        iconSize = 14.dp,
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .testTag("related_author_verified_badge_${peer.id}")
                                                    )
                                                }
                                            }
                                            Text(
                                                text = peer.tradition,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = peerAccent,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${peerStats.totalPublishedShayaris} Shayaris",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${AuthorDirectory.formatCompactCount(peerStats.totalFollowers)} followers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun AuthorHeroIdentityCard(
    author: VerifiedAuthorProfile,
    stats: AuthorProfileStats,
    activeLocale: UiLocale,
    accentColor: Color,
    isHeroVisibleInViewport: Boolean,
    onToggleFollow: () -> Unit,
    onBrowseDirectory: () -> Unit
) {
    val followScale by animateFloatAsState(
        targetValue = if (stats.isFollowedByUser) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "follow_btn_scale"
    )
    val followBgColor by animateColorAsState(
        targetValue = if (stats.isFollowedByUser) EmeraldSage.copy(alpha = 0.16f) else accentColor,
        label = "follow_btn_bg"
    )
    val followContentColor by animateColorAsState(
        targetValue = if (stats.isFollowedByUser) EmeraldSage else Color(0xFF140D1E),
        label = "follow_btn_fg"
    )

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.4.dp, accentColor.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(ModifierFiligreeHelper.dailyPickFiligree())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Poet Monogram Medallion + Animated Verified Shield Overlay
                Box(modifier = Modifier.size(76.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(2.dp, accentColor),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = author.englishName.take(1).uppercase(),
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                    }
                    if (author.isVerified) {
                        VerifiedPoetShieldBadge(
                            isVisibleInViewport = isHeroVisibleInViewport,
                            contentDescription = localizedStringResource(R.string.author_verified_badge),
                            accentColor = EmeraldSage,
                            size = 24.dp,
                            iconSize = 16.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .testTag("author_hero_verified_shield")
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = author.localizedDisplayName(activeLocale),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = resolveScriptFontFamily(activeLocale.code, "serif"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Takhallus: '${author.penName}' • ${author.hindiName} • ${author.odiaName}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontStyle = FontStyle.Italic
                        ),
                        color = accentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = author.localizedOrigin(activeLocale),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Verification & Tradition Badges Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (author.isVerified) {
                    VerifiedPoetCredentialPill(
                        text = author.localizedVerificationTitle(activeLocale),
                        isVisibleInViewport = isHeroVisibleInViewport,
                        accentColor = EmeraldSage,
                        modifier = Modifier.testTag("author_verified_badge_pill")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.13f),
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = author.tradition,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = author.signatureForm,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Primary Action Buttons: Follow Poet & Verified Poets Directory
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onToggleFollow,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = followBgColor,
                        contentColor = followContentColor
                    ),
                    border = if (stats.isFollowedByUser) BorderStroke(1.dp, EmeraldSage) else null,
                    modifier = Modifier
                        .weight(1f)
                        .scale(followScale)
                        .minimumInteractiveComponentSize()
                        .testTag("author_profile_follow_button")
                ) {
                    Icon(
                        imageVector = if (stats.isFollowedByUser) Icons.Default.Check else Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (stats.isFollowedByUser) {
                            localizedStringResource(R.string.author_following)
                        } else {
                            localizedStringResource(R.string.author_follow)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onBrowseDirectory,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("author_open_directory_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = localizedStringResource(R.string.author_verified_poets_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthorPrimaryKpiCard(
    author: VerifiedAuthorProfile,
    stats: AuthorProfileStats,
    accentColor: Color
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuthorKpiColumn(
                value = "${stats.totalPublishedShayaris}",
                label = localizedStringResource(R.string.author_published_shayaris),
                accent = accentColor,
                testTag = "author_stat_published_total"
            )
            AuthorKpiColumn(
                value = AuthorDirectory.formatCompactCount(stats.totalFollowers),
                label = localizedStringResource(R.string.author_followers),
                accent = MysticTeal,
                testTag = "author_stat_followers_total"
            )
            AuthorKpiColumn(
                value = AuthorDirectory.formatCompactCount(stats.totalLikesAcrossWorks),
                label = localizedStringResource(R.string.author_appreciation),
                accent = VelvetRose,
                testTag = "author_stat_likes_total"
            )
            AuthorKpiColumn(
                value = "${author.followingCount}",
                label = localizedStringResource(R.string.author_following),
                accent = MaterialTheme.colorScheme.onSurface,
                testTag = "author_stat_following"
            )
        }
    }
}

@Composable
private fun AuthorKpiColumn(
    value: String,
    label: String,
    accent: Color,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            ),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AuthorTrilingualReachCard(
    stats: AuthorProfileStats,
    activeLocale: UiLocale,
    selectedWorksLang: String,
    onSelectLanguageFilter: (String) -> Unit
) {
    val totalPublished = stats.totalPublishedShayaris.coerceAtLeast(1)
    val totalFollowers = stats.totalFollowers.coerceAtLeast(1)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
        modifier = Modifier.testTag("author_trilingual_reach_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = localizedStringResource(R.string.author_reach_breakdown),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            LanguageReachRow(
                langCode = "hi",
                title = when (activeLocale) {
                    UiLocale.HINDI -> "हिन्दी (Hindi)"
                    UiLocale.ODIA -> "ହିନ୍ଦୀ (Hindi)"
                    UiLocale.ENGLISH -> "Hindi • हिन्दी"
                },
                publishedCount = stats.hindiPublishedCount,
                followersCount = stats.hindiFollowers,
                publishedShare = stats.hindiPublishedCount.toFloat() / totalPublished.toFloat(),
                followerShare = stats.hindiFollowers.toFloat() / totalFollowers.toFloat(),
                accent = AntiqueGold,
                isSelected = selectedWorksLang == "hi",
                onClick = { onSelectLanguageFilter("hi") }
            )

            LanguageReachRow(
                langCode = "or",
                title = when (activeLocale) {
                    UiLocale.HINDI -> "ओड़िया (Odia)"
                    UiLocale.ODIA -> "ଓଡ଼ିଆ (Odia)"
                    UiLocale.ENGLISH -> "Odia • ଓଡ଼ିଆ"
                },
                publishedCount = stats.odiaPublishedCount,
                followersCount = stats.odiaFollowers,
                publishedShare = stats.odiaPublishedCount.toFloat() / totalPublished.toFloat(),
                followerShare = stats.odiaFollowers.toFloat() / totalFollowers.toFloat(),
                accent = MysticTeal,
                isSelected = selectedWorksLang == "or",
                onClick = { onSelectLanguageFilter("or") }
            )

            LanguageReachRow(
                langCode = "en",
                title = when (activeLocale) {
                    UiLocale.HINDI -> "अंग्रेज़ी (English)"
                    UiLocale.ODIA -> "ଇଂରାଜୀ (English)"
                    UiLocale.ENGLISH -> "English • Latn"
                },
                publishedCount = stats.englishPublishedCount,
                followersCount = stats.englishFollowers,
                publishedShare = stats.englishPublishedCount.toFloat() / totalPublished.toFloat(),
                followerShare = stats.englishFollowers.toFloat() / totalFollowers.toFloat(),
                accent = VelvetRose,
                isSelected = selectedWorksLang == "en",
                onClick = { onSelectLanguageFilter("en") }
            )
        }
    }
}

@Composable
private fun LanguageReachRow(
    langCode: String,
    title: String,
    publishedCount: Int,
    followersCount: Int,
    publishedShare: Float,
    followerShare: Float,
    accent: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val animatedFill by animateFloatAsState(
        targetValue = followerShare.coerceIn(0.08f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lang_reach_bar_$langCode"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.58f),
        border = BorderStroke(
            width = if (isSelected) 1.3.dp else 0.8.dp,
            color = if (isSelected) accent else accent.copy(alpha = 0.28f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("author_lang_reach_row_$langCode")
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = resolveScriptFontFamily(langCode, "sans"),
                        fontWeight = FontWeight.Bold
                    ),
                    color = accent
                )
                Text(
                    text = "$publishedCount shayaris • ${AuthorDirectory.formatCompactCount(followersCount)} followers",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFill)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent.copy(alpha = 0.7f), accent)
                            )
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${(publishedShare * 100).toInt()}% of published works",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(followerShare * 100).toInt()}% of reader audience",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AuthorBioAndSignatureCard(
    author: VerifiedAuthorProfile,
    activeLocale: UiLocale,
    accentColor: Color,
    onRecite: (String, String) -> Unit,
    onOpenCardStudio: () -> Unit
) {
    val bio = author.localizedBio(activeLocale)
    val bioFont = remember(activeLocale) { resolveScriptFontFamily(activeLocale.code, "serif") }
    val sigFont = remember(author.primaryLanguageCode) {
        resolveScriptFontFamily(author.primaryLanguageCode, "serif")
    }
    val sigLineHeight = remember(author.primaryLanguageCode) {
        resolveScriptLineHeightMultiplier(author.primaryLanguageCode, 1.5f)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = bio,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = bioFont,
                    lineHeight = (15f * resolveScriptLineHeightMultiplier(activeLocale.code, 1.45f)).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (author.signatureCouplet.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.68f),
                    border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatQuote,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Signature Masterpiece",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                        Text(
                            text = author.signatureCouplet,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = sigFont,
                                fontSize = 16.sp,
                                lineHeight = (16f * sigLineHeight).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (author.signatureTranslation.isNotBlank()) {
                            Text(
                                text = "\"${author.signatureTranslation}\"",
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val ttsLang = when (author.primaryLanguageCode) {
                                        "hi" -> "hindi"
                                        "or" -> "odia"
                                        else -> "english"
                                    }
                                    onRecite(author.signatureCouplet, ttsLang)
                                },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Recite", fontSize = 12.sp, color = accentColor)
                            }
                            OutlinedButton(
                                onClick = onOpenCardStudio,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(0.8.dp, VelvetRose.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Palette, contentDescription = null, tint = VelvetRose, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export Card", fontSize = 12.sp, color = VelvetRose)
                            }
                        }
                    }
                }
            }
        }
    }
}
