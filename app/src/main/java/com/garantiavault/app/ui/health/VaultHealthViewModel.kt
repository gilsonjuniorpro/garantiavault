package com.garantiavault.app.ui.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.rules.VaultHealthReport
import com.garantiavault.app.domain.rules.VaultHealthScorer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VaultHealthUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val report: VaultHealthReport? = null
)

class VaultHealthViewModel(
    private val repository: AssetRepository,
    private val dataChanges: SharedFlow<Unit>
) : ViewModel() {

    private val _uiState = MutableStateFlow(VaultHealthUiState())
    val uiState: StateFlow<VaultHealthUiState> = _uiState.asStateFlow()

    init {
        loadHealth()
        viewModelScope.launch {
            dataChanges.collect {
                loadHealth(showSkeleton = false)
            }
        }
    }

    fun loadHealth(showSkeleton: Boolean = true) {
        viewModelScope.launch {
            if (showSkeleton) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            runCatching { repository.list() }
                .onSuccess { assets ->
                    _uiState.value = VaultHealthUiState(
                        isLoading = false,
                        report = VaultHealthScorer.evaluate(assets)
                    )
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Erro ao calcular a saúde do cofre."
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
                    return VaultHealthViewModel(
                        repository = container.assetRepository,
                        dataChanges = container.dataChanges
                    ) as T
                }
            }
    }
}
