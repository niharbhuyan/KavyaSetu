package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.MainViewModel
import com.example.ui.components.AudioReciter
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.VelvetRose
import com.example.util.localizedStringResource

enum class LibrarySubTab {
    FAVORITES,
    OFFLINE_VAULT
}

/**
 * Unified Library hub merging Favorites (bookmarks, likes, custom folders) and
 * Offline Vault (sync queue, device cache, offline simulation) under one clean tab.
 */
@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    audioReciter: AudioReciter,
    initialSubTab: LibrarySubTab = LibrarySubTab.FAVORITES,
    onBrowseFeed: () -> Unit,
    onNavigateToAiStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val savedShayaris by viewModel.savedShayaris.collectAsStateWithLifecycle()
    val downloadedCount by viewModel.downloadedCount.collectAsStateWithLifecycle()
    var activeSubTab by remember { mutableStateOf(initialSubTab) }

    LaunchedEffect(initialSubTab) {
        activeSubTab = initialSubTab
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("library_screen_root"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Sleek Animated Segmented Switcher (Favorites | Offline Vault)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.3f)),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LibrarySegmentTab(
                    label = "${localizedStringResource(R.string.library_tab_favorites)} (${savedShayaris.size})",
                    icon = Icons.Default.Bookmark,
                    selected = activeSubTab == LibrarySubTab.FAVORITES,
                    accentColor = AntiqueGold,
                    selectedContentColor = DeepMidnight,
                    onClick = { activeSubTab = LibrarySubTab.FAVORITES },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_segment_favorites")
                )
                LibrarySegmentTab(
                    label = "${localizedStringResource(R.string.library_tab_vault)} ($downloadedCount)",
                    icon = Icons.Default.CloudDownload,
                    selected = activeSubTab == LibrarySubTab.OFFLINE_VAULT,
                    accentColor = VelvetRose,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = { activeSubTab = LibrarySubTab.OFFLINE_VAULT },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_segment_vault")
                )
            }
        }

        AnimatedContent(
            targetState = activeSubTab,
            transitionSpec = {
                val direction = if (targetState == LibrarySubTab.OFFLINE_VAULT) 1 else -1
                (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                    slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { width -> direction * (width / 10) })
                    .togetherWith(
                        fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                            slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { width -> -direction * (width / 10) }
                    )
            },
            label = "library_subtab_transition",
            modifier = Modifier.weight(1f)
        ) { subTab ->
            when (subTab) {
                LibrarySubTab.FAVORITES -> FavoritesScreen(
                    viewModel = viewModel,
                    audioReciter = audioReciter,
                    onBrowseFeed = onBrowseFeed,
                    onNavigateToAiStudio = onNavigateToAiStudio
                )
                LibrarySubTab.OFFLINE_VAULT -> OfflineScreen(
                    viewModel = viewModel,
                    audioReciter = audioReciter,
                    onNavigateToAiStudio = onNavigateToAiStudio
                )
            }
        }
    }
}

@Composable
private fun LibrarySegmentTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    selectedContentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor else androidx.compose.ui.graphics.Color.Transparent,
        tonalElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
