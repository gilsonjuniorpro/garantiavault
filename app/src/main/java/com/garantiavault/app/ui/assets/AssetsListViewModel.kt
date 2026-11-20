package com.garantiavault.app.ui.assets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.AssetFilters
import com.garantiavault.app.domain.model.AssetSort
import com.garantiavault.app.domain.model.WarrantyStatus
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.repository.PreferencesRepository
import com.garantiavault.app.domain.rules.WarrantyCalculator
import com.garantiavault.app.domain.rules.WarrantySummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssetListItemUi(
    val asset: Asset,
    val warranty: WarrantySummary
)

data class AssetsListUiState(
    val isLoading: Boolean = true,
    val filters: AssetFilters = AssetFilters(),
    val items: List<AssetListItemUi> = emptyList(),
    val compactCards: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null
) {
    val hasActiveFilters: Boolean
        get() = filters.query.isNotBlank() ||
            filters.category != null ||
            filters.warrantyStatus != null ||
            filters.sortBy != AssetSort.EXPIRY_ASC
}

class AssetsListViewModel(
    private val repository: AssetRepository,
    private val dataChanges: SharedFlow<Unit>,
    private val preferencesRepository: PreferencesRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AssetsListUiState(
            compactCards = preferencesRepository?.preferences?.value?.compactAssetCards ?: false
        )
    )
    val uiState: StateFlow<AssetsListUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null

    init {
        loadAssets()
        viewModelScope.launch {
            dataChanges.collect {
                loadAssets(showSkeleton = false)
            }
        }
        preferencesRepository?.let { repo ->
            viewModelScope.launch {
                repo.preferences.collect { prefs ->
                    _uiState.update { it.copy(compactCards = prefs.compactAssetCards) }
                }
            }
        }
    }

    fun updateQuery(query: String) {
        _uiState.update { it.copy(filters = it.filters.copy(query = query)) }
        loadAssets(showSkeleton = false)
    }

    fun toggleCategory(category: AssetCategory) {
        _uiState.update { state ->
            val next = if (state.filters.category == category) null else category
            state.copy(filters = state.filters.copy(category = next))
        }
        loadAssets()
    }

    fun toggleWarrantyStatus(status: WarrantyStatus) {
        _uiState.update { state ->
            val next = if (state.filters.warrantyStatus == status) null else status
            state.copy(filters = state.filters.copy(warrantyStatus = next))
        }
        loadAssets()
    }

    fun applyWarrantyStatusFilter(status: WarrantyStatus?) {
        _uiState.update { state ->
            state.copy(filters = state.filters.copy(warrantyStatus = status))
        }
        loadAssets()
    }

    fun selectSort(sort: AssetSort) {
        _uiState.update { state ->
            state.copy(filters = state.filters.copy(sortBy = sort))
        }
        loadAssets()
    }

    fun clearFilters() {
        _uiState.update { it.copy(filters = AssetFilters()) }
        loadAssets()
    }

    fun loadAssets(showSkeleton: Boolean = true) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            if (showSkeleton) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            val currentFilters = _uiState.value.filters
            runCatching { repository.list(currentFilters) }
                .onSuccess { list ->
                    val mapped = list.map { asset ->
                        AssetListItemUi(
                            asset = asset,
                            warranty = WarrantyCalculator.evaluate(asset)
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            items = mapped,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    val msg = error.message ?: "Erro ao carregar seus bens."
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            errorMessage = if (current.items.isEmpty()) msg else null,
                            snackbarMessage = msg
                        )
                    }
                }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AssetsListViewModel(
                        repository = container.assetRepository,
                        dataChanges = container.dataChanges,
                        preferencesRepository = container.preferencesRepository
                    ) as T
                }
            }
    }
}
