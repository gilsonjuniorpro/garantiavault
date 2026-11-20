package com.garantiavault.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.rules.VaultCalendarBuilder
import com.garantiavault.app.domain.rules.VaultCalendarMonthSection
import com.garantiavault.app.domain.rules.VaultEventType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalendarUiState(
    val isLoading: Boolean = true,
    val selectedType: VaultEventType? = null,
    val sections: List<VaultCalendarMonthSection> = emptyList(),
    val errorMessage: String? = null
)

class CalendarViewModel(
    private val repository: AssetRepository,
    private val dataChanges: SharedFlow<Unit>
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var cachedAssets: List<Asset> = emptyList()

    init {
        loadCalendar()
        viewModelScope.launch {
            dataChanges.collect {
                loadCalendar(showSkeleton = false)
            }
        }
    }

    fun selectType(type: VaultEventType?) {
        _uiState.update { it.copy(selectedType = type) }
        rebuildSections()
    }

    fun loadCalendar(showSkeleton: Boolean = true) {
        viewModelScope.launch {
            if (showSkeleton) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            runCatching { repository.list() }
                .onSuccess { assets ->
                    cachedAssets = assets
                    rebuildSections()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Não foi possível carregar a agenda."
                        )
                    }
                }
        }
    }

    private fun rebuildSections() {
        val type = _uiState.value.selectedType
        val sections = VaultCalendarBuilder.build(cachedAssets, filterType = type)
        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = null,
                sections = sections
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CalendarViewModel(
                        repository = container.assetRepository,
                        dataChanges = container.dataChanges
                    ) as T
                }
            }
    }
}
