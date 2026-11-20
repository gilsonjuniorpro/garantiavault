package com.garantiavault.app.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NfeKeyValidatorTest {

    @Test
    fun `parses valid 44-digit NF-e key extracting UF, emission date, and CNPJ`() {
        val key = "35251100623904000173550010004829101928374651"
        val info = NfeKeyValidator.parse(key)

        assertNotNull(info)
        assertTrue(info!!.isValidLength)
        assertTrue(info.isValidStructure)
        assertEquals("SP", info.ufAcronym)
        assertEquals("11/2025", info.emissionMonthYear)
        assertEquals("00.623.904/0001-73", info.formattedCnpj)
    }

    @Test
    fun `flags short keys and invalid months as structurally invalid`() {
        val partial = NfeKeyValidator.parse("3525110062")
        assertNotNull(partial)
        assertFalse(partial!!.isValidLength)
        assertFalse(partial.isValidStructure)

        val badMonth = NfeKeyValidator.parse("35259900623904000173550010004829101928374651")
        assertNotNull(badMonth)
        assertTrue(badMonth!!.isValidLength)
        assertFalse(badMonth.isValidStructure)

        assertNull(NfeKeyValidator.parse("   "))
    }

    @Test
    fun `computes deterministic mod-11 check digit in range 0 to 9`() {
        val dv = NfeKeyValidator.computeCheckDigit("3525110062390400017355001000482910192837465")
        assertTrue(dv in 0..9)
    }
}
