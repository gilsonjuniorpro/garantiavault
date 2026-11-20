package com.garantiavault.app.ui.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.di.AppContainer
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

data class MaintenanceUiState(
    val isLoading: Boolean = true,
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

    init {
        loadMaintenance()
        viewModelScope.launch {
            dataChanges.collect {
                loadMaintenance(showSkeleton = false)
            }
        }
    }

    fun loadMaintenance(showSkeleton: Boolean = true) {
        viewModelScope.launch {
            if (showSkeleton) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            runCatching { repository.list() }
                .onSuccess { assets ->
                    val today = LocalDate.now()
                    val scheduled = MaintenanceRules.collectScheduledItems(assets, today)
                    val completed = MaintenanceRules.collectCompletedItems(assets)
                    _uiState.value = MaintenanceUiState(
                        isLoading = false,
                        overdue = scheduled.filter { it.urgency == MaintenanceUrgency.OVERDUE },
                        dueSoon = scheduled.filter { it.urgency == MaintenanceUrgency.DUE_SOON },
                        upcoming = scheduled.filter { it.urgency == MaintenanceUrgency.UPCOMING },
                        completedHistory = completed,
                        totalSpentCents = completed.sumOf { it.log.costCents }
                    )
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
