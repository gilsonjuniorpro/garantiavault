package com.garantiavault.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.garantiavault.app.data.network.LatencyMode
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.model.WarrantyStatus
import com.garantiavault.app.ui.assets.AssetsListScreen
import com.garantiavault.app.ui.assets.AssetsListViewModel
import com.garantiavault.app.ui.calendar.CalendarScreen
import com.garantiavault.app.ui.calendar.CalendarViewModel
import com.garantiavault.app.ui.components.DemoModeBottomSheet
import com.garantiavault.app.ui.dashboard.DashboardScreen
import com.garantiavault.app.ui.dashboard.DashboardViewModel
import com.garantiavault.app.ui.detail.AssetDetailScreen
import com.garantiavault.app.ui.detail.AssetDetailViewModel
import com.garantiavault.app.ui.form.AssetFormScreen
import com.garantiavault.app.ui.form.AssetFormViewModel
import com.garantiavault.app.ui.health.VaultHealthScreen
import com.garantiavault.app.ui.health.VaultHealthViewModel
import com.garantiavault.app.ui.insights.InsightsScreen
import com.garantiavault.app.ui.insights.InsightsViewModel
import com.garantiavault.app.ui.maintenance.MaintenanceScreen
import com.garantiavault.app.ui.maintenance.MaintenanceViewModel
import com.garantiavault.app.ui.settings.SettingsScreen
import com.garantiavault.app.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarantiaVaultApp(container: AppContainer) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val demoConfig by container.networkSimulator.config.collectAsStateWithLifecycle()
    var showDemoSheet by remember { mutableStateOf(false) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val currentTopLevel = TopLevelDestination.entries.firstOrNull { it.route == currentRoute }

    // ViewModels das abas principais vivem no escopo da Activity para preservar estado entre abas
    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.factory(container)
    )
    val assetsListViewModel: AssetsListViewModel = viewModel(
        factory = AssetsListViewModel.factory(container)
    )
    val maintenanceViewModel: MaintenanceViewModel = viewModel(
        factory = MaintenanceViewModel.factory(container)
    )

    val showSnackbar: (String, (() -> Unit)?) -> Unit = { message, retryAction ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (retryAction != null) "Tentar novamente" else null,
                duration = if (retryAction != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                retryAction?.invoke()
            }
        }
    }

    val navigateToTopLevel: (TopLevelDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (showDemoSheet) {
        DemoModeBottomSheet(
            config = demoConfig,
            onSelectLatency = { mode ->
                container.networkSimulator.setLatencyMode(mode)
                showSnackbar("Latência simulada: ${mode.labelPt}", null)
            },
            onToggleSimulateError = { enabled ->
                container.networkSimulator.setSimulateNextError(enabled)
                if (enabled) {
                    showSnackbar("A próxima requisição irá falhar para teste de recuperação.", null)
                }
            },
            onResetDemoData = {
                scope.launch {
                    runCatching { container.assetRepository.resetDemoData() }
                        .onSuccess {
                            container.notifyDataChanged()
                            showSnackbar("Dados de exemplo restaurados com sucesso.", null)
                        }
                        .onFailure { error ->
                            showSnackbar(
                                error.message ?: "Erro ao resetar dados de exemplo."
                            ) {
                                scope.launch {
                                    runCatching { container.assetRepository.resetDemoData() }
                                        .onSuccess { container.notifyDataChanged() }
                                }
                            }
                        }
                }
            },
            onDismiss = { showDemoSheet = false }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (currentTopLevel != null) {
                TopAppBar(
                    title = {
                        Text(
                            text = currentTopLevel.topBarTitlePt,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        val hasCustomDemoFlag = demoConfig.simulateNextError ||
                            demoConfig.latencyMode != LatencyMode.NORMAL
                        IconButton(onClick = { showDemoSheet = true }) {
                            BadgedBox(
                                badge = {
                                    if (hasCustomDemoFlag) {
                                        Badge(containerColor = MaterialTheme.colorScheme.error)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = "Modo Demo"
                                )
                            }
                        }
                        IconButton(onClick = { navController.navigate(NavRoutes.CALENDAR) }) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Agenda do Cofre"
                            )
                        }
                        IconButton(onClick = { navController.navigate(NavRoutes.INSIGHTS) }) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = "Análises e TCO"
                            )
                        }
                        IconButton(onClick = { navController.navigate(NavRoutes.SETTINGS) }) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Configurações"
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (currentTopLevel != null) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentTopLevel == dest,
                            onClick = { navigateToTopLevel(dest) },
                            icon = { Icon(dest.icon, contentDescription = dest.labelPt) },
                            label = { Text(dest.labelPt) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentTopLevel != null) {
                FloatingActionButton(
                    onClick = { navController.navigate(NavRoutes.ASSET_NEW) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Adicionar bem")
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = if (currentTopLevel != null) {
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = contentModifier) {
            NavHost(
                navController = navController,
                startDestination = NavRoutes.DASHBOARD
            ) {
                composable(NavRoutes.DASHBOARD) {
                    DashboardScreen(
                        viewModel = dashboardViewModel,
                        onAddAssetViaInvoice = { navController.navigate(NavRoutes.ASSET_NEW) },
                        onOpenAssetDetail = { id -> navController.navigate(NavRoutes.assetDetail(id)) },
                        onNavigateToAssets = {
                            assetsListViewModel.applyWarrantyStatusFilter(null)
                            navigateToTopLevel(TopLevelDestination.ASSETS)
                        },
                        onNavigateToExpiringAssets = {
                            assetsListViewModel.applyWarrantyStatusFilter(WarrantyStatus.EXPIRING_SOON)
                            navigateToTopLevel(TopLevelDestination.ASSETS)
                        },
                        onNavigateToMaintenance = { navigateToTopLevel(TopLevelDestination.MAINTENANCE) },
                        onOpenInsights = { navController.navigate(NavRoutes.INSIGHTS) },
                        onOpenVaultHealth = { navController.navigate(NavRoutes.VAULT_HEALTH) },
                        onShowSnackbar = showSnackbar
                    )
                }

                composable(NavRoutes.ASSETS) {
                    AssetsListScreen(
                        viewModel = assetsListViewModel,
                        onOpenAssetDetail = { id -> navController.navigate(NavRoutes.assetDetail(id)) },
                        onAddAsset = { navController.navigate(NavRoutes.ASSET_NEW) },
                        onShowSnackbar = showSnackbar
                    )
                }

                composable(NavRoutes.MAINTENANCE) {
                    MaintenanceScreen(
                        viewModel = maintenanceViewModel,
                        onOpenAssetDetail = { id -> navController.navigate(NavRoutes.assetDetail(id)) },
                        onShowSnackbar = showSnackbar
                    )
                }

                composable(NavRoutes.ASSET_NEW) {
                    val formViewModel: AssetFormViewModel = viewModel(
                        factory = AssetFormViewModel.factory(container, assetId = null)
                    )
                    AssetFormScreen(
                        viewModel = formViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onSavedSuccess = { savedId, _ ->
                            showSnackbar("Bem salvo no cofre com sucesso!", null)
                            navController.navigate(NavRoutes.assetDetail(savedId)) {
                                popUpTo(NavRoutes.ASSET_NEW) { inclusive = true }
                            }
                        },
                        onShowSnackbar = showSnackbar
                    )
                }

                composable(
                    route = NavRoutes.ASSET_EDIT,
                    arguments = listOf(navArgument("assetId") { type = NavType.StringType })
                ) { entry ->
                    val assetId = entry.arguments?.getString("assetId")
                    val formViewModel: AssetFormViewModel = viewModel(
                        key = "edit_$assetId",
                        factory = AssetFormViewModel.factory(container, assetId = assetId)
                    )
                    AssetFormScreen(
                        viewModel = formViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onSavedSuccess = { _, _ ->
                            showSnackbar("Alterações salvas com sucesso!", null)
                            navController.popBackStack()
                        },
                        onShowSnackbar = showSnackbar
                    )
                }

                composable(
                    route = NavRoutes.ASSET_DETAIL,
                    arguments = listOf(navArgument("assetId") { type = NavType.StringType })
                ) { entry ->
                    val assetId = entry.arguments?.getString("assetId").orEmpty()
                    val detailViewModel: AssetDetailViewModel = viewModel(
                        key = "detail_$assetId",
                        factory = AssetDetailViewModel.factory(container, assetId = assetId)
                    )
                    AssetDetailScreen(
                        viewModel = detailViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onEditAsset = { id -> navController.navigate(NavRoutes.assetEdit(id)) },
                        onOpenDuplicatedAsset = { newId -> navController.navigate(NavRoutes.assetDetail(newId)) },
                        onShowSnackbar = showSnackbar
                    )
                }

                composable(NavRoutes.SETTINGS) {
                    val settingsViewModel: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.factory(container)
                    )
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onShowSnackbar = { msg -> showSnackbar(msg, null) }
                    )
                }

                composable(NavRoutes.INSIGHTS) {
                    val insightsViewModel: InsightsViewModel = viewModel(
                        factory = InsightsViewModel.factory(container)
                    )
                    InsightsScreen(
                        viewModel = insightsViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenAssetDetail = { id -> navController.navigate(NavRoutes.assetDetail(id)) }
                    )
                }

                composable(NavRoutes.VAULT_HEALTH) {
                    val healthViewModel: VaultHealthViewModel = viewModel(
                        factory = VaultHealthViewModel.factory(container)
                    )
                    VaultHealthScreen(
                        viewModel = healthViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenAssetDetail = { id -> navController.navigate(NavRoutes.assetDetail(id)) }
                    )
                }

                composable(NavRoutes.CALENDAR) {
                    val calendarViewModel: CalendarViewModel = viewModel(
                        factory = CalendarViewModel.factory(container)
                    )
                    CalendarScreen(
                        viewModel = calendarViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenAssetDetail = { id -> navController.navigate(NavRoutes.assetDetail(id)) }
                    )
                }
            }
        }
    }
}
