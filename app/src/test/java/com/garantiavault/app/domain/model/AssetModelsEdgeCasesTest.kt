package com.garantiavault.app.domain.model

import com.garantiavault.app.data.local.VaultJsonCodec
import com.garantiavault.app.data.seed.SeedDataProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AssetModelsEdgeCasesTest {

    @Test
    fun `round-trips roomLocation, tags, isPinned, and insurancePolicy through VaultJsonCodec`() {
        val today = LocalDate.of(2026, 6, 15)
        val seeded = SeedDataProvider.createInitialAssets(today).mapIndexed { index, asset ->
            if (index == 0) asset.copy(isPinned = true) else asset
        }

        val encoded = VaultJsonCodec.encode(seeded)
        val decoded = VaultJsonCodec.decode(encoded).getOrThrow()

        assertEquals(seeded.size, decoded.size)
        assertTrue(decoded.first().isPinned)
        assertEquals("Escritório", decoded.first().roomLocation)
        assertEquals(listOf("Trabalho", "Portátil"), decoded.first().tags)

        val civic = decoded.first { it.id == "asset-honda-civic" }
        assertNotNull(civic.insurancePolicy)
        assertEquals("Porto Seguro Auto", civic.insurancePolicy?.insurerName)
    }

    @Test
    fun `decodes legacy v1 json snapshots missing optional fields gracefully`() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "assets": [
                {
                  "id": "legacy-1",
                  "name": "Monitor Legacy",
                  "brand": "LG",
                  "model": "27UL850",
                  "category": "ELECTRONICS",
                  "purchaseDate": "2025-01-10",
                  "purchasePriceCents": 250000,
                  "storeName": "Kabum!",
                  "manufacturerWarrantyMonths": 12,
                  "extendedWarrantyMonths": 0,
                  "createdAtIso": "2025-01-10T10:00:00Z",
                  "updatedAtIso": "2025-01-10T10:00:00Z"
                }
              ]
            }
        """.trimIndent()

        val decoded = VaultJsonCodec.decode(legacyJson).getOrThrow()
        assertEquals(1, decoded.size)
        assertEquals(null, decoded.first().roomLocation)
        assertTrue(decoded.first().tags.isEmpty())
        assertEquals(null, decoded.first().insurancePolicy)
        assertEquals(false, decoded.first().isPinned)
    }
}
