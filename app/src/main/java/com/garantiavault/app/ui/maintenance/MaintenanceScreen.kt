package com.garantiavault.app.ui.maintenance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garantiavault.app.domain.rules.CompletedMaintenanceItem
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.domain.rules.MaintenanceUrgency
import com.garantiavault.app.domain.rules.ScheduledMaintenanceItem
import com.garantiavault.app.domain.rules.WarrantyCalculator
import com.garantiavault.app.ui.components.EmptyStateView
import com.garantiavault.app.ui.components.ErrorStateCard
import com.garantiavault.app.ui.components.LogMaintenanceBottomSheet
import com.garantiavault.app.ui.components.MaintenanceListSkeleton
import com.garantiavault.app.ui.theme.LocalVaultStatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceScreen(
    viewModel: MaintenanceViewModel,
    onOpenAssetDetail: (String) -> Unit,
    onShowSnackbar: (message: String, retryAction: (() -> Unit)?) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var itemToComplete by remember { mutableStateOf<ScheduledMaintenanceItem?>(null) }

    LaunchedEffect(state.snackbarEvent) {
        val event = state.snackbarEvent ?: return@LaunchedEffect
        onShowSnackbar(
            event.message,
            if (event.isRetryableError) ({ viewModel.loadMaintenance() }) else null
        )
        viewModel.consumeSnackbar()
    }

    itemToComplete?.let { item ->
        LogMaintenanceBottomSheet(
            assetName = item.assetName,
            plan = item.plan,
            onConfirm = { log ->
                itemToComplete = null
                viewModel.completeMaintenance(item.assetId, log)
            },
            onDismiss = { itemToComplete = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::updateSearchQuery,
            placeholder = { Text("Buscar serviço, bem ou prestador...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.searchQuery.isNotBlank()) {
                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Limpar busca")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(MaintenanceFilter.entries) { filter ->
                FilterChip(
                    selected = state.activeFilter == filter,
                    onClick = { viewModel.selectFilter(filter) },
                    label = { Text(filter.labelPt) }
                )
            }
        }

        when {
            state.isLoading -> MaintenanceListSkeleton()
            state.errorMessage != null -> ErrorStateCard(
                message = state.errorMessage.orEmpty(),
                onRetry = { viewModel.loadMaintenance() }
            )
            state.overdue.isEmpty() &&
                state.dueSoon.isEmpty() &&
                state.upcoming.isEmpty() &&
                state.completedHistory.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Rounded.Build,
                    title = if (state.searchQuery.isNotBlank() || state.activeFilter != MaintenanceFilter.ALL) {
                        "Nenhuma manutenção encontrada"
                    } else {
                        "Nenhuma manutenção programada"
                    },
                    description = if (state.searchQuery.isNotBlank() || state.activeFilter != MaintenanceFilter.ALL) {
                        "Ajuste a busca ou selecione outro filtro para ver todas as manutenções."
                    } else {
                        "Adicione planos recorrentes nos seus bens para receber alertas antes do vencimento."
                    },
                    actionLabel = if (state.searchQuery.isNotBlank() || state.activeFilter != MaintenanceFilter.ALL) {
                        "Limpar filtros"
                    } else null,
                    onAction = if (state.searchQuery.isNotBlank() || state.activeFilter != MaintenanceFilter.ALL) {
                        {
                            viewModel.updateSearchQuery("")
                            viewModel.selectFilter(MaintenanceFilter.ALL)
                        }
                    } else null
                )
            }
            else -> {
                val statusColors = LocalVaultStatusColors.current

                PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = { viewModel.loadMaintenance(showSkeleton = true) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                item {
                    val upcomingEstimatedCents = (state.overdue + state.dueSoon)
                        .sumOf { it.plan.estimatedCostCents ?: 0L }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Estimado (próx. 30d)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = CurrencyFormatter.formatBrl(upcomingEstimatedCents),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Total já investido",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = CurrencyFormatter.formatBrl(state.totalSpentCents),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                // 1. Atrasadas
                if (state.overdue.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Atrasadas",
                            count = state.overdue.size,
                            icon = Icons.Rounded.WarningAmber,
                            accent = statusColors.danger
                        )
                    }
                    items(state.overdue, key = { "ov_${it.plan.id}" }) { item ->
                        ScheduledMaintenanceCard(
                            item = item,
                            accent = statusColors.danger,
                            badgeBg = statusColors.dangerContainer,
                            onOpenAsset = { onOpenAssetDetail(item.assetId) },
                            onComplete = { itemToComplete = item }
                        )
                    }
                }

                // 2. Próximos 30 dias
                if (state.dueSoon.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Próximos 30 dias",
                            count = state.dueSoon.size,
                            icon = Icons.Rounded.Event,
                            accent = statusColors.warning
                        )
                    }
                    items(state.dueSoon, key = { "soon_${it.plan.id}" }) { item ->
                        ScheduledMaintenanceCard(
                            item = item,
                            accent = statusColors.warning,
                            badgeBg = statusColors.warningContainer,
                            onOpenAsset = { onOpenAssetDetail(item.assetId) },
                            onComplete = { itemToComplete = item }
                        )
                    }
                }

                // 3. Futuras
                if (state.upcoming.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Futuras",
                            count = state.upcoming.size,
                            icon = Icons.Rounded.Build,
                            accent = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(state.upcoming, key = { "up_${it.plan.id}" }) { item ->
                        ScheduledMaintenanceCard(
                            item = item,
                            accent = MaterialTheme.colorScheme.primary,
                            badgeBg = MaterialTheme.colorScheme.primaryContainer,
                            onOpenAsset = { onOpenAssetDetail(item.assetId) },
                            onComplete = { itemToComplete = item }
                        )
                    }
                }

                // 4. Histórico Concluído
                if (state.completedHistory.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(
                                title = "Histórico Concluído",
                                count = state.completedHistory.size,
                                icon = Icons.Rounded.History,
                                accent = statusColors.active
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Total: ${CurrencyFormatter.formatBrl(state.totalSpentCents)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    items(state.completedHistory, key = { "log_${it.log.id}" }) { item ->
                        CompletedMaintenanceCard(
                            item = item,
                            onOpenAsset = { onOpenAssetDetail(item.assetId) }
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
private fun SectionHeader(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(top = 4.dp)
            .semantics(mergeDescendants = true) { heading() }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Surface(
            color = accent.copy(alpha = 0.14f),
            shape = RoundedCornerShape(999.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ScheduledMaintenanceCard(
    item: ScheduledMaintenanceItem,
    accent: Color,
    badgeBg: Color,
    onOpenAsset: () -> Unit,
    onComplete: () -> Unit
) {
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
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.plan.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.assetName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = item.dueLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = WarrantyCalculator.formatDatePtBr(item.plan.nextDueDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item.plan.estimatedCostCents?.let { est ->
                    Text(
                        text = "Estimado: ${CurrencyFormatter.formatBrl(est)} • a cada ${item.plan.intervalMonths}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FilledTonalButton(
                onClick = onComplete,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (item.urgency == MaintenanceUrgency.OVERDUE) badgeBg else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (item.urgency == MaintenanceUrgency.OVERDUE) accent else MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Concluir", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun CompletedMaintenanceCard(
    item: CompletedMaintenanceItem,
    onOpenAsset: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAsset)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.log.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = CurrencyFormatter.formatBrl(item.log.costCents),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = buildString {
                    append(item.assetName)
                    append(" • ")
                    append(WarrantyCalculator.formatDatePtBr(item.log.performedAt))
                    item.log.providerName?.let { append(" • $it") }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            item.log.notes?.let { notes ->
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
