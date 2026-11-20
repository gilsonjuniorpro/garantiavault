package com.garantiavault.app.data.service

import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.DemoInvoicePreset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MockOcrInvoiceServiceTest {

    private val fixedToday = LocalDate.of(2026, 6, 15)
    private val service = MockOcrInvoiceService(
        attachmentStorage = null,
        simulatedDelayMs = 0L,
        todayProvider = { fixedToday }
    )

    @Test
    fun `extrai dados coerentes e chave NF-e de 44 digitos para os presets demo`() = runTest {
        val notebook = service.extractFromPreset(DemoInvoicePreset.NOTEBOOK)
        assertEquals(AssetCategory.ELECTRONICS, notebook.category)
        assertEquals(44, notebook.invoiceNumber.length)
        assertTrue(notebook.confidence >= 0.9f)

        val fridge = service.extractFromPreset(DemoInvoicePreset.FRIDGE)
        assertEquals(AssetCategory.APPLIANCES, fridge.category)
        assertEquals(44, fridge.invoiceNumber.length)

        val tv = service.extractFromPreset(DemoInvoicePreset.TV)
        assertEquals(AssetCategory.ELECTRONICS, tv.category)
        assertEquals(44, tv.invoiceNumber.length)
    }

    @Test
    fun `reconhece palavras-chave no nome do arquivo e usa fallback realista quando desconhecido`() = runTest {
        val tv = service.extractFromUri("content://doc/1", "nota_smart_tv_sala.pdf")
        assertTrue(tv.name.contains("TV", ignoreCase = true))
        assertEquals(44, tv.invoiceNumber.length)

        val fridge = service.extractFromUri("content://doc/2", "danfe_geladeira_cozinha.jpg")
        assertEquals(AssetCategory.APPLIANCES, fridge.category)

        val car = service.extractFromUri("content://doc/3", "nf_carro_corolla.pdf")
        assertEquals(AssetCategory.VEHICLE, car.category)

        val fallback = service.extractFromUri("content://doc/4", "comprovante_generico.pdf")
        assertTrue(fallback.name.isNotBlank())
        assertEquals(44, fallback.invoiceNumber.length)
    }
}
