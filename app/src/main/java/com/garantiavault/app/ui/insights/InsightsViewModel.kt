package com.garantiavault.app.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.rules.MaintenanceForecast
import com.garantiavault.app.domain.rules.MonthlyForecastPoint
import com.garantiavault.app.domain.rules.PatrimonyAnalytics
import com.garantiavault.app.domain.rules.PatrimonySnapshot
import com.garantiavault.app.domain.rules.StoreSpendAnalytics
import com.garantiavault.app.domain.rules.StoreSpendEntry
import com.garantiavault.app.domain.rules.WarrantyTimelineBucket
import com.garantiavault.app.domain.rules.WarrantyTimelineBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InsightsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val snapshot: PatrimonySnapshot? = null,
    val forecast: List<MonthlyForecastPoint> = emptyList(),
    val timeline: List<WarrantyTimelineBucket> = emptyList(),
    val topStores: List<StoreSpendEntry> = emptyList()
)

class InsightsViewModel(
    private val repository: AssetRepository,
    private val dataChanges: SharedFlow<Unit>
) : ViewModel() {

    private val _uiState = MutableStateFlow(InsightsUiState())
    val uiState: StateFlow<InsightsUiState> = _uiState.asStateFlow()

    init {
        loadInsights()
        viewModelScope.launch {
            dataChanges.collect {
                loadInsights(showSkeleton = false)
            }
        }
    }

    fun loadInsights(showSkeleton: Boolean = true) {
        viewModelScope.launch {
            if (showSkeleton) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            runCatching { repository.list() }
                .onSuccess { assets ->
                    _uiState.value = InsightsUiState(
                        isLoading = false,
                        snapshot = PatrimonyAnalytics.analyze(assets),
                        forecast = MaintenanceForecast.project(assets, monthsAhead = 12),
                        timeline = WarrantyTimelineBuilder.build(assets),
                        topStores = StoreSpendAnalytics.rankStores(assets, limit = 5)
                    )
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Não foi possível carregar as análises."
                        )
                    }
                }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return InsightsViewModel(
                        repository = container.assetRepository,
                        dataChanges = container.dataChanges
                    ) as T
                }
            }
    }
}
