package com.garantiavault.app.domain.rules

import com.garantiavault.app.data.seed.SeedDataProvider
import com.garantiavault.app.domain.model.InsurancePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class InsuranceCoverageEvaluatorTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `classifies uninsured, active, expiring soon, and expired policies accurately`() {
        val uninsured = InsuranceCoverageEvaluator.evaluate(null, today)
        assertEquals(InsuranceStatus.UNINSURED, uninsured.status)
        assertNull(uninsured.daysRemaining)

        val expiring = InsuranceCoverageEvaluator.evaluate(
            InsurancePolicy("Porto", "P-1", today.plusDays(20), 300_000L),
            today
        )
        assertEquals(InsuranceStatus.EXPIRING_SOON, expiring.status)
        assertEquals(20L, expiring.daysRemaining)

        val active = InsuranceCoverageEvaluator.evaluate(
            InsurancePolicy("Allianz", "P-2", today.plusDays(90), 250_000L),
            today
        )
        assertEquals(InsuranceStatus.ACTIVE, active.status)

        val expired = InsuranceCoverageEvaluator.evaluate(
            InsurancePolicy("Azul", "P-3", today.minusDays(5), 200_000L),
            today
        )
        assertEquals(InsuranceStatus.EXPIRED, expired.status)
        assertEquals(-5L, expired.daysRemaining)
    }

    @Test
    fun `sums insured patrimony from seeded Honda Civic auto policy`() {
        val assets = SeedDataProvider.createInitialAssets(today)
        val totalInsured = InsuranceCoverageEvaluator.totalInsuredPatrimonyCents(assets, today)
        assertEquals(12_800_000L, totalInsured)
    }
}
