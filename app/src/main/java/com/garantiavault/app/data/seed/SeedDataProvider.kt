package com.garantiavault.app.data.seed

import com.garantiavault.app.data.local.AttachmentStorage
import com.garantiavault.app.data.local.DemoReceiptSpec
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.Attachment
import com.garantiavault.app.domain.model.AttachmentType
import com.garantiavault.app.domain.model.InsurancePolicy
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.MaintenancePlan
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Gera a massa inicial de demonstração com datas sempre relativas à data atual (`today`),
 * garantindo que alertas de vencimento e manutenções atrasadas permaneçam consistentes.
 */
object SeedDataProvider {

    fun createInitialAssets(
        today: LocalDate = LocalDate.now(),
        attachmentStorage: AttachmentStorage? = null
    ): List<Asset> {
        val nowIso = Instant.now().toString()

        // 1. MacBook Air M3 13" — Eletrônicos, R$ 8.499,00, 12m vencendo em EXATAMENTE 18 dias
        val macbookPurchase = purchaseDateForExactWarrantyEnd(
            desiredEndDate = today.plusDays(18),
            totalWarrantyMonths = 12
        )
        val macbookInvoiceKey = "35251100623904000173550010004829101928374651"
        val macbookAttachment = buildDemoAttachment(
            attachmentStorage = attachmentStorage,
            spec = DemoReceiptSpec(
                fileKey = "macbook_air_m3",
                fileName = "NF-e_MacBook_Air_M3.png",
                storeName = "Apple Store Brasil",
                productName = "MacBook Air M3 13\"",
                brandModel = "Apple • M3 16GB/512GB",
                priceCents = 849_900L,
                purchaseDate = macbookPurchase,
                invoiceKey = macbookInvoiceKey
            ),
            createdAtIso = nowIso
        )

        // 2. Ar-Condicionado LG Dual Inverter 12000 BTUs — Eletrodomésticos, R$ 2.890,00,
        // garantia ativa (+8 meses), plano higienização (6m) ATRASADO há 12 dias + 1 log anterior
        val acPurchase = purchaseDateForExactWarrantyEnd(
            desiredEndDate = today.plusMonths(8),
            totalWarrantyMonths = 12
        )
        val acNextDue = today.minusDays(12)
        val acLastPerformed = acNextDue.minusMonths(6)

        // 3. Geladeira Brastemp Frost Free 400L — Eletrodomésticos, R$ 4.199,00, 12m + 24m estendida
        val fridgePurchase = today.minusMonths(7)
        val fridgeInvoiceKey = "35260447960950000121550020001938471029384756"
        val fridgeAttachment = buildDemoAttachment(
            attachmentStorage = attachmentStorage,
            spec = DemoReceiptSpec(
                fileKey = "geladeira_brastemp_400l",
                fileName = "DANFE_Geladeira_Brastemp.png",
                storeName = "Magazine Luiza",
                productName = "Geladeira Brastemp Frost Free 400L",
                brandModel = "Brastemp • BRM54JK",
                priceCents = 419_900L,
                purchaseDate = fridgePurchase,
                invoiceKey = fridgeInvoiceKey
            ),
            createdAtIso = nowIso
        )

        // 4. Honda Civic EXL 2021 — Veículo, R$ 128.000,00, sem garantia (NONE), 2 planos + 3 logs
        val civicPurchase = today.minusYears(2).minusMonths(3)

        // 5. Purificador de Água Electrolux — Casa, R$ 799,00, garantia ativa, plano filtro vence em 5 dias
        val purifierPurchase = today.minusMonths(5).minusDays(25)
        val purifierNextDue = today.plusDays(5)

        // 6. Smart TV Samsung QLED 55" — Eletrônicos, R$ 3.699,00, garantia EXPIRADA há 40 dias
        val tvPurchase = purchaseDateForExactWarrantyEnd(
            desiredEndDate = today.minusDays(40),
            totalWarrantyMonths = 12
        )

        // 7. Fone Sony WH-1000XM5 — Eletrônicos, R$ 2.150,00, garantia ativa (+5 meses)
        val sonyPurchase = purchaseDateForExactWarrantyEnd(
            desiredEndDate = today.plusMonths(5),
            totalWarrantyMonths = 12
        )

        // 8. Cafeteira Nespresso Vertuo Pop — Eletrodomésticos, R$ 649,00, vencendo em 27 dias
        val nespressoPurchase = purchaseDateForExactWarrantyEnd(
            desiredEndDate = today.plusDays(27),
            totalWarrantyMonths = 12
        )

        return listOf(
            Asset(
                id = "asset-macbook-m3",
                name = "MacBook Air M3 13\"",
                brand = "Apple",
                model = "MRXV3BZ/A (16GB / 512GB)",
                serialNumber = "C02M3X9Q6L42",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = macbookPurchase,
                purchasePriceCents = 849_900L,
                storeName = "Apple Store Brasil",
                invoiceNumber = macbookInvoiceKey,
                manufacturerWarrantyMonths = 12,
                extendedWarrantyMonths = 0,
                attachments = listOf(macbookAttachment),
                notes = "Equipamento principal de trabalho. Acompanha carregador MagSafe 35W.",
                roomLocation = "Escritório",
                tags = listOf("Trabalho", "Portátil"),
                createdAtIso = Instant.now().minusSeconds(86400L * 8).toString(),
                updatedAtIso = nowIso
            ),
            Asset(
                id = "asset-lg-ac",
                name = "Ar-Condicionado LG Dual Inverter 12000 BTUs",
                brand = "LG",
                model = "S4-Q12JA31A Voice",
                serialNumber = "LGAC-2025-88412",
                category = AssetCategory.APPLIANCES,
                purchaseDate = acPurchase,
                purchasePriceCents = 289_000L,
                storeName = "Fast Shop",
                invoiceNumber = "35260743708379000100550010007741201122334455",
                manufacturerWarrantyMonths = 12,
                extendedWarrantyMonths = 0,
                maintenancePlans = listOf(
                    MaintenancePlan(
                        id = "plan-lg-ac-clean",
                        assetId = "asset-lg-ac",
                        title = "Higienização e limpeza de filtros",
                        intervalMonths = 6,
                        lastPerformedAt = acLastPerformed,
                        nextDueDate = acNextDue,
                        estimatedCostCents = 22_000L
                    )
                ),
                maintenanceLogs = listOf(
                    MaintenanceLog(
                        id = "log-lg-ac-1",
                        planId = "plan-lg-ac-clean",
                        title = "Higienização e limpeza de filtros",
                        performedAt = acLastPerformed,
                        costCents = 20_000L,
                        providerName = "ClimaTech Refrigeração",
                        notes = "Limpeza da serpentina, dreno e aplicação de bactericida."
                    )
                ),
                notes = "Instalado no quarto principal com suporte inox.",
                roomLocation = "Quarto",
                tags = listOf("Climatização", "Inverter"),
                createdAtIso = Instant.now().minusSeconds(86400L * 7).toString(),
                updatedAtIso = nowIso
            ),
            Asset(
                id = "asset-brastemp-fridge",
                name = "Geladeira Brastemp Frost Free 400L",
                brand = "Brastemp",
                model = "BRM54JK Inox",
                serialNumber = "BRST-400L-99104",
                category = AssetCategory.APPLIANCES,
                purchaseDate = fridgePurchase,
                purchasePriceCents = 419_900L,
                storeName = "Magazine Luiza",
                invoiceNumber = fridgeInvoiceKey,
                manufacturerWarrantyMonths = 12,
                extendedWarrantyMonths = 24,
                attachments = listOf(fridgeAttachment),
                notes = "Garantia estendida contratada na compra com cobertura total de compressor.",
                roomLocation = "Cozinha",
                tags = listOf("Garantia Estendida", "Essencial"),
                createdAtIso = Instant.now().minusSeconds(86400L * 6).toString(),
                updatedAtIso = nowIso
            ),
            Asset(
                id = "asset-honda-civic",
                name = "Honda Civic EXL 2021",
                brand = "Honda",
                model = "2.0 i-VTEC CVT Flex",
                serialNumber = "93HFC2670MZ104928",
                category = AssetCategory.VEHICLE,
                purchaseDate = civicPurchase,
                purchasePriceCents = 12_800_000L,
                storeName = "Honda Daitan Jardins",
                invoiceNumber = "35240858921456000188550010000192837465192837",
                manufacturerWarrantyMonths = 0,
                extendedWarrantyMonths = 0,
                maintenancePlans = listOf(
                    MaintenancePlan(
                        id = "plan-civic-oil",
                        assetId = "asset-honda-civic",
                        title = "Troca de óleo e filtros",
                        intervalMonths = 6,
                        lastPerformedAt = today.plusDays(10).minusMonths(6),
                        nextDueDate = today.plusDays(10),
                        estimatedCostCents = 52_000L
                    ),
                    MaintenancePlan(
                        id = "plan-civic-brakes",
                        assetId = "asset-honda-civic",
                        title = "Revisão de freios e alinhamento",
                        intervalMonths = 12,
                        lastPerformedAt = today.plusMonths(4).minusMonths(12),
                        nextDueDate = today.plusMonths(4),
                        estimatedCostCents = 95_000L
                    )
                ),
                maintenanceLogs = listOf(
                    MaintenanceLog(
                        id = "log-civic-3",
                        planId = "plan-civic-oil",
                        title = "Troca de óleo e filtros",
                        performedAt = today.plusDays(10).minusMonths(6),
                        costCents = 49_500L,
                        providerName = "Oficina Nippon Motors",
                        notes = "Óleo 0W20 sintético Honda, filtro de óleo e filtro de cabine."
                    ),
                    MaintenanceLog(
                        id = "log-civic-2",
                        planId = "plan-civic-brakes",
                        title = "Revisão de freios e alinhamento",
                        performedAt = today.plusMonths(4).minusMonths(12),
                        costCents = 89_000L,
                        providerName = "Honda Daitan Jardins",
                        notes = "Troca de pastilhas dianteiras, fluido DOT 4 e balanceamento 3D."
                    ),
                    MaintenanceLog(
                        id = "log-civic-1",
                        planId = null,
                        title = "Substituição de bateria 60Ah",
                        performedAt = today.minusMonths(14),
                        costCents = 64_000L,
                        providerName = "Moura Express",
                        notes = "Bateria Moura M60GD instalada em domicílio."
                    )
                ),
                notes = "Placa final 7. Manual e chave reserva guardados no cofre.",
                roomLocation = "Garagem",
                tags = listOf("Veículo", "Revisões"),
                insurancePolicy = InsurancePolicy(
                    insurerName = "Porto Seguro Auto",
                    policyNumber = "0531-984210-7",
                    coverageEndDate = today.plusDays(24),
                    annualPremiumCents = 345_000L
                ),
                createdAtIso = Instant.now().minusSeconds(86400L * 5).toString(),
                updatedAtIso = nowIso
            ),
            Asset(
                id = "asset-electrolux-purifier",
                name = "Purificador de Água Electrolux",
                brand = "Electrolux",
                model = "PE12B Bivolt",
                serialNumber = "ELX-PE12-77219",
                category = AssetCategory.HOME,
                purchaseDate = purifierPurchase,
                purchasePriceCents = 79_900L,
                storeName = "Amazon Brasil",
                invoiceNumber = "35260515436940000103550010008819201928374610",
                manufacturerWarrantyMonths = 12,
                extendedWarrantyMonths = 0,
                maintenancePlans = listOf(
                    MaintenancePlan(
                        id = "plan-purifier-filter",
                        assetId = "asset-electrolux-purifier",
                        title = "Troca do refil/filtro",
                        intervalMonths = 6,
                        lastPerformedAt = purifierPurchase,
                        nextDueDate = purifierNextDue,
                        estimatedCostCents = 11_900L
                    )
                ),
                notes = "Usa refil original Electrolux PAUFCB30.",
                roomLocation = "Cozinha",
                tags = listOf("Água", "Filtro"),
                createdAtIso = Instant.now().minusSeconds(86400L * 4).toString(),
                updatedAtIso = nowIso
            ),
            Asset(
                id = "asset-samsung-qled",
                name = "Smart TV Samsung QLED 55\"",
                brand = "Samsung",
                model = "QN55Q70D 4K 120Hz",
                serialNumber = "SMG-QLED55-30918",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = tvPurchase,
                purchasePriceCents = 369_900L,
                storeName = "Casas Bahia",
                invoiceNumber = "35250933041260065290550010002211445566778899",
                manufacturerWarrantyMonths = 12,
                extendedWarrantyMonths = 0,
                notes = "Fixada em painel articulado na sala de estar.",
                roomLocation = "Sala",
                tags = listOf("Entretenimento", "4K"),
                createdAtIso = Instant.now().minusSeconds(86400L * 3).toString(),
                updatedAtIso = nowIso
            ),
            Asset(
                id = "asset-sony-xm5",
                name = "Fone Sony WH-1000XM5",
                brand = "Sony",
                model = "WH-1000XM5 Preto",
                serialNumber = "SNY-XM5-55201",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = sonyPurchase,
                purchasePriceCents = 215_000L,
                storeName = "Kabum!",
                invoiceNumber = "35260405570714000159550010005142331122334466",
                manufacturerWarrantyMonths = 12,
                extendedWarrantyMonths = 0,
                notes = "Cancelamento ativo de ruído para viagens e reuniões.",
                roomLocation = "Escritório",
                tags = listOf("Áudio", "Viagem"),
                createdAtIso = Instant.now().minusSeconds(86400L * 2).toString(),
                updatedAtIso = nowIso
            ),
            Asset(
                id = "asset-nespresso-pop",
                name = "Cafeteira Nespresso Vertuo Pop",
                brand = "Nespresso",
                model = "GCV2 Vermelho Spicy",
                serialNumber = "NSP-VPOP-11402",
                category = AssetCategory.APPLIANCES,
                purchaseDate = nespressoPurchase,
                purchasePriceCents = 64_900L,
                storeName = "Nespresso Boutique",
                invoiceNumber = "35251260409075000152550010006677889900112233",
                manufacturerWarrantyMonths = 12,
                extendedWarrantyMonths = 0,
                notes = "Descalcificação recomendada a cada 300 cápsulas.",
                roomLocation = "Cozinha",
                tags = listOf("Café"),
                createdAtIso = Instant.now().minusSeconds(86400L).toString(),
                updatedAtIso = nowIso
            )
        )
    }

    /**
     * Calcula a data de compra que resulta exatamente na data de término desejada
     * após somar [totalWarrantyMonths] meses (tratando inclusive anos bissextos).
     */
    private fun purchaseDateForExactWarrantyEnd(
        desiredEndDate: LocalDate,
        totalWarrantyMonths: Int
    ): LocalDate {
        val baseCandidate = desiredEndDate.minusMonths(totalWarrantyMonths.toLong())
        val actualEnd = baseCandidate.plusMonths(totalWarrantyMonths.toLong())
        val diffDays = ChronoUnit.DAYS.between(actualEnd, desiredEndDate)
        return baseCandidate.plusDays(diffDays)
    }

    private fun buildDemoAttachment(
        attachmentStorage: AttachmentStorage?,
        spec: DemoReceiptSpec,
        createdAtIso: String
    ): Attachment {
        return attachmentStorage?.ensureDemoReceipt(spec) ?: Attachment(
            id = "att_${spec.fileKey}",
            fileName = spec.fileName,
            fileType = AttachmentType.IMAGE,
            localUri = "demo://${spec.fileKey}.png",
            uploadedAtIso = createdAtIso
        )
    }
}
