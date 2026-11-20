package com.garantiavault.app.domain.model

enum class ThemeMode(val displayNamePt: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Escuro")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val warrantyAlertDays: Int = DEFAULT_ALERT_DAYS,
    val compactAssetCards: Boolean = false,
    val remindersEnabled: Boolean = true
) {
    companion object {
        const val DEFAULT_ALERT_DAYS = 30
        val SUPPORTED_ALERT_WINDOWS = listOf(15, 30, 60)
    }
}
