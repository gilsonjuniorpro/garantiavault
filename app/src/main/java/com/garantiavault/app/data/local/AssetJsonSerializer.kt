package com.garantiavault.app.data.local

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.Attachment
import com.garantiavault.app.domain.model.AttachmentType
import com.garantiavault.app.domain.model.InsurancePolicy
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.MaintenancePlan
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

@Serializable
private data class VaultSnapshotDto(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val assets: List<AssetDto> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
private data class AttachmentDto(
    val id: String,
    val fileName: String,
    val fileType: String,
    val localUri: String,
    val uploadedAtIso: String
)

@Serializable
private data class MaintenanceLogDto(
    val id: String,
    val planId: String? = null,
    val title: String,
    val performedAt: String,
    val costCents: Long,
    val providerName: String? = null,
    val notes: String? = null
)

@Serializable
private data class MaintenancePlanDto(
    val id: String,
    val assetId: String,
    val title: String,
    val intervalMonths: Int,
    val lastPerformedAt: String? = null,
    val nextDueDate: String,
    val estimatedCostCents: Long? = null
)

@Serializable
private data class InsurancePolicyDto(
    val insurerName: String,
    val policyNumber: String,
    val coverageEndDate: String,
    val annualPremiumCents: Long
)

@Serializable
private data class AssetDto(
    val id: String,
    val name: String,
    val brand: String,
    val model: String,
    val serialNumber: String? = null,
    val category: String,
    val purchaseDate: String,
    val purchasePriceCents: Long,
    val storeName: String,
    val invoiceNumber: String? = null,
    val manufacturerWarrantyMonths: Int,
    val extendedWarrantyMonths: Int,
    val attachments: List<AttachmentDto> = emptyList(),
    val maintenancePlans: List<MaintenancePlanDto> = emptyList(),
    val maintenanceLogs: List<MaintenanceLogDto> = emptyList(),
    val notes: String? = null,
    val roomLocation: String? = null,
    val tags: List<String> = emptyList(),
    val insurancePolicy: InsurancePolicyDto? = null,
    val isPinned: Boolean = false,
    val createdAtIso: String,
    val updatedAtIso: String
)

interface AssetLocalStore {
    fun readAll(): List<Asset>?
    fun writeAll(assets: List<Asset>)
    fun clear()
}

/**
 * Pure JSON codec for versioned vault snapshots (`schemaVersion = 1`).
 */
object VaultJsonCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(assets: List<Asset>): String {
        val snapshot = VaultSnapshotDto(
            schemaVersion = VaultSnapshotDto.CURRENT_SCHEMA_VERSION,
            assets = assets.map { it.toDto() }
        )
        return json.encodeToString(VaultSnapshotDto.serializer(), snapshot)
    }

    fun decode(rawJson: String): Result<List<Asset>> = runCatching {
        val snapshot = json.decodeFromString(VaultSnapshotDto.serializer(), rawJson)
        require(snapshot.schemaVersion in 1..VaultSnapshotDto.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version: ${snapshot.schemaVersion}"
        }
        snapshot.assets.map { it.toDomain() }
    }
}

/**
 * Persistência local em arquivo JSON versionado (`garantiavault_v1.json`) com escrita atômica.
 */
class JsonFileAssetStore(
    private val targetFile: File
) : AssetLocalStore {

    override fun readAll(): List<Asset>? {
        if (!targetFile.exists()) return null
        return runCatching {
            val content = targetFile.readText(Charsets.UTF_8)
            VaultJsonCodec.decode(content).getOrThrow()
        }.getOrNull()
    }

    override fun writeAll(assets: List<Asset>) {
        targetFile.parentFile?.mkdirs()
        val encoded = VaultJsonCodec.encode(assets)
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        tempFile.writeText(encoded, Charsets.UTF_8)
        if (!tempFile.renameTo(targetFile)) {
            targetFile.writeText(encoded, Charsets.UTF_8)
            tempFile.delete()
        }
    }

    override fun clear() {
        if (targetFile.exists()) {
            targetFile.delete()
        }
    }
}

