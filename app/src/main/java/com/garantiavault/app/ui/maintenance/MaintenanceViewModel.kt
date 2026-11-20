package com.garantiavault.app.ui.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.rules.CompletedMaintenanceItem
import com.garantiavault.app.domain.rules.MaintenanceRules
import com.garantiavault.app.domain.rules.MaintenanceUrgency
import com.garantiavault.app.domain.rules.ScheduledMaintenanceItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class MaintenanceFilter(val labelPt: String) {
    ALL("Todas"),
    OVERDUE("Atrasadas"),
    DUE_SOON("30 dias"),
    UPCOMING("Futuras"),
    HISTORY("Histórico")
}

data class MaintenanceUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val activeFilter: MaintenanceFilter = MaintenanceFilter.ALL,
    val overdue: List<ScheduledMaintenanceItem> = emptyList(),
    val dueSoon: List<ScheduledMaintenanceItem> = emptyList(),
    val upcoming: List<ScheduledMaintenanceItem> = emptyList(),
    val completedHistory: List<CompletedMaintenanceItem> = emptyList(),
    val totalSpentCents: Long = 0L,
    val errorMessage: String? = null,
    val snackbarEvent: MaintenanceSnackbarEvent? = null
)

data class MaintenanceSnackbarEvent(
    val message: String,
    val isRetryableError: Boolean = false
)

class MaintenanceViewModel(
    private val repository: AssetRepository,
    private val dataChanges: SharedFlow<Unit>,
    private val onDataMutated: () -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(MaintenanceUiState())
    val uiState: StateFlow<MaintenanceUiState> = _uiState.asStateFlow()

    private var cachedAssets: List<Asset> = emptyList()

    init {
        loadMaintenance()
        viewModelScope.launch {
            dataChanges.collect {
                loadMaintenance(showSkeleton = false)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        recomputeFromCache()
    }

    fun selectFilter(filter: MaintenanceFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
        recomputeFromCache()
    }

    fun loadMaintenance(showSkeleton: Boolean = true) {
        viewModelScope.launch {
            if (showSkeleton) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            runCatching { repository.list() }
                .onSuccess { assets ->
                    cachedAssets = assets
                    recomputeFromCache()
                }
                .onFailure { error ->
                    val message = error.message ?: "Erro ao carregar manutenções."
                    _uiState.update { current ->
                        val hasData = current.overdue.isNotEmpty() ||
                            current.dueSoon.isNotEmpty() ||
                            current.upcoming.isNotEmpty() ||
                            current.completedHistory.isNotEmpty()
                        current.copy(
                            isLoading = false,
                            errorMessage = if (!hasData) message else null,
                            snackbarEvent = MaintenanceSnackbarEvent(message, isRetryableError = true)
                        )
                    }
                }
        }
    }

    fun completeMaintenance(assetId: String, log: MaintenanceLog) {
        viewModelScope.launch {
            runCatching { repository.logMaintenance(assetId, log) }
                .onSuccess {
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            snackbarEvent = MaintenanceSnackbarEvent(
                                message = "Manutenção concluída e próxima data recalculada."
                            )
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            snackbarEvent = MaintenanceSnackbarEvent(
                                message = error.message ?: "Erro ao salvar manutenção.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun consumeSnackbar() = _uiState.update { it.copy(snackbarEvent = null) }

    private fun recomputeFromCache() {
        val current = _uiState.value
        val query = current.searchQuery.trim().lowercase()
        val filter = current.activeFilter
        val today = LocalDate.now()

        val allScheduled = MaintenanceRules.collectScheduledItems(cachedAssets, today)
            .filter { item ->
                query.isEmpty() ||
                    item.plan.title.lowercase().contains(query) ||
                    item.assetName.lowercase().contains(query) ||
                    item.assetBrandModel.lowercase().contains(query)
            }

        val allCompleted = MaintenanceRules.collectCompletedItems(cachedAssets)
            .filter { item ->
                query.isEmpty() ||
                    item.log.title.lowercase().contains(query) ||
                    item.assetName.lowercase().contains(query) ||
                    (item.log.providerName?.lowercase()?.contains(query) == true)
            }

        val overdue = if (filter == MaintenanceFilter.ALL || filter == MaintenanceFilter.OVERDUE) {
            allScheduled.filter { it.urgency == MaintenanceUrgency.OVERDUE }
        } else {
            emptyList()
        }

        val dueSoon = if (filter == MaintenanceFilter.ALL || filter == MaintenanceFilter.DUE_SOON) {
            allScheduled.filter { it.urgency == MaintenanceUrgency.DUE_SOON }
        } else {
            emptyList()
        }

        val upcoming = if (filter == MaintenanceFilter.ALL || filter == MaintenanceFilter.UPCOMING) {
            allScheduled.filter { it.urgency == MaintenanceUrgency.UPCOMING }
        } else {
            emptyList()
        }

        val completed = if (filter == MaintenanceFilter.ALL || filter == MaintenanceFilter.HISTORY) {
            allCompleted
        } else {
            emptyList()
        }

        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = null,
                overdue = overdue,
                dueSoon = dueSoon,
                upcoming = upcoming,
                completedHistory = completed,
                totalSpentCents = completed.sumOf { item -> item.log.costCents }
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MaintenanceViewModel(
                        repository = container.assetRepository,
                        dataChanges = container.dataChanges,
                        onDataMutated = container::notifyDataChanged
                    ) as T
                }
            }
    }
}
