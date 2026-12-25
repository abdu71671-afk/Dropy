package com.droply.app.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.droply.app.data.local.db.DroplyDatabase
import com.droply.app.data.local.prefs.UserPreferences
import com.droply.app.data.local.prefs.UserPreferencesRepository
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.usecase.BackupExportUseCase
import com.droply.app.domain.usecase.BackupImportUseCase
import com.droply.app.ui.screens.collections.CollectionDetailScreen
import com.droply.app.ui.screens.collections.CollectionsScreen
import com.droply.app.ui.screens.detail.ItemDetailScreen
import com.droply.app.ui.screens.home.HomeScreen
import com.droply.app.ui.screens.home.HomeViewModel
import com.droply.app.ui.screens.onboarding.OnboardingScreen
import com.droply.app.ui.screens.rules.SmartRulesScreen
import com.droply.app.ui.screens.search.SearchScreen
import com.droply.app.ui.screens.settings.SettingsScreen
import com.droply.app.ui.screens.storage.StorageAndDuplicatesScreen
import com.droply.app.ui.screens.trash.TrashScreen
import com.droply.app.ui.screens.triage.TriageScreen
import com.droply.app.ui.screens.vault.PrivateVaultScreen
import com.droply.app.ui.theme.DroplyThemeDefaults

@Composable
fun DroplyNavGraph(
    database: DroplyDatabase,
    repository: DropRepository,
    preferencesRepository: UserPreferencesRepository,
    backupExportUseCase: BackupExportUseCase,
    backupImportUseCase: BackupImportUseCase,
    userPreferences: UserPreferences,
    onboardingCompleted: Boolean
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route

    val showBottomBar = currentRoute in DroplyTab.all.map { it.route }

    val startDestination = remember(onboardingCompleted) {
        if (onboardingCompleted) DroplyTab.Home.route else ONBOARDING_ROUTE
    }

    val unsortedCount by database.dropItemDao().observeUnsortedCount().collectAsState(initial = 0)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = DroplyThemeDefaults.colors.surface1,
                    tonalElevation = 0.dp
                ) {
                    DroplyTab.all.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (tab == DroplyTab.Triage && unsortedCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                                Text(text = unsortedCount.toString())
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showBottomBar) innerPadding else PaddingValues(0.dp))
        ) {
            composable(ONBOARDING_ROUTE) {
                OnboardingScreen(
                    onCompleteSuspend = {
                        preferencesRepository.setOnboardingCompleted(true)
                    },
                    onNavigateHome = {
                        navController.navigate(DroplyTab.Home.route) {
                            popUpTo(ONBOARDING_ROUTE) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(DroplyTab.Home.route) {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(
                        repository = repository,
                        preferencesRepository = preferencesRepository
                    )
                )
                HomeScreen(
                    viewModel = homeViewModel,
                    languageCode = userPreferences.languageCode,
                    onOpenDetail = { itemId ->
                        navController.navigate(itemDetailRoute(itemId))
                    },
                    onOpenDeepSearch = {
                        navController.navigate(SEARCH_ROUTE)
                    }
                )
            }
            composable(DroplyTab.Collections.route) {
                CollectionsScreen(
                    repository = repository,
                    onOpenCollection = { colId ->
                        navController.navigate(collectionDetailRoute(colId))
                    },
                    onOpenVault = {
                        navController.navigate(VAULT_ROUTE)
                    }
                )
            }
            composable(DroplyTab.Triage.route) {
                TriageScreen(
                    repository = repository,
                    onOpenDetail = { itemId ->
                        navController.navigate(itemDetailRoute(itemId))
                    }
                )
            }
            composable(DroplyTab.Settings.route) {
                SettingsScreen(
                    preferencesRepository = preferencesRepository,
                    userPreferences = userPreferences,
                    backupExportUseCase = backupExportUseCase,
                    backupImportUseCase = backupImportUseCase,
                    onOpenRules = { navController.navigate(SMART_RULES_ROUTE) },
                    onOpenVault = { navController.navigate(VAULT_ROUTE) },
                    onOpenStorage = { navController.navigate(STORAGE_ROUTE) },
                    onOpenTrash = { navController.navigate(TRASH_ROUTE) }
                )
            }
            composable(SEARCH_ROUTE) {
                SearchScreen(
                    repository = repository,
                    directLinkOpen = userPreferences.directLinkOpen,
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { itemId ->
                        navController.navigate(itemDetailRoute(itemId))
                    }
                )
            }
            composable(
                route = COLLECTION_DETAIL_ROUTE,
                arguments = listOf(navArgument("collectionId") { type = NavType.StringType })
            ) { entry ->
                val colId = entry.arguments?.getString("collectionId").orEmpty()
                CollectionDetailScreen(
                    collectionId = colId,
                    repository = repository,
                    directLinkOpen = userPreferences.directLinkOpen,
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { itemId ->
                        navController.navigate(itemDetailRoute(itemId))
                    }
                )
            }
            composable(
                route = ITEM_DETAIL_ROUTE,
                arguments = listOf(navArgument("itemId") { type = NavType.StringType })
            ) { entry ->
                val itemId = entry.arguments?.getString("itemId").orEmpty()
                ItemDetailScreen(
                    itemId = itemId,
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(SMART_RULES_ROUTE) {
                SmartRulesScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(VAULT_ROUTE) {
                PrivateVaultScreen(
                    repository = repository,
                    preferencesRepository = preferencesRepository,
                    userPreferences = userPreferences,
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { itemId ->
                        navController.navigate(itemDetailRoute(itemId))
                    }
                )
            }
            composable(STORAGE_ROUTE) {
                StorageAndDuplicatesScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { itemId ->
                        navController.navigate(itemDetailRoute(itemId))
                    }
                )
            }
            composable(TRASH_ROUTE) {
                TrashScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