private fun Asset.toDto(): AssetDto = AssetDto(
    id = id,
    name = name,
    brand = brand,
    model = model,
    serialNumber = serialNumber,
    category = category.name,
    purchaseDate = purchaseDate.toString(),
    purchasePriceCents = purchasePriceCents,
    storeName = storeName,
    invoiceNumber = invoiceNumber,
    manufacturerWarrantyMonths = manufacturerWarrantyMonths,
    extendedWarrantyMonths = extendedWarrantyMonths,
    attachments = attachments.map {
        AttachmentDto(
            id = it.id,
            fileName = it.fileName,
            fileType = it.fileType.name,
            localUri = it.localUri,
            uploadedAtIso = it.uploadedAtIso
        )
    },
    maintenancePlans = maintenancePlans.map {
        MaintenancePlanDto(
            id = it.id,
            assetId = it.assetId,
            title = it.title,
            intervalMonths = it.intervalMonths,
            lastPerformedAt = it.lastPerformedAt?.toString(),
            nextDueDate = it.nextDueDate.toString(),
            estimatedCostCents = it.estimatedCostCents
        )
    },
    maintenanceLogs = maintenanceLogs.map {
        MaintenanceLogDto(
            id = it.id,
            planId = it.planId,
            title = it.title,
            performedAt = it.performedAt.toString(),
            costCents = it.costCents,
            providerName = it.providerName,
            notes = it.notes
        )
    },
    notes = notes,
    roomLocation = roomLocation,
    tags = tags,
    insurancePolicy = insurancePolicy?.let {
        InsurancePolicyDto(
            insurerName = it.insurerName,
            policyNumber = it.policyNumber,
            coverageEndDate = it.coverageEndDate.toString(),
            annualPremiumCents = it.annualPremiumCents
        )
    },
    isPinned = isPinned,
    createdAtIso = createdAtIso,
    updatedAtIso = updatedAtIso
)

private fun AssetDto.toDomain(): Asset = Asset(
    id = id,
    name = name,
    brand = brand,
    model = model,
    serialNumber = serialNumber,
    category = runCatching { AssetCategory.valueOf(category) }.getOrDefault(AssetCategory.OTHER),
    purchaseDate = LocalDate.parse(purchaseDate),
    purchasePriceCents = purchasePriceCents,
    storeName = storeName,
    invoiceNumber = invoiceNumber,
    manufacturerWarrantyMonths = manufacturerWarrantyMonths,
    extendedWarrantyMonths = extendedWarrantyMonths,
    attachments = attachments.map {
        Attachment(
            id = it.id,
            fileName = it.fileName,
            fileType = runCatching { AttachmentType.valueOf(it.fileType) }.getOrDefault(AttachmentType.IMAGE),
            localUri = it.localUri,
            uploadedAtIso = it.uploadedAtIso
        )
    },
    maintenancePlans = maintenancePlans.map {
        MaintenancePlan(
            id = it.id,
            assetId = it.assetId,
            title = it.title,
            intervalMonths = it.intervalMonths,
            lastPerformedAt = it.lastPerformedAt?.let(LocalDate::parse),
            nextDueDate = LocalDate.parse(it.nextDueDate),
            estimatedCostCents = it.estimatedCostCents
        )
    },
    maintenanceLogs = maintenanceLogs.map {
        MaintenanceLog(
            id = it.id,
            planId = it.planId,
            title = it.title,
            performedAt = LocalDate.parse(it.performedAt),
            costCents = it.costCents,
            providerName = it.providerName,
            notes = it.notes
        )
    },
    notes = notes,
    roomLocation = roomLocation,
    tags = tags,
    insurancePolicy = insurancePolicy?.let {
        InsurancePolicy(
            insurerName = it.insurerName,
            policyNumber = it.policyNumber,
            coverageEndDate = LocalDate.parse(it.coverageEndDate),
            annualPremiumCents = it.annualPremiumCents
        )
    },
    isPinned = isPinned,
    createdAtIso = createdAtIso,
    updatedAtIso = updatedAtIso
)
