package com.garantiavault.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.model.ThemeMode
import com.garantiavault.app.domain.model.UserPreferences
import com.garantiavault.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences

    fun selectThemeMode(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    fun selectWarrantyAlertDays(days: Int) {
        preferencesRepository.setWarrantyAlertDays(days)
    }

    fun setCompactAssetCards(compact: Boolean) {
        preferencesRepository.setCompactAssetCards(compact)
    }

    fun setRemindersEnabled(enabled: Boolean) {
        preferencesRepository.setRemindersEnabled(enabled)
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(container.preferencesRepository) as T
                }
            }
    }
}
