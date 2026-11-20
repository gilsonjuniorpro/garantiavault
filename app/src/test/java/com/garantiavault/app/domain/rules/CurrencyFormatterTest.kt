package com.garantiavault.app.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyFormatterTest {

    @Test
    fun `formata centavos em BRL com separador de milhar e virgula decimal`() {
        assertEquals("R$ 0,00", CurrencyFormatter.formatBrl(0L))
        assertEquals("R$ 0,05", CurrencyFormatter.formatBrl(5L))
        assertEquals("R$ 649,00", CurrencyFormatter.formatBrl(64_900L))
        assertEquals("R$ 8.499,00", CurrencyFormatter.formatBrl(849_900L))
        assertEquals("R$ 128.000,00", CurrencyFormatter.formatBrl(12_800_000L))
        assertEquals("-R$ 150,25", CurrencyFormatter.formatBrl(-15_025L))
    }

    @Test
    fun `converte entradas de texto BRL para centavos exatos em Long`() {
        assertEquals(849_900L, CurrencyFormatter.parseBrlToCents("8.499,00"))
        assertEquals(849_950L, CurrencyFormatter.parseBrlToCents("R$ 8.499,50"))
        assertEquals(64_900L, CurrencyFormatter.parseBrlToCents("649"))
        assertEquals(12_800_000L, CurrencyFormatter.parseBrlToCents("128.000"))
        assertEquals(199_90L, CurrencyFormatter.parseBrlToCents("199,9"))
        assertEquals(4_999_99L, CurrencyFormatter.parseBrlToCents("4999.99"))
        assertNull(CurrencyFormatter.parseBrlToCents(""))
        assertNull(CurrencyFormatter.parseBrlToCents("abc"))
        assertNull(CurrencyFormatter.parseBrlToCents("12,345"))
    }

    @Test
    fun `gera texto editavel sem prefixo R$ a partir de centavos`() {
        assertEquals("", CurrencyFormatter.formatInputFromCents(0L))
        assertEquals("4.199,00", CurrencyFormatter.formatInputFromCents(419_900L))
    }
}
