package com.garantiavault.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.ui.theme.ChartAppliances
import com.garantiavault.app.ui.theme.ChartElectronics
import com.garantiavault.app.ui.theme.ChartHome
import com.garantiavault.app.ui.theme.ChartOther
import com.garantiavault.app.ui.theme.ChartTools
import com.garantiavault.app.ui.theme.ChartVehicle

fun AssetCategory.icon(): ImageVector = when (this) {
    AssetCategory.ELECTRONICS -> Icons.Rounded.Devices
    AssetCategory.APPLIANCES -> Icons.Rounded.Kitchen
    AssetCategory.VEHICLE -> Icons.Rounded.DirectionsCar
    AssetCategory.HOME -> Icons.Rounded.Home
    AssetCategory.TOOLS -> Icons.Rounded.Build
    AssetCategory.OTHER -> Icons.Rounded.Category
}

fun AssetCategory.chartColor(): Color = when (this) {
    AssetCategory.ELECTRONICS -> ChartElectronics
    AssetCategory.APPLIANCES -> ChartAppliances
    AssetCategory.VEHICLE -> ChartVehicle
    AssetCategory.HOME -> ChartHome
    AssetCategory.TOOLS -> ChartTools
    AssetCategory.OTHER -> ChartOther
}

@Composable
fun CategoryIconBadge(
    category: AssetCategory,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val accent = category.chartColor()
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = category.icon(),
            contentDescription = category.displayNamePt,
            tint = accent,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}
