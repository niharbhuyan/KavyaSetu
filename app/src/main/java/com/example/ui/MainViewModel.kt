package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ContentTranslationEntity
import com.example.data.local.PoetryDisplayPreferences
import com.example.data.model.ActivityType
import com.example.data.model.Anthology
import com.example.data.model.Emotion
import com.example.data.model.Language
import com.example.data.model.PoemCategory
import com.example.data.model.PoeticAnalysisResult
import com.example.data.model.PoeticRubricResult
import com.example.data.model.SearchScope
import com.example.data.model.SemanticSearchHistoryEntry
import com.example.data.model.SemanticSearchResponse
import com.example.data.model.Shayari
import com.example.data.model.UserActivityItem
import com.example.data.model.UserProfile
import com.example.data.model.VerifiedAuthorProfile
import com.example.data.model.AuthorDirectory
import com.example.data.model.FollowedPoetsManager
import com.example.data.model.VaultItemUploadStatus
import com.example.data.model.VaultSyncProgressState
import com.example.data.remote.GeminiClient
import com.example.data.repository.ShayariRepository
import com.example.firebase.MehfilRoom
import com.example.notification.DailyNotificationManager
import com.example.ui.components.ConnectivityDashboardState
import com.example.ui.components.KavyaToastAction
import com.example.ui.components.KavyaToastData
import com.example.ui.components.KavyaToastTone
import com.example.ui.components.NetworkTransportType
import com.example.ui.components.OfflineSyncTask
import com.example.ui.components.SyncTaskKind
import com.example.util.AppLocaleManager
import com.example.util.UiLocale
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class LocalizedCatalogSyncState(
    val localeCode: String = UiLocale.ENGLISH.code,
    val isFetching: Boolean = false,
    val nativeCount: Int = 0,
    val cachedTranslationCount: Int = 0,
    val remoteSyncedCount: Int = 0,
    val sourceLabel: String = "Room Local DB",
    val lastSyncedMillis: Long = 0L
)

