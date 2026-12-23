package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.example.ads.AdMobBanner
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import com.example.util.SocialShareHelper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Emotion
import com.example.data.model.Language
import com.example.data.model.PoemCategory
import com.example.data.model.Shayari
import com.example.ui.MainViewModel
import com.example.ui.components.AudioReciter
import com.example.ui.components.AmbientSoundscapePlayer
import com.example.ui.components.BaitBaziDialog
import com.example.ui.components.CalligraphyStudioDialog
import com.example.ui.components.CardStudioDialog
import com.example.ui.components.CategorizePoemDialog
import com.example.ui.components.DiwanPublisherDialog
import com.example.ui.components.KalamEUstaadDialog
import com.example.ui.components.LafzOMaaniDialog
import com.example.ui.components.LiveMehfilRoomsDialog
import com.example.ui.components.MushairaStudioDialog
import com.example.ui.components.ShayariCard
import com.example.ui.components.TarannumModeDialog
import com.example.ui.components.VirtualMehfilDialog
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.MysticTeal
import com.example.util.AppLocaleManager
import com.example.util.UiLocale
import kotlinx.coroutines.launch

@Composable
fun FeedScreen(
    viewModel: MainViewModel,
    audioReciter: AudioReciter,
    onNavigateToAiStudio: () -> Unit,
    onNavigateToSearch: () -> Unit = {},
    onOpen3DSanctuary: () -> Unit = {},
    onOpenFcmDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shayaris by viewModel.displayedShayaris.collectAsStateWithLifecycle()
    val allApprovedShayaris by viewModel.allShayaris.collectAsStateWithLifecycle()
    val dailyPick by viewModel.dailyPick.collectAsStateWithLifecycle()
    val morningBatchState by viewModel.morningBatchState.collectAsStateWithLifecycle()
    val morningBatchShayaris by viewModel.morningBatchShayaris.collectAsStateWithLifecycle()
    val autoAdaptToLocale by viewModel.autoAdaptContentToLocale.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val selectedEmotion by viewModel.selectedEmotion.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val languageBucketCounts by viewModel.languageBucketCounts.collectAsStateWithLifecycle()
    val cachedTranslationsMap by viewModel.cachedTranslationsMap.collectAsStateWithLifecycle()
    val activeCardLangOverrides by viewModel.activeCardLanguageOverride.collectAsStateWithLifecycle()
    val translatingCardKeys by viewModel.translatingCardKeys.collectAsStateWithLifecycle()
    val localizedCatalogState by viewModel.localizedCatalogState.collectAsStateWithLifecycle()
    val activeUiLocale by AppLocaleManager.currentLocale.collectAsStateWithLifecycle()
    val poetryFontSizeSp by viewModel.poetryFontSizeSp.collectAsStateWithLifecycle()
    val poetryLineHeightMult by viewModel.poetryLineHeightMult.collectAsStateWithLifecycle()
    val poetryFontFamilyType by viewModel.poetryFontFamilyType.collectAsStateWithLifecycle()

    var cardStudioShayari by remember { mutableStateOf<Shayari?>(null) }
    var mushairaStudioShayari by remember { mutableStateOf<Shayari?>(null) }
    var categorizeShayari by remember { mutableStateOf<Shayari?>(null) }
    var isSanctuaryHubExpanded by remember { mutableStateOf(false) }
    var showFeedReaderMode by remember { mutableStateOf(false) }
    var dismissedShayariIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val visibleFeedShayaris = remember(shayaris, dismissedShayariIds) {
        if (dismissedShayariIds.isEmpty()) shayaris else shayaris.filterNot { it.id in dismissedShayariIds }
    }
    val ambientPlayer = remember { AmbientSoundscapePlayer() }

    var showVirtualMehfil by remember { mutableStateOf(false) }
    var showKalamEUstaad by remember { mutableStateOf(false) }
    var tarannumShayari by remember { mutableStateOf<Shayari?>(null) }
    var showCalligraphy by remember { mutableStateOf(false) }
    var showLafzOMaani by remember { mutableStateOf(false) }
    var showDiwanPublisher by remember { mutableStateOf(false) }
    var showTarhiMushaira by remember { mutableStateOf(false) }
    var showTakhallusStudio by remember { mutableStateOf(false) }
    var showRiyazJournal by remember { mutableStateOf(false) }
    var showRaatMehfil by remember { mutableStateOf(false) }
    var showDastaangoi by remember { mutableStateOf(false) }
    var showStoryReelStudio by remember { mutableStateOf(false) }
    var showRiazMetronome by remember { mutableStateOf(false) }
    var showBaitBazi by remember { mutableStateOf(false) }
    var showLiveMehfilRooms by remember { mutableStateOf(false) }
    var showDailyStreakDialog by remember { mutableStateOf(false) }
    var showKaviDarbar by remember { mutableStateOf(false) }
    var showKavyaJugalbandi by remember { mutableStateOf(false) }
    var jugalbandiPersona by remember { mutableStateOf("Mirza Ghalib") }
    var jugalbandiLang by remember { mutableStateOf("hindi") }
    var showKavyaLens by remember { mutableStateOf(false) }
    var showChhandaAcademy by remember { mutableStateOf(false) }
    var showKavyaYatra by remember { mutableStateOf(false) }
    var showMushairaPodcast by remember { mutableStateOf(false) }
    var showQrDiwanBuilder by remember { mutableStateOf(false) }
    var showRituChakra by remember { mutableStateOf(false) }
    var showRecitationMixer by remember { mutableStateOf(false) }
    var showDailyChallenge by remember { mutableStateOf(false) }
    var showMushairaThread by remember { mutableStateOf(false) }
    var showKhatLetters by remember { mutableStateOf(false) }
    var showQuickTileCompanion by remember { mutableStateOf(false) }
    var showYaadMemorizer by remember { mutableStateOf(false) }
    var showDilKaAaina by remember { mutableStateOf(false) }
    var samantarKaraokeShayari by remember { mutableStateOf<Shayari?>(null) }
    var showVoiceDuet by remember { mutableStateOf(false) }
    var showGharanaClub by remember { mutableStateOf(false) }
    var showUtsavSangrah by remember { mutableStateOf(false) }
    var chatStickerShayari by remember { mutableStateOf<Shayari?>(null) }
    var wallArtPosterShayari by remember { mutableStateOf<Shayari?>(null) }
    var showRadioMehfil by remember { mutableStateOf(false) }
    var kineticReelShayari by remember { mutableStateOf<Shayari?>(null) }
    var showQafiyaChakra by remember { mutableStateOf(false) }
    var showJawabNama by remember { mutableStateOf(false) }
    var showNindGhazal by remember { mutableStateOf(false) }
    var showTalapatraSketch by remember { mutableStateOf(false) }
    var showSilsilaLineage by remember { mutableStateOf(false) }
    var showVoiceSearch by remember { mutableStateOf(false) }
    var showPronunciationFlashcards by remember { mutableStateOf(false) }
    var showKavyaWrapped by remember { mutableStateOf(false) }
    val autoFeaturesStatus by com.example.sync.AutoFeaturesSyncManager.status.collectAsStateWithLifecycle()
    var activeRituSeason by remember {
        mutableStateOf(com.example.ui.components.RituChakraManager.resolveCurrentSeason())
    }
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val updateInfo by viewModel.appUpdateInfo.collectAsStateWithLifecycle()

    if (showDailyStreakDialog) {
        showDailyStreakDialog = false
        viewModel.openDailyStreakDialog()
    }

    val isOfflineSimulated by viewModel.isOfflineSimulated.collectAsStateWithLifecycle()

    if (showFeedReaderMode) {
        com.example.ui.components.ImmersiveReaderDialog(
            poems = visibleFeedShayaris.ifEmpty { allApprovedShayaris },
            initialFontSizeSp = (poetryFontSizeSp + 4f).coerceIn(20f, 30f),
            onLikeClick = { viewModel.toggleLike(it) },
            onSaveClick = { viewModel.toggleSave(it) },
            onReciteClick = { lines, lang -> audioReciter.speak(lines, lang) },
            onStopRecite = { audioReciter.stop() },
            onDismiss = { showFeedReaderMode = false }
        )
    }

    if (showKavyaLens) {
        com.example.ui.components.KavyaLensDialog(
            initialLanguage = activeUiLocale.contentLanguage.code,
            audioReciter = audioReciter,
            onPublishLensPoem = { lines, en, hi, or, lang, craftNote ->
                viewModel.publishJugalbandiShayari(
                    combinedLines = lines,
                    translationEn = en,
                    translationHi = hi,
                    translationOr = or,
                    language = lang,
                    persona = "Kavya Lens AI ($craftNote)"
                )
                Toast.makeText(
                    context,
                    "📸 Kavya Lens visual poem published to the feed!",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { showKavyaLens = false }
        )
    }

    if (showChhandaAcademy) {
        com.example.ui.components.ChhandaBahrAcademyDialog(
            audioReciter = audioReciter,
            onDismiss = { showChhandaAcademy = false }
        )
    }

    if (showKavyaYatra) {
        com.example.ui.components.KavyaYatraDialog(
            audioReciter = audioReciter,
            ambientPlayer = ambientPlayer,
            onExplorePoetFromRegion = { poetKeyword ->
                viewModel.onSearchPoetSelected(poetKeyword)
                onNavigateToSearch()
            },
            onDismiss = { showKavyaYatra = false }
        )
    }

    if (showMushairaPodcast) {
        com.example.ui.components.MushairaPodcastDialog(
            allShayaris = shayaris,
            initialShayari = dailyPick ?: shayaris.firstOrNull(),
            audioReciter = audioReciter,
            onDismiss = { showMushairaPodcast = false }
        )
    }

    if (showQrDiwanBuilder) {
        com.example.ui.components.QrDiwanBuilderDialog(
            allShayaris = shayaris,
            onDismiss = { showQrDiwanBuilder = false }
        )
    }

    if (showRituChakra) {
        com.example.ui.components.RituChakraDialog(
            audioReciter = audioReciter,
            onApplySeasonalFilter = { category ->
                activeRituSeason = com.example.ui.components.RituChakraManager.resolveCurrentSeason()
                viewModel.selectCategory(category)
                Toast.makeText(
                    context,
                    "🕯️ Feed curated for ${activeRituSeason.badgeTitle} (${category.displayName})",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = {
                activeRituSeason = com.example.ui.components.RituChakraManager.resolveCurrentSeason()
                showRituChakra = false
            }
        )
    }

    if (showKaviDarbar) {
        com.example.ui.components.KaviDarbarDialog(
            allShayaris = shayaris,
            audioReciter = audioReciter,
            onSelectPoetFilter = { poetTakhallus ->
                viewModel.onSearchPoetSelected(poetTakhallus)
                onNavigateToSearch()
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
        val initialSeed = dailyPick?.lines ?: shayaris.firstOrNull()?.lines ?: ""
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
                Toast.makeText(
                    context,
                    "✨ Kavya Jugalbandi with $persona published to the feed!",
                    Toast.LENGTH_SHORT
                ).show()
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
                Toast.makeText(context, "Updated to ${newCategory.displayName}", Toast.LENGTH_SHORT).show()
                categorizeShayari = null
            }
        )
    }

    if (showVirtualMehfil) {
        VirtualMehfilDialog(
            allShayaris = shayaris,
            audioReciter = audioReciter,
            onDismiss = { showVirtualMehfil = false }
        )
    }

    if (showKalamEUstaad) {
        val initialText = dailyPick?.lines ?: shayaris.firstOrNull()?.lines ?: ""
        KalamEUstaadDialog(
            initialDraft = initialText,
            audioReciter = audioReciter,
            onDismiss = { showKalamEUstaad = false }
        )
    }

    if (tarannumShayari != null) {
        TarannumModeDialog(
            shayari = tarannumShayari!!,
            audioReciter = audioReciter,
            onDismiss = { tarannumShayari = null }
        )
    }

    if (showCalligraphy) {
        val initialVerse = dailyPick?.lines ?: shayaris.firstOrNull()?.lines ?: ""
        CalligraphyStudioDialog(
            initialVerse = initialVerse,
            onDismiss = { showCalligraphy = false }
        )
    }

    if (showLafzOMaani) {
        val initialVerse = dailyPick?.lines ?: shayaris.firstOrNull()?.lines ?: ""
        LafzOMaaniDialog(
            initialCoupletToScan = initialVerse,
            audioReciter = audioReciter,
            onDismiss = { showLafzOMaani = false }
        )
    }

    if (showStoryReelStudio) {
        val sampleSher = dailyPick?.lines ?: shayaris.firstOrNull()?.lines ?: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले।\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले॥"
        val samplePoet = dailyPick?.poet ?: shayaris.firstOrNull()?.poet ?: "मिर्ज़ा असदुल्लाह ख़ान 'ग़ालिब'"
        com.example.ui.components.VideoStoryStudioDialog(
            initialPoemText = sampleSher,
            initialPoetName = samplePoet,
            audioReciter = audioReciter,
            onDismiss = { showStoryReelStudio = false }
        )
    }

    if (showRiazMetronome) {
        com.example.ui.components.PoeticRiazMetronomeDialog(
            onDismiss = { showRiazMetronome = false }
        )
    }

    if (showDiwanPublisher) {
        DiwanPublisherDialog(
            allShayaris = shayaris,
            onDismiss = { showDiwanPublisher = false }
        )
    }

    if (cardStudioShayari != null) {
        CardStudioDialog(
            shayari = cardStudioShayari!!,
            onDismiss = { cardStudioShayari = null }
        )
    }

    if (mushairaStudioShayari != null) {
        MushairaStudioDialog(
            shayari = mushairaStudioShayari!!,
            ambientPlayer = ambientPlayer,
            onDismiss = { mushairaStudioShayari = null }
        )
    }

    if (showTarhiMushaira) {
        com.example.ui.components.TarhiMushairaDialog(
            audioReciter = audioReciter,
            onDismiss = { showTarhiMushaira = false }
        )
    }

    if (showTakhallusStudio) {
        com.example.ui.components.TakhallusStudioDialog(
            onDismiss = { showTakhallusStudio = false }
        )
    }

    if (showRiyazJournal) {
        com.example.ui.components.RiyazJournalDialog(
            onDismiss = { showRiyazJournal = false }
        )
    }

    if (showRaatMehfil) {
        com.example.ui.components.RaatMehfilDialog(
            ambientPlayer = ambientPlayer,
            onDismiss = { showRaatMehfil = false }
        )
    }

    if (showDastaangoi) {
        com.example.ui.components.DastaangoiMehfilDialog(
            allShayaris = shayaris,
            audioReciter = audioReciter,
            ambientPlayer = ambientPlayer,
            onDismiss = { showDastaangoi = false }
        )
    }

    if (showBaitBazi) {
        BaitBaziDialog(
            allShayaris = shayaris,
            audioReciter = audioReciter,
            onDismiss = { showBaitBazi = false }
        )
    }

    if (showLiveMehfilRooms) {
        LiveMehfilRoomsDialog(
            viewModel = viewModel,
            allShayaris = shayaris,
            audioReciter = audioReciter,
            onDismiss = { showLiveMehfilRooms = false }
        )
    }

    if (showRecitationMixer) {
        com.example.ui.components.RecitationMixerDialog(
            audioReciter = audioReciter,
            ambientPlayer = ambientPlayer,
            sampleShayari = dailyPick ?: shayaris.firstOrNull(),
            onDismiss = { showRecitationMixer = false }
        )
    }

    if (showDailyChallenge) {
        com.example.ui.components.DailyChallengeDialog(
            poetDisplayName = userProfile.displayName,
            poetPenName = userProfile.penName,
            audioReciter = audioReciter,
            onDismiss = { showDailyChallenge = false }
        )
    }

    if (showMushairaThread) {
        com.example.ui.components.MushairaThreadDialog(
            poetName = "${userProfile.displayName} '${userProfile.penName}'",
            audioReciter = audioReciter,
            onDismiss = { showMushairaThread = false }
        )
    }

    if (showKhatLetters) {
        com.example.ui.components.KhatLetterDialog(
            initialShayari = dailyPick ?: shayaris.firstOrNull(),
            audioReciter = audioReciter,
            onDismiss = { showKhatLetters = false }
        )
    }

    if (showQuickTileCompanion) {
        com.example.ui.components.QuickTileCompanionDialog(
            audioReciter = audioReciter,
            onDismiss = { showQuickTileCompanion = false }
        )
    }

    if (showYaadMemorizer) {
        com.example.ui.components.YaadMemorizerDialog(
            shayariPool = allApprovedShayaris.ifEmpty { shayaris },
            audioReciter = audioReciter,
            onDismiss = { showYaadMemorizer = false }
        )
    }

    if (showDilKaAaina) {
        com.example.ui.components.DilKaAainaDialog(
            shayariPool = allApprovedShayaris.ifEmpty { shayaris },
            audioReciter = audioReciter,
            onOpenShayari = { chosen ->
                showDilKaAaina = false
                viewModel.openShayariDetail(chosen)
            },
            onDismiss = { showDilKaAaina = false }
        )
    }

    if (samantarKaraokeShayari != null) {
        com.example.ui.components.SamantarPathDialog(
            shayari = samantarKaraokeShayari!!,
            audioReciter = audioReciter,
            onDismiss = { samantarKaraokeShayari = null }
        )
    }

    if (showVoiceDuet) {
        com.example.ui.components.VoiceDuetDialog(
            audioReciter = audioReciter,
            onDismiss = { showVoiceDuet = false }
        )
    }

    if (showGharanaClub) {
        com.example.ui.components.GharanaClubDialog(
            audioReciter = audioReciter,
            onDismiss = { showGharanaClub = false }
        )
    }

    if (showUtsavSangrah) {
        com.example.ui.components.UtsavSangrahDialog(
            audioReciter = audioReciter,
            onDismiss = { showUtsavSangrah = false }
        )
    }

    if (chatStickerShayari != null) {
        com.example.ui.components.ChatSnippetStickerDialog(
            shayari = chatStickerShayari!!,
            onDismiss = { chatStickerShayari = null }
        )
    }

    if (wallArtPosterShayari != null) {
        com.example.ui.components.WallArtPosterDialog(
            shayari = wallArtPosterShayari!!,
            onDismiss = { wallArtPosterShayari = null }
        )
    }

    if (showRadioMehfil) {
        com.example.ui.components.RadioMehfilDialog(
            shayariPool = allApprovedShayaris.ifEmpty { shayaris },
            onDismiss = { showRadioMehfil = false }
        )
    }

    if (kineticReelShayari != null) {
        com.example.ui.components.KineticReelDialog(
            shayari = kineticReelShayari!!,
            onDismiss = { kineticReelShayari = null }
        )
    }

    if (showQafiyaChakra) {
        com.example.ui.components.QafiyaChakraDialog(
            audioReciter = audioReciter,
            onDismiss = { showQafiyaChakra = false }
        )
    }

    if (showJawabNama) {
        com.example.ui.components.JawabNamaDialog(
            audioReciter = audioReciter,
            onDismiss = { showJawabNama = false }
        )
    }

    if (showNindGhazal) {
        com.example.ui.components.NindGhazalDialog(
            shayariPool = allApprovedShayaris.ifEmpty { shayaris },
            audioReciter = audioReciter,
            ambientPlayer = ambientPlayer,
            onDismiss = { showNindGhazal = false }
        )
    }

    if (showTalapatraSketch) {
        com.example.ui.components.TalapatraSketchDialog(
            initialPrompt = (dailyPick ?: shayaris.firstOrNull())?.lines.orEmpty(),
            onDismiss = { showTalapatraSketch = false }
        )
    }

    if (showSilsilaLineage) {
        com.example.ui.components.SilsilaLineageDialog(
            audioReciter = audioReciter,
            onDismiss = { showSilsilaLineage = false }
        )
    }

    if (showVoiceSearch) {
        com.example.ui.components.VoiceSearchDialog(
            shayariPool = allApprovedShayaris.ifEmpty { shayaris },
            audioReciter = audioReciter,
            onSelectAndOpen = { chosen ->
                showVoiceSearch = false
                viewModel.openShayariDetail(chosen)
                audioReciter.speak(chosen.lines, chosen.language)
            },
            onDismiss = { showVoiceSearch = false }
        )
    }

    if (showPronunciationFlashcards) {
        com.example.ui.components.PronunciationFlashcardDialog(
            audioReciter = audioReciter,
            onDismiss = { showPronunciationFlashcards = false }
        )
    }

    if (showKavyaWrapped) {
        com.example.ui.components.KavyaWrappedDialog(
            onDismiss = { showKavyaWrapped = false }
        )
    }

    var showStudioDirectory by remember { mutableStateOf(false) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val feedScope = androidx.compose.runtime.rememberCoroutineScope()
    val showScrollToTop by remember {
        androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 3 }
    }
    val brandAccent = MaterialTheme.colorScheme.primary
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current

    val allStudioItems = remember(activeRituSeason, activeUiLocale, dailyPick, shayaris, autoFeaturesStatus) {
        listOf(
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "kavya_lens",
                emoji = "📸",
                title = "Kavya Lens",
                subtitle = "Turn photos or handwritten manuscripts into trilingual poetry",
                badge = "AI VISION",
                accentColor = AntiqueGold,
                group = "AI & Visual Studios",
                onClick = { showKavyaLens = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "kavya_jugalbandi",
                emoji = "🎶",
                title = "AI Kavya Jugalbandi",
                subtitle = "Co-write Jawab-e-Sher live with Ghalib, Kabisurya, Faiz & Tagore",
                badge = "CO-WRITE",
                accentColor = MysticTeal,
                group = "AI & Visual Studios",
                onClick = {
                    jugalbandiPersona = "Mirza Ghalib"
                    jugalbandiLang = activeUiLocale.contentLanguage.code
                    showKavyaJugalbandi = true
                }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "mushaira_podcast",
                emoji = "🎙️",
                title = "Mushaira Podcast",
                subtitle = "2-host AI audio story & critique behind any couplet",
                badge = "AUDIO AI",
                accentColor = VelvetRose,
                group = "AI & Visual Studios",
                onClick = { showMushairaPodcast = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "kalam_ustaad",
                emoji = "🎭",
                title = "Kalam-e-Ustaad",
                subtitle = "Classical islah critique & poetic refinement",
                accentColor = VelvetRose,
                group = "AI & Visual Studios",
                onClick = { showKalamEUstaad = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "story_reel",
                emoji = "🎴",
                title = "9:16 Reel & Story Studio",
                subtitle = "HD vertical status cards & acoustic poetry reels",
                accentColor = VelvetRose,
                group = "AI & Visual Studios",
                onClick = { showStoryReelStudio = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "kavi_darbar",
                emoji = "🏛️",
                title = "Kavi Darbar Anthology",
                subtitle = "Explore Hindi, Urdu, Odia & English classical masters",
                badge = "CURATED",
                accentColor = AntiqueGold,
                group = "Heritage, Craft & Publishing",
                onClick = { showKaviDarbar = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "chhanda_academy",
                emoji = "🎼",
                title = "Chhanda & Bahr Academy",
                subtitle = "Interactive Urdu Bahr & Odia Chhanda prosody trainer",
                badge = "ACADEMY",
                accentColor = com.example.ui.theme.SaffronAmber,
                group = "Heritage, Craft & Publishing",
                onClick = { showChhandaAcademy = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "kavya_yatra",
                emoji = "🗺️",
                title = "Kavya Yatra Atlas",
                subtitle = "Interactive literary heritage map of India & Odisha",
                badge = "MAP",
                accentColor = com.example.ui.theme.EmeraldSage,
                group = "Heritage, Craft & Publishing",
                onClick = { showKavyaYatra = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "ritu_chakra",
                emoji = "🕯️",
                title = "Ritu-Chakra Curator",
                subtitle = "Active: ${activeRituSeason.badgeTitle} — seasonal & festival curation",
                badge = "AUTO-SYNC",
                accentColor = Color(activeRituSeason.accentHex),
                group = "Heritage, Craft & Publishing",
                onClick = { showRituChakra = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "qr_diwan",
                emoji = "📜",
                title = "QR Diwan Chapbook Builder",
                subtitle = "Design anthologies with AI forewords & scannable QR matrices",
                accentColor = AntiqueGold,
                group = "Heritage, Craft & Publishing",
                onClick = { showQrDiwanBuilder = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "calligraphy",
                emoji = "✒️",
                title = "Qalam Calligraphy Studio",
                subtitle = "Nastaliq, Devanagari & Odia palm-leaf reed brush canvas",
                accentColor = Color(0xFFD4A373),
                group = "Heritage, Craft & Publishing",
                onClick = { showCalligraphy = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "lafz_maani",
                emoji = "🔍",
                title = "Lafz-o-Maani Lexicon",
                subtitle = "Arabic, Persian, Sanskrit & Odia poetic etymology",
                accentColor = AntiqueGold,
                group = "Heritage, Craft & Publishing",
                onClick = { showLafzOMaani = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "diwan_publisher",
                emoji = "📖",
                title = "Diwan PDF Publisher",
                subtitle = "Compile & export an illustrated poetry chapbook PDF",
                accentColor = VelvetRose,
                group = "Heritage, Craft & Publishing",
                onClick = { showDiwanPublisher = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "takhallus_studio",
                emoji = "🪶",
                title = "Takhallus Digital Seal",
                subtitle = "Craft your personal poet signature & ink mohar",
                accentColor = Color(0xFFE8C88B),
                group = "Heritage, Craft & Publishing",
                onClick = { showTakhallusStudio = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "riyaz_journal",
                emoji = "📓",
                title = "Personal Riyaz Journal",
                subtitle = "Qafiya rhyme helper & private draft notebook",
                accentColor = com.example.ui.theme.MysticTealSoft,
                group = "Heritage, Craft & Publishing",
                onClick = { showRiyazJournal = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "virtual_mehfil",
                emoji = "🌙",
                title = "Virtual Mehfil Salon",
                subtitle = "Midnight poetry courtyard with shama & applause",
                badge = "LIVE",
                accentColor = AntiqueGold,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showVirtualMehfil = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "live_mehfil_rooms",
                emoji = "🔥",
                title = "Live Mehfil Rooms",
                subtitle = "Real-time cloud Wah-Wah applause & open mic queue",
                badge = "LIVE DB",
                accentColor = com.example.ui.theme.EmeraldSage,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showLiveMehfilRooms = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "bait_bazi",
                emoji = "🏆",
                title = "Bait-Bazi Championship",
                subtitle = "45-second classic shayari chain duel vs Gemini AI",
                badge = "45s",
                accentColor = AntiqueGold,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showBaitBazi = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "tarannum_mode",
                emoji = "🪕",
                title = "Tarannum Raga Chanting",
                subtitle = "Melodic ghazal recitation paired with classical Ragas",
                accentColor = MysticTeal,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { tarannumShayari = dailyPick ?: shayaris.firstOrNull() }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "riaz_metronome",
                emoji = "⏱️",
                title = "Ghazal Riaz Metronome",
                subtitle = "Practice classical Bahr cadence & syllable tempo",
                accentColor = MysticTeal,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showRiazMetronome = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "tarhi_mushaira",
                emoji = "🎯",
                title = "Tarhi Mushaira Challenge",
                subtitle = "Daily classical hemistich prompt challenge",
                accentColor = AntiqueGold,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showTarhiMushaira = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "raat_mehfil",
                emoji = "🕯️",
                title = "Raat Ki Mehfil Mode",
                subtitle = "Amber candlelight night sanctuary & ambient soundscape",
                accentColor = com.example.ui.theme.SoftGold,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showRaatMehfil = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "dastaangoi",
                emoji = "🎭",
                title = "Dastaangoi Theatre",
                subtitle = "Live oral storytelling & historical poetic narratives",
                accentColor = AntiqueGold,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showDastaangoi = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "recitation_mixer",
                emoji = "🎚️",
                title = "Recitation & Ambient Mixer",
                subtitle = "Tune voice pace, pitch, Tanpura/Rain blend & sleep timer",
                badge = "NEW",
                accentColor = com.example.ui.theme.MysticTealSoft,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showRecitationMixer = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "daily_challenge",
                emoji = "🥇",
                title = "Daily Poetic Challenge",
                subtitle = "Timed Radif couplet contest & ranked Shayar leaderboard",
                badge = "CONTEST",
                accentColor = AntiqueGold,
                group = "Community & Live Contests",
                onClick = { showDailyChallenge = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "mushaira_thread",
                emoji = "🧵",
                title = "Co-Authored Chain Ghazals",
                subtitle = "Collaborative Mushaira Threads sharing a unified Radif",
                badge = "COLLAB",
                accentColor = VelvetRose,
                group = "Community & Live Contests",
                onClick = { showMushairaThread = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "quick_tile_watch",
                emoji = "⌚",
                title = "Quick Settings Tile & Watch",
                subtitle = "Live auto-sync hub (${autoFeaturesStatus.formattedLastSynced})",
                badge = "AUTO-SYNC",
                accentColor = MysticTeal,
                group = "Quick Companion, Letters & Memory",
                onClick = { showQuickTileCompanion = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "khat_letters",
                emoji = "✉️",
                title = "Time-Locked Poetic Letters (Khat)",
                subtitle = "Wax-sealed couplet envelopes with scheduled unlock dates",
                badge = if (autoFeaturesStatus.unlockedKhatCount > 0) "${autoFeaturesStatus.unlockedKhatCount} READY" else "SEALED",
                accentColor = VelvetRose,
                group = "Quick Companion, Letters & Memory",
                onClick = { showKhatLetters = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "yaad_memorizer",
                emoji = "🧠",
                title = "Yaad-e-Sukhan Memorizer",
                subtitle = "Spaced-repetition Qafiya fill-in-the-blank mastery cards",
                badge = "${autoFeaturesStatus.yaadDueCardsCount} DUE",
                accentColor = AntiqueGold,
                group = "Quick Companion, Letters & Memory",
                onClick = { showYaadMemorizer = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "dil_ka_aaina",
                emoji = "🪞",
                title = "Dil Ka Aaina Mood Map",
                subtitle = "Log your daily emotion & explore monthly poetry analytics",
                badge = "CHECK-IN",
                accentColor = com.example.ui.theme.SaffronAmber,
                group = "Quick Companion, Letters & Memory",
                onClick = { showDilKaAaina = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "samantar_karaoke",
                emoji = "🎤",
                title = "Samantar Path Karaoke Reader",
                subtitle = "Word-by-word highlighted recitation & parallel EN/HI/OR view",
                badge = "KARAOKE",
                accentColor = com.example.ui.theme.EmeraldSage,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { samantarKaraokeShayari = dailyPick ?: shayaris.firstOrNull() }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "voice_duets",
                emoji = "🎧",
                title = "Async Voice Duet Stitches",
                subtitle = "Record Misra-e-Sani against community & master Misra-e-Ula",
                badge = "REC",
                accentColor = VelvetRose,
                group = "Community & Live Contests",
                onClick = { showVoiceDuet = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "gharana_clubs",
                emoji = "🏘️",
                title = "Gharana Regional Poetry Clubs",
                subtitle = "Lucknow, Cuttack, Delhi & Mumbai Sabhas with weekly prompts",
                badge = "CLUBS",
                accentColor = AntiqueGold,
                group = "Community & Live Contests",
                onClick = { showGharanaClub = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "utsav_sangrah",
                emoji = "🪔",
                title = "Utsav Sangrah Calendar Drops",
                subtitle = "Auto-updated: ${autoFeaturesStatus.activeUtsavTitle.ifBlank { "Seasonal & Festival Drops" }}",
                badge = "UTSAV",
                accentColor = com.example.ui.theme.SaffronAmber,
                group = "Heritage, Craft & Publishing",
                onClick = { showUtsavSangrah = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "chat_sticker_snippet",
                emoji = "💬",
                title = "Chat Snippet & 512×512 Sticker",
                subtitle = "Export crisp transparent WebP stickers & WhatsApp snippets",
                badge = "WEBP",
                accentColor = com.example.ui.theme.EmeraldSage,
                group = "Heritage, Craft & Publishing",
                onClick = { chatStickerShayari = dailyPick ?: shayaris.firstOrNull() }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "wall_art_poster",
                emoji = "🖼️",
                title = "Print-Ready A4 Wall Art Poster",
                subtitle = "1654×2339 museum-framed print with embedded attribution QR",
                badge = "A4 PRINT",
                accentColor = AntiqueGold,
                group = "Heritage, Craft & Publishing",
                onClick = { wallArtPosterShayari = dailyPick ?: shayaris.firstOrNull() }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "radio_mehfil",
                emoji = "📻",
                title = "Radio Mehfil Lock-Screen FM",
                subtitle = "Continuous lock-screen & Bluetooth audio with 5 auto-synced stations",
                badge = "LOCKSCREEN",
                accentColor = MysticTeal,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showRadioMehfil = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "kinetic_reel",
                emoji = "🎬",
                title = "Kinetic Typography MP4 Reel",
                subtitle = "Encode 720×1280 animated 9:16 video reels saved straight to Movies",
                badge = "MP4 REEL",
                accentColor = VelvetRose,
                group = "AI & Visual Studios",
                onClick = { kineticReelShayari = dailyPick ?: shayaris.firstOrNull() }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "qafiya_chakra",
                emoji = "🎡",
                title = "Qafiya Chakra Rhyme Wheel",
                subtitle = "Spin classical EN/HI/OR rhyme families & auto-indexed feed vocabulary",
                badge = "WHEEL",
                accentColor = AntiqueGold,
                group = "Heritage, Craft & Publishing",
                onClick = { showQafiyaChakra = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "jawab_nama",
                emoji = "💌",
                title = "Jawab-Nama Coupled Widget",
                subtitle = "Pair Code couplet exchanges & live home-screen widget sync",
                badge = "COUPLE",
                accentColor = VelvetRose,
                group = "Community & Live Contests",
                onClick = { showJawabNama = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "nind_ghazal",
                emoji = "🌌",
                title = "Nind-e-Ghazal Sleep Wind-Down",
                subtitle = "Slow 0.70x nocturnal recitation with lotus breathing & sleep timer",
                badge = "SLEEP",
                accentColor = MysticTeal,
                group = "Mehfil, Games & Audio Theatre",
                onClick = { showNindGhazal = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "talapatra_sketch",
                emoji = "🪶",
                title = "Talapatra & Kalam Manuscript Pad",
                subtitle = "Freehand Odisha palm-leaf calligraphy canvas with PNG export",
                badge = "INK PAD",
                accentColor = AntiqueGold,
                group = "Heritage, Craft & Publishing",
                onClick = { showTalapatraSketch = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "silsila_lineage",
                emoji = "🌳",
                title = "Silsila-e-Sukhan Poet Lineage",
                subtitle = "Interactive heritage timelines & master poet comparison matrix",
                badge = "LINEAGE",
                accentColor = com.example.ui.theme.EmeraldSage,
                group = "Heritage, Craft & Publishing",
                onClick = { showSilsilaLineage = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "voice_search",
                emoji = "🎙️",
                title = "Bol Kar Khojein Voice Search",
                subtitle = "Hands-free Hindi, Odia & English microphone verse finder",
                badge = "VOICE",
                accentColor = AntiqueGold,
                group = "Quick Companion, Letters & Memory",
                onClick = { showVoiceSearch = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "pronunciation_flashcards",
                emoji = "🗣️",
                title = "Pronunciation & Meaning Cards",
                subtitle = "Dual-speed 0.60x slow nuance drills across EN, HI & OR",
                badge = "CARDS",
                accentColor = MysticTeal,
                group = "Quick Companion, Letters & Memory",
                onClick = { showPronunciationFlashcards = true }
            ),
            com.example.ui.components.KavyaStudioDirectoryItem(
                id = "kavya_wrapped",
                emoji = "✨",
                title = "Kavya Wrapped Keepsake",
                subtitle = "4-slide visual reading & mood recap with shareable story card",
                badge = "WRAPPED",
                accentColor = VelvetRose,
                group = "Quick Companion, Letters & Memory",
                onClick = { showKavyaWrapped = true }
            )
        )
    }

    if (showStudioDirectory) {
        com.example.ui.components.KavyaStudioDirectorySheet(
            items = allStudioItems,
            onDismiss = { showStudioDirectory = false }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("feed_lazy_column"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Bespoke Editorial Sanctuary Hero Banner
            item(key = "feed_4k_hero_banner") {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(212.dp)
                        .testTag("feed_4k_hero_banner")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_sanctuary_1796751933751),
                            contentDescription = "Kavya Setu Moonlit Sanctuary Courtyard",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Atmospheric left-to-right + bottom editorial scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xE8080712),
                                            Color(0xAA0C0A1A),
                                            Color(0x33080712)
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x22080712),
                                            Color(0x55080712),
                                            Color(0xE6080712)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { showRituChakra = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xCC120F22),
                                    border = BorderStroke(0.9.dp, Color(activeRituSeason.accentHex).copy(alpha = 0.85f))
                                ) {
                                    Text(
                                        text = "🕯️ ${activeRituSeason.badgeTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(activeRituSeason.accentHex),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AntiqueGold.copy(alpha = 0.92f)
                                ) {
                                    Text(
                                        text = "MEHFIL • v1.6",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepMidnight,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = com.example.util.localizedStringResource(R.string.feed_hero_title),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp
                                    ),
                                    color = Color(0xFFFFF8E8)
                                )
                                Text(
                                    text = com.example.util.localizedStringResource(R.string.feed_hero_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = Color(0xFFE7DBC0)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = onNavigateToAiStudio,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AntiqueGold,
                                            contentColor = DeepMidnight
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1.05f)
                                            .testTag("hero_compose_ai_button")
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            com.example.util.localizedStringResource(R.string.feed_hero_ai_compose),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onOpen3DSanctuary,
                                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.85f)),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .testTag("hero_3d_sanctuary_button")
                                    ) {
                                        Icon(Icons.Default.ViewInAr, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            com.example.util.localizedStringResource(R.string.feed_hero_3d_mehfil),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AntiqueGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Sleek Floating Search Trigger Pill
            item(key = "feed_search_trigger_bar") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, brandAccent.copy(alpha = 0.35f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSearch() }
                        .testTag("feed_search_trigger_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = com.example.util.localizedStringResource(R.string.nav_explore),
                            tint = brandAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = com.example.util.localizedStringResource(R.string.feed_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = brandAccent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = com.example.util.localizedStringResource(R.string.nav_explore),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brandAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }


            // Automated In-App Update Notice Banner
            if (updateInfo?.isUpdateAvailable == true) {
                val nonNullInfo = updateInfo!!
                item(key = "auto_update_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.checkForAppUpdate(context, force = true) }
                            .testTag("feed_auto_update_banner"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDark) Color(0xFF12231B) else Color(0xFFE7F7EF),
                        border = BorderStroke(1.dp, com.example.ui.theme.EmeraldSage.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = com.example.ui.theme.EmeraldSage.copy(alpha = 0.18f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.SystemUpdate,
                                            contentDescription = null,
                                            tint = com.example.ui.theme.EmeraldSage,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Update Available • ${nonNullInfo.latestVersionName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = com.example.ui.theme.EmeraldSage
                                    )
                                    Text(
                                        text = "Tap to review What's New & install smoothly",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = { viewModel.checkForAppUpdate(context, force = true) },
                                colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.EmeraldSage),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Update", style = MaterialTheme.typography.labelMedium, color = DeepMidnight)
                            }
                        }
                    }
                }
            }

            // 2.2 Easy Multilingual Language Switcher (English • हिन्दी • ଓଡ଼ିଆ) + Morning Push Trigger
            item(key = "feed_quick_language_toggle_bar") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, brandAccent.copy(alpha = 0.35f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feed_quick_language_toggle_bar")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🌐 " + com.example.util.localizedStringResource(R.string.ui_language_label),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans"),
                                    fontWeight = FontWeight.Bold
                                ),
                                color = brandAccent
                            )
                            Surface(
                                onClick = onOpenFcmDialog,
                                shape = RoundedCornerShape(999.dp),
                                color = VelvetRose.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, VelvetRose.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("feed_quick_fcm_schedule_pill")
                            ) {
                                Text(
                                    text = "🌅 ${morningBatchState.formattedDeliveryTime} • FCM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VelvetRose,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UiLocale.entries.forEach { localeOption ->
                                val isSelected = activeUiLocale == localeOption
                                Surface(
                                    onClick = {
                                        viewModel.setAppUiLocale(context, localeOption)
                                        viewModel.showToast(
                                            message = "${localeOption.nativeLabel} (${localeOption.code.uppercase()})",
                                            subtitle = "FCM Topic: ${localeOption.fcmTopicName}",
                                            tone = com.example.ui.components.KavyaToastTone.INFO
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) brandAccent else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.3.dp else 0.9.dp,
                                        color = if (isSelected) brandAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("feed_quick_locale_${localeOption.code}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = localeOption.nativeLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = com.example.ui.theme.resolveScriptFontFamily(localeOption.code, "sans"),
                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (localizedCatalogState.isFetching) {
                                com.example.util.localizedStringResource(
                                    R.string.db_sync_fetching,
                                    activeUiLocale.nativeLabel
                                )
                            } else {
                                com.example.util.localizedStringResource(
                                    R.string.db_sync_ready,
                                    localizedCatalogState.nativeCount,
                                    activeUiLocale.nativeLabel,
                                    localizedCatalogState.cachedTranslationCount
                                ) + " • ${localizedCatalogState.sourceLabel}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans")
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("feed_db_sync_status")
                        )
                    }
                }
            }

            // 2.4 Compact Collapsible Hub Bar (keeps first poetry cards prominently above the fold)
            item(key = "feed_collapsible_hub_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feed_collapsible_hub_bar"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { isSanctuaryHubExpanded = !isSanctuaryHubExpanded },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, brandAccent.copy(alpha = if (isSanctuaryHubExpanded) 0.65f else 0.35f)),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("feed_hub_toggle_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = com.example.util.localizedStringResource(R.string.feed_hub_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    text = com.example.util.localizedStringResource(R.string.feed_hub_subtitle, allStudioItems.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = brandAccent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = com.example.util.localizedStringResource(
                                        if (isSanctuaryHubExpanded) R.string.feed_hub_hide else R.string.feed_hub_show
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brandAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { showFeedReaderMode = true },
                        shape = RoundedCornerShape(16.dp),
                        color = AntiqueGold,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("feed_reader_mode_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = com.example.util.localizedStringResource(R.string.reader_mode_open),
                                tint = DeepMidnight,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = com.example.util.localizedStringResource(R.string.reader_mode_open),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = DeepMidnight,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (isSanctuaryHubExpanded) {
            // 2.5 Automated Daily Morning Trending Batch & Top Trending Spotlight
            item(key = "morning_trending_batch_section") {
                com.example.ui.components.MorningTrendingBatchCard(
                    batchState = morningBatchState,
                    batchShayaris = morningBatchShayaris,
                    translationsByShayari = cachedTranslationsMap,
                    poetryFontFamilyType = poetryFontFamilyType,
                    onOpenShayari = { viewModel.openShayariDetail(it) },
                    onRecite = { lines, lang -> audioReciter.speak(lines, lang) },
                    onShare = { SocialShareHelper.sharePoem(context, it) },
                    onRefreshBatch = {
                        viewModel.refreshMorningTrendingBatchNow(context, sendPushNotification = false)
                    },
                    onDeliverAndPush = {
                        viewModel.refreshMorningTrendingBatchNow(context, sendPushNotification = true)
                    },
                    onOpenFcmSettings = onOpenFcmDialog
                )
            }

            // 3. Shayari of the Day Masterpiece Card (with Hover Elevation/Scale, Streak Badge & Featured Shayari Picker)
            item(key = "daily_morning_card") {
                val dailyCardInteractionSource = remember { MutableInteractionSource() }
                val isDailyHovered by dailyCardInteractionSource.collectIsHoveredAsState()
                val isDailyFocused by dailyCardInteractionSource.collectIsFocusedAsState()
                val isDailyPressed by dailyCardInteractionSource.collectIsPressedAsState()
                var isDailyPointerHovered by remember { mutableStateOf(false) }

                val dailyHoverMetrics = remember(isDailyHovered, isDailyPointerHovered, isDailyFocused, isDailyPressed) {
                    com.example.ui.components.resolvePoetryCardHoverMetrics(
                        isHoveredOrFocused = isDailyHovered || isDailyPointerHovered || isDailyFocused,
                        isPressed = isDailyPressed,
                        isDailyPick = true
                    )
                }
                val dailyCardScale by animateFloatAsState(
                    targetValue = dailyHoverMetrics.targetScale,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "daily_pick_hover_scale"
                )
                val dailyCardElevation by animateDpAsState(
                    targetValue = dailyHoverMetrics.targetElevationDp.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "daily_pick_hover_elevation"
                )
                val streakState by viewModel.poeticStreakState.collectAsStateWithLifecycle()

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = dailyCardScale
                            scaleY = dailyCardScale
                        }
                        .hoverable(interactionSource = dailyCardInteractionSource)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    when (event.type) {
                                        PointerEventType.Enter -> isDailyPointerHovered = true
                                        PointerEventType.Exit -> isDailyPointerHovered = false
                                        else -> Unit
                                    }
                                }
                            }
                        }
                        .testTag("daily_morning_banner"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(
                        width = if (dailyHoverMetrics.targetBorderAlphaBoost > 0f) 1.6.dp else 1.3.dp,
                        color = AntiqueGold.copy(alpha = (0.6f + dailyHoverMetrics.targetBorderAlphaBoost).coerceAtMost(0.98f))
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = dailyCardElevation,
                        hoveredElevation = dailyCardElevation,
                        pressedElevation = dailyCardElevation,
                        focusedElevation = dailyCardElevation
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF281024),
                                        Color(0xFF191233),
                                        Color(0xFF0E0A1B)
                                    )
                                )
                            )
                            .then(com.example.ui.theme.ModifierFiligreeHelper.dailyPickFiligree())
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = AntiqueGold.copy(alpha = 0.2f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.WbSunny,
                                                contentDescription = null,
                                                tint = AntiqueGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = com.example.util.localizedStringResource(R.string.feed_daily_pick_title),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = AntiqueGold
                                        )
                                        Text(
                                            text = com.example.util.localizedStringResource(R.string.feed_daily_pick_subtitle),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.68f)
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            viewModel.triggerTestNotification(context)
                                            Toast.makeText(context, "Morning Notification sent!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("trigger_notification_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = "Test Morning Notification",
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.refreshDailyPickWithWidget(context)
                                            Toast.makeText(context, "Refreshed daily pick & home widget!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("refresh_daily_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Refresh Daily Pick",
                                            tint = Color.White.copy(alpha = 0.78f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val pick = dailyPick ?: shayaris.firstOrNull()
                                            if (pick != null) {
                                                SocialShareHelper.sharePoem(context, pick)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("share_daily_pick_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Share Daily Pick",
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val pick = dailyPick ?: shayaris.firstOrNull()
                            if (pick != null) {
                                val pickTranslations = cachedTranslationsMap[pick.id].orEmpty()
                                val adaptedPickLines = remember(pick, activeUiLocale, autoAdaptToLocale, pickTranslations) {
                                    com.example.ui.components.resolveAdaptedShayariText(
                                        shayari = pick,
                                        activeLocale = activeUiLocale,
                                        autoAdapt = autoAdaptToLocale,
                                        cachedTranslations = pickTranslations
                                    )
                                }
                                val pickScript = remember(adaptedPickLines, pick.language) {
                                    com.example.ui.theme.detectScriptCode(adaptedPickLines, pick.language)
                                }
                                val pickFontFamily = remember(pickScript, poetryFontFamilyType) {
                                    com.example.ui.theme.resolveScriptFontFamily(pickScript, poetryFontFamilyType)
                                }
                                val pickLineMult = remember(pickScript, poetryLineHeightMult) {
                                    com.example.ui.theme.resolveScriptLineHeightMultiplier(pickScript, poetryLineHeightMult)
                                }
                                Text(
                                    text = adaptedPickLines,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = pickFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = (20f * pickLineMult).sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = Color(0xFFFFFDF8)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                val pickLanguageLabel = Language.fromCode(pick.language).getLocalizedName(activeUiLocale)
                                val pickAuthorScript = com.example.ui.theme.detectScriptCode(pick.author, pick.language)
                                Text(
                                    text = "— ${pick.author} • $pickLanguageLabel",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = com.example.ui.theme.resolveScriptFontFamily(
                                            pickAuthorScript,
                                            "sans"
                                        ),
                                        fontStyle = if (pickAuthorScript == "en") FontStyle.Italic else FontStyle.Normal
                                    ),
                                    color = AntiqueGold
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Interactive Featured Shayari Picker & Live Streak Strip (Synced with Home Widget)
                                val currentPickIndex = remember(pick.id, shayaris) {
                                    val idx = shayaris.indexOfFirst { it.id == pick.id }
                                    if (idx >= 0) idx + 1 else 1
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("featured_shayari_picker_strip"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = { showDailyStreakDialog = true },
                                        shape = RoundedCornerShape(999.dp),
                                        color = AntiqueGold.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                        modifier = Modifier.testTag("featured_card_streak_badge")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = com.example.widget.ShayariDailyWidgetProvider.formatWidgetStreakLabel(
                                                    streakState.currentStreak,
                                                    activeUiLocale
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold
                                            )
                                            Text(
                                                text = if (streakState.isCompletedToday) "✓" else "✨",
                                                fontSize = 11.sp,
                                                color = if (streakState.isCompletedToday) com.example.ui.theme.EmeraldSage else AntiqueGold
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            onClick = { viewModel.cycleFeaturedDailyShayari(context, -1) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White.copy(alpha = 0.1f),
                                            border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.45f)),
                                            modifier = Modifier.testTag("featured_picker_prev_btn")
                                        ) {
                                            Text(
                                                text = "◀",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }

                                        Text(
                                            text = com.example.widget.ShayariDailyWidgetProvider.formatWidgetPickerCounter(
                                                currentPickIndex,
                                                shayaris.size.coerceAtLeast(1),
                                                activeUiLocale
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        Surface(
                                            onClick = { viewModel.cycleFeaturedDailyShayari(context, +1) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White.copy(alpha = 0.1f),
                                            border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.45f)),
                                            modifier = Modifier.testTag("featured_picker_next_btn")
                                        ) {
                                            Text(
                                                text = "▶",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Spacious, horizontally scrollable action pill row (zero text clipping!)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.pinHomescreenWidget(context) { pinned ->
                                                if (pinned) {
                                                    Toast.makeText(context, "Homescreen widget pinned!", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "Widget ready! Long-press home screen to add.", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AntiqueGold,
                                            contentColor = DeepMidnight
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("pin_widget_button")
                                    ) {
                                        Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            com.example.util.localizedStringResource(R.string.action_pin_widget),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            val reciteLang = if (autoAdaptToLocale) activeUiLocale.contentLanguage.code else pick.language
                                            audioReciter.speak(adaptedPickLines, reciteLang)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            com.example.util.localizedStringResource(R.string.action_recite),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = { viewModel.openShayariDetail(pick) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("daily_details_button")
                                    ) {
                                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            com.example.util.localizedStringResource(R.string.action_details),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = { cardStudioShayari = pick },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            com.example.util.localizedStringResource(R.string.action_studio),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = { SocialShareHelper.sharePoem(context, pick) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("daily_share_button")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            com.example.util.localizedStringResource(R.string.action_share),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Unified Kavya Studios & Cultural Showcase (Clean Rail + 1-Tap "All Studios" Sheet)
            item(key = "feed_new_literary_studios_hub") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feed_new_literary_studios_hub"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.theme.KavyaSectionHeader(
                        title = com.example.util.localizedStringResource(R.string.feed_studios_title),
                        subtitle = com.example.util.localizedStringResource(R.string.feed_studios_subtitle),
                        trailingActionLabel = "All ${allStudioItems.size} ➔",
                        onTrailingActionClick = { showStudioDirectory = true }
                    )

                    // Spotlight Pair: Kavi Darbar & AI Jugalbandi (Theme-aware surfaces)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feed_kavi_darbar_jugalbandi_row"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { showKaviDarbar = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_kavi_darbar_card"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, brandAccent.copy(alpha = 0.45f)),
                            tonalElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text("🏛️", fontSize = 22.sp)
                                Text(
                                    text = "Kavi Darbar",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = com.example.ui.theme.PlayfairDisplayFontFamily,
                                        fontSize = 16.sp
                                    ),
                                    color = brandAccent
                                )
                                Text(
                                    text = "Ghalib • Kabisurya • Faiz • Tagore",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                jugalbandiPersona = "Mirza Ghalib"
                                jugalbandiLang = activeUiLocale.contentLanguage.code
                                showKavyaJugalbandi = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_kavya_jugalbandi_card"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MysticTeal.copy(alpha = 0.55f)),
                            tonalElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text("🎶", fontSize = 22.sp)
                                Text(
                                    text = "AI Jugalbandi",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = com.example.ui.theme.PlayfairDisplayFontFamily,
                                        fontSize = 16.sp
                                    ),
                                    color = MysticTeal
                                )
                                Text(
                                    text = "Co-write Jawab-e-Sher in EN • HI • OR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    // Featured Interactive Studios Horizontal Rail (Theme-aware, spacious cards)
                    val featuredStudios = remember(allStudioItems) {
                        val featuredIds = setOf(
                            "radio_mehfil",
                            "kinetic_reel",
                            "qafiya_chakra",
                            "jawab_nama",
                            "nind_ghazal",
                            "talapatra_sketch",
                            "silsila_lineage",
                            "voice_search",
                            "pronunciation_flashcards",
                            "kavya_wrapped",
                            "utsav_sangrah",
                            "khat_letters",
                            "yaad_memorizer",
                            "dil_ka_aaina",
                            "samantar_karaoke",
                            "voice_duets",
                            "gharana_clubs",
                            "wall_art_poster",
                            "chat_sticker_snippet",
                            "quick_tile_watch",
                            "kavya_lens",
                            "chhanda_academy",
                            "kavya_yatra",
                            "mushaira_podcast",
                            "qr_diwan",
                            "ritu_chakra",
                            "virtual_mehfil",
                            "live_mehfil_rooms",
                            "bait_bazi"
                        )
                        allStudioItems.filter { it.id in featuredIds }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(featuredStudios, key = { it.id }) { studio ->
                            Surface(
                                onClick = studio.onClick,
                                modifier = Modifier
                                    .width(168.dp)
                                    .testTag("studio_card_${studio.id}"),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, studio.accentColor.copy(alpha = 0.42f)),
                                tonalElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(13.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .background(
                                                    studio.accentColor.copy(alpha = 0.16f),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(studio.emoji, fontSize = 16.sp)
                                        }
                                        if (!studio.badge.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = studio.accentColor.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = studio.badge,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = studio.accentColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = studio.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = com.example.ui.theme.PlayfairDisplayFontFamily,
                                            fontSize = 14.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = studio.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Compact Daily Poetic Streak Pill Banner (Theme-aware)
            item(key = "daily_poetic_streak_banner") {
                val streakState by viewModel.poeticStreakState.collectAsStateWithLifecycle()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDailyStreakDialog = true }
                        .testTag("feed_daily_streak_banner"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, brandAccent.copy(alpha = 0.42f)),
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = brandAccent.copy(alpha = 0.15f),
                                border = BorderStroke(1.2.dp, brandAccent),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "🔥${streakState.currentStreak}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = brandAccent
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "${streakState.currentStreak}-Day Streak • ${streakState.streakTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = com.example.util.localizedStringResource(
                                        if (streakState.isCompletedToday) R.string.feed_streak_completed_today
                                        else R.string.feed_streak_pending_today
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (streakState.isCompletedToday) com.example.ui.theme.EmeraldSage else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = VelvetRose.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, VelvetRose.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = com.example.util.localizedStringResource(R.string.action_view),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = VelvetRose,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // 5b. Verified Poets Spotlight Carousel (Hindi • Odia • English)
            item(key = "verified_poets_spotlight_strip") {
                val followedIds by viewModel.followedAuthorIds.collectAsStateWithLifecycle()
                val spotlightPoets = remember {
                    com.example.data.model.AuthorDirectory.verifiedPoets.take(8)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verified_poets_spotlight_strip"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = com.example.util.localizedStringResource(R.string.author_verified_poets_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = com.example.ui.theme.PlayfairDisplayFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = com.example.util.localizedStringResource(R.string.author_verified_poets_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = { viewModel.openVerifiedPoetsDirectory() },
                            modifier = Modifier.testTag("feed_all_verified_poets_btn")
                        ) {
                            Text(
                                text = com.example.util.localizedStringResource(R.string.author_view_all_poets),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = brandAccent
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(spotlightPoets, key = { it.id }) { poet ->
                            val stats = remember(poet, shayaris, followedIds) {
                                com.example.data.model.AuthorDirectory.computeAuthorStats(
                                    author = poet,
                                    allShayaris = shayaris,
                                    followedIds = followedIds
                                )
                            }
                            val poetAccent = Color(poet.accentHex)
                            Card(
                                onClick = { viewModel.openAuthorProfile(poet) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.dp, poetAccent.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .width(184.dp)
                                    .testTag("spotlight_author_card_${poet.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = poetAccent.copy(alpha = 0.16f),
                                            border = BorderStroke(1.2.dp, poetAccent),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = poet.englishName.take(1).uppercase(),
                                                    fontFamily = com.example.ui.theme.PlayfairDisplayFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = poetAccent
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = poet.localizedDisplayName(activeUiLocale),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "✓ ${poet.tradition}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = com.example.ui.theme.EmeraldSage,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "📚 ${stats.totalPublishedShayaris}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AntiqueGold,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "👥 ${com.example.data.model.AuthorDirectory.formatCompactCount(stats.totalFollowers)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MysticTeal,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            } // End collapsible Daily Pulse & Studios Hub

            // 6. Refined Feed Section Header & Streamlined Filters
            item(key = "language_filter_row") {
                val hasActiveFilters = selectedLanguage != Language.ALL ||
                        selectedCategory != PoemCategory.ALL ||
                        selectedEmotion != null
                val totalCatalogCount = remember(languageBucketCounts) {
                    languageBucketCounts.values.sum()
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    com.example.ui.theme.KavyaSectionHeader(
                        title = com.example.util.localizedStringResource(R.string.feed_section_title),
                        subtitle = com.example.util.localizedStringResource(R.string.feed_verses_ready, shayaris.size),
                        trailingActionLabel = if (hasActiveFilters) com.example.util.localizedStringResource(R.string.feed_reset_filters) else null,
                        onTrailingActionClick = if (hasActiveFilters) {
                            {
                                viewModel.onLanguageSelected(Language.ALL)
                                viewModel.selectCategory(PoemCategory.ALL)
                                viewModel.onEmotionSelected(null)
                            }
                        } else null
                    )

                    // Language Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Language.entries.forEach { lang ->
                            val isSelected = selectedLanguage == lang
                            val countForBucket = when (lang) {
                                Language.ALL -> totalCatalogCount
                                else -> languageBucketCounts[lang.code.lowercase()] ?: 0
                            }
                            Surface(
                                onClick = { viewModel.onLanguageSelected(lang) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}"),
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) brandAccent else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) brandAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = lang.scriptSample,
                                        fontSize = 12.sp,
                                        fontFamily = com.example.ui.theme.resolveScriptFontFamily(lang.code, "sans"),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else brandAccent
                                    )
                                    val localizedLangLabel = lang.getLocalizedName(activeUiLocale)
                                    Text(
                                        text = if (countForBucket > 0) "$localizedLangLabel ($countForBucket)" else localizedLangLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans")
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Canonical Category Filter Row
            item(key = "canonical_category_filter_row") {
                val uiScriptFont = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PoemCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category
                        val localizedCategoryLabel = when (activeUiLocale) {
                            UiLocale.HINDI -> "${category.emoji} ${category.hindiName}"
                            UiLocale.ODIA -> "${category.emoji} ${category.odiaName}"
                            UiLocale.ENGLISH -> "${category.emoji} ${category.displayName}"
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                viewModel.selectCategory(
                                    if (isSelected && category != PoemCategory.ALL) PoemCategory.ALL else category
                                )
                            },
                            label = {
                                Text(
                                    localizedCategoryLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = uiScriptFont)
                                )
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = brandAccent.copy(alpha = 0.2f),
                                selectedLabelColor = brandAccent
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = brandAccent
                            ),
                            modifier = Modifier.testTag("category_chip_${category.id}")
                        )
                    }
                }
            }

            // Multilingual Emotion Categorization Row (Love, Sadness, Motivation, Friendship, Mystic, Nostalgia)
            item(key = "emotion_filter_row") {
                val effectiveScriptCode = when {
                    selectedLanguage == Language.HINDI -> "hi"
                    selectedLanguage == Language.ODIA -> "or"
                    selectedLanguage == Language.ENGLISH -> "en"
                    else -> activeUiLocale.code
                }
                val emotionChipFont = com.example.ui.theme.resolveScriptFontFamily(effectiveScriptCode, "sans")
                val uiScriptFont = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans")
                val emotionLocale = when (selectedLanguage) {
                    Language.HINDI -> UiLocale.HINDI
                    Language.ODIA -> UiLocale.ODIA
                    Language.ENGLISH -> UiLocale.ENGLISH
                    else -> activeUiLocale
                }
                val emotionCounts = remember(allApprovedShayaris, selectedLanguage) {
                    val scoped = if (selectedLanguage == Language.ALL) {
                        allApprovedShayaris
                    } else {
                        allApprovedShayaris.filter { it.language.equals(selectedLanguage.code, ignoreCase = true) }
                    }
                    Emotion.entries.associateWith { emo ->
                        scoped.count { Emotion.fromCode(it.emotion) == emo }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feed_emotion_categories_section"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎭 ${com.example.util.localizedStringResource(R.string.emotion_categories_title)}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = uiScriptFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = VelvetRose
                        )
                        if (selectedEmotion != null) {
                            Text(
                                text = "${selectedEmotion!!.emoji} ${selectedEmotion!!.getLocalizedSubtitle(activeUiLocale)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = uiScriptFont),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedEmotion == null,
                            onClick = { viewModel.onEmotionSelected(null) },
                            shape = RoundedCornerShape(999.dp),
                            label = {
                                Text(
                                    text = "✨ ${com.example.util.localizedStringResource(R.string.emotion_all_moods)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = uiScriptFont)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VelvetRose.copy(alpha = 0.18f),
                                selectedLabelColor = VelvetRose
                            ),
                            modifier = Modifier.testTag("emotion_chip_all")
                        )

                        Emotion.entries.forEach { emotion ->
                            val isSelected = selectedEmotion == emotion
                            val count = emotionCounts[emotion] ?: 0
                            val chipLabel = if (count > 0) {
                                "${emotion.emoji} ${emotion.getLocalizedName(emotionLocale)} ($count)"
                            } else {
                                "${emotion.emoji} ${emotion.getLocalizedName(emotionLocale)}"
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.onEmotionSelected(if (isSelected) null else emotion) },
                                shape = RoundedCornerShape(999.dp),
                                label = {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = emotionChipFont)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VelvetRose.copy(alpha = 0.22f),
                                    selectedLabelColor = VelvetRose
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    selectedBorderColor = VelvetRose
                                ),
                                modifier = Modifier.testTag("emotion_chip_${emotion.code}")
                            )
                        }
                    }
                }
            }

            // Empty State if active filters yield 0 verses
            if (shayaris.isEmpty()) {
                item(key = "feed_empty_state") {
                    com.example.ui.theme.KavyaEmptyStateCard(
                        title = com.example.util.localizedStringResource(R.string.feed_empty_title),
                        subtitle = com.example.util.localizedStringResource(R.string.feed_empty_subtitle),
                        primaryActionLabel = com.example.util.localizedStringResource(R.string.feed_empty_action),
                        onPrimaryAction = {
                            viewModel.onLanguageSelected(Language.ALL)
                            viewModel.selectCategory(PoemCategory.ALL)
                            viewModel.onEmotionSelected(null)
                        }
                    )
                }
            }

            // Gesture Cue Pill for Feed Swipe Actions + Hidden Card Restore
            if (visibleFeedShayaris.isNotEmpty() || dismissedShayariIds.isNotEmpty()) {
                item(key = "feed_swipe_hint_pill") {
                    com.example.ui.components.FeedSwipeGestureHintPill(
                        hiddenCount = dismissedShayariIds.size,
                        onRestoreHidden = {
                            val restoredCount = dismissedShayariIds.size
                            dismissedShayariIds = emptySet()
                            viewModel.showToast(
                                message = "Restored $restoredCount hidden verse${if (restoredCount == 1) "" else "s"}",
                                tone = com.example.ui.components.KavyaToastTone.SUCCESS
                            )
                        }
                    )
                }
            }

            // 7. Shayari Folio Cards List (with Spring Enter/Exit, Two-Stage Swipe Actions & Placement Animations)
            itemsIndexed(
                items = visibleFeedShayaris,
                key = { _, item -> item.id }
            ) { index, shayari ->
                val cardTranslations = cachedTranslationsMap[shayari.id].orEmpty()
                val cardLangOverride = activeCardLangOverrides[shayari.id]
                val busyLang = listOf("en", "hi", "or").firstOrNull { code ->
                    translatingCardKeys.contains("${shayari.id}_$code")
                }
                val filterStaggerKey = remember(selectedLanguage, selectedCategory, selectedEmotion, activeUiLocale) {
                    "${selectedLanguage.code}_${selectedCategory.id}_${selectedEmotion?.code ?: "all"}_${activeUiLocale.code}"
                }
                val undoLabel = com.example.util.localizedStringResource(R.string.swipe_action_undo)
                Column(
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
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    com.example.ui.components.SwipeablePoetryCard(
                        shayariId = shayari.id,
                        isLiked = shayari.isLiked,
                        isSaved = shayari.isSaved,
                        onSwipeLike = {
                            viewModel.toggleLike(shayari)
                            viewModel.showToast(
                                message = if (shayari.isLiked) "Removed appreciation" else "❤️ Liked verse by ${shayari.author}",
                                tone = if (shayari.isLiked) com.example.ui.components.KavyaToastTone.INFO else com.example.ui.components.KavyaToastTone.SUCCESS
                            )
                        },
                        onSwipeSave = {
                            viewModel.toggleSave(shayari)
                            viewModel.showToast(
                                message = if (shayari.isSaved) "Removed from Vault" else "🔖 Saved verse to Vault",
                                tone = com.example.ui.components.KavyaToastTone.INFO
                            )
                        },
                        onSwipeShare = {
                            val shareText = buildString {
                                append(shayari.lines)
                                append("\n\n— ")
                                append(shayari.author)
                                append("\nShared via Kavya Setu")
                            }
                            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(
                                    android.content.Intent.createChooser(shareIntent, "Share Verse")
                                )
                            }
                            viewModel.showToast(
                                message = "↗ Sharing verse by ${shayari.author}",
                                tone = com.example.ui.components.KavyaToastTone.SUCCESS
                            )
                        },
                        onSwipeDismiss = {
                            dismissedShayariIds = dismissedShayariIds + shayari.id
                            viewModel.showToast(
                                message = "Hidden verse by ${shayari.author}",
                                subtitle = "Tap Undo to bring it back to your feed",
                                tone = com.example.ui.components.KavyaToastTone.INFO,
                                primaryAction = com.example.ui.components.KavyaToastAction(
                                    label = undoLabel,
                                    onClick = {
                                        dismissedShayariIds = dismissedShayariIds - shayari.id
                                    }
                                )
                            )
                        }
                    ) {
                        ShayariCard(
                            shayari = shayari,
                            onLikeClick = { viewModel.toggleLike(shayari) },
                            onSaveClick = { viewModel.toggleSave(shayari) },
                            onDownloadClick = { viewModel.toggleDownload(shayari) },
                            onCardClick = { viewModel.openShayariDetail(shayari) },
                            onAuthorClick = { clickedShayari ->
                                viewModel.openAuthorProfile(clickedShayari.author, clickedShayari.penName)
                            },
                            onReciteClick = { lines, lang ->
                                audioReciter.speak(lines, lang)
                            },
                            onOpenCardStudio = { cardStudioShayari = it },
                            onOpenMushairaStudio = { mushairaStudioShayari = it },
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
                            entryAnimationKey = filterStaggerKey,
                            onDoubleTapLike = {
                                if (!shayari.isLiked) {
                                    viewModel.toggleLike(shayari)
                                }
                                viewModel.showToast(
                                    message = "❤️ Double-tap appreciated!",
                                    tone = com.example.ui.components.KavyaToastTone.SUCCESS
                                )
                            }
                        )
                    }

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
                Spacer(modifier = Modifier.height(76.dp))
            }
        }

        // Smooth Spring Scroll-to-Top Pill
        androidx.compose.animation.AnimatedVisibility(
            visible = showScrollToTop,
            enter = androidx.compose.animation.fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                androidx.compose.animation.slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) +
                androidx.compose.animation.scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            exit = androidx.compose.animation.fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                androidx.compose.animation.slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ) +
                androidx.compose.animation.scaleOut(
                    targetScale = 0.85f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            Surface(
                onClick = {
                    feedScope.launch { listState.animateScrollToItem(0) }
                },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, brandAccent.copy(alpha = 0.55f)),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = "↑ Back to Top",
                    style = MaterialTheme.typography.labelMedium,
                    color = brandAccent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

