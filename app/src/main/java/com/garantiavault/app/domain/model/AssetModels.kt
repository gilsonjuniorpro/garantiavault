package com.garantiavault.app.domain.model

import java.time.LocalDate

enum class AssetCategory(val displayNamePt: String) {
    ELECTRONICS("Eletrônicos"),
    APPLIANCES("Eletrodomésticos"),
    VEHICLE("Veículos"),
    HOME("Casa"),
    TOOLS("Ferramentas"),
    OTHER("Outros")
}

enum class WarrantyStatus(val displayNamePt: String) {
    ACTIVE("Ativa"),
    EXPIRING_SOON("Vencendo"),
    EXPIRED("Expirada"),
    NONE("Sem garantia")
}

enum class AttachmentType {
    IMAGE,
    PDF
}

data class Attachment(
    val id: String,
    val fileName: String,
    val fileType: AttachmentType,
    val localUri: String,
    val uploadedAtIso: String
)

data class MaintenanceLog(
    val id: String,
    val planId: String? = null,
    val title: String,
    val performedAt: LocalDate,
    val costCents: Long,
    val providerName: String? = null,
    val notes: String? = null
)

data class MaintenancePlan(
    val id: String,
    val assetId: String,
    val title: String,
    val intervalMonths: Int,
    val lastPerformedAt: LocalDate? = null,
    val nextDueDate: LocalDate,
    val estimatedCostCents: Long? = null
)

data class InsurancePolicy(
    val insurerName: String,
    val policyNumber: String,
    val coverageEndDate: LocalDate,
    val annualPremiumCents: Long
)

data class Asset(
    val id: String,
    val name: String,
    val brand: String,
    val model: String,
    val serialNumber: String? = null,
    val category: AssetCategory,
    val purchaseDate: LocalDate,
    val purchasePriceCents: Long,
    val storeName: String,
    val invoiceNumber: String? = null,
    val manufacturerWarrantyMonths: Int,
    val extendedWarrantyMonths: Int,
    val attachments: List<Attachment> = emptyList(),
    val maintenancePlans: List<MaintenancePlan> = emptyList(),
    val maintenanceLogs: List<MaintenanceLog> = emptyList(),
    val notes: String? = null,
    val roomLocation: String? = null,
    val tags: List<String> = emptyList(),
    val insurancePolicy: InsurancePolicy? = null,
    val isPinned: Boolean = false,
    val createdAtIso: String,
    val updatedAtIso: String
)

enum class AssetSort(val displayNamePt: String) {
    EXPIRY_ASC("Vencimento mais próximo"),
    PRICE_DESC("Maior valor"),
    RECENT("Mais recente"),
    NAME_ASC("A–Z")
}

data class AssetFilters(
    val query: String = "",
    val category: AssetCategory? = null,
    val warrantyStatus: WarrantyStatus? = null,
    val sortBy: AssetSort = AssetSort.EXPIRY_ASC
)

enum class DemoInvoicePreset(val labelPt: String) {
    NOTEBOOK("Notebook"),
    FRIDGE("Geladeira"),
    TV("Smart TV")
}

data class OcrExtractionResult(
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
    val attachment: Attachment
)
