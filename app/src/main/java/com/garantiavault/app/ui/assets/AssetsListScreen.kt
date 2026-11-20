package com.garantiavault.app.ui.assets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.AssetSort
import com.garantiavault.app.domain.model.WarrantyStatus
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.ui.components.AssetListSkeleton
import com.garantiavault.app.ui.components.CategoryIconBadge
import com.garantiavault.app.ui.components.EmptyStateView
import com.garantiavault.app.ui.components.ErrorStateCard
import com.garantiavault.app.ui.components.WarrantyProgressSection
import com.garantiavault.app.ui.components.WarrantyStatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetsListScreen(
    viewModel: AssetsListViewModel,
    onOpenAssetDetail: (String) -> Unit,
    onAddAsset: () -> Unit,
    onShowSnackbar: (message: String, retryAction: (() -> Unit)?) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage ?: return@LaunchedEffect
        onShowSnackbar(message) { viewModel.loadAssets() }
        viewModel.consumeSnackbar()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Busca instantânea
        OutlinedTextField(
            value = state.filters.query,
            onValueChange = viewModel::updateQuery,
            placeholder = { Text("Buscar por nome, marca, modelo, série ou loja...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.filters.query.isNotBlank()) {
                    IconButton(onClick = { viewModel.updateQuery("") }) {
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

        // Filtros por categoria
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(AssetCategory.entries) { category ->
                val selected = state.filters.category == category
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.toggleCategory(category) },
                    label = { Text(category.displayNamePt) }
                )
            }
        }

        // Filtros por status de garantia
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(WarrantyStatus.entries) { status ->
                val selected = state.filters.warrantyStatus == status
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.toggleWarrantyStatus(status) },
                    label = { Text(status.displayNamePt) }
                )
            }
        }

        // Barra de contagem + Ordenação + Limpar filtros
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${state.items.size} ${if (state.items.size == 1) "bem" else "bens"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.hasActiveFilters) {
                    TextButton(onClick = viewModel::clearFilters) {
                        Text("Limpar filtros")
                    }
                }
            }

            Box {
                TextButton(onClick = { showSortMenu = true }) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(state.filters.sortBy.displayNamePt)
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    AssetSort.entries.forEach { sort ->
                        DropdownMenuItem(
                            text = { Text(sort.displayNamePt) },
                            trailingIcon = if (state.filters.sortBy == sort) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else null,
                            onClick = {
                                showSortMenu = false
                                viewModel.selectSort(sort)
                            }
                        )
                    }
                }
            }
        }

        when {
            state.isLoading -> AssetListSkeleton()
            state.errorMessage != null -> ErrorStateCard(
                message = state.errorMessage.orEmpty(),
                onRetry = { viewModel.loadAssets() }
            )
            state.items.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Rounded.Inventory2,
                    title = if (state.hasActiveFilters) {
                        "Nenhum bem encontrado com esses filtros"
                    } else {
                        "Seu cofre ainda está vazio"
                    },
                    description = if (state.hasActiveFilters) {
                        "Ajuste a busca ou limpe os filtros para visualizar todos os bens cadastrados."
                    } else {
                        "Cadastre seu primeiro eletrônico, eletrodoméstico ou veículo usando a nota fiscal."
                    },
                    actionLabel = if (state.hasActiveFilters) "Limpar filtros" else "Adicionar bem",
                    onAction = if (state.hasActiveFilters) viewModel::clearFilters else onAddAsset
                )
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = { viewModel.loadAssets(showSkeleton = true) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = state.items,
                            key = { it.asset.id }
                        ) { item ->
                            AssetListCard(
                                item = item,
                                compact = state.compactCards,
                                onClick = { onOpenAssetDetail(item.asset.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetListCard(
    item: AssetListItemUi,
    compact: Boolean,
    onClick: () -> Unit
) {
    val asset = item.asset
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryIconBadge(
                    category = asset.category,
                    size = if (compact) 36.dp else 44.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (asset.isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Bem fixado",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = asset.name,
                            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${asset.brand} • ${asset.model}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!compact) {
                        val locationSuffix = asset.roomLocation?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                        Text(
                            text = "${asset.category.displayNamePt} • ${asset.storeName}$locationSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = CurrencyFormatter.formatBrl(asset.purchasePriceCents),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    WarrantyStatusBadge(status = item.warranty.status)
                }
            }

            WarrantyProgressSection(
                summary = item.warranty,
                barHeight = if (compact) 6.dp else 8.dp
            )

            if (!compact && (asset.attachments.isNotEmpty() || asset.maintenancePlans.isNotEmpty())) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (asset.attachments.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${asset.attachments.size} anexo(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (asset.maintenancePlans.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${asset.maintenancePlans.size} plano(s) de manutenção",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
