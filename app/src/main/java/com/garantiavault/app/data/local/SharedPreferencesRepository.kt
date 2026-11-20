package com.garantiavault.app.data.local

import android.content.Context
import com.garantiavault.app.domain.model.ThemeMode
import com.garantiavault.app.domain.model.UserPreferences
import com.garantiavault.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Local SharedPreferences-backed implementation of [PreferencesRepository].
 */
class SharedPreferencesRepository(context: Context) : PreferencesRepository {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPreferences())
    override val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _preferences.update { it.copy(themeMode = mode) }
    }

    override fun setWarrantyAlertDays(days: Int) {
        val coerced = days.coerceIn(7, 90)
        prefs.edit().putInt(KEY_ALERT_DAYS, coerced).apply()
        _preferences.update { it.copy(warrantyAlertDays = coerced) }
    }

    override fun setCompactAssetCards(compact: Boolean) {
        prefs.edit().putBoolean(KEY_COMPACT_CARDS, compact).apply()
        _preferences.update { it.copy(compactAssetCards = compact) }
    }

    override fun setRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMINDERS_ENABLED, enabled).apply()
        _preferences.update { it.copy(remindersEnabled = enabled) }
    }

    private fun loadPreferences(): UserPreferences {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val themeMode = runCatching { ThemeMode.valueOf(themeName ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
        val alertDays = prefs.getInt(KEY_ALERT_DAYS, UserPreferences.DEFAULT_ALERT_DAYS)
        val compact = prefs.getBoolean(KEY_COMPACT_CARDS, false)
        val reminders = prefs.getBoolean(KEY_REMINDERS_ENABLED, true)
        return UserPreferences(
            themeMode = themeMode,
            warrantyAlertDays = alertDays,
            compactAssetCards = compact,
            remindersEnabled = reminders
        )
    }

    companion object {
        private const val PREFS_NAME = "garantiavault_user_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ALERT_DAYS = "warranty_alert_days"
        private const val KEY_COMPACT_CARDS = "compact_asset_cards"
        private const val KEY_REMINDERS_ENABLED = "reminders_enabled"
    }
}
