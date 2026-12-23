package com.example.ui.navigation

/**
 * Top-level Jetpack Compose Navigation destinations for Kavya Setu.
 * Streamlined to 5 Material Design 3 primary destinations:
 * Feed, Explore, Library (merged Favorites + Offline Vault), AI Studio, and Profile.
 */
enum class KavyaNavDestination(
    val route: String,
    val analyticsName: String,
    val testTag: String
) {
    FEED(route = "feed", analyticsName = "feed", testTag = "nav_tab_feed"),
    EXPLORE(route = "explore", analyticsName = "explore_search", testTag = "nav_tab_explore"),
    LIBRARY(route = "library", analyticsName = "library_hub", testTag = "nav_tab_library"),
    AI_STUDIO(route = "ai_studio", analyticsName = "ai_studio", testTag = "nav_tab_ai"),
    PROFILE(route = "profile", analyticsName = "profile", testTag = "nav_tab_profile");

    companion object {
        const val LEGACY_FAVORITES_ROUTE = "favorites"
        const val LEGACY_VAULT_ROUTE = "vault"

        fun fromRoute(route: String?): KavyaNavDestination = when (route) {
            LEGACY_FAVORITES_ROUTE, LEGACY_VAULT_ROUTE, LIBRARY.route -> LIBRARY
            else -> entries.firstOrNull { it.route == route } ?: FEED
        }
    }
}
