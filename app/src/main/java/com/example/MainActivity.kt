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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.text.font.FontFamily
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
import com.example.ui.components.FcmNotificationDialog
import com.example.ui.components.Mehfil3DSanctuaryDialog
import com.example.ui.components.PoetrySettingsDialog
import com.example.ui.components.ShayariDetailDialog
import com.example.ui.components.VirtualMehfilDialog
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.OfflineScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.ShayariTheme
import com.example.ui.theme.VelvetRose
import com.example.util.AppLocaleManager
import com.example.util.FirebaseDynamicLinkManager
import com.example.util.UiLocale
import com.example.util.localizedStringResource
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var audioReciter: AudioReciter? = null
    private val pendingDeepLinkShayariId = mutableStateOf<String?>(null)
    private val pendingOpenStreak = mutableStateOf(false)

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
                        incomingOpenStreak = pendingOpenStreak.value,
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = {
                            val newMode = !isDarkTheme
                            isDarkTheme = newMode
                            val prefs = context.getSharedPreferences("kavyasetu_theme_prefs", Context.MODE_PRIVATE)
                            prefs.edit().putBoolean("is_dark_theme", newMode).apply()
                        },
                        onDeepLinkConsumed = { pendingDeepLinkShayariId.value = null },
                        onOpenStreakConsumed = { pendingOpenStreak.value = false }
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
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        if (intent == null) return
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
    incomingOpenStreak: Boolean = false,
    isDarkTheme: Boolean = true,
    onToggleDarkTheme: () -> Unit = {},
    onDeepLinkConsumed: () -> Unit = {},
    onOpenStreakConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as ShayariApplication
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = MainViewModelFactory(app.repository, currentUserId)
    )

    var currentNavigationTab by remember { mutableIntStateOf(0) }
    var showFcmDialog by remember { mutableStateOf(false) }
    var showVirtualMehfil by remember { mutableStateOf(false) }
    var showMehfil3D by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var detailCardStudioShayari by remember { mutableStateOf<Shayari?>(null) }

    val selectedDetail by viewModel.selectedDetailShayari.collectAsStateWithLifecycle()
    val fcmToken by viewModel.fcmToken.collectAsStateWithLifecycle()
    val isAnalyzingWithHighThinking by viewModel.isAnalyzingWithHighThinking.collectAsStateWithLifecycle()
    val poetryFontSizeSp by viewModel.poetryFontSizeSp.collectAsStateWithLifecycle()
    val poetryLineHeightMult by viewModel.poetryLineHeightMult.collectAsStateWithLifecycle()
    val poetryFontFamilyType by viewModel.poetryFontFamilyType.collectAsStateWithLifecycle()

    // Back gesture returns from secondary tabs to Feed
    BackHandler(enabled = currentNavigationTab != 0) {
        currentNavigationTab = 0
    }

    // Automatic initialization & hourly auto-updates across all features
    LaunchedEffect(Unit) {
        viewModel.initFcm(context)
        viewModel.initManagers(context)
        viewModel.loadDisplayPreferences(context)
        viewModel.triggerHourlySyncNow(context)
    }

    // Process incoming open streak trigger from WorkManager notification
    LaunchedEffect(incomingOpenStreak) {
        if (incomingOpenStreak) {
            viewModel.openDailyStreakDialog()
            onOpenStreakConsumed()
        }
    }

    // Process incoming deep link from FCM push notification or deep link URL
    LaunchedEffect(incomingDeepLinkId) {
        if (!incomingDeepLinkId.isNullOrBlank()) {
            viewModel.openShayariDetailById(incomingDeepLinkId)
            onDeepLinkConsumed()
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

    LaunchedEffect(currentNavigationTab) {
        val screenName = when (currentNavigationTab) {
            0 -> "feed"
            1 -> "explore_search"
            2 -> "ai_studio"
            3 -> "offline_vault"
            4 -> "profile"
            else -> "unknown"
        }
        com.example.analytics.KavyaAnalytics.trackScreenView(screenName)
    }

    val downloadedCount by viewModel.downloadedCount.collectAsStateWithLifecycle()
    val streakState by viewModel.poeticStreakState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Daily Poetic Streak Flame Action
                        IconButton(
                            onClick = { viewModel.openDailyStreakDialog() },
                            modifier = Modifier.testTag("appbar_streak_action")
                        ) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = AntiqueGold, contentColor = DeepMidnight) {
                                        Text("${streakState.currentStreak}")
                                    }
                                }
                            ) {
                                Text("🔥", fontSize = 18.sp)
                            }
                        }

                        // 4K Interactive 3D Mehfil Sanctuary (Three.js)
                        IconButton(
                            onClick = { showMehfil3D = true },
                            modifier = Modifier.testTag("appbar_3d_mehfil_action")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewInAr,
                                contentDescription = "3D Mehfil Sanctuary",
                                tint = AntiqueGold
                            )
                        }
                    }
                },
                title = {
                    // Centered App Logo & Brand Name
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("top_center_brand_header")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = DeepMidnight,
                            border = BorderStroke(1.5.dp, AntiqueGold),
                            modifier = Modifier.size(36.dp)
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
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = AntiqueGold,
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
                    // 1-Tap UI Locale Switcher (EN • हि • ଓ)
                    Surface(
                        onClick = {
                            val next = AppLocaleManager.cycleNextLocale(context)
                            Toast.makeText(
                                context,
                                "UI Language: ${next.nativeLabel} (${next.code.uppercase()})",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = AntiqueGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .testTag("appbar_ui_locale_switcher")
                    ) {
                        Text(
                            text = "🌐 ${activeUiLocale.shortBadge}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    // 1-Tap Dark / Light Theme Toggle
                    IconButton(
                        onClick = onToggleDarkTheme,
                        modifier = Modifier.testTag("appbar_theme_toggle_action")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to Light Theme" else "Switch to Dark Theme",
                            tint = AntiqueGold
                        )
                    }

                    // Reading Display Settings
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("appbar_settings_action")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatSize,
                            contentDescription = "Reading Display Settings",
                            tint = AntiqueGold
                        )
                    }

                    // Auto-Update Checker & Release Center
                    IconButton(
                        onClick = { viewModel.checkForAppUpdate(context, force = true) },
                        modifier = Modifier.testTag("appbar_update_action")
                    ) {
                        BadgedBox(
                            badge = {
                                if (appUpdateInfo?.isUpdateAvailable == true) {
                                    Badge(containerColor = VelvetRose, contentColor = Color.White) {
                                        Text("NEW")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = "Check for App Updates",
                                tint = if (appUpdateInfo?.isUpdateAvailable == true) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = AntiqueGold
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = currentNavigationTab == 0,
                    onClick = { currentNavigationTab = 0 },
                    icon = {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = localizedStringResource(R.string.nav_feed))
                    },
                    label = { Text(localizedStringResource(R.string.nav_feed), fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DeepMidnight,
                        selectedTextColor = AntiqueGold,
                        indicatorColor = AntiqueGold,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_tab_feed")
                )

                NavigationBarItem(
                    selected = currentNavigationTab == 1,
                    onClick = { currentNavigationTab = 1 },
                    icon = {
                        Icon(Icons.Default.Search, contentDescription = localizedStringResource(R.string.nav_explore))
                    },
                    label = { Text(localizedStringResource(R.string.nav_explore), fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DeepMidnight,
                        selectedTextColor = AntiqueGold,
                        indicatorColor = AntiqueGold,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_tab_explore")
                )

                NavigationBarItem(
                    selected = currentNavigationTab == 2,
                    onClick = { currentNavigationTab = 2 },
                    icon = {
                        Icon(Icons.Default.AutoAwesome, contentDescription = localizedStringResource(R.string.nav_ai_studio))
                    },
                    label = { Text(localizedStringResource(R.string.nav_ai_studio), fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DeepMidnight,
                        selectedTextColor = AntiqueGold,
                        indicatorColor = AntiqueGold,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_tab_ai")
                )

                NavigationBarItem(
                    selected = currentNavigationTab == 3,
                    onClick = { currentNavigationTab = 3 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (downloadedCount > 0) {
                                    Badge(containerColor = AntiqueGold, contentColor = DeepMidnight) {
                                        Text("$downloadedCount", fontSize = 9.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = localizedStringResource(R.string.nav_vault))
                        }
                    },
                    label = { Text(localizedStringResource(R.string.nav_vault), fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DeepMidnight,
                        selectedTextColor = AntiqueGold,
                        indicatorColor = AntiqueGold,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_tab_offline")
                )

                NavigationBarItem(
                    selected = currentNavigationTab == 4,
                    onClick = { currentNavigationTab = 4 },
                    icon = {
                        Icon(Icons.Default.Person, contentDescription = localizedStringResource(R.string.nav_profile))
                    },
                    label = { Text(localizedStringResource(R.string.nav_profile), fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DeepMidnight,
                        selectedTextColor = AntiqueGold,
                        indicatorColor = AntiqueGold,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_tab_profile")
                )
            }
        },
        floatingActionButton = {
            if (currentNavigationTab == 0) {
                FloatingActionButton(
                    onClick = { currentNavigationTab = 2 },
                    containerColor = VelvetRose,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_compose")
                ) {
                    Icon(
                        imageVector = Icons.Default.Create,
                        contentDescription = "Compose & AI Auto-Post",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentNavigationTab) {
                0 -> FeedScreen(
                    viewModel = viewModel,
                    audioReciter = audioReciter,
                    onNavigateToAiStudio = { currentNavigationTab = 2 },
                    onNavigateToSearch = { currentNavigationTab = 1 },
                    onOpen3DSanctuary = { showMehfil3D = true }
                )
                1 -> ExploreScreen(
                    viewModel = viewModel,
                    audioReciter = audioReciter,
                    onNavigateToAiStudio = { currentNavigationTab = 2 }
                )
                2 -> AiStudioScreen(
                    viewModel = viewModel,
                    audioReciter = audioReciter
                )
                3 -> OfflineScreen(
                    viewModel = viewModel,
                    audioReciter = audioReciter,
                    onNavigateToAiStudio = { currentNavigationTab = 2 }
                )
                4 -> ProfileScreen(
                    viewModel = viewModel,
                    audioReciter = audioReciter,
                    onNavigateToAiStudio = { currentNavigationTab = 2 }
                )
            }

            // Deep Link Details Dialog
            if (selectedDetail != null) {
                val detail = selectedDetail!!
                ShayariDetailDialog(
                    shayari = detail,
                    onDismiss = { viewModel.closeShayariDetail() },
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
                                Toast.makeText(ctx, "Widget pinned to home screen!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(ctx, "Widget ready! Long press home screen to add.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onAnalyzeWithGemini = { shayariToAnalyze ->
                        viewModel.analyzeWithHighThinking(shayariToAnalyze.lines, shayariToAnalyze.language)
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

            // FCM Configuration & Test Dialog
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
                        viewModel.openShayariDetailById("daily_pick")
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

            // Poetry Display Readability Settings Dialog
            if (showSettingsDialog) {
                PoetrySettingsDialog(
                    initialFontSizeSp = poetryFontSizeSp,
                    initialLineHeightMult = poetryLineHeightMult,
                    initialFontFamily = poetryFontFamilyType,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleDarkTheme,
                    onDismiss = { showSettingsDialog = false },
                    onApplySettings = { newSize, newMult, newFont ->
                        viewModel.updatePoetryDisplaySettings(context, newSize, newMult, newFont)
                        Toast.makeText(context, "Readability preferences applied!", Toast.LENGTH_SHORT).show()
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
                        currentNavigationTab = 2
                    }
                )
            }
        }
    }
}
