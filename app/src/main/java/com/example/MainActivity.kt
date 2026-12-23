package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Shayari
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.ui.MainViewModel
import com.example.ui.MainViewModelFactory
import com.example.ui.components.AudioReciter
import com.example.ui.components.CardStudioDialog
import com.example.ui.components.ConnectivityStatusBanner
import com.example.ui.components.FcmNotificationDialog
import com.example.ui.components.KavyaToastAction
import com.example.ui.components.KavyaToastHost
import com.example.ui.components.KavyaToastTone
import com.example.ui.components.Mehfil3DSanctuaryDialog
import com.example.ui.components.PoetrySettingsDialog
import com.example.ui.components.ShayariDetailDialog
import com.example.ui.components.VirtualMehfilDialog
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.KavyaNavDestination
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthorProfileScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LibrarySubTab
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VerifiedPoetsDirectoryScreen
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.ShayariTheme
import com.example.ui.theme.VelvetRose
import com.example.ui.theme.sanctuaryAtmosphere
import com.example.util.AppLocaleManager
import com.example.util.FirebaseDynamicLinkManager
import com.example.util.UiLocale
import com.example.util.localizedStringResource
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var audioReciter: AudioReciter? = null
    private val pendingDeepLinkShayariId = mutableStateOf<String?>(null)
    private val pendingKhatPayload = mutableStateOf<String?>(null)
    private val pendingJawabPayload = mutableStateOf<String?>(null)
    private val pendingOpenStreak = mutableStateOf(false)
    private val pendingAutoReciteWidget = mutableStateOf(false)
    private val pendingOpenQuickSher = mutableStateOf(false)
    private val pendingOpenJawabNama = mutableStateOf(false)
    private val pendingCommunityRoute = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        AppLocaleManager.initialize(this)
        enableEdgeToEdge()

        audioReciter = AudioReciter(this)
        handleDeepLinkIntent(intent)
        if (intent?.getBooleanExtra("open_streak_dialog", false) == true) {
            pendingOpenStreak.value = true
        }
        if (intent?.getBooleanExtra(com.example.widget.ShayariDailyWidgetProvider.EXTRA_AUTO_RECITE, false) == true) {
            pendingAutoReciteWidget.value = true
        }
        if (intent?.getBooleanExtra(com.example.tile.KavyaQuickTileService.EXTRA_OPEN_QUICK_SHER, false) == true) {
            pendingOpenQuickSher.value = true
        }
        if (intent?.getBooleanExtra(com.example.widget.JawabNamaWidgetProvider.EXTRA_OPEN_JAWAB_NAMA, false) == true) {
            pendingOpenJawabNama.value = true
        }
        val communityRoute = intent?.getStringExtra(com.example.notification.ShayariFirebaseMessagingService.EXTRA_COMMUNITY_ROUTE)
        if (!communityRoute.isNullOrBlank()) {
            pendingCommunityRoute.value = communityRoute
        }

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var isDarkTheme by remember {
                val prefs = context.getSharedPreferences("kavyasetu_theme_prefs", Context.MODE_PRIVATE)
                mutableStateOf(prefs.getBoolean("is_dark_theme", true))
            }

            // Optional Sign-In: silently restore authorized returning Google user without blocking guests
            LaunchedEffect(Unit) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = CredentialManager.create(context),
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = scope
                )
            }

            ShayariTheme(darkTheme = isDarkTheme) {
                val currentUser by Firebase.auth.authStateFlow()
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                val activeUserId = currentUser?.uid ?: MainViewModel.LOCAL_GUEST_UID
                key(activeUserId) {
                    MainAppContainer(
                        currentUserId = activeUserId,
                        audioReciter = audioReciter!!,
                        incomingDeepLinkId = pendingDeepLinkShayariId.value,
                        incomingKhatPayload = pendingKhatPayload.value,
                        incomingJawabPayload = pendingJawabPayload.value,
                        incomingOpenStreak = pendingOpenStreak.value,
                        incomingAutoRecite = pendingAutoReciteWidget.value,
                        incomingOpenQuickSher = pendingOpenQuickSher.value,
                        incomingOpenJawabNama = pendingOpenJawabNama.value,
                        incomingCommunityRoute = pendingCommunityRoute.value,
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = {
                            val newMode = !isDarkTheme
                            isDarkTheme = newMode
                            val prefs = context.getSharedPreferences("kavyasetu_theme_prefs", Context.MODE_PRIVATE)
                            prefs.edit().putBoolean("is_dark_theme", newMode).apply()
                        },
                        onDeepLinkConsumed = { pendingDeepLinkShayariId.value = null },
                        onKhatPayloadConsumed = { pendingKhatPayload.value = null },
                        onJawabPayloadConsumed = { pendingJawabPayload.value = null },
                        onOpenStreakConsumed = { pendingOpenStreak.value = false },
                        onAutoReciteConsumed = { pendingAutoReciteWidget.value = false },
                        onQuickSherConsumed = { pendingOpenQuickSher.value = false },
                        onOpenJawabConsumed = { pendingOpenJawabNama.value = false },
                        onCommunityRouteConsumed = { pendingCommunityRoute.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
        if (intent.getBooleanExtra("open_streak_dialog", false)) {
            pendingOpenStreak.value = true
        }
        if (intent.getBooleanExtra(com.example.widget.ShayariDailyWidgetProvider.EXTRA_AUTO_RECITE, false)) {
            pendingAutoReciteWidget.value = true
        }
        if (intent.getBooleanExtra(com.example.tile.KavyaQuickTileService.EXTRA_OPEN_QUICK_SHER, false)) {
            pendingOpenQuickSher.value = true
        }
        if (intent.getBooleanExtra(com.example.widget.JawabNamaWidgetProvider.EXTRA_OPEN_JAWAB_NAMA, false)) {
            pendingOpenJawabNama.value = true
        }
        val communityRoute = intent.getStringExtra(com.example.notification.ShayariFirebaseMessagingService.EXTRA_COMMUNITY_ROUTE)
        if (!communityRoute.isNullOrBlank()) {
            pendingCommunityRoute.value = communityRoute
        }
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        if (intent == null) return
        val uri = intent.data
        if (uri != null && uri.scheme == "shayari" && uri.host == "community") {
            val target = uri.getQueryParameter("target") ?: "gharana"
            pendingCommunityRoute.value = target
            return
        }
        val khatPayload = FirebaseDynamicLinkManager.extractKhatPayload(intent)
        if (!khatPayload.isNullOrBlank()) {
            pendingKhatPayload.value = khatPayload
            return
        }
        val jawabPayload = FirebaseDynamicLinkManager.extractJawabPayload(intent)
        if (!jawabPayload.isNullOrBlank()) {
            pendingJawabPayload.value = jawabPayload
            return
        }
        FirebaseDynamicLinkManager.processIncomingIntent(this, intent) { resolvedPoemId ->
            if (resolvedPoemId.isNotBlank()) {
                pendingDeepLinkShayariId.value = resolvedPoemId
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        audioReciter?.shutdown()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContainer(
    currentUserId: String,
    audioReciter: AudioReciter,
    incomingDeepLinkId: String? = null,
    incomingKhatPayload: String? = null,
    incomingJawabPayload: String? = null,
    incomingOpenStreak: Boolean = false,
    incomingAutoRecite: Boolean = false,
    incomingOpenQuickSher: Boolean = false,
    incomingOpenJawabNama: Boolean = false,
    incomingCommunityRoute: String? = null,
    isDarkTheme: Boolean = true,
    onToggleDarkTheme: () -> Unit = {},
    onDeepLinkConsumed: () -> Unit = {},
    onKhatPayloadConsumed: () -> Unit = {},
    onJawabPayloadConsumed: () -> Unit = {},
    onOpenStreakConsumed: () -> Unit = {},
    onAutoReciteConsumed: () -> Unit = {},
    onQuickSherConsumed: () -> Unit = {},
    onOpenJawabConsumed: () -> Unit = {},
    onCommunityRouteConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as ShayariApplication
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = MainViewModelFactory(app.repository, currentUserId)
    )

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = KavyaNavDestination.fromRoute(navBackStackEntry?.destination?.route)

    var pendingLibrarySubTab by remember { mutableStateOf(LibrarySubTab.FAVORITES) }

    fun navigateToDestination(destination: KavyaNavDestination, librarySubTab: LibrarySubTab? = null) {
        if (librarySubTab != null) {
            pendingLibrarySubTab = librarySubTab
        }
        if (currentDestination == destination) return
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    var showFcmDialog by remember { mutableStateOf(false) }
    var showVirtualMehfil by remember { mutableStateOf(false) }
    var showMehfil3D by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var detailCardStudioShayari by remember { mutableStateOf<Shayari?>(null) }
    var incomingKhatIdToOpen by remember { mutableStateOf<String?>(null) }
    var showQuickTileDialog by remember { mutableStateOf(false) }
    var showJawabNamaDialog by remember { mutableStateOf(false) }
    var showGharanaClubDialog by remember { mutableStateOf(false) }
    var showDailyChallengeDialog by remember { mutableStateOf(false) }

    val selectedDetail by viewModel.selectedDetailShayari.collectAsStateWithLifecycle()
    val fcmToken by viewModel.fcmToken.collectAsStateWithLifecycle()
    val communityUpdatesEnabled by viewModel.communityUpdatesEnabled.collectAsStateWithLifecycle()
    val dailyRemindersEnabled by viewModel.dailyRemindersEnabled.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAnalyzingWithHighThinking by viewModel.isAnalyzingWithHighThinking.collectAsStateWithLifecycle()
    val poetryFontSizeSp by viewModel.poetryFontSizeSp.collectAsStateWithLifecycle()
    val poetryLineHeightMult by viewModel.poetryLineHeightMult.collectAsStateWithLifecycle()
    val poetryFontFamilyType by viewModel.poetryFontFamilyType.collectAsStateWithLifecycle()

    // Back gesture returns from secondary tabs to Feed
    BackHandler(enabled = currentDestination != KavyaNavDestination.FEED) {
        navigateToDestination(KavyaNavDestination.FEED)
    }

    // Automatic initialization & hourly auto-updates across all features
    LaunchedEffect(Unit) {
        viewModel.initFcm(context)
        viewModel.initManagers(context)
        viewModel.loadDisplayPreferences(context)
        viewModel.triggerHourlySyncNow(context)
        com.example.ads.AdMobManager.preloadInterstitial(context)
    }

    // Process incoming open streak trigger from WorkManager notification
    LaunchedEffect(incomingOpenStreak) {
        if (incomingOpenStreak) {
            viewModel.openDailyStreakDialog()
            onOpenStreakConsumed()
        }
    }

    // Process incoming Community & Reminder notification routes
    LaunchedEffect(incomingCommunityRoute) {
        val route = incomingCommunityRoute?.trim()?.lowercase()
        if (!route.isNullOrBlank()) {
            when (route) {
                "gharana", "community" -> {
                    com.example.data.local.GharanaClubManager.initialize(context)
                    showGharanaClubDialog = true
                }
                "challenge" -> {
                    com.example.data.local.PoeticChallengeManager.initialize(context)
                    showDailyChallengeDialog = true
                }
                "jawab" -> {
                    com.example.data.local.JawabNamaManager.initialize(context)
                    showJawabNamaDialog = true
                }
                "streak" -> {
                    viewModel.openDailyStreakDialog()
                }
                else -> {
                    com.example.data.local.GharanaClubManager.initialize(context)
                    showGharanaClubDialog = true
                }
            }
            onCommunityRouteConsumed()
        }
    }

    // Process incoming deep link from FCM push notification or deep link URL
    LaunchedEffect(incomingDeepLinkId) {
        if (!incomingDeepLinkId.isNullOrBlank()) {
            viewModel.openShayariDetailById(incomingDeepLinkId)
            onDeepLinkConsumed()
        }
    }

    // Process incoming Time-Locked Khat letter deep link
    LaunchedEffect(incomingKhatPayload) {
        if (!incomingKhatPayload.isNullOrBlank()) {
            com.example.data.local.KhatLetterManager.initialize(context)
            val imported = com.example.data.local.KhatLetterManager.importSharedKhatFromPayload(
                context = context,
                encodedPayload = incomingKhatPayload
            )
            incomingKhatIdToOpen = imported?.id ?: ""
            onKhatPayloadConsumed()
        }
    }

    // Process Android Quick Settings Tile ("Kavya Sher") launch
    LaunchedEffect(incomingOpenQuickSher) {
        if (incomingOpenQuickSher) {
            showQuickTileDialog = true
            onQuickSherConsumed()
        }
    }

    // Process incoming Paired Jawab-Nama deep link or widget tap
    LaunchedEffect(incomingJawabPayload, incomingOpenJawabNama) {
        if (!incomingJawabPayload.isNullOrBlank()) {
            com.example.data.local.JawabNamaManager.initialize(context)
            com.example.data.local.JawabNamaManager.importFromPayload(context, incomingJawabPayload)
            showJawabNamaDialog = true
            onJawabPayloadConsumed()
        } else if (incomingOpenJawabNama) {
            com.example.data.local.JawabNamaManager.initialize(context)
            showJawabNamaDialog = true
            onOpenJawabConsumed()
        }
    }

    // Auto-recite verse when launched directly via widget Listen button
    LaunchedEffect(selectedDetail, incomingAutoRecite) {
        val detail = selectedDetail
        if (detail != null && incomingAutoRecite) {
            audioReciter.speak(detail.lines, detail.language)
            onAutoReciteConsumed()
        }
    }

    // Request notification permission on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val appUpdateInfo by viewModel.appUpdateInfo.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val openUpdate = (context as? android.app.Activity)?.intent?.getBooleanExtra("open_update_dialog", false) == true
        if (openUpdate) {
            viewModel.checkForAppUpdate(context, force = true)
        } else if (com.example.update.AppUpdateManager.isAutoCheckEnabled(context)) {
            viewModel.checkForAppUpdate(context, force = false)
        }
        viewModel.initNetworkConnectivityMonitoring(context)
    }

    LaunchedEffect(currentDestination) {
        com.example.analytics.KavyaAnalytics.trackScreenView(currentDestination.analyticsName)
    }

    val downloadedCount by viewModel.downloadedCount.collectAsStateWithLifecycle()
    val savedShayaris by viewModel.savedShayaris.collectAsStateWithLifecycle()
    val libraryBadgeCount = remember(savedShayaris.size, downloadedCount) {
        maxOf(savedShayaris.size, downloadedCount)
    }
    val streakState by viewModel.poeticStreakState.collectAsStateWithLifecycle()
    val connectivityState by viewModel.connectivityState.collectAsStateWithLifecycle()
    val activeToast by viewModel.toastState.collectAsStateWithLifecycle()
    val brandAccent = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
            Column {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            // Compact Daily Poetic Streak Pill
                            Surface(
                                onClick = { viewModel.openDailyStreakDialog() },
                                shape = RoundedCornerShape(999.dp),
                                color = brandAccent.copy(alpha = 0.13f),
                                border = BorderStroke(1.dp, brandAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("appbar_streak_action")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text("🔥", fontSize = 13.sp)
                                    Text(
                                        text = "${streakState.currentStreak}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = brandAccent
                                    )
                                }
                            }

                            // 3D Mehfil Sanctuary quick trigger
                            IconButton(
                                onClick = { showMehfil3D = true },
                                modifier = Modifier.testTag("appbar_3d_mehfil_action")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ViewInAr,
                                    contentDescription = "3D Mehfil Sanctuary",
                                    tint = brandAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("top_center_brand_header")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = DeepMidnight,
                                border = BorderStroke(1.4.dp, brandAccent),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.app_logo),
                                    contentDescription = "Kavya Setu Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = localizedStringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = brandAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = localizedStringResource(R.string.app_subtitle_4k),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        val activeUiLocale by AppLocaleManager.currentLocale.collectAsStateWithLifecycle()
                        var showLocaleMenu by remember { mutableStateOf(false) }
                        // Instant 1-Tap UI Locale Switcher (English / हिन्दी / ଓଡ଼ିଆ) accessible on every screen
                        Box {
                            Surface(
                                onClick = { showLocaleMenu = true },
                                shape = RoundedCornerShape(999.dp),
                                color = brandAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, brandAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.testTag("appbar_ui_locale_switcher")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "🌐 ${activeUiLocale.shortBadge}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = com.example.ui.theme.resolveScriptFontFamily(
                                                activeUiLocale.code,
                                                "sans"
                                            )
                                        ),
                                        color = brandAccent
                                    )
                                }
                            }

                            androidx.compose.material3.DropdownMenu(
                                expanded = showLocaleMenu,
                                onDismissRequest = { showLocaleMenu = false },
                                modifier = Modifier.testTag("appbar_locale_dropdown_menu")
                            ) {
                                UiLocale.entries.forEach { localeOption ->
                                    val isSelected = localeOption == activeUiLocale
                                    val optionFont = com.example.ui.theme.resolveScriptFontFamily(
                                        localeOption.code,
                                        "sans"
                                    )
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = localeOption.nativeLabel,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = optionFont,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) brandAccent else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "(${localeOption.code.uppercase()})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        trailingIcon = if (isSelected) {
                                            {
                                                Text(
                                                    text = "✓",
                                                    color = brandAccent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            showLocaleMenu = false
                                            viewModel.setAppUiLocale(context, localeOption)
                                            viewModel.showToast(
                                                message = "${localeOption.nativeLabel} (${localeOption.code.uppercase()})",
                                                subtitle = "FCM Topic: ${localeOption.fcmTopicName}",
                                                tone = KavyaToastTone.INFO
                                            )
                                        },
                                        modifier = Modifier.testTag("appbar_locale_option_${localeOption.code}")
                                    )
                                }
                            }
                        }

                        // Dark / Light Theme Toggle
                        IconButton(
                            onClick = onToggleDarkTheme,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("appbar_theme_toggle_action")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (isDarkTheme) "Switch to Light Theme" else "Switch to Dark Theme",
                                tint = brandAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Reading Display Settings
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("appbar_settings_action")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatSize,
                                contentDescription = "Reading Display Settings",
                                tint = brandAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Auto-Update Checker
                        IconButton(
                            onClick = { viewModel.checkForAppUpdate(context, force = true) },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("appbar_update_action")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (appUpdateInfo?.isUpdateAvailable == true) {
                                        Badge(containerColor = VelvetRose)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = "Check for App Updates",
                                    tint = if (appUpdateInfo?.isUpdateAvailable == true) brandAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        titleContentColor = brandAccent
                    )
                )
                // Delicate gilded hairline separator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    brandAccent.copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // Real-time Connectivity Status Banner & Offline Sync Queue Indicator
                ConnectivityStatusBanner(
                    state = connectivityState,
                    downloadedVaultCount = downloadedCount,
                    onSyncNow = {
                        viewModel.syncOfflineVault(
                            context = context,
                            isConnectivityRegained = false,
                            onNavigateToProfile = { navigateToDestination(KavyaNavDestination.PROFILE) },
                            onNavigateToVault = { navigateToDestination(KavyaNavDestination.LIBRARY, LibrarySubTab.OFFLINE_VAULT) }
                        )
                    },
                    onOpenVault = { navigateToDestination(KavyaNavDestination.LIBRARY, LibrarySubTab.OFFLINE_VAULT) },
                    onToggleOfflineSimulation = { viewModel.toggleOfflineSimulation(context) },
                    onRemoveSyncTask = { taskId -> viewModel.removeOfflineSyncTask(taskId) },
                    onClearSyncQueue = { viewModel.clearOfflineSyncQueue() }
                )
            }
        },
        bottomBar = {
            if (!useNavigationRail) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        brandAccent.copy(alpha = 0.35f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = brandAccent,
                            indicatorColor = brandAccent,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        NavigationBarItem(
                            selected = currentDestination == KavyaNavDestination.FEED,
                            onClick = { navigateToDestination(KavyaNavDestination.FEED) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == KavyaNavDestination.FEED) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = localizedStringResource(R.string.nav_feed)
                                )
                            },
                            label = {
                                Text(
                                    localizedStringResource(R.string.nav_feed),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (currentDestination == KavyaNavDestination.FEED) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = navColors,
                            modifier = Modifier.testTag(KavyaNavDestination.FEED.testTag)
                        )

                        NavigationBarItem(
                            selected = currentDestination == KavyaNavDestination.EXPLORE,
                            onClick = { navigateToDestination(KavyaNavDestination.EXPLORE) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == KavyaNavDestination.EXPLORE) Icons.Default.Search else Icons.Outlined.Search,
                                    contentDescription = localizedStringResource(R.string.nav_explore)
                                )
                            },
                            label = {
                                Text(
                                    localizedStringResource(R.string.nav_explore),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (currentDestination == KavyaNavDestination.EXPLORE) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = navColors,
                            modifier = Modifier.testTag(KavyaNavDestination.EXPLORE.testTag)
                        )

                        NavigationBarItem(
                            selected = currentDestination == KavyaNavDestination.LIBRARY,
                            onClick = { navigateToDestination(KavyaNavDestination.LIBRARY) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (libraryBadgeCount > 0) {
                                            Badge(containerColor = AntiqueGold, contentColor = DeepMidnight) {
                                                Text("$libraryBadgeCount", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (currentDestination == KavyaNavDestination.LIBRARY) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = localizedStringResource(R.string.nav_library)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    localizedStringResource(R.string.nav_library),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (currentDestination == KavyaNavDestination.LIBRARY) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = navColors,
                            modifier = Modifier.testTag(KavyaNavDestination.LIBRARY.testTag)
                        )

                        NavigationBarItem(
                            selected = currentDestination == KavyaNavDestination.AI_STUDIO,
                            onClick = { navigateToDestination(KavyaNavDestination.AI_STUDIO) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == KavyaNavDestination.AI_STUDIO) Icons.Default.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = localizedStringResource(R.string.nav_ai_studio)
                                )
                            },
                            label = {
                                Text(
                                    localizedStringResource(R.string.nav_ai_studio),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (currentDestination == KavyaNavDestination.AI_STUDIO) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = navColors,
                            modifier = Modifier.testTag(KavyaNavDestination.AI_STUDIO.testTag)
                        )

                        NavigationBarItem(
                            selected = currentDestination == KavyaNavDestination.PROFILE,
                            onClick = { navigateToDestination(KavyaNavDestination.PROFILE) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == KavyaNavDestination.PROFILE) Icons.Default.Person else Icons.Outlined.Person,
                                    contentDescription = localizedStringResource(R.string.nav_profile)
                                )
                            },
                            label = {
                                Text(
                                    localizedStringResource(R.string.nav_profile),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (currentDestination == KavyaNavDestination.PROFILE) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = navColors,
                            modifier = Modifier.testTag(KavyaNavDestination.PROFILE.testTag)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (!useNavigationRail && currentDestination == KavyaNavDestination.FEED) {
                ExtendedFloatingActionButton(
                    onClick = { navigateToDestination(KavyaNavDestination.AI_STUDIO) },
                    containerColor = VelvetRose,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Create,
                            contentDescription = localizedStringResource(R.string.compose_fab),
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = {
                        Text(
                            text = localizedStringResource(R.string.compose_fab),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        )
                    },
                    modifier = Modifier.testTag("fab_compose")
                )
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .sanctuaryAtmosphere(isDarkTheme)
                .padding(innerPadding)
        ) {
            if (useNavigationRail) {
                val railColors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = brandAccent,
                    indicatorColor = brandAccent,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    header = {
                        FloatingActionButton(
                            onClick = { navigateToDestination(KavyaNavDestination.AI_STUDIO) },
                            containerColor = VelvetRose,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 10.dp)
                                .testTag("rail_fab_compose")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Create,
                                contentDescription = localizedStringResource(R.string.compose_fab)
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxHeight()
                        .testTag("adaptive_navigation_rail")
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    NavigationRailItem(
                        selected = currentDestination == KavyaNavDestination.FEED,
                        onClick = { navigateToDestination(KavyaNavDestination.FEED) },
                        icon = {
                            Icon(
                                imageVector = if (currentDestination == KavyaNavDestination.FEED) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = localizedStringResource(R.string.nav_feed)
                            )
                        },
                        label = { Text(localizedStringResource(R.string.nav_feed), maxLines = 1) },
                        colors = railColors
                    )
                    NavigationRailItem(
                        selected = currentDestination == KavyaNavDestination.EXPLORE,
                        onClick = { navigateToDestination(KavyaNavDestination.EXPLORE) },
                        icon = {
                            Icon(
                                imageVector = if (currentDestination == KavyaNavDestination.EXPLORE) Icons.Default.Search else Icons.Outlined.Search,
                                contentDescription = localizedStringResource(R.string.nav_explore)
                            )
                        },
                        label = { Text(localizedStringResource(R.string.nav_explore), maxLines = 1) },
                        colors = railColors
                    )
                    NavigationRailItem(
                        selected = currentDestination == KavyaNavDestination.LIBRARY,
                        onClick = { navigateToDestination(KavyaNavDestination.LIBRARY) },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (libraryBadgeCount > 0) {
                                        Badge(containerColor = AntiqueGold, contentColor = DeepMidnight) {
                                            Text("$libraryBadgeCount", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (currentDestination == KavyaNavDestination.LIBRARY) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = localizedStringResource(R.string.nav_library)
                                )
                            }
                        },
                        label = { Text(localizedStringResource(R.string.nav_library), maxLines = 1) },
                        colors = railColors
                    )
                    NavigationRailItem(
                        selected = currentDestination == KavyaNavDestination.AI_STUDIO,
                        onClick = { navigateToDestination(KavyaNavDestination.AI_STUDIO) },
                        icon = {
                            Icon(
                                imageVector = if (currentDestination == KavyaNavDestination.AI_STUDIO) Icons.Default.AutoAwesome else Icons.Outlined.AutoAwesome,
                                contentDescription = localizedStringResource(R.string.nav_ai_studio)
                            )
                        },
                        label = { Text(localizedStringResource(R.string.nav_ai_studio), maxLines = 1) },
                        colors = railColors
                    )
                    NavigationRailItem(
                        selected = currentDestination == KavyaNavDestination.PROFILE,
                        onClick = { navigateToDestination(KavyaNavDestination.PROFILE) },
                        icon = {
                            Icon(
                                imageVector = if (currentDestination == KavyaNavDestination.PROFILE) Icons.Default.Person else Icons.Outlined.Person,
                                contentDescription = localizedStringResource(R.string.nav_profile)
                            )
                        },
                        label = { Text(localizedStringResource(R.string.nav_profile), maxLines = 1) },
                        colors = railColors
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(brandAccent.copy(alpha = 0.25f))
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            NavHost(
                navController = navController,
                startDestination = KavyaNavDestination.FEED.route,
                enterTransition = {
                    fadeIn(tween(220)) + slideInHorizontally(tween(240)) { width -> width / 12 }
                },
                exitTransition = {
                    fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { width -> -width / 14 }
                },
                popEnterTransition = {
                    fadeIn(tween(220)) + slideInHorizontally(tween(240)) { width -> -width / 12 }
                },
                popExitTransition = {
                    fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { width -> width / 14 }
                }
            ) {
                composable(KavyaNavDestination.FEED.route) {
                    FeedScreen(
                        viewModel = viewModel,
                        audioReciter = audioReciter,
                        onNavigateToAiStudio = { navigateToDestination(KavyaNavDestination.AI_STUDIO) },
                        onNavigateToSearch = { navigateToDestination(KavyaNavDestination.EXPLORE) },
                        onOpen3DSanctuary = { showMehfil3D = true },
                        onOpenFcmDialog = { showFcmDialog = true }
                    )
                }
                composable(KavyaNavDestination.EXPLORE.route) {
                    ExploreScreen(
                        viewModel = viewModel,
                        audioReciter = audioReciter,
                        onNavigateToAiStudio = { navigateToDestination(KavyaNavDestination.AI_STUDIO) }
                    )
                }
                composable(KavyaNavDestination.LIBRARY.route) {
                    LibraryScreen(
                        viewModel = viewModel,
                        audioReciter = audioReciter,
                        initialSubTab = pendingLibrarySubTab,
                        onBrowseFeed = { navigateToDestination(KavyaNavDestination.FEED) },
                        onNavigateToAiStudio = { navigateToDestination(KavyaNavDestination.AI_STUDIO) }
                    )
                }
                composable(KavyaNavDestination.LEGACY_FAVORITES_ROUTE) {
                    LibraryScreen(
                        viewModel = viewModel,
                        audioReciter = audioReciter,
                        initialSubTab = LibrarySubTab.FAVORITES,
                        onBrowseFeed = { navigateToDestination(KavyaNavDestination.FEED) },
                        onNavigateToAiStudio = { navigateToDestination(KavyaNavDestination.AI_STUDIO) }
                    )
                }
                composable(KavyaNavDestination.LEGACY_VAULT_ROUTE) {
                    LibraryScreen(
                        viewModel = viewModel,
                        audioReciter = audioReciter,
                        initialSubTab = LibrarySubTab.OFFLINE_VAULT,
                        onBrowseFeed = { navigateToDestination(KavyaNavDestination.FEED) },
                        onNavigateToAiStudio = { navigateToDestination(KavyaNavDestination.AI_STUDIO) }
                    )
                }
                composable(KavyaNavDestination.AI_STUDIO.route) {
                    AiStudioScreen(
                        viewModel = viewModel,
                        audioReciter = audioReciter
                    )
                }
                composable(KavyaNavDestination.PROFILE.route) {
                    ProfileScreen(
                        viewModel = viewModel,
                        audioReciter = audioReciter,
                        onNavigateToAiStudio = { navigateToDestination(KavyaNavDestination.AI_STUDIO) },
                        onOpenFcmDialog = { showFcmDialog = true }
                    )
                }
            }

            // Deep Link Details Dialog
            if (selectedDetail != null) {
                val detail = selectedDetail!!
                ShayariDetailDialog(
                    shayari = detail,
                    onDismiss = {
                        viewModel.closeShayariDetail()
                        (context as? android.app.Activity)?.let { hostActivity ->
                            com.example.ads.AdMobManager.recordInteractionAndMaybeShowInterstitial(hostActivity)
                        }
                    },
                    onLikeClick = { viewModel.toggleLike(detail) },
                    onSaveClick = { viewModel.toggleSave(detail) },
                    onDownloadClick = { viewModel.toggleDownload(detail) },
                    onReciteClick = { lines, lang -> audioReciter.speak(lines, lang) },
                    onOpenCardStudio = { shayariToRender ->
                        detailCardStudioShayari = shayariToRender
                    },
                    onPinWidget = { ctx ->
                        viewModel.pinHomescreenWidget(ctx) { pinned ->
                            if (pinned) {
                                viewModel.showToast(
                                    message = "Widget pinned to home screen",
                                    subtitle = "Daily Shayari will refresh automatically",
                                    tone = KavyaToastTone.SUCCESS
                                )
                            } else {
                                viewModel.showToast(
                                    message = "Widget ready to add",
                                    subtitle = "Long-press your home screen to place Kavya Setu",
                                    tone = KavyaToastTone.INFO
                                )
                            }
                        }
                    },
                    onAnalyzeWithGemini = { shayariToAnalyze ->
                        viewModel.analyzeWithHighThinking(shayariToAnalyze.lines, shayariToAnalyze.language)
                    },
                    onAuthorClick = { clickedShayari ->
                        viewModel.closeShayariDetail()
                        viewModel.openAuthorProfile(clickedShayari.author, clickedShayari.penName)
                    },
                    isAnalyzing = isAnalyzingWithHighThinking
                )
            }

            // Card Studio Dialog from Details View
            if (detailCardStudioShayari != null) {
                CardStudioDialog(
                    shayari = detailCardStudioShayari!!,
                    onDismiss = { detailCardStudioShayari = null }
                )
            }

            // FCM Configuration & Morning Batch Schedule Dialog
            if (showFcmDialog) {
                FcmNotificationDialog(
                    fcmToken = fcmToken,
                    onDismiss = { showFcmDialog = false },
                    onSendFcmPush = {
                        viewModel.triggerTestFcmPush(context)
                    },
                    onSendLocalAlarm = {
                        viewModel.triggerTestNotification(context)
                    },
                    onOpenDetailsDirectly = {
                        val topId = viewModel.topTrendingShayari.value?.id ?: "daily_pick"
                        viewModel.openShayariDetailById(topId)
                    },
                    onDeliverFreshBatchAndPush = {
                        viewModel.refreshMorningTrendingBatchNow(context, sendPushNotification = true)
                    },
                    communityUpdatesEnabled = communityUpdatesEnabled,
                    dailyRemindersEnabled = dailyRemindersEnabled,
                    onToggleCommunityUpdates = { enabled ->
                        viewModel.toggleCommunityUpdates(context, enabled)
                    },
                    onToggleDailyReminders = { enabled ->
                        viewModel.toggleDailyReminders(context, enabled)
                    },
                    onSendCommunityPush = {
                        viewModel.triggerTestCommunityFcmPush(context)
                    },
                    onSendDailyReminderPush = {
                        viewModel.triggerTestDailyReminderPush(context)
                    }
                )
            }

            // Virtual Mehfil Dialog
            if (showVirtualMehfil) {
                val allShayaris by viewModel.allShayaris.collectAsStateWithLifecycle()
                VirtualMehfilDialog(
                    allShayaris = allShayaris,
                    audioReciter = audioReciter,
                    onDismiss = { showVirtualMehfil = false },
                    onOpen3DSanctuary = {
                        showVirtualMehfil = false
                        showMehfil3D = true
                    }
                )
            }

            // Interactive 4K 3D Mehfil Sanctuary (Three.js WebView)
            if (showMehfil3D) {
                val allShayaris by viewModel.allShayaris.collectAsStateWithLifecycle()
                Mehfil3DSanctuaryDialog(
                    allShayaris = allShayaris,
                    audioReciter = audioReciter,
                    onDismiss = { showMehfil3D = false }
                )
            }

            if (incomingKhatIdToOpen != null) {
                com.example.ui.components.KhatLetterDialog(
                    initialFocusedKhatId = incomingKhatIdToOpen?.takeIf { it.isNotBlank() },
                    audioReciter = audioReciter,
                    onDismiss = { incomingKhatIdToOpen = null }
                )
            }

            if (showQuickTileDialog) {
                com.example.ui.components.QuickTileCompanionDialog(
                    audioReciter = audioReciter,
                    onDismiss = { showQuickTileDialog = false }
                )
            }

            if (showJawabNamaDialog) {
                com.example.ui.components.JawabNamaDialog(
                    audioReciter = audioReciter,
                    onDismiss = { showJawabNamaDialog = false }
                )
            }

            if (showGharanaClubDialog) {
                com.example.ui.components.GharanaClubDialog(
                    audioReciter = audioReciter,
                    onDismiss = { showGharanaClubDialog = false }
                )
            }

            if (showDailyChallengeDialog) {
                com.example.ui.components.DailyChallengeDialog(
                    poetDisplayName = userProfile.displayName,
                    poetPenName = userProfile.penName,
                    audioReciter = audioReciter,
                    onDismiss = { showDailyChallengeDialog = false }
                )
            }

            // Poetry Display Readability Settings Dialog
            if (showSettingsDialog) {
                PoetrySettingsDialog(
                    initialFontSizeSp = poetryFontSizeSp,
                    initialLineHeightMult = poetryLineHeightMult,
                    initialFontFamily = poetryFontFamilyType,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleDarkTheme,
                    onSelectUiLocale = { locale ->
                        viewModel.setAppUiLocale(context, locale)
                    },
                    onSetAutoAdaptContent = { enabled ->
                        viewModel.setAutoAdaptContentToLocale(context, enabled)
                    },
                    onDismiss = { showSettingsDialog = false },
                    onApplySettings = { newSize, newMult, newFont ->
                        viewModel.updatePoetryDisplaySettings(context, newSize, newMult, newFont)
                        viewModel.showToast(
                            message = "Readability preferences applied",
                            subtitle = "${newSize.toInt()}sp • ${newFont.replaceFirstChar { it.uppercase() }}",
                            tone = KavyaToastTone.SUCCESS,
                            primaryAction = KavyaToastAction("Adjust") { showSettingsDialog = true }
                        )
                    }
                )
            }

            // In-App Auto-Update Dialog
            if (showUpdateDialog && appUpdateInfo != null) {
                com.example.ui.components.InAppUpdateDialog(
                    updateInfo = appUpdateInfo!!,
                    onDismiss = { viewModel.dismissUpdateDialog() },
                    onUpdateCompleted = {
                        viewModel.dismissUpdateDialog()
                    }
                )
            }

            // Daily Poetic Streak Dialog
            val showDailyStreakDialog by viewModel.showDailyStreakDialog.collectAsStateWithLifecycle()
            if (showDailyStreakDialog) {
                com.example.ui.components.DailyPoeticStreakDialog(
                    onDismiss = { viewModel.closeDailyStreakDialog() },
                    onOpenDailyPick = {
                        val pick = viewModel.dailyPick.value ?: viewModel.allShayaris.value.firstOrNull()
                        if (pick != null) {
                            viewModel.openShayariDetail(pick)
                        }
                    },
                    onNavigateToComposer = {
                        navigateToDestination(KavyaNavDestination.AI_STUDIO)
                    }
                )
            }

            // Bottom-Center Spring-Physics Toast Notification Host with Customizable Actions
            KavyaToastHost(
                toast = activeToast,
                onDismiss = { viewModel.dismissToast() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (currentDestination == KavyaNavDestination.FEED) 64.dp else 6.dp)
            )

        // Dedicated Verified Poets Directory Screen Overlay
        val showPoetsDirectory by viewModel.showVerifiedPoetsDirectory.collectAsStateWithLifecycle()
        val activeAuthorProfile by viewModel.selectedAuthorProfile.collectAsStateWithLifecycle()

        androidx.compose.animation.AnimatedVisibility(
            visible = showPoetsDirectory && activeAuthorProfile == null,
            enter = androidx.compose.animation.fadeIn(tween(200)),
            exit = androidx.compose.animation.fadeOut(tween(180))
        ) {
            VerifiedPoetsDirectoryScreen(
                viewModel = viewModel,
                onNavigateBack = { viewModel.closeVerifiedPoetsDirectory() },
                onSelectAuthor = { chosen -> viewModel.openAuthorProfile(chosen) }
            )
        }

        // Dedicated Verified Author Profile Screen Overlay
        androidx.compose.animation.AnimatedVisibility(
            visible = activeAuthorProfile != null,
            enter = androidx.compose.animation.fadeIn(tween(220)),
            exit = androidx.compose.animation.fadeOut(tween(180))
        ) {
            val author = activeAuthorProfile
            if (author != null) {
                AuthorProfileScreen(
                    author = author,
                    viewModel = viewModel,
                    audioReciter = audioReciter,
                    onNavigateBack = { viewModel.closeAuthorProfile() },
                    onNavigateToVerifiedDirectory = {
                        viewModel.closeAuthorProfile()
                        viewModel.openVerifiedPoetsDirectory()
                    },
                    onSelectOtherAuthor = { other ->
                        viewModel.openAuthorProfile(other)
                    },
                    onNavigateToAiStudio = {
                        viewModel.closeAuthorProfile()
                        viewModel.closeVerifiedPoetsDirectory()
                        navigateToDestination(KavyaNavDestination.AI_STUDIO)
                    }
                )
            }
        }
            }
        }
    }
}
}
