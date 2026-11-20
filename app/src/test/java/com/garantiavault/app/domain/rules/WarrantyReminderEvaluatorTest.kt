package com.garantiavault.app.domain.rules

import com.garantiavault.app.data.seed.SeedDataProvider
import com.garantiavault.app.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WarrantyReminderEvaluatorTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `returns empty list when reminders are disabled in preferences`() {
        val assets = SeedDataProvider.createInitialAssets(today)
        val alerts = WarrantyReminderEvaluator.evaluate(
            assets = assets,
            preferences = UserPreferences(remindersEnabled = false),
            today = today
        )
        assertTrue(alerts.isEmpty())
    }

    @Test
    fun `honors custom alert lead window and prioritizes overdue maintenance first`() {
        val assets = SeedDataProvider.createInitialAssets(today)
        val alerts15d = WarrantyReminderEvaluator.evaluate(
            assets = assets,
            preferences = UserPreferences(warrantyAlertDays = 15, remindersEnabled = true),
            today = today
        )
        val alerts30d = WarrantyReminderEvaluator.evaluate(
            assets = assets,
            preferences = UserPreferences(warrantyAlertDays = 30, remindersEnabled = true),
            today = today
        )

        // With 15d window: overdue AC (-12d), purifier (+5d), Civic oil (+10d) -> MacBook (18d) excluded
        assertEquals(3, alerts15d.size)
        assertEquals(ReminderSeverity.CRITICAL, alerts15d.first().severity)
        // With 30d window: adds MacBook (18d) and Nespresso (27d)
        assertEquals(5, alerts30d.size)
    }
}
