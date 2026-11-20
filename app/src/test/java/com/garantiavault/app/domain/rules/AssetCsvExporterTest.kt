package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.MaintenanceLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AssetCsvExporterTest {

    private val fixedToday = LocalDate.of(2026, 6, 15)

    @Test
    fun `exports UTF-8 BOM header and properly escapes quotes and commas`() {
        val asset = Asset(
            id = "a1",
            name = "MacBook Air M3 13\"",
            brand = "Apple",
            model = "M3, 16GB",
            serialNumber = "SN-001",
            category = AssetCategory.ELECTRONICS,
            purchaseDate = LocalDate.of(2025, 7, 3),
            purchasePriceCents = 849_900L,
            storeName = "Apple Store Brasil",
            invoiceNumber = "12345",
            manufacturerWarrantyMonths = 12,
            extendedWarrantyMonths = 0,
            maintenanceLogs = listOf(
                MaintenanceLog(
                    id = "m1",
                    title = "Limpeza",
                    performedAt = LocalDate.of(2026, 1, 10),
                    costCents = 15_000L
                )
            ),
            createdAtIso = "2025-07-03T10:00:00Z",
            updatedAtIso = "2025-07-03T10:00:00Z"
        )

        val csv = AssetCsvExporter.export(listOf(asset), fixedToday)
        assertTrue(csv.startsWith("\uFEFFNome,Marca,Modelo"))
        assertTrue(csv.contains("\"MacBook Air M3 13\"\"\""))
        assertTrue(csv.contains("\"M3, 16GB\""))
        assertTrue(csv.contains("\"R$ 8.499,00\""))
        assertTrue(csv.contains("\"R$ 150,00\""))
    }

    @Test
    fun `escapeCsv leaves plain values unquoted`() {
        assertEquals("Samsung", AssetCsvExporter.escapeCsv("Samsung"))
        assertEquals("\"A, B\"", AssetCsvExporter.escapeCsv("A, B"))
    }
}
