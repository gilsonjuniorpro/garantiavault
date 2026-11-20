package com.garantiavault.app.domain.repository

import com.garantiavault.app.domain.model.ThemeMode
import com.garantiavault.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.StateFlow

/**
 * Contract for user display and notification preferences.
 */
interface PreferencesRepository {
    val preferences: StateFlow<UserPreferences>

    fun setThemeMode(mode: ThemeMode)
    fun setWarrantyAlertDays(days: Int)
    fun setCompactAssetCards(compact: Boolean)
    fun setRemindersEnabled(enabled: Boolean)
}