class MainViewModel(
    private val repository: ShayariRepository,
    val currentUserId: String
) : ViewModel() {

    val selectedLanguage = MutableStateFlow(Language.ALL)
    val selectedEmotion = MutableStateFlow<Emotion?>(null)
    val selectedCategory = MutableStateFlow(PoemCategory.ALL)
    val searchQuery = MutableStateFlow("")
    val searchScope = MutableStateFlow(SearchScope.ALL)
    val selectedSearchPoet = MutableStateFlow<String?>(null)
    val selectedSearchLanguage = MutableStateFlow("all")

    // Distinct lists from local Room database for quick search suggestion chips
    val distinctPoets: StateFlow<List<String>> = repository.distinctPoets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = listOf(
                "Mirza Ghalib", "Faiz Ahmad Faiz", "Meer Taqi Meer", "Allama Iqbal",
                "Rahat Indori", "Jaun Elia", "Kabisurya Baladev Kartha", "Dushyant Kumar"
            )
        )

    val distinctLanguages: StateFlow<List<String>> = repository.distinctLanguages
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = listOf("urdu", "hindi", "odia", "english")
        )

    // Recent search history for fast 1-tap re-queries
    val recentSearches = MutableStateFlow<List<String>>(
        listOf("Ghalib", "Faiz", "इश्क़", "Urdu", "Odia", "Dard")
    )

    // Poetry Reading & Typography Preferences
    val poetryFontSizeSp = MutableStateFlow(20f)
    val poetryLineHeightMult = MutableStateFlow(1.6f)
    val poetryFontFamilyType = MutableStateFlow("serif")

    // Poetry Style Filter for AI Studio Composer
    val selectedPoetryStyle = MutableStateFlow(com.example.data.model.PoetryStyle.GHAZAL)

    // Reading Progress & Bookmark State
    val readingProgress: StateFlow<com.example.data.local.ReadingProgressState> =
        com.example.data.local.ReadingProgressManager.readingState

    // Daily Poetic Streak State
    val poeticStreakState: StateFlow<com.example.data.local.PoeticStreakState> =
        com.example.data.local.PoeticStreakManager.streakState
    val showDailyStreakDialog = MutableStateFlow(false)

    // Generated Poem History
    val generatedPoemHistory: StateFlow<List<com.example.data.model.GeneratedPoemItem>> =
        com.example.data.local.GeneratedPoemManager.history

    // Daily Push Notification Preference & Automated Morning Batch State
    val dailyPickNotificationEnabled = MutableStateFlow(true)
    val communityUpdatesEnabled = MutableStateFlow(true)
    val dailyRemindersEnabled = MutableStateFlow(true)
    val morningBatchState = com.example.sync.DailyTrendingBatchManager.batchState
    val autoAdaptContentToLocale = com.example.util.AppLocaleManager.autoAdaptContentToLocale

    val isSignedInWithGoogle: Boolean
        get() = currentUserId != LOCAL_GUEST_UID

    private val _userProfileState = MutableStateFlow(
        UserProfile(
            uid = currentUserId,
            displayName = if (currentUserId == LOCAL_GUEST_UID) "Guest Poet" else "Poet",
            penName = "Sukhanwar",
            bio = "Words carrying the weight of my heart.",
            authProvider = if (currentUserId == LOCAL_GUEST_UID) "local" else "google",
            isGuest = currentUserId == LOCAL_GUEST_UID,
            streakDays = 5
        )
    )
    val userProfile: StateFlow<UserProfile> = _userProfileState.asStateFlow()

    val userActivities: StateFlow<List<UserActivityItem>> = repository.userActivities
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val isAuthLoading = MutableStateFlow(false)
    val authError = MutableStateFlow<String?>(null)
    val authSuccessMessage = MutableStateFlow<String?>(null)

    // In-App Auto-Update & Version Manager State
    val appUpdateInfo = MutableStateFlow<com.example.update.AppUpdateInfo?>(null)
    val showUpdateDialog = MutableStateFlow(false)
    val isCheckingUpdate = MutableStateFlow(false)

    fun checkForAppUpdate(context: Context, force: Boolean = false) {
        viewModelScope.launch {
            isCheckingUpdate.value = true
            try {
                val info = com.example.update.AppUpdateManager.checkForUpdate(context, force)
                appUpdateInfo.value = info
                if (info.isUpdateAvailable || force) {
                    showUpdateDialog.value = true
                }
            } catch (e: Exception) {
                android.util.Log.e("MainViewModel", "Error checking for update: ${e.message}")
            } finally {
                isCheckingUpdate.value = false
            }
        }
    }

    fun dismissUpdateDialog() {
        showUpdateDialog.value = false
    }

    init {
        viewModelScope.launch {
            repository.getUserProfile(currentUserId).collect { p ->
                if (p != null) {
                    _userProfileState.value = p
                }
            }
        }
        if (isSignedInWithGoogle) {
            viewModelScope.launch {
                val result = repository.loadAuthenticatedUserProfile()
                result.onSuccess { profile ->
                    _userProfileState.value = profile
                }
            }
        }
    }

    val allShayaris: StateFlow<List<Shayari>> = repository.allShayaris
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val dailyPick: StateFlow<Shayari?> = repository.dailyPick
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val savedShayaris: StateFlow<List<Shayari>> = repository.savedShayaris
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Offline Access State
    val downloadedShayaris: StateFlow<List<Shayari>> = repository.downloadedShayaris
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val downloadedCount: StateFlow<Int> = repository.downloadedCount
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val isOfflineSimulated = MutableStateFlow(false)

    // Moderation System State
    val allModerationSubmissions: StateFlow<List<Shayari>> = repository.allModerationShayaris
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val pendingModerationSubmissions: StateFlow<List<Shayari>> = repository.pendingModerationShayaris
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val testScanInput = MutableStateFlow("")
    val testScanResult = MutableStateFlow<com.example.data.model.ModerationCheckResult?>(null)

    // Deep Link & Details View State
    val selectedDetailShayari = MutableStateFlow<Shayari?>(null)
    val fcmToken = MutableStateFlow<String?>(null)

    // Dedicated Verified Author Profile & Poet Directory Screen State
    val selectedAuthorProfile = MutableStateFlow<VerifiedAuthorProfile?>(null)
    val showVerifiedPoetsDirectory = MutableStateFlow(false)
    val followedAuthorIds: StateFlow<Set<String>> = FollowedPoetsManager.followedAuthorIds

    // --- Multi-Language Schema StateFlows (en / hi / or) ---
    val languageBucketCounts: StateFlow<Map<String, Int>> = repository.languageCatalogCounts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val cachedTranslationsMap: StateFlow<Map<String, List<ContentTranslationEntity>>> =
        repository.allCachedTranslations
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap()
            )

    val translatingCardKeys = MutableStateFlow<Set<String>>(emptySet())
    val activeCardLanguageOverride = MutableStateFlow<Map<String, String>>(emptyMap())

    private val _localizedCatalogState = MutableStateFlow(
        LocalizedCatalogSyncState(localeCode = AppLocaleManager.currentLocale.value.code)
    )
    val localizedCatalogState: StateFlow<LocalizedCatalogSyncState> = _localizedCatalogState.asStateFlow()
    private var catalogFetchJob: Job? = null
    private var lastSyncedCatalogKey: String? = null

    @Suppress("UNCHECKED_CAST")
    val displayedShayaris: StateFlow<List<Shayari>> = combine(
        repository.allShayaris,
        downloadedShayaris,
        isOfflineSimulated,
        selectedLanguage,
        selectedEmotion,
        selectedCategory,
        searchQuery,
        searchScope,
        selectedSearchPoet,
        selectedSearchLanguage,
        AppLocaleManager.currentLocale,
        AppLocaleManager.autoAdaptContentToLocale
    ) { args: Array<Any?> ->
        val all = args[0] as List<Shayari>
        val downloaded = args[1] as List<Shayari>
        val simulatedOffline = args[2] as Boolean
        val lang = args[3] as Language
        val emotion = args[4] as Emotion?
        val category = args[5] as PoemCategory
        val query = (args[6] as String).trim()
        val scope = args[7] as SearchScope
        val poetFilter = args[8] as String?
        val langFilter = args[9] as String
        val activeLocale = args[10] as UiLocale
        val autoAdapt = args[11] as Boolean

        val sourceList = if (simulatedOffline) downloaded else all
        val filtered = sourceList.filter { shayari ->
            // Global language filter
            val matchesLang = when (lang) {
                Language.ALL -> true
                else -> shayari.language.equals(lang.code, ignoreCase = true)
            }
            // Canonical Category filter (Love, Nature, Sorrow, Inspiration, Mystic, etc.)
            val matchesCategory = when (category) {
                PoemCategory.ALL -> true
                else -> shayari.category.equals(category.id, ignoreCase = true) ||
                        PoemCategory.fromId(shayari.category) == category ||
                        shayari.tags.contains(category.id, ignoreCase = true)
            }
            // Direct language filter from search bar chips (Urdu, Hindi, Odia, English)
            val matchesSearchLang = when {
                langFilter == "all" -> true
                else -> shayari.language.equals(langFilter, ignoreCase = true) ||
                        (langFilter.equals("urdu", ignoreCase = true) && shayari.author.contains("Ghalib", ignoreCase = true))
            }
            // Poet chip filter
            val matchesPoetFilter = poetFilter.isNullOrBlank() ||
                    shayari.author.contains(poetFilter, ignoreCase = true) ||
                    shayari.penName.contains(poetFilter, ignoreCase = true)

            // Mood emotion filter
            val emotionObj = Emotion.fromCode(shayari.emotion)
            val matchesEmotion = emotion == null ||
                    shayari.emotion.equals(emotion.code, ignoreCase = true) ||
                    shayari.emotion.equals(emotion.englishLabel, ignoreCase = true) ||
                    emotionObj == emotion

            // Multi-mode Query matching based on SearchScope
            val matchesQuery = if (query.isBlank()) {
                true
            } else {
                when (scope) {
                    SearchScope.POET -> {
                        shayari.author.contains(query, ignoreCase = true) ||
                        shayari.penName.contains(query, ignoreCase = true)
                    }
                    SearchScope.TITLE_VERSE -> {
                        shayari.lines.contains(query, ignoreCase = true) ||
                        shayari.translationEnglish.contains(query, ignoreCase = true) ||
                        shayari.translationHindi.contains(query, ignoreCase = true) ||
                        shayari.translationOdia.contains(query, ignoreCase = true)
                    }
                    SearchScope.LANGUAGE -> {
                        shayari.language.contains(query, ignoreCase = true) ||
                        (query.equals("urdu", ignoreCase = true) && (shayari.language.equals("urdu", ignoreCase = true) || shayari.author.contains("Ghalib", ignoreCase = true)))
                    }
                    SearchScope.ALL -> {
                        shayari.lines.contains(query, ignoreCase = true) ||
                        shayari.author.contains(query, ignoreCase = true) ||
                        shayari.penName.contains(query, ignoreCase = true) ||
                        shayari.language.contains(query, ignoreCase = true) ||
                        shayari.category.contains(query, ignoreCase = true) ||
                        shayari.tags.contains(query, ignoreCase = true) ||
                        shayari.translationEnglish.contains(query, ignoreCase = true) ||
                        shayari.translationHindi.contains(query, ignoreCase = true) ||
                        shayari.translationOdia.contains(query, ignoreCase = true) ||
                        shayari.emotion.contains(query, ignoreCase = true) ||
                        emotionObj.englishLabel.contains(query, ignoreCase = true) ||
                        emotionObj.hindiLabel.contains(query, ignoreCase = true) ||
                        emotionObj.odiaLabel.contains(query, ignoreCase = true)
                    }
                }
            }

            matchesLang && matchesCategory && matchesSearchLang && matchesPoetFilter && matchesEmotion && matchesQuery
        }

        // When browsing all languages with adaptive localization enabled, prioritize verses written
        // in or natively localized for the active UI language so language switches feel immediate.
        if (lang == Language.ALL && langFilter == "all" && query.isBlank() && autoAdapt) {
            filtered.sortedByDescending { item ->
                val nativeMatch = item.language.equals(activeLocale.contentLanguage.code, ignoreCase = true)
                val hasLocalizedTranslation = when (activeLocale) {
                    UiLocale.ENGLISH -> item.translationEnglish.isNotBlank()
                    UiLocale.HINDI -> item.translationHindi.isNotBlank()
                    UiLocale.ODIA -> item.translationOdia.isNotBlank()
                }
                when {
                    nativeMatch -> 2
                    hasLocalizedTranslation -> 1
                    else -> 0
                }
            }
        } else {
            filtered
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // AI Studio State
    val isComposing = MutableStateFlow(false)
    val composedResult = MutableStateFlow<String?>(null)
    val compositionError = MutableStateFlow<String?>(null)

    val isAnalyzingWithHighThinking = MutableStateFlow(false)
    val highThinkingAnalysis = MutableStateFlow<PoeticAnalysisResult?>(null)
    val analysisError = MutableStateFlow<String?>(null)

    val isSearchingRhymes = MutableStateFlow(false)
    val rhymingSuggestions = MutableStateFlow<List<String>>(emptyList())

    // Sort, Score & Decide (Gemini AI Rubric Evaluator + SQLite/Firestore Persistence)
    val isScoringRubric = MutableStateFlow(false)
    val rubricResult = MutableStateFlow<PoeticRubricResult?>(null)
    val rubricError = MutableStateFlow<String?>(null)
    val recentEvaluations: StateFlow<List<PoeticRubricResult>> = repository.recentEvaluations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    val averageEvaluationScore: StateFlow<Float?> = repository.averageEvaluationScore
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // Smart Search & Match (Gemini AI Semantic Ranking + SQLite/Firestore History)
    val isSemanticSearching = MutableStateFlow(false)
    val semanticSearchResponse = MutableStateFlow<SemanticSearchResponse?>(null)
    val semanticSearchError = MutableStateFlow<String?>(null)
    val recentSemanticSearches: StateFlow<List<SemanticSearchHistoryEntry>> = repository.recentSemanticSearches
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.initializeSeedDataIfNeeded()
            refreshLocalizedCatalogFromDb(
                locale = AppLocaleManager.currentLocale.value,
                category = selectedCategory.value.id,
                force = true
            )
        }
        // Reactively sync localized content whenever the user switches UI language from any screen
        viewModelScope.launch {
            AppLocaleManager.currentLocale
                .drop(1)
                .distinctUntilChanged()
                .collect { locale ->
                    // Clear per-card overrides so every verse card immediately reflects the new language
                    activeCardLanguageOverride.value = emptyMap()
                    refreshLocalizedCatalogFromDb(
                        locale = locale,
                        category = selectedCategory.value.id,
                        force = false
                    )
                }
        }
    }

    fun refreshLocalizedCatalogFromDb(
        locale: UiLocale = AppLocaleManager.currentLocale.value,
        category: String = selectedCategory.value.id,
        force: Boolean = false
    ) {
        val syncKey = "${locale.code}:${category.lowercase()}"
        if (!force && lastSyncedCatalogKey == syncKey && catalogFetchJob?.isActive == true) {
            return
        }
        lastSyncedCatalogKey = syncKey
        catalogFetchJob?.cancel()
        catalogFetchJob = viewModelScope.launch {
            _localizedCatalogState.value = _localizedCatalogState.value.copy(
                localeCode = locale.code,
                isFetching = true
            )
            val result = runCatching {
                repository.fetchLocalizedShayariCatalog(locale = locale, category = category)
            }.getOrNull()

            val seedTargets = (morningBatchShayaris.value + displayedShayaris.value.take(10))
                .distinctBy { it.id }
            if (seedTargets.isNotEmpty()) {
                runCatching { repository.seedMultiLanguageTranslationsTable(seedTargets) }
            }

            if (result != null) {
                _localizedCatalogState.value = LocalizedCatalogSyncState(
                    localeCode = result.localeCode,
                    isFetching = false,
                    nativeCount = result.nativeShayaris.size,
                    cachedTranslationCount = result.translatedCount,
                    remoteSyncedCount = result.remoteSyncedCount,
                    sourceLabel = result.sourceLabel,
                    lastSyncedMillis = result.fetchedAtMillis
                )
            } else {
                _localizedCatalogState.value = _localizedCatalogState.value.copy(
                    localeCode = locale.code,
                    isFetching = false
                )
            }
        }
    }

    fun onLanguageSelected(lang: Language) {
        selectedLanguage.value = lang
        val targetLocale = when (lang) {
            Language.HINDI -> UiLocale.HINDI
            Language.ODIA -> UiLocale.ODIA
            Language.ENGLISH -> UiLocale.ENGLISH
            else -> AppLocaleManager.currentLocale.value
        }
        refreshLocalizedCatalogFromDb(
            locale = targetLocale,
            category = selectedCategory.value.id,
            force = true
        )
    }

    /**
     * Resolves or fetches a localized translation (`"en"`, `"hi"`, `"or"`) for [shayari]
     * from Room's `content_translations` table, invoking Gemini AI on-demand if uncached.
     */
    fun requestOnDemandTranslation(shayari: Shayari, targetLangCode: String, context: Context? = null) {
        val code = when (targetLangCode.trim().lowercase()) {
            "hi", "hindi" -> "hi"
            "or", "odia" -> "or"
            "orig", "original" -> {
                activeCardLanguageOverride.value = activeCardLanguageOverride.value - shayari.id
                return
            }
            else -> "en"
        }
        val currentOverride = activeCardLanguageOverride.value[shayari.id]
        if (currentOverride == code) {
            // Toggle back to original script on second tap
            activeCardLanguageOverride.value = activeCardLanguageOverride.value - shayari.id
            return
        }
        activeCardLanguageOverride.value = activeCardLanguageOverride.value + (shayari.id to code)
        val key = "${shayari.id}_$code"
        if (translatingCardKeys.value.contains(key)) return

        viewModelScope.launch {
            translatingCardKeys.value = translatingCardKeys.value + key
            try {
                val res = repository.resolveOrFetchTranslation(shayari, code)
                res.onFailure { err ->
                    showToast(
                        message = "Using local script",
                        subtitle = err.localizedMessage ?: "Translation unavailable offline",
                        tone = KavyaToastTone.WARNING,
                        primaryAction = KavyaToastAction("Retry") {
                            requestOnDemandTranslation(shayari, targetLangCode, context)
                        }
                    )
                }
            } finally {
                translatingCardKeys.value = translatingCardKeys.value - key
            }
        }
    }

    fun onEmotionSelected(emotion: Emotion?) {
        selectedEmotion.value = emotion
    }

    fun clearEmotionFilter() {
        selectedEmotion.value = null
    }

    fun clearAllFilters() {
        selectedEmotion.value = null
        selectedLanguage.value = Language.ALL
        selectedCategory.value = PoemCategory.ALL
        searchQuery.value = ""
        selectedSearchPoet.value = null
        selectedSearchLanguage.value = "all"
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onSearchScopeSelected(scope: SearchScope) {
        searchScope.value = scope
    }

    fun onSearchPoetSelected(poet: String?) {
        selectedSearchPoet.value = if (selectedSearchPoet.value == poet) null else poet
    }

    fun onSearchLanguageSelected(lang: String) {
        selectedSearchLanguage.value = lang
    }

    fun clearAllSearchFilters() {
        searchQuery.value = ""
        selectedSearchPoet.value = null
        selectedSearchLanguage.value = "all"
        selectedEmotion.value = null
        selectedLanguage.value = Language.ALL
        selectedCategory.value = PoemCategory.ALL
    }

    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            val list = recentSearches.value.toMutableList()
            list.remove(trimmed)
            list.add(0, trimmed)
            recentSearches.value = list.take(10)
        }
    }

    fun removeRecentSearch(query: String) {
        recentSearches.value = recentSearches.value.filter { it != query }
    }

    fun clearRecentSearches() {
        recentSearches.value = emptyList()
    }

    fun toggleLike(shayari: Shayari) {
        viewModelScope.launch {
            val willBeLiked = !shayari.isLiked
            repository.toggleLike(shayari)
            if (!connectivityState.value.isEffectivelyOnline) {
                enqueueOfflineSyncTask(
                    targetId = shayari.id,
                    label = "${if (willBeLiked) "Liked" else "Unliked"} • ${shayari.poet}",
                    kind = SyncTaskKind.LIKE
                )
                showToast(
                    message = if (willBeLiked) "Like queued for sync" else "Unlike queued for sync",
                    subtitle = "Saved locally while offline",
                    tone = KavyaToastTone.WARNING,
                    primaryAction = KavyaToastAction("Undo") {
                        viewModelScope.launch { repository.toggleLike(shayari.copy(isLiked = willBeLiked)) }
                    }
                )
            }
        }
    }

    fun toggleSave(shayari: Shayari) {
        viewModelScope.launch {
            val willBeSaved = !shayari.isSaved
            repository.toggleSave(shayari)
            if (!connectivityState.value.isEffectivelyOnline) {
                enqueueOfflineSyncTask(
                    targetId = shayari.id,
                    label = "${if (willBeSaved) "Bookmarked" else "Unbookmarked"} • ${shayari.poet}",
                    kind = SyncTaskKind.BOOKMARK
                )
            }
            showToast(
                message = if (willBeSaved) "Saved to Bookmarks" else "Removed from Bookmarks",
                subtitle = if (!connectivityState.value.isEffectivelyOnline) "Queued for cloud sync when online" else shayari.poet,
                tone = if (willBeSaved) KavyaToastTone.SUCCESS else KavyaToastTone.INFO,
                primaryAction = KavyaToastAction("Undo") {
                    viewModelScope.launch { repository.toggleSave(shayari.copy(isSaved = willBeSaved)) }
                }
            )
        }
    }

    fun refreshDailyTrending() {
        viewModelScope.launch {
            repository.checkAndUpdateDailyTrending(forceRefresh = true)
        }
    }

    fun refreshDailyPickWithWidget(context: Context) {
        viewModelScope.launch {
            repository.checkAndUpdateDailyTrending(forceRefresh = true)
            com.example.widget.ShayariDailyWidgetProvider.updateAllWidgets(context)
        }
    }

    fun cycleFeaturedDailyShayari(context: Context, delta: Int) {
        viewModelScope.launch {
            com.example.widget.ShayariDailyWidgetProvider.stepFeaturedShayariOffset(context, delta)
            val newOffset = com.example.widget.ShayariDailyWidgetProvider.getActiveWidgetOffset(context)
            com.example.data.repository.ShayariOfTheDayManager.resolveDailyPick(
                context = context,
                database = com.example.data.local.AppDatabase.getDatabase(context),
                offset = newOffset
            )
        }
    }

    val isVaultSyncing = MutableStateFlow(false)
    val vaultSyncProgressState = MutableStateFlow(VaultSyncProgressState())

    // Spring-physics bottom-center toast controller state
    private val _toastState = MutableStateFlow<KavyaToastData?>(null)
    val toastState: StateFlow<KavyaToastData?> = _toastState.asStateFlow()

    fun showToast(
        message: String,
        subtitle: String? = null,
        tone: KavyaToastTone = KavyaToastTone.INFO,
        primaryAction: KavyaToastAction? = null,
        secondaryAction: KavyaToastAction? = null,
        durationMillis: Long = 4200L
    ) {
        _toastState.value = KavyaToastData(
            message = message,
            subtitle = subtitle,
            tone = tone,
            primaryAction = primaryAction,
            secondaryAction = secondaryAction,
            durationMillis = durationMillis
        )
    }

    fun dismissToast() {
        _toastState.value = null
    }

    // Real-time connectivity & offline sync queue state
    private val _connectivityState = MutableStateFlow(ConnectivityDashboardState())
    val connectivityState: StateFlow<ConnectivityDashboardState> = _connectivityState.asStateFlow()

    private var connectivityManagerRef: ConnectivityManager? = null
    private var networkCallbackRef: ConnectivityManager.NetworkCallback? = null

    private fun enqueueOfflineSyncTask(targetId: String, label: String, kind: SyncTaskKind) {
        val current = _connectivityState.value
        val deduped = current.pendingQueue.filterNot { it.targetId == targetId && it.kind == kind }
        val newTask = OfflineSyncTask(
            targetId = targetId,
            label = label,
            kind = kind
        )
        _connectivityState.value = current.copy(
            pendingQueue = listOf(newTask) + deduped
        )
    }

    fun removeOfflineSyncTask(taskId: String) {
        val current = _connectivityState.value
        val removed = current.pendingQueue.find { it.id == taskId }
        _connectivityState.value = current.copy(
            pendingQueue = current.pendingQueue.filterNot { it.id == taskId }
        )
        if (removed != null) {
            showToast(
                message = "Removed from sync queue",
                subtitle = removed.label,
                tone = KavyaToastTone.INFO,
                primaryAction = KavyaToastAction("Restore") {
                    _connectivityState.value = _connectivityState.value.copy(
                        pendingQueue = listOf(removed) + _connectivityState.value.pendingQueue
                    )
                }
            )
        }
    }

    fun clearOfflineSyncQueue() {
        val previous = _connectivityState.value.pendingQueue
        if (previous.isEmpty()) return
        _connectivityState.value = _connectivityState.value.copy(pendingQueue = emptyList())
        showToast(
            message = "Offline sync queue cleared",
            subtitle = "${previous.size} pending item${if (previous.size == 1) "" else "s"} removed",
            tone = KavyaToastTone.INFO,
            primaryAction = KavyaToastAction("Undo") {
                _connectivityState.value = _connectivityState.value.copy(pendingQueue = previous)
            }
        )
    }

    fun syncOfflineVault(
        context: Context,
        isConnectivityRegained: Boolean = false,
        onNavigateToProfile: (() -> Unit)? = null,
        onNavigateToVault: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val currentConnectivity = _connectivityState.value
            if (!currentConnectivity.isEffectivelyOnline) {
                showToast(
                    message = "Device is offline",
                    subtitle = "Changes stay queued and sync automatically when online",
                    tone = KavyaToastTone.WARNING,
                    primaryAction = if (currentConnectivity.isOfflineSimulated) {
                        KavyaToastAction("Go Online") { toggleOfflineSimulation(context) }
                    } else null
                )
                return@launch
            }
            if (isVaultSyncing.value) return@launch

            val queuedItems = currentConnectivity.pendingQueue

            if (!isSignedInWithGoogle) {
                if (queuedItems.isNotEmpty()) {
                    // Persist local Room state cleanly and clear local-only queue with guidance
                    _connectivityState.value = _connectivityState.value.copy(
                        isSyncing = true,
                        syncProgress = 0.5f,
                        syncStatusText = "Verifying ${queuedItems.size} queued item${if (queuedItems.size == 1) "" else "s"} locally..."
                    )
                    kotlinx.coroutines.delay(450)
                    _connectivityState.value = _connectivityState.value.copy(
                        isSyncing = false,
                        syncProgress = 1f,
                        syncStatusText = null,
                        pendingQueue = emptyList(),
                        lastSyncedAtMillis = System.currentTimeMillis()
                    )
                }
                if (!isConnectivityRegained) {
                    showToast(
                        message = "Saved locally in Offline Vault",
                        subtitle = "Sign in with Google in Profile to enable Cloud Sync",
                        tone = KavyaToastTone.INFO,
                        primaryAction = onNavigateToProfile?.let { KavyaToastAction("Sign In", it) },
                        secondaryAction = onNavigateToVault?.let { KavyaToastAction("Vault", it) },
                        durationMillis = 5000L
                    )
                }
                return@launch
            }

            isVaultSyncing.value = true
            _connectivityState.value = _connectivityState.value.copy(
                isSyncing = true,
                syncProgress = 0.12f,
                syncStatusText = if (queuedItems.isNotEmpty()) {
                    "Syncing ${queuedItems.size} queued item${if (queuedItems.size == 1) "" else "s"}..."
                } else {
                    "Synchronizing Offline Vault..."
                }
            )
            try {
                val result = repository.syncOfflineVaultWithLiveProgress(isConnectivityRegained) { state ->
                    vaultSyncProgressState.value = state
                    _connectivityState.value = _connectivityState.value.copy(
                        isSyncing = state.isSyncing,
                        syncProgress = state.overallProgress.coerceIn(0.1f, 1f),
                        syncStatusText = if (state.totalItems > 0) {
                            "Syncing ${state.currentItemIndex}/${state.totalItems}: ${state.currentItemTitle}"
                        } else {
                            "Synchronizing Offline Vault..."
                        }
                    )
                }
                result.onSuccess { count ->
                    val syncedTotal = count + queuedItems.size
                    _connectivityState.value = _connectivityState.value.copy(
                        isSyncing = false,
                        syncProgress = 1f,
                        syncStatusText = null,
                        pendingQueue = emptyList(),
                        lastSyncedAtMillis = System.currentTimeMillis()
                    )
                    showToast(
                        message = "Cloud Sync Complete",
                        subtitle = "$syncedTotal item${if (syncedTotal == 1) "" else "s"} verified with cloud",
                        tone = KavyaToastTone.SUCCESS,
                        primaryAction = onNavigateToVault?.let { KavyaToastAction("Open Vault", it) },
                        durationMillis = 4500L
                    )
                    kotlinx.coroutines.delay(8000)
                    if (!isVaultSyncing.value) {
                        vaultSyncProgressState.value = VaultSyncProgressState()
                    }
                }.onFailure { err ->
                    _connectivityState.value = _connectivityState.value.copy(
                        isSyncing = false,
                        syncProgress = 0f,
                        syncStatusText = null
                    )
                    showToast(
                        message = "Cloud sync failed",
                        subtitle = err.message ?: "Network error — items remain queued",
                        tone = KavyaToastTone.ERROR,
                        primaryAction = KavyaToastAction("Retry") {
                            syncOfflineVault(context, isConnectivityRegained = false, onNavigateToProfile, onNavigateToVault)
                        },
                        durationMillis = 5200L
                    )
                    vaultSyncProgressState.value = vaultSyncProgressState.value.copy(
                        isSyncing = false,
                        errorMessage = err.message
                    )
                }
            } catch (e: Exception) {
                _connectivityState.value = _connectivityState.value.copy(
                    isSyncing = false,
                    syncProgress = 0f,
                    syncStatusText = null
                )
                showToast(
                    message = "Cloud sync interrupted",
                    subtitle = e.message ?: "Please try again",
                    tone = KavyaToastTone.ERROR,
                    primaryAction = KavyaToastAction("Retry") {
                        syncOfflineVault(context, isConnectivityRegained = false, onNavigateToProfile, onNavigateToVault)
                    }
                )
            } finally {
                isVaultSyncing.value = false
            }
        }
    }

    fun dismissVaultSyncProgress() {
        vaultSyncProgressState.value = VaultSyncProgressState()
    }

    private var isNetworkMonitoringInitialized = false

    private fun resolveTransportType(capabilities: NetworkCapabilities?): NetworkTransportType {
        if (capabilities == null) return NetworkTransportType.OFFLINE
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return NetworkTransportType.OFFLINE
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransportType.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransportType.CELLULAR
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransportType.ETHERNET
            else -> NetworkTransportType.WIFI
        }
    }

    fun initNetworkConnectivityMonitoring(context: Context) {
        if (isNetworkMonitoringInitialized) return
        isNetworkMonitoringInitialized = true
        try {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            connectivityManagerRef = cm

            // Read immediate current network state so dashboard banner is accurate on launch
            val activeCaps = cm.getNetworkCapabilities(cm.activeNetwork)
            val initialTransport = resolveTransportType(activeCaps)
            val initialOnline = initialTransport != NetworkTransportType.OFFLINE
            _connectivityState.value = _connectivityState.value.copy(
                isSystemOnline = initialOnline,
                transportType = initialTransport
            )

            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()

            val callback = object : ConnectivityManager.NetworkCallback() {
                private var wasDisconnected = !initialOnline

                override fun onLost(network: Network) {
                    val remainingCaps = runCatching { cm.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()
                    val transport = resolveTransportType(remainingCaps)
                    if (transport == NetworkTransportType.OFFLINE) {
                        wasDisconnected = true
                        _connectivityState.value = _connectivityState.value.copy(
                            isSystemOnline = false,
                            transportType = NetworkTransportType.OFFLINE,
                            justReconnected = false
                        )
                        showToast(
                            message = "Connection lost",
                            subtitle = "Switched to Offline Mode — actions will queue automatically",
                            tone = KavyaToastTone.WARNING,
                            durationMillis = 4800L
                        )
                    }
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    val transport = resolveTransportType(networkCapabilities)
                    val online = transport != NetworkTransportType.OFFLINE
                    _connectivityState.value = _connectivityState.value.copy(
                        isSystemOnline = online,
                        transportType = transport
                    )
                }

                override fun onAvailable(network: Network) {
                    val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull()
                    val transport = resolveTransportType(caps).let {
                        if (it == NetworkTransportType.OFFLINE) NetworkTransportType.WIFI else it
                    }
                    _connectivityState.value = _connectivityState.value.copy(
                        isSystemOnline = true,
                        transportType = transport
                    )
                    if (wasDisconnected) {
                        wasDisconnected = false
                        _connectivityState.value = _connectivityState.value.copy(justReconnected = true)
                        showToast(
                            message = "Back online (${transport.label})",
                            subtitle = if (_connectivityState.value.queuedCount > 0) {
                                "Syncing ${_connectivityState.value.queuedCount} queued item(s)..."
                            } else {
                                "Live cloud sync restored"
                            },
                            tone = KavyaToastTone.SYNC,
                            durationMillis = 4000L
                        )
                        syncOfflineVault(context, isConnectivityRegained = true)
                        viewModelScope.launch {
                            kotlinx.coroutines.delay(4500)
                            _connectivityState.value = _connectivityState.value.copy(justReconnected = false)
                        }
                    }
                }
            }
            networkCallbackRef = callback
            cm.registerNetworkCallback(request, callback)
        } catch (e: Exception) {
            android.util.Log.w("MainViewModel", "Network callback registration note: ${e.message}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching {
            val cb = networkCallbackRef
            if (cb != null) {
                connectivityManagerRef?.unregisterNetworkCallback(cb)
            }
        }
        networkCallbackRef = null
        connectivityManagerRef = null
    }

    fun triggerHourlySyncNow(context: Context) {
        viewModelScope.launch {
            com.example.sync.HourlySyncManager.performSync(context)
        }
    }

    fun pinHomescreenWidget(context: Context, onResult: (Boolean) -> Unit) {
        com.example.widget.ShayariDailyWidgetProvider.pinWidgetToHomeScreen(context, onResult)
    }

    // Offline Management
    fun toggleDownload(shayari: Shayari) {
        viewModelScope.launch {
            val willDownload = !shayari.isDownloaded
            repository.toggleDownload(shayari)
            if (!connectivityState.value.isEffectivelyOnline) {
                enqueueOfflineSyncTask(
                    targetId = shayari.id,
                    label = "${if (willDownload) "Cached to Vault" else "Removed from Vault"} • ${shayari.poet}",
                    kind = SyncTaskKind.DOWNLOAD
                )
            }
            showToast(
                message = if (willDownload) "Saved to Offline Vault" else "Removed from Offline Vault",
                subtitle = if (willDownload) "Available anytime without internet" else shayari.poet,
                tone = if (willDownload) KavyaToastTone.SUCCESS else KavyaToastTone.INFO,
                primaryAction = KavyaToastAction("Undo") {
                    viewModelScope.launch { repository.toggleDownload(shayari.copy(isDownloaded = willDownload)) }
                }
            )
        }
    }

    fun downloadAllFavorites() {
        viewModelScope.launch {
            val favs = savedShayaris.value.map { it.id }
            repository.downloadAllFavorites(favs)
            showToast(
                message = "Favorites downloaded offline",
                subtitle = "${favs.size} saved verse${if (favs.size == 1) "" else "s"} cached to device",
                tone = KavyaToastTone.SUCCESS
            )
        }
    }

    fun downloadCuratedPack(packType: String) {
        viewModelScope.launch {
            repository.downloadCuratedPack(packType)
            showToast(
                message = "Curated pack ready offline",
                subtitle = "$packType verses cached in your vault",
                tone = KavyaToastTone.SUCCESS
            )
        }
    }

    fun clearDownloadedStorage() {
        viewModelScope.launch {
            repository.clearDownloadedStorage()
            showToast(
                message = "Offline vault storage cleared",
                tone = KavyaToastTone.INFO
            )
        }
    }

    fun toggleOfflineSimulation(context: Context? = null) {
        val willRegainConnectivity = isOfflineSimulated.value
        isOfflineSimulated.value = !isOfflineSimulated.value
        _connectivityState.value = _connectivityState.value.copy(
            isOfflineSimulated = isOfflineSimulated.value,
            justReconnected = willRegainConnectivity && _connectivityState.value.isSystemOnline
        )
        if (willRegainConnectivity) {
            showToast(
                message = "Online Mode Restored",
                subtitle = if (_connectivityState.value.queuedCount > 0) {
                    "Syncing ${_connectivityState.value.queuedCount} queued change(s)..."
                } else {
                    "Connected to cloud catalog"
                },
                tone = KavyaToastTone.SYNC
            )
            if (context != null) {
                syncOfflineVault(context, isConnectivityRegained = true)
            }
            viewModelScope.launch {
                kotlinx.coroutines.delay(4500)
                _connectivityState.value = _connectivityState.value.copy(justReconnected = false)
            }
        } else {
            showToast(
                message = "Offline Mode Simulated",
                subtitle = "Actions now queue in the dashboard sync indicator",
                tone = KavyaToastTone.WARNING,
                primaryAction = KavyaToastAction("Go Online") { toggleOfflineSimulation(context) }
            )
        }
    }

    // Moderation Management
    fun approveSubmission(id: String) {
        viewModelScope.launch {
            repository.approveSubmission(id)
        }
    }

    fun rejectSubmission(id: String, reason: String) {
        viewModelScope.launch {
            repository.rejectSubmission(id, reason)
        }
    }

    fun flagSubmission(id: String, reason: String) {
        viewModelScope.launch {
            repository.flagSubmission(id, reason)
        }
    }

    fun runModerationScan(text: String) {
        testScanInput.value = text
        if (text.isBlank()) {
            testScanResult.value = null
        } else {
            testScanResult.value = com.example.moderation.ContentModerator.analyze(text)
        }
    }

    fun clearModerationScan() {
        testScanInput.value = ""
        testScanResult.value = null
    }

    fun openShayariDetail(shayari: Shayari) {
        selectedDetailShayari.value = shayari
    }

    fun openShayariDetailById(id: String) {
        viewModelScope.launch {
            val all = repository.allShayaris.first()
            val match = all.find { it.id == id }
                ?: (if (id == "daily_pick") dailyPick.value else null)
                ?: dailyPick.value
                ?: all.firstOrNull()
            selectedDetailShayari.value = match
        }
    }

    fun closeShayariDetail() {
        selectedDetailShayari.value = null
    }

    fun initFcm(context: Context) {
        com.example.sync.DailyTrendingBatchManager.initialize(context)
        dailyPickNotificationEnabled.value = com.example.sync.DailyTrendingBatchManager.batchState.value.fcmDailyPushEnabled
        communityUpdatesEnabled.value = com.example.notification.ShayariFirebaseMessagingService.isCommunityUpdatesEnabled(context)
        dailyRemindersEnabled.value = com.example.notification.ShayariFirebaseMessagingService.isDailyRemindersEnabled(context)
        com.example.notification.ShayariFirebaseMessagingService.initialize(context) { token ->
            fcmToken.value = token
        }
        val cached = com.example.notification.ShayariFirebaseMessagingService.getSavedToken(context)
        if (!cached.isNullOrBlank()) {
            fcmToken.value = cached
        }
    }

    val morningBatchShayaris: StateFlow<List<Shayari>> = combine(
        com.example.sync.DailyTrendingBatchManager.batchState,
        allShayaris
    ) { state, all ->
        val byId = all.associateBy { it.id }
        val ordered = state.batchShayariIds.mapNotNull { byId[it] }
        if (ordered.isNotEmpty()) {
            ordered
        } else {
            all.sortedByDescending { (if (it.isTrending) 100 else 0) + it.likesCount }.take(5)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topTrendingShayari: StateFlow<Shayari?> = combine(
        morningBatchShayaris,
        dailyPick
    ) { batch, daily ->
        batch.firstOrNull() ?: daily
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun refreshMorningTrendingBatchNow(context: Context, sendPushNotification: Boolean = false) {
        viewModelScope.launch {
            val batch = com.example.sync.DailyTrendingBatchManager.refreshMorningTrendingBatch(
                context = context,
                triggerPushNotification = sendPushNotification,
                forceRefresh = true,
                bypassDailyNotificationDedupe = sendPushNotification
            )
            if (batch.isNotEmpty()) {
                val activeLocale = com.example.util.AppLocaleManager.currentLocale.value
                showToast(
                    message = if (sendPushNotification) {
                        "Morning batch (${batch.size}) delivered & FCM pushed!"
                    } else {
                        "Morning Trending Batch refreshed (${batch.size} verses)"
                    },
                    subtitle = "Top Trending #1: ${batch.first().author} • ${activeLocale.nativeLabel}",
                    tone = com.example.ui.components.KavyaToastTone.SUCCESS
                )
            }
        }
    }

    fun setMorningDeliveryTime(context: Context, hour: Int, minute: Int) {
        com.example.sync.DailyTrendingBatchManager.setDeliveryTime(context, hour, minute)
    }

    fun setAutoMorningUpdateEnabled(context: Context, enabled: Boolean) {
        com.example.sync.DailyTrendingBatchManager.setAutoMorningUpdateEnabled(context, enabled)
    }

    fun setAppUiLocale(context: Context, locale: com.example.util.UiLocale) {
        val wasSameLocale = com.example.util.AppLocaleManager.currentLocale.value == locale
        com.example.util.AppLocaleManager.setUiLocale(context, locale)
        activeCardLanguageOverride.value = emptyMap()
        // Persist user's preferred language in UserProfile (Room + Firestore) and refresh localized catalog
        viewModelScope.launch {
            val updatedProfile = _userProfileState.value.copy(preferredLanguage = locale.code)
            _userProfileState.value = updatedProfile
            runCatching { repository.saveUserProfile(updatedProfile) }

            com.example.sync.DailyTrendingBatchManager.prioritizeBatchForLocale(context, locale)
            if (wasSameLocale) {
                refreshLocalizedCatalogFromDb(
                    locale = locale,
                    category = selectedCategory.value.id,
                    force = true
                )
            }
        }
    }

    fun setAutoAdaptContentToLocale(context: Context, enabled: Boolean) {
        com.example.util.AppLocaleManager.setAutoAdaptContentToLocale(context, enabled)
    }

    fun triggerTestNotification(context: Context) {
        viewModelScope.launch {
            val top = topTrendingShayari.value ?: dailyPick.value ?: displayedShayaris.value.firstOrNull()
            val activeLocale = com.example.util.AppLocaleManager.currentLocale.value
            val title = "🌅 " + com.example.util.AppLocaleManager.getString(
                context,
                com.example.R.string.notif_morning_trending_title,
                activeLocale
            )
            val body = if (top != null) {
                val db = com.example.data.local.AppDatabase.getDatabase(context)
                val adapted = com.example.sync.DailyTrendingBatchManager.resolveLocalizedLinesForShayari(
                    db.shayariDao(),
                    top,
                    activeLocale
                )
                "$adapted\n— ${top.author}"
            } else {
                "\"हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले...\"\nDiscover today's trending verses in Hindi, Odia & English."
            }
            DailyNotificationManager.showNotification(context, title, body, top?.id)
        }
    }

    fun triggerTestFcmPush(context: Context) {
        val current = topTrendingShayari.value ?: dailyPick.value ?: displayedShayaris.value.firstOrNull()
        com.example.notification.ShayariFirebaseMessagingService.simulateDailyMorningFcmPush(context, current)
    }

    fun toggleCommunityUpdates(context: Context, enabled: Boolean) {
        communityUpdatesEnabled.value = enabled
        com.example.notification.ShayariFirebaseMessagingService.setCommunityUpdatesEnabled(context, enabled)
    }

    fun toggleDailyReminders(context: Context, enabled: Boolean) {
        dailyRemindersEnabled.value = enabled
        com.example.notification.ShayariFirebaseMessagingService.setDailyRemindersEnabled(context, enabled)
    }

    fun triggerTestCommunityFcmPush(context: Context) {
        com.example.notification.ShayariFirebaseMessagingService.simulateCommunityUpdateFcmPush(context)
    }

    fun triggerTestDailyReminderPush(context: Context) {
        val current = topTrendingShayari.value ?: dailyPick.value ?: displayedShayaris.value.firstOrNull()
        com.example.notification.ShayariFirebaseMessagingService.simulateDailyReminderFcmPush(context, current)
    }

    fun composeWithGemini(
        topic: String,
        emotion: String,
        language: String,
        penName: String,
        style: com.example.data.model.PoetryStyle = selectedPoetryStyle.value,
        context: Context? = null
    ) {
        viewModelScope.launch {
            isComposing.value = true
            compositionError.value = null
            composedResult.value = null

            val result = GeminiClient.generateShayari(
                topic = topic,
                emotion = emotion,
                language = language,
                authorPenName = penName,
                style = style
            )
            result.onSuccess { text ->
                composedResult.value = text
                if (context != null) {
                    com.example.data.local.GeneratedPoemManager.recordGeneratedPoem(
                        context = context,
                        topic = topic,
                        style = style,
                        emotion = emotion,
                        language = language,
                        penName = penName,
                        content = text
                    )
                    com.example.data.local.PoeticStreakManager.recordPoemComposed(context, topic)
                    val streak = com.example.data.local.PoeticStreakManager.streakState.value.currentStreak
                    _userProfileState.value = _userProfileState.value.copy(streakDays = streak)
                }
                repository.recordActivity(
                    ActivityType.COMPOSE,
                    "Composed ${style.displayName}",
                    "Generated verse on \"$topic\" in $language (${style.displayName})"
                )
            }.onFailure { e ->
                compositionError.value = e.message ?: "Failed to generate verse."
            }
            isComposing.value = false
        }
    }

    fun analyzeWithHighThinking(shayariText: String, language: String) {
        viewModelScope.launch {
            isAnalyzingWithHighThinking.value = true
            analysisError.value = null
            highThinkingAnalysis.value = null

            val result = GeminiClient.analyzePoetryWithHighThinking(shayariText, language)
            result.onSuccess {
                highThinkingAnalysis.value = it
            }.onFailure {
                analysisError.value = it.message ?: "Analysis failed."
            }
            isAnalyzingWithHighThinking.value = false
        }
    }

    fun findRhymes(seedWord: String, language: String) {
        viewModelScope.launch {
            isSearchingRhymes.value = true
            val result = GeminiClient.findRhymesAndQaafiya(seedWord, language)
            result.onSuccess {
                rhymingSuggestions.value = it
            }.onFailure {
                rhymingSuggestions.value = emptyList()
            }
            isSearchingRhymes.value = false
        }
    }

    // --- Sort, Score & Decide (Gemini AI Rubric Evaluation) ---
    fun evaluateWithRubric(shayariText: String, language: String, shayariId: String = "custom_draft") {
        val cleaned = shayariText.trim()
        if (cleaned.isBlank()) {
            rubricError.value = "Enter a poem or couplet to evaluate."
            return
        }
        viewModelScope.launch {
            isScoringRubric.value = true
            rubricError.value = null
            rubricResult.value = null
            val result = GeminiClient.scoreAndDecidePoetry(cleaned, language, shayariId)
            result.onSuccess { rubric ->
                rubricResult.value = rubric
                repository.savePoeticEvaluation(rubric)
            }.onFailure { err ->
                rubricError.value = err.message ?: "Rubric evaluation failed."
            }
            isScoringRubric.value = false
        }
    }

    fun deletePoeticEvaluation(id: String) {
        viewModelScope.launch {
            repository.deletePoeticEvaluation(id)
        }
    }

    fun clearRubricResult() {
        rubricResult.value = null
        rubricError.value = null
    }

    // --- Smart Search & Match (Gemini AI Semantic Similarity) ---
    fun runSmartSemanticSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            semanticSearchError.value = "Describe a theme, mood, or metaphor to search."
            return
        }
        addRecentSearch(trimmed)
        viewModelScope.launch {
            isSemanticSearching.value = true
            semanticSearchError.value = null
            val catalog = allShayaris.value.ifEmpty { repository.allShayaris.first() }
            val result = GeminiClient.semanticSearchAndMatch(trimmed, catalog)
            result.onSuccess { response ->
                semanticSearchResponse.value = response
                repository.saveSemanticSearchLog(response)
            }.onFailure { err ->
                semanticSearchError.value = err.message ?: "Smart semantic search failed."
            }
            isSemanticSearching.value = false
        }
    }

    fun clearSemanticSearch() {
        semanticSearchResponse.value = null
        semanticSearchError.value = null
    }

    val isPublishingWithAi = MutableStateFlow(false)

    fun publishNewShayari(
        lines: String,
        emotion: String,
        language: String,
        author: String,
        penName: String,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            isPublishingWithAi.value = true
            try {
                val newShayari = Shayari(
                    id = "usr_" + UUID.randomUUID().toString().take(8),
                    lines = lines,
                    author = author.ifBlank { userProfile.value.displayName.ifBlank { "Poet" } },
                    penName = penName.ifBlank { userProfile.value.penName },
                    language = language,
                    emotion = emotion,
                    likesCount = 1,
                    isLiked = true,
                    timestamp = System.currentTimeMillis()
                )
                val published = repository.publishShayari(newShayari)
                val msg = published.moderationReason ?: if (published.moderationStatus == "APPROVED") {
                    "Auto-Published by AI to the Feed!"
                } else {
                    "AI Safety Check declined this post."
                }
                onSuccess(msg)
            } finally {
                isPublishingWithAi.value = false
            }
        }
    }

    companion object {
        const val LOCAL_GUEST_UID = "local_guest_poet"
    }

    fun updateUserProfile(profile: UserProfile) {
        viewModelScope.launch {
            _userProfileState.value = profile
            repository.saveUserProfile(profile)
            repository.recordActivity(
                ActivityType.LOGIN,
                "Profile Updated",
                "Updated details for ${profile.displayName} ('${profile.penName}')"
            )
        }
    }

    // --- Authenticated Account Actions ---
    fun deleteAccount(onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            isAuthLoading.value = true
            authError.value = null
            val result = repository.deleteAccount()
            result.onSuccess {
                authSuccessMessage.value = "Account deleted."
                onDeleted()
            }.onFailure { e ->
                authError.value = e.message ?: "Failed to delete account. Please sign in again and retry."
            }
            isAuthLoading.value = false
        }
    }

    fun clearAuthMessages() {
        authError.value = null
        authSuccessMessage.value = null
    }

    // Anthologies / Curated Playlists
    private val _anthologies = MutableStateFlow<List<Anthology>>(
        listOf(
            Anthology(
                id = "anthology_ishq",
                title = "Ishq-e-Haqiqi",
                description = "Classic couplets exploring mystical & passionate devotion.",
                icon = "❤️",
                shayariIds = setOf("1", "4", "7")
            ),
            Anthology(
                id = "anthology_monsoon",
                title = "Barish Aur Bheege Lamhe",
                description = "Monsoon petrichor, falling raindrops, and nostalgic verses.",
                icon = "🌧️",
                shayariIds = setOf("2", "5")
            ),
            Anthology(
                id = "anthology_odia",
                title = "Odia Pracheen Geeti",
                description = "Timeless lyrical expressions in the musical Odia tradition.",
                icon = "🦚",
                shayariIds = setOf("3", "6")
            ),
            Anthology(
                id = "anthology_midnight",
                title = "Late Night Musings",
                description = "Quiet couplets for contemplation under starlit solitude.",
                icon = "🌙",
                shayariIds = setOf("1", "2")
            )
        )
    )
    val anthologies: StateFlow<List<Anthology>> = _anthologies.asStateFlow()

    fun createAnthology(title: String, description: String, icon: String = "📚") {
        if (title.isBlank()) return
        val newAnthology = Anthology(
            id = "anthology_${System.currentTimeMillis()}",
            title = title.trim(),
            description = description.trim(),
            icon = icon.ifBlank { "📚" },
            shayariIds = emptySet()
        )
        _anthologies.value = _anthologies.value + newAnthology
        recordUserActivity(ActivityType.SAVED, "New Anthology Created", "Created playlist \"$title\"")
    }

    fun deleteAnthology(anthologyId: String) {
        _anthologies.value = _anthologies.value.filterNot { it.id == anthologyId }
    }

    fun toggleShayariInAnthology(anthologyId: String, shayariId: String) {
        _anthologies.value = _anthologies.value.map { anthology ->
            if (anthology.id == anthologyId) {
                val updatedIds = if (anthology.shayariIds.contains(shayariId)) {
                    anthology.shayariIds - shayariId
                } else {
                    anthology.shayariIds + shayariId
                }
                anthology.copy(shayariIds = updatedIds)
            } else {
                anthology
            }
        }
    }

    fun recordUserActivity(type: ActivityType, title: String, description: String) {
        repository.recordActivity(type, title, description)
    }

    fun loadDisplayPreferences(context: Context) {
        poetryFontSizeSp.value = PoetryDisplayPreferences.getFontSize(context)
        poetryLineHeightMult.value = PoetryDisplayPreferences.getLineHeightMult(context)
        poetryFontFamilyType.value = PoetryDisplayPreferences.getFontFamily(context)
    }

    fun updatePoetryDisplaySettings(context: Context, fontSize: Float, lineHeightMult: Float, fontFamily: String) {
        poetryFontSizeSp.value = fontSize
        poetryLineHeightMult.value = lineHeightMult
        poetryFontFamilyType.value = fontFamily
        PoetryDisplayPreferences.saveFontSize(context, fontSize)
        PoetryDisplayPreferences.saveLineHeightMult(context, lineHeightMult)
        PoetryDisplayPreferences.saveFontFamily(context, fontFamily)
    }

    fun updatePoemCategoryAndTags(shayariId: String, category: PoemCategory, customTags: String) {
        viewModelScope.launch {
            repository.updatePoemCategoryAndTags(shayariId, category.id, customTags)
        }
    }

    fun selectCategory(category: PoemCategory) {
        selectedCategory.value = category
    }

    fun selectPoetryStyle(style: com.example.data.model.PoetryStyle) {
        selectedPoetryStyle.value = style
    }

    fun initManagers(context: Context) {
        com.example.data.local.ReadingProgressManager.initialize(context)
        com.example.data.local.PoeticStreakManager.initialize(context)
        com.example.data.local.GeneratedPoemManager.initialize(context)
        com.example.data.local.CircadianThemeManager.initialize(context)
        com.example.data.local.OfflineDraftHistoryManager.initialize(context)
        com.example.data.local.PoeticChallengeManager.initialize(context)
        com.example.data.local.MushairaThreadManager.initialize(context)
        FollowedPoetsManager.initialize(context)
        loadDisplayPreferences(context)
        // Sync profile streak with PoeticStreakManager
        val streak = com.example.data.local.PoeticStreakManager.streakState.value.currentStreak
        _userProfileState.value = _userProfileState.value.copy(streakDays = streak)
    }

    fun openAuthorProfile(authorNameOrId: String, penNameHint: String = "") {
        val resolved = AuthorDirectory.resolveAuthorProfile(
            authorNameOrId = authorNameOrId,
            penNameHint = penNameHint,
            allShayaris = allShayaris.value
        )
        selectedAuthorProfile.value = resolved
        com.example.analytics.KavyaAnalytics.trackScreenView("author_profile_${resolved.id}")
    }

    fun openAuthorProfile(profile: VerifiedAuthorProfile) {
        selectedAuthorProfile.value = profile
        com.example.analytics.KavyaAnalytics.trackScreenView("author_profile_${profile.id}")
    }

    fun closeAuthorProfile() {
        selectedAuthorProfile.value = null
    }

    fun openVerifiedPoetsDirectory() {
        showVerifiedPoetsDirectory.value = true
        com.example.analytics.KavyaAnalytics.trackScreenView("verified_poets_directory")
    }

    fun closeVerifiedPoetsDirectory() {
        showVerifiedPoetsDirectory.value = false
    }

    fun toggleFollowAuthor(context: Context, author: VerifiedAuthorProfile) {
        val nowFollowing = FollowedPoetsManager.toggleFollow(context, author.id)
        val locale = AppLocaleManager.currentLocale.value
        val displayName = author.localizedDisplayName(locale)
        val message = when (locale) {
            UiLocale.HINDI -> if (nowFollowing) "$displayName को फ़ॉलो किया गया" else "$displayName को अनफ़ॉलो किया गया"
            UiLocale.ODIA -> if (nowFollowing) "$displayName ଙ୍କୁ ଅନୁସରଣ କରାଗଲା" else "$displayName ଙ୍କୁ ଅନୁସରଣ ହଟାଗଲା"
            UiLocale.ENGLISH -> if (nowFollowing) "Following $displayName" else "Unfollowed $displayName"
        }
        val subtitle = when (locale) {
            UiLocale.HINDI -> if (nowFollowing) "सत्यापित शायर की नई रचनाएँ फ़ीड में दिखेंगी" else "शायर सूची अपडेट की गई"
            UiLocale.ODIA -> if (nowFollowing) "ସତ୍ୟାପିତ କବିଙ୍କ ନୂଆ କବିତା ଫିଡରେ ଦେଖିବେ" else "କବି ତାଲିକା ଅପଡେଟ୍ ହୋଇଛି"
            UiLocale.ENGLISH -> if (nowFollowing) "You will see verified works from ${author.penName}" else "Poet list updated"
        }
        showToast(
            message = message,
            subtitle = subtitle,
            tone = if (nowFollowing) KavyaToastTone.SUCCESS else KavyaToastTone.INFO
        )
        if (nowFollowing) {
            recordUserActivity(
                ActivityType.SAVED,
                "Followed Verified Poet",
                "Followed $displayName (${author.tradition})"
            )
        }
    }

    fun recordPoemRead(context: Context, shayari: Shayari) {
        com.example.data.local.ReadingProgressManager.recordPoemRead(context, shayari)
        com.example.data.local.PoeticStreakManager.recordPoemRead(context, shayari.id)
        val streak = com.example.data.local.PoeticStreakManager.streakState.value.currentStreak
        _userProfileState.value = _userProfileState.value.copy(streakDays = streak)
    }

    fun recordPoemComposed(context: Context, title: String = "") {
        com.example.data.local.PoeticStreakManager.recordPoemComposed(context, title)
        val streak = com.example.data.local.PoeticStreakManager.streakState.value.currentStreak
        _userProfileState.value = _userProfileState.value.copy(streakDays = streak)
    }

    fun openDailyStreakDialog() {
        showDailyStreakDialog.value = true
    }

    fun closeDailyStreakDialog() {
        showDailyStreakDialog.value = false
    }

    fun setBookmark(context: Context, shayari: Shayari) {
        com.example.data.local.ReadingProgressManager.setBookmark(context, shayari)
        repository.recordActivity(
            ActivityType.SAVED,
            "Bookmarked Verse",
            "Set reading bookmark to couplet by ${shayari.author}"
        )
    }

    fun clearBookmark(context: Context) {
        com.example.data.local.ReadingProgressManager.clearBookmark(context)
    }

    fun updateDailyGoal(context: Context, newGoal: Int) {
        com.example.data.local.ReadingProgressManager.updateDailyGoal(context, newGoal)
    }

    fun deleteGeneratedPoem(context: Context, id: String) {
        com.example.data.local.GeneratedPoemManager.deletePoem(context, id)
    }

    fun clearGeneratedPoemHistory(context: Context) {
        com.example.data.local.GeneratedPoemManager.clearAll(context)
    }

    fun setDailyNotificationEnabled(context: Context, enabled: Boolean) {
        dailyPickNotificationEnabled.value = enabled
        com.example.sync.DailyTrendingBatchManager.setFcmDailyPushEnabled(context, enabled)
    }

    private val _liveMehfilError = MutableStateFlow<String?>(null)
    val liveMehfilError: StateFlow<String?> = _liveMehfilError.asStateFlow()

    val liveMehfilRooms: StateFlow<List<MehfilRoom>> = repository.observeLiveMehfilRooms()
        .catch { error ->
            val firestoreError = generateSequence<Throwable>(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (error is CancellationException && firestoreError == null) {
                throw error
            }
            _liveMehfilError.value = firestoreError?.localizedMessage
                ?: error.localizedMessage
                ?: "Unable to sync live Mehfil rooms"
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun createLiveMehfilRoom(
        title: String,
        language: String,
        initialVerse: String,
        initialPoet: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val hostName = _userProfileState.value.penName.ifBlank {
                _userProfileState.value.displayName
            }.ifBlank { "Ustaad" }
            val roomId = "mehfil_${System.currentTimeMillis()}"
            val result = repository.createMehfilRoom(
                roomId = roomId,
                hostName = hostName,
                title = title,
                language = language,
                initialVerse = initialVerse,
                initialPoet = initialPoet
            )
            result.onSuccess {
                _liveMehfilError.value = null
                recordUserActivity(ActivityType.COMPOSE, "Hosted Live Mehfil", title)
                onComplete(true, it)
            }.onFailure { err ->
                onComplete(false, err.localizedMessage ?: "Could not create room")
            }
        }
    }

    fun sendLiveMehfilApplause(roomId: String, field: String) {
        viewModelScope.launch {
            repository.sendMehfilApplause(roomId, field)
        }
    }

    fun joinLiveMehfilQueue(roomId: String, speakerName: String) {
        viewModelScope.launch {
            repository.joinMehfilSpeakerQueue(roomId, speakerName)
        }
    }

    fun advanceLiveMehfilVerse(roomId: String, verse: String, poet: String, language: String) {
        viewModelScope.launch {
            repository.advanceMehfilVerse(roomId, verse, poet, language)
        }
    }

    fun publishJugalbandiShayari(
        combinedLines: String,
        translationEn: String,
        translationHi: String,
        translationOr: String,
        language: String,
        persona: String
    ) {
        viewModelScope.launch {
            val profile = _userProfileState.value
            val shayari = Shayari(
                id = "jugalbandi_${System.currentTimeMillis()}",
                lines = combinedLines,
                author = "${profile.displayName} & $persona",
                penName = profile.penName.ifBlank { "Sukhanwar" },
                language = language.lowercase().ifBlank { "hindi" },
                emotion = "ishq",
                category = "love",
                tags = "jugalbandi,ai_cowrite,${persona.replace(" ", "_").lowercase()}",
                likesCount = 1,
                isLiked = true,
                translationEnglish = translationEn,
                translationHindi = translationHi,
                translationOdia = translationOr,
                poeticAnalysis = "Kavya Jugalbandi co-written with $persona via Gemini AI."
            )
            repository.publishShayari(shayari)
            repository.seedMultiLanguageTranslationsTable(listOf(shayari))
            recordUserActivity(
                ActivityType.COMPOSE,
                "Published Kavya Jugalbandi",
                "Co-wrote Jawab-e-Sher with $persona"
            )
        }
    }
}

class MainViewModelFactory(
    private val repository: ShayariRepository,
    private val currentUserId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository, currentUserId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
