package com.garantiavault.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.ui.graphics.vector.ImageVector

object NavRoutes {
    const val DASHBOARD = "dashboard"
    const val ASSETS = "assets"
    const val MAINTENANCE = "maintenance"
    const val ASSET_NEW = "asset/new"
    const val ASSET_EDIT = "asset/edit/{assetId}"
    const val ASSET_DETAIL = "asset/detail/{assetId}"
    const val SETTINGS = "settings"
    const val INSIGHTS = "insights"
    const val VAULT_HEALTH = "vault_health"
    const val CALENDAR = "calendar"

    fun assetEdit(assetId: String): String = "asset/edit/$assetId"
    fun assetDetail(assetId: String): String = "asset/detail/$assetId"
}

enum class TopLevelDestination(
    val route: String,
    val labelPt: String,
    val topBarTitlePt: String,
    val icon: ImageVector
) {
    DASHBOARD(
        route = NavRoutes.DASHBOARD,
        labelPt = "Dashboard",
        topBarTitlePt = "GarantiaVault",
        icon = Icons.Rounded.Dashboard
    ),
    ASSETS(
        route = NavRoutes.ASSETS,
        labelPt = "Meus Bens",
        topBarTitlePt = "Meus Bens",
        icon = Icons.Rounded.Inventory2
    ),
    MAINTENANCE(
        route = NavRoutes.MAINTENANCE,
        labelPt = "Manutenções",
        topBarTitlePt = "Manutenções",
        icon = Icons.Rounded.Build
    )
}
