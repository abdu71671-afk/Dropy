package com.droply.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.droply.app.R

const val ONBOARDING_ROUTE = "onboarding"
const val SEARCH_ROUTE = "deep_search"
const val COLLECTION_DETAIL_ROUTE = "collection_detail/{collectionId}"
const val ITEM_DETAIL_ROUTE = "item_detail/{itemId}"
const val SMART_RULES_ROUTE = "smart_rules"
const val VAULT_ROUTE = "private_vault"
const val STORAGE_ROUTE = "storage_duplicates"
const val TRASH_ROUTE = "trash"

fun collectionDetailRoute(collectionId: String): String = "collection_detail/$collectionId"
fun itemDetailRoute(itemId: String): String = "item_detail/$itemId"

sealed class DroplyTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    data object Home : DroplyTab(
        route = "tab_home",
        labelRes = R.string.tab_home,
        icon = Icons.Rounded.Home
    )

    data object Collections : DroplyTab(
        route = "tab_collections",
        labelRes = R.string.tab_collections,
        icon = Icons.Rounded.Folder
    )

    data object Triage : DroplyTab(
        route = "tab_triage",
        labelRes = R.string.tab_triage,
        icon = Icons.Rounded.Inbox
    )

    data object Settings : DroplyTab(
        route = "tab_settings",
        labelRes = R.string.tab_settings,
        icon = Icons.Rounded.Settings
    )

    companion object {
        val all: List<DroplyTab> = listOf(Home, Collections, Triage, Settings)
    }
}
