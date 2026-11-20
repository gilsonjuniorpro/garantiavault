package com.garantiavault.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.WarrantyStatus
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.rules.AttentionItem
import com.garantiavault.app.domain.rules.MaintenanceRules
import com.garantiavault.app.domain.rules.MaintenanceUrgency
import com.garantiavault.app.domain.rules.PatrimonyAnalytics
import com.garantiavault.app.domain.rules.VaultHealthScorer
import com.garantiavault.app.domain.rules.WarrantyCalculator
import com.garantiavault.app.ui.components.CategoryValueSlice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DashboardUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val totalPatrimonyCents: Long = 0L,
    val totalAssetsCount: Int = 0,
    val activeWarrantiesCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val overdueMaintenanceCount: Int = 0,
    val pendingMaintenanceCount: Int = 0,
    val totalMaintenanceSpentCents: Long = 0L,
    val coverageRatioPercent: Int = 0,
    val vaultHealthScore: Int = 0,
    val vaultHealthGradePt: String = "",
    val categorySlices: List<CategoryValueSlice> = emptyList(),
    val immediateAttention: List<AttentionItem> = emptyList(),
    val snackbarEvent: DashboardSnackbarEvent? = null
)

data class DashboardSnackbarEvent(
    val message: String,
    val isRetryableError: Boolean = false
)

class DashboardViewModel(
    private val repository: AssetRepository,
    private val dataChanges: SharedFlow<Unit>,
    private val onDataMutated: () -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
        viewModelScope.launch {
            dataChanges.collect {
                loadDashboard(showSkeleton = false)
            }
        }
    }

    fun loadDashboard(showSkeleton: Boolean = true) {
        viewModelScope.launch {
            if (showSkeleton) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            runCatching { repository.list() }
                .onSuccess { assets ->
                    _uiState.value = buildDashboardState(assets)
                }
                .onFailure { error ->
                    val message = error.message ?: "Não foi possível carregar o painel."
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            errorMessage = if (current.totalAssetsCount == 0) message else null,
                            snackbarEvent = DashboardSnackbarEvent(
                                message = message,
                                isRetryableError = true
                            )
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
                            snackbarEvent = DashboardSnackbarEvent(
                                message = "Manutenção registrada e próxima data atualizada."
                            )
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            snackbarEvent = DashboardSnackbarEvent(
                                message = error.message ?: "Erro ao registrar manutenção.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarEvent = null) }
    }

    private fun buildDashboardState(assets: List<Asset>): DashboardUiState {
        val today = LocalDate.now()
        val totalPatrimony = assets.sumOf { it.purchasePriceCents }

        val evaluations = assets.map { WarrantyCalculator.evaluate(it, today) }
        val expiringSoon = evaluations.count { it.status == WarrantyStatus.EXPIRING_SOON }
        val activeCoverage = evaluations.count {
            it.status == WarrantyStatus.ACTIVE || it.status == WarrantyStatus.EXPIRING_SOON
        }

        val scheduled = MaintenanceRules.collectScheduledItems(assets, today)
        val overdueCount = scheduled.count { it.urgency == MaintenanceUrgency.OVERDUE }
        val pendingCount = scheduled.count {
            it.urgency == MaintenanceUrgency.OVERDUE || it.urgency == MaintenanceUrgency.DUE_SOON
        }

        val slices = assets
            .groupBy { it.category }
            .map { (category, group) ->
                CategoryValueSlice(
                    category = category,
                    totalCents = group.sumOf { it.purchasePriceCents },
                    assetCount = group.size
                )
            }
            .sortedByDescending { it.totalCents }

        val attention = MaintenanceRules.buildImmediateAttentionList(assets, today)
        val analytics = PatrimonyAnalytics.analyze(assets, today)
        val health = VaultHealthScorer.evaluate(assets, today)

        return DashboardUiState(
            isLoading = false,
            errorMessage = null,
            totalPatrimonyCents = totalPatrimony,
            totalAssetsCount = assets.size,
            activeWarrantiesCount = activeCoverage,
            expiringSoonCount = expiringSoon,
            overdueMaintenanceCount = overdueCount,
            pendingMaintenanceCount = pendingCount,
            totalMaintenanceSpentCents = analytics.totalMaintenanceSpentCents,
            coverageRatioPercent = analytics.coverageRatioPercent,
            vaultHealthScore = health.score,
            vaultHealthGradePt = health.gradeLabelPt,
            categorySlices = slices,
            immediateAttention = attention
        )
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(
                        repository = container.assetRepository,
                        dataChanges = container.dataChanges,
                        onDataMutated = container::notifyDataChanged
                    ) as T
                }
            }
    }
}
