package com.garantiavault.app.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.garantiavault.app.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedPreferencesRepositoryInstrumentedTest {

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearPrefs() {
        context.getSharedPreferences("garantiavault_user_prefs", android.content.Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun persistsThemeAlertWindowCompactModeAndRemindersAcrossInstances() {
        val repo1 = SharedPreferencesRepository(context)
        repo1.setThemeMode(ThemeMode.DARK)
        repo1.setWarrantyAlertDays(60)
        repo1.setCompactAssetCards(true)
        repo1.setRemindersEnabled(false)

        val repo2 = SharedPreferencesRepository(context)
        val loaded = repo2.preferences.value
        assertEquals(ThemeMode.DARK, loaded.themeMode)
        assertEquals(60, loaded.warrantyAlertDays)
        assertTrue(loaded.compactAssetCards)
        assertFalse(loaded.remindersEnabled)
    }

    @Test
    fun clampsOutOfRangeWarrantyAlertDays() {
        val repo = SharedPreferencesRepository(context)
        repo.setWarrantyAlertDays(2)
        assertEquals(7, repo.preferences.value.warrantyAlertDays)

        repo.setWarrantyAlertDays(365)
        assertEquals(90, repo.preferences.value.warrantyAlertDays)
    }
}
