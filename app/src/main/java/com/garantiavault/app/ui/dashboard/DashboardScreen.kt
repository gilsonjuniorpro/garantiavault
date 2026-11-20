package com.garantiavault.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garantiavault.app.domain.rules.AttentionItem
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.ui.components.CategoryDistributionChart
import com.garantiavault.app.ui.components.DashboardSkeleton
import com.garantiavault.app.ui.components.EmptyStateView
import com.garantiavault.app.ui.components.ErrorStateCard
import com.garantiavault.app.ui.components.LogMaintenanceBottomSheet
import com.garantiavault.app.ui.theme.LocalVaultStatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAddAssetViaInvoice: () -> Unit,
    onOpenAssetDetail: (String) -> Unit,
    onNavigateToAssets: () -> Unit,
    onNavigateToExpiringAssets: () -> Unit,
    onNavigateToMaintenance: () -> Unit,
    onOpenInsights: () -> Unit = {},
    onOpenVaultHealth: () -> Unit = {},
    onShowSnackbar: (message: String, retryAction: (() -> Unit)?) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingCompletion by remember { mutableStateOf<AttentionItem.PendingMaintenance?>(null) }

    LaunchedEffect(state.snackbarEvent) {
        val event = state.snackbarEvent ?: return@LaunchedEffect
        onShowSnackbar(
            event.message,
            if (event.isRetryableError) ({ viewModel.loadDashboard() }) else null
        )
        viewModel.consumeSnackbar()
    }

    pendingCompletion?.let { item ->
        LogMaintenanceBottomSheet(
            assetName = item.assetName,
            plan = item.plan,
            onConfirm = { log ->
                pendingCompletion = null
                viewModel.completeMaintenance(item.assetId, log)
            },
            onDismiss = { pendingCompletion = null }
        )
    }

    when {
        state.isLoading -> DashboardSkeleton()
        state.errorMessage != null -> ErrorStateCard(
            message = state.errorMessage.orEmpty(),
            onRetry = { viewModel.loadDashboard() }
        )
        else -> {
            val statusColors = LocalVaultStatusColors.current

            PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = { viewModel.loadDashboard(showSkeleton = true) },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Grid 2x2 de KPIs
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KpiCard(
                                title = "Patrimônio Protegido",
                                value = CurrencyFormatter.formatBrl(state.totalPatrimonyCents),
                                subtitle = "${state.totalAssetsCount} bens no cofre",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                accentColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                onClick = onNavigateToAssets,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Garantias Ativas",
                                value = state.activeWarrantiesCount.toString(),
                                subtitle = "cobertura vigente",
                                icon = Icons.Rounded.Shield,
                                accentColor = statusColors.active,
                                containerColor = statusColors.activeContainer.copy(alpha = 0.48f),
                                onClick = onNavigateToAssets,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KpiCard(
                                title = "Vencendo em 30 dias",
                                value = state.expiringSoonCount.toString(),
                                subtitle = if (state.expiringSoonCount == 1) "garantia próxima" else "garantias próximas",
                                icon = Icons.Rounded.Schedule,
                                accentColor = statusColors.warning,
                                containerColor = statusColors.warningContainer.copy(alpha = 0.55f),
                                onClick = onNavigateToExpiringAssets,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Manutenções Pendentes",
                                value = state.pendingMaintenanceCount.toString(),
                                subtitle = if (state.overdueMaintenanceCount > 0) {
                                    "${state.overdueMaintenanceCount} atrasada(s)"
                                } else {
                                    "próximos 30 dias"
                                },
                                icon = Icons.Rounded.Build,
                                accentColor = statusColors.danger,
                                containerColor = statusColors.dangerContainer.copy(alpha = 0.52f),
                                onClick = onNavigateToMaintenance,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // CTA de destaque: "+ Adicionar Bem via Nota Fiscal"
                item {
                    Surface(
                        onClick = onAddAssetViaInvoice,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primary,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DocumentScanner,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "+ Adicionar Bem via Nota Fiscal",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "Extraia dados automaticamente ou teste com notas de exemplo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                // Seção Atenção Imediata
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Atenção Imediata",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (state.immediateAttention.isNotEmpty()) {
                            Surface(
                                color = statusColors.dangerContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${state.immediateAttention.size} pendências",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColors.danger,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (state.immediateAttention.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            EmptyStateView(
                                icon = Icons.Rounded.CheckCircle,
                                title = "Tudo em dia no seu cofre",
                                description = "Nenhuma garantia vencendo nos próximos 30 dias e nenhuma manutenção atrasada."
                            )
                        }
                    }
                } else {
                    items(
                        items = state.immediateAttention,
                        key = { item ->
                            when (item) {
                                is AttentionItem.ExpiringWarranty -> "w_${item.assetId}"
                                is AttentionItem.PendingMaintenance -> "m_${item.plan.id}"
                            }
                        }
                    ) { item ->
                        AttentionCard(
                            item = item,
                            onOpenAsset = { onOpenAssetDetail(item.assetId) },
                            onQuickComplete = { maintenance -> pendingCompletion = maintenance }
                        )
                    }
                }

                // Gráfico de distribuição patrimonial por categoria (Compose Canvas)
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Distribuição Patrimonial por Categoria",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                            CategoryDistributionChart(
                                slices = state.categorySlices,
                                totalPatrimonyCents = state.totalPatrimonyCents
                            )
                        }
                    }
                }

                // Banner interativo de Análises e TCO
                item {
                    Card(
                        onClick = onOpenInsights,
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Análises Financeiras e TCO",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${state.coverageRatioPercent}% coberto • ${CurrencyFormatter.formatBrl(state.totalMaintenanceSpentCents)} em manutenções",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Abrir Análises",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Card interativo de Saúde do Cofre
                item {
                    Card(
                        onClick = onOpenVaultHealth,
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saúde do Cofre • ${state.vaultHealthScore}/100",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${state.vaultHealthGradePt} • Veja ações recomendadas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Abrir Saúde do Cofre",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AttentionCard(
    item: AttentionItem,
    onOpenAsset: () -> Unit,
    onQuickComplete: (AttentionItem.PendingMaintenance) -> Unit
) {
    val statusColors = LocalVaultStatusColors.current
    val accent = if (item.isCritical) statusColors.danger else statusColors.warning
    val badgeBg = if (item.isCritical) statusColors.dangerContainer else statusColors.warningContainer
    val icon = when (item) {
        is AttentionItem.ExpiringWarranty -> Icons.Rounded.WarningAmber
        is AttentionItem.PendingMaintenance -> Icons.Rounded.Build
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAsset)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent,
                    fontWeight = FontWeight.Medium
                )
            }

            when (item) {
                is AttentionItem.PendingMaintenance -> {
                    FilledTonalButton(
                        onClick = { onQuickComplete(item) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = badgeBg,
                            contentColor = accent
                        )
                    ) {
                        Text("Concluir", style = MaterialTheme.typography.labelMedium)
                    }
                }
                is AttentionItem.ExpiringWarranty -> {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Abrir detalhes",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
