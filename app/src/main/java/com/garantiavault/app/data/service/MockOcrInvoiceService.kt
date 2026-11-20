package com.garantiavault.app.data.service

import com.garantiavault.app.data.local.AttachmentStorage
import com.garantiavault.app.data.local.DemoReceiptSpec
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.Attachment
import com.garantiavault.app.domain.model.AttachmentType
import com.garantiavault.app.domain.model.DemoInvoicePreset
import com.garantiavault.app.domain.model.OcrExtractionResult
import com.garantiavault.app.domain.service.OcrInvoiceService
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * Implementação simulada de OCR de notas fiscais (Fase 1).
 * Simula processamento realista de 1,5s e identifica produtos por preset ou palavras-chave do arquivo.
 */
class MockOcrInvoiceService(
    private val attachmentStorage: AttachmentStorage? = null,
    private val simulatedDelayMs: Long = 1_500L,
    private val todayProvider: () -> LocalDate = { LocalDate.now() }
) : OcrInvoiceService {

    override suspend fun extractFromPreset(preset: DemoInvoicePreset): OcrExtractionResult {
        if (simulatedDelayMs > 0L) delay(simulatedDelayMs)
        val today = todayProvider()
        val template = when (preset) {
            DemoInvoicePreset.NOTEBOOK -> OcrTemplate(
                key = "preset_notebook",
                confidence = 0.97f,
                name = "Notebook Dell XPS 13",
                brand = "Dell",
                model = "9340 Intel Core Ultra 7",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = today.minusDays(22),
                purchasePriceCents = 949_900L,
                storeName = "Dell Brasil Oficial",
                invoiceNumber = "35261172381189000110550010009182736451029384",
                suggestedWarrantyMonths = 12,
                fileName = "NF-e_Dell_XPS_13.png"
            )
            DemoInvoicePreset.FRIDGE -> OcrTemplate(
                key = "preset_fridge",
                confidence = 0.95f,
                name = "Geladeira Panasonic Inverse 435L",
                brand = "Panasonic",
                model = "NR-BB53GV3B Black Glass",
                category = AssetCategory.APPLIANCES,
                purchaseDate = today.minusDays(14),
                purchasePriceCents = 489_900L,
                storeName = "Fast Shop",
                invoiceNumber = "35261143708379000100550020003481920192837465",
                suggestedWarrantyMonths = 12,
                fileName = "NF-e_Geladeira_Panasonic.png"
            )
            DemoInvoicePreset.TV -> OcrTemplate(
                key = "preset_tv",
                confidence = 0.96f,
                name = "Smart TV LG OLED C4 55\"",
                brand = "LG",
                model = "OLED55C4PSA 4K 144Hz",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = today.minusDays(9),
                purchasePriceCents = 619_900L,
                storeName = "Magazine Luiza",
                invoiceNumber = "35261147960950000121550010006543219876543210",
                suggestedWarrantyMonths = 12,
                fileName = "NF-e_LG_OLED_C4_55.png"
            )
        }

        val attachment = attachmentStorage?.ensureDemoReceipt(
            DemoReceiptSpec(
                fileKey = template.key,
                fileName = template.fileName,
                storeName = template.storeName,
                productName = template.name,
                brandModel = "${template.brand} • ${template.model}",
                priceCents = template.purchasePriceCents,
                purchaseDate = template.purchaseDate,
                invoiceKey = template.invoiceNumber
            )
        ) ?: Attachment(
            id = "att_${template.key}_${UUID.randomUUID().toString().take(6)}",
            fileName = template.fileName,
            fileType = AttachmentType.IMAGE,
            localUri = "demo://${template.fileName}",
            uploadedAtIso = Instant.now().toString()
        )

        return template.toResult(attachment)
    }

    override suspend fun extractFromUri(uri: String, fileName: String): OcrExtractionResult {
        if (simulatedDelayMs > 0L) delay(simulatedDelayMs)
        val today = todayProvider()
        val normalized = fileName.lowercase()

        val template = when {
            normalized.contains("macbook") -> OcrTemplate(
                key = "ocr_macbook",
                confidence = 0.98f,
                name = "MacBook Pro 14\" M4",
                brand = "Apple",
                model = "MW2U3BZ/A 16GB/512GB",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = today.minusDays(15),
                purchasePriceCents = 1_499_900L,
                storeName = "iPlace Brasil",
                invoiceNumber = "35261108857392000144550010004455667788990011",
                suggestedWarrantyMonths = 12,
                fileName = fileName
            )
            normalized.contains("notebook") -> OcrTemplate(
                key = "ocr_notebook",
                confidence = 0.96f,
                name = "Notebook Lenovo ThinkPad X1 Carbon",
                brand = "Lenovo",
                model = "Gen 12 Intel Core Ultra 7",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = today.minusDays(18),
                purchasePriceCents = 1_129_900L,
                storeName = "Lenovo Store Brasil",
                invoiceNumber = "35261107275920000161550010007788990011223344",
                suggestedWarrantyMonths = 12,
                fileName = fileName
            )
            normalized.contains("geladeira") -> OcrTemplate(
                key = "ocr_geladeira",
                confidence = 0.94f,
                name = "Geladeira Electrolux Frost Free 431L",
                brand = "Electrolux",
                model = "TF56S Inox",
                category = AssetCategory.APPLIANCES,
                purchaseDate = today.minusDays(25),
                purchasePriceCents = 389_900L,
                storeName = "Casas Bahia",
                invoiceNumber = "35261033041260065290550010001928374655443322",
                suggestedWarrantyMonths = 12,
                fileName = fileName
            )
            normalized.contains("tv") -> OcrTemplate(
                key = "ocr_tv",
                confidence = 0.95f,
                name = "Smart TV Samsung Neo QLED 65\"",
                brand = "Samsung",
                model = "QN65QN85D 4K Mini LED",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = today.minusDays(11),
                purchasePriceCents = 579_900L,
                storeName = "Fast Shop",
                invoiceNumber = "35261143708379000100550010009988776655443321",
                suggestedWarrantyMonths = 12,
                fileName = fileName
            )
            normalized.contains("iphone") || normalized.contains("celular") -> OcrTemplate(
                key = "ocr_phone",
                confidence = 0.97f,
                name = if (normalized.contains("iphone")) "iPhone 16 Pro 256GB" else "Samsung Galaxy S25 Ultra 256GB",
                brand = if (normalized.contains("iphone")) "Apple" else "Samsung",
                model = if (normalized.contains("iphone")) "MYNL3BE/A Titânio" else "SM-S938B Titânio",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = today.minusDays(7),
                purchasePriceCents = 829_900L,
                storeName = "Amazon Brasil",
                invoiceNumber = "35261115436940000103550010003344556677889912",
                suggestedWarrantyMonths = 12,
                fileName = fileName
            )
            normalized.contains("carro") -> OcrTemplate(
                key = "ocr_carro",
                confidence = 0.92f,
                name = "Toyota Corolla Cross XRE 2.0",
                brand = "Toyota",
                model = "XRE 2.0 Direct Shift",
                category = AssetCategory.VEHICLE,
                purchaseDate = today.minusDays(30),
                purchasePriceCents = 17_850_000L,
                storeName = "Toyota Tsusho",
                invoiceNumber = "35261059104760000191550010001020304050607080",
                suggestedWarrantyMonths = 60,
                fileName = fileName
            )
            normalized.contains("ar") -> OcrTemplate(
                key = "ocr_ar",
                confidence = 0.94f,
                name = "Ar-Condicionado Samsung WindFree 12000 BTUs",
                brand = "Samsung",
                model = "AR12CVFAMWKNAZ Inverter",
                category = AssetCategory.APPLIANCES,
                purchaseDate = today.minusDays(20),
                purchasePriceCents = 279_900L,
                storeName = "Leveros Climatização",
                invoiceNumber = "35261051962727000150550010005544332211009988",
                suggestedWarrantyMonths = 12,
                fileName = fileName
            )
            else -> OcrTemplate(
                key = "ocr_default",
                confidence = 0.91f,
                name = "Monitor LG UltraWide 34\" QHD",
                brand = "LG",
                model = "34WR50QC-B Curvo 100Hz",
                category = AssetCategory.ELECTRONICS,
                purchaseDate = today.minusDays(12),
                purchasePriceCents = 219_900L,
                storeName = "Kabum!",
                invoiceNumber = "35261105570714000159550010008172635445362718",
                suggestedWarrantyMonths = 12,
                fileName = fileName.ifBlank { "nota_fiscal_importada.pdf" }
            )
        }

        val attachment = attachmentStorage?.importFromUri(uri, template.fileName) ?: Attachment(
            id = "att_${UUID.randomUUID().toString().take(8)}",
            fileName = template.fileName,
            fileType = if (template.fileName.endsWith(".pdf", ignoreCase = true)) {
                AttachmentType.PDF
            } else {
                AttachmentType.IMAGE
            },
            localUri = uri,
            uploadedAtIso = Instant.now().toString()
        )

        return template.toResult(attachment)
    }

    private data class OcrTemplate(
        val key: String,
        val confidence: Float,
        val name: String,
        val brand: String,
        val model: String,
        val category: AssetCategory,
        val purchaseDate: LocalDate,
        val purchasePriceCents: Long,
        val storeName: String,
        val invoiceNumber: String,
        val suggestedWarrantyMonths: Int,
        val fileName: String
    ) {
        fun toResult(attachment: Attachment): OcrExtractionResult = OcrExtractionResult(
            confidence = confidence,
            name = name,
            brand = brand,
            model = model,
            category = category,
            purchaseDate = purchaseDate,
            purchasePriceCents = purchasePriceCents,
            storeName = storeName,
            invoiceNumber = invoiceNumber,
            suggestedWarrantyMonths = suggestedWarrantyMonths,
            attachment = attachment
        )
    }
}
