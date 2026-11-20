package com.garantiavault.app.domain.rules

import com.garantiavault.app.data.seed.SeedDataProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VaultHealthScorerTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `returns zero score for empty vault`() {
        val report = VaultHealthScorer.evaluate(emptyList(), today)
        assertEquals(0, report.score)
        assertTrue(report.actionTips.isEmpty())
    }

    @Test
    fun `evaluates seeded vault readiness and highlights overdue maintenance and missing receipts`() {
        val assets = SeedDataProvider.createInitialAssets(today)
        val report = VaultHealthScorer.evaluate(assets, today)

        assertTrue(report.score in 40..95)
        assertEquals(100, report.serialsCoveragePercent)
        assertEquals(100, report.invoiceNumbersCoveragePercent)
        assertTrue(report.receiptsCoveragePercent < 100)
        assertTrue(report.actionTips.any { it.messagePt.contains("atrasada", ignoreCase = true) })
        assertTrue(report.actionTips.any { it.messagePt.contains("nota fiscal", ignoreCase = true) })
    }
}
