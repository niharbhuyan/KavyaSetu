package com.example.ui.navigation

/**
 * Top-level Jetpack Compose Navigation destinations for Kavya Setu,
 * including the dedicated offline Favorites tab.
 */
enum class KavyaNavDestination(
    val route: String,
    val analyticsName: String,
    val testTag: String
) {
    FEED(route = "feed", analyticsName = "feed", testTag = "nav_tab_feed"),
    EXPLORE(route = "explore", analyticsName = "explore_search", testTag = "nav_tab_explore"),
    FAVORITES(route = "favorites", analyticsName = "favorites_offline", testTag = "nav_tab_favorites"),
    AI_STUDIO(route = "ai_studio", analyticsName = "ai_studio", testTag = "nav_tab_ai"),
    VAULT(route = "vault", analyticsName = "offline_vault", testTag = "nav_tab_offline"),
    PROFILE(route = "profile", analyticsName = "profile", testTag = "nav_tab_profile");

    companion object {
        fun fromRoute(route: String?): KavyaNavDestination =
            entries.firstOrNull { it.route == route } ?: FEED
    }
}
