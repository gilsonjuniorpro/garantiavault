package com.garantiavault.app.ui.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.Attachment
import com.garantiavault.app.domain.model.DemoInvoicePreset
import com.garantiavault.app.domain.model.InsurancePolicy
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.MaintenancePlan
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.domain.rules.NfeKeyInfo
import com.garantiavault.app.domain.rules.NfeKeyValidator
import com.garantiavault.app.domain.service.OcrInvoiceService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class MaintenancePlanDraft(
    val id: String = "plan_${UUID.randomUUID().toString().take(8)}",
    val title: String,
    val intervalMonths: Int,
    val nextDueDate: LocalDate,
    val lastPerformedAt: LocalDate? = null,
    val estimatedCostCents: Long? = null
)

data class AssetFormUiState(
    val isEditMode: Boolean = false,
    val isLoadingExisting: Boolean = false,
    val isExtractingOcr: Boolean = false,
    val isSaving: Boolean = false,
    val ocrConfidence: Float? = null,
    val name: String = "",
    val brand: String = "",
    val model: String = "",
    val serialNumber: String = "",
    val category: AssetCategory = AssetCategory.ELECTRONICS,
    val purchaseDate: LocalDate = LocalDate.now(),
    val priceInput: String = "",
    val storeName: String = "",
    val invoiceNumber: String = "",
    val manufacturerWarrantyMonthsInput: String = "12",
    val hasExtendedWarranty: Boolean = false,
    val extendedWarrantyMonthsInput: String = "12",
    val notes: String = "",
    val roomLocation: String = "",
    val tagsInput: String = "",
    val hasInsurance: Boolean = false,
    val insurerName: String = "",
    val policyNumber: String = "",
    val insuranceEndDate: LocalDate = LocalDate.now().plusYears(1),
    val insurancePremiumInput: String = "",
    val attachments: List<Attachment> = emptyList(),
    val maintenancePlans: List<MaintenancePlanDraft> = emptyList(),
    val existingLogs: List<MaintenanceLog> = emptyList(),
    val existingCreatedAtIso: String? = null,
    val nameError: String? = null,
    val brandError: String? = null,
    val modelError: String? = null,
    val priceError: String? = null,
    val storeError: String? = null,
    val warrantyError: String? = null,
    val snackbarMessage: String? = null,
    val savedAssetId: String? = null
) {
    val parsedNfeInfo: NfeKeyInfo?
        get() = NfeKeyValidator.parse(invoiceNumber)
}

class AssetFormViewModel(
    private val assetId: String?,
    private val repository: AssetRepository,
    private val ocrService: OcrInvoiceService,
    private val onDataMutated: () -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssetFormUiState(isEditMode = assetId != null))
    val uiState: StateFlow<AssetFormUiState> = _uiState.asStateFlow()

    init {
        if (assetId != null) {
            loadAssetForEditing(assetId)
        }
    }

    private fun loadAssetForEditing(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingExisting = true) }
            runCatching { repository.getById(id) }
                .onSuccess { asset ->
                    if (asset == null) {
                        _uiState.update {
                            it.copy(
                                isLoadingExisting = false,
                                snackbarMessage = "Bem não encontrado para edição."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoadingExisting = false,
                                isEditMode = true,
                                name = asset.name,
                                brand = asset.brand,
                                model = asset.model,
                                serialNumber = asset.serialNumber.orEmpty(),
                                category = asset.category,
                                purchaseDate = asset.purchaseDate,
                                priceInput = CurrencyFormatter.formatInputFromCents(asset.purchasePriceCents),
                                storeName = asset.storeName,
                                invoiceNumber = asset.invoiceNumber.orEmpty(),
                                manufacturerWarrantyMonthsInput = asset.manufacturerWarrantyMonths.toString(),
                                hasExtendedWarranty = asset.extendedWarrantyMonths > 0,
                                extendedWarrantyMonthsInput = if (asset.extendedWarrantyMonths > 0) {
                                    asset.extendedWarrantyMonths.toString()
                                } else {
                                    "12"
                                },
                                notes = asset.notes.orEmpty(),
                                roomLocation = asset.roomLocation.orEmpty(),
                                tagsInput = asset.tags.joinToString(", "),
                                hasInsurance = asset.insurancePolicy != null,
                                insurerName = asset.insurancePolicy?.insurerName.orEmpty(),
                                policyNumber = asset.insurancePolicy?.policyNumber.orEmpty(),
                                insuranceEndDate = asset.insurancePolicy?.coverageEndDate ?: LocalDate.now().plusYears(1),
                                insurancePremiumInput = asset.insurancePolicy?.annualPremiumCents
                                    ?.let { CurrencyFormatter.formatInputFromCents(it) }
                                    .orEmpty(),
                                attachments = asset.attachments,
                                maintenancePlans = asset.maintenancePlans.map { plan ->
                                    MaintenancePlanDraft(
                                        id = plan.id,
                                        title = plan.title,
                                        intervalMonths = plan.intervalMonths,
                                        nextDueDate = plan.nextDueDate,
                                        lastPerformedAt = plan.lastPerformedAt,
                                        estimatedCostCents = plan.estimatedCostCents
                                    )
                                },
                                existingLogs = asset.maintenanceLogs,
                                existingCreatedAtIso = asset.createdAtIso
                            )
                        }
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingExisting = false,
                            snackbarMessage = error.message ?: "Erro ao carregar bem."
                        )
                    }
                }
        }
    }

    fun extractFromPreset(preset: DemoInvoicePreset) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExtractingOcr = true, snackbarMessage = null) }
            runCatching { ocrService.extractFromPreset(preset) }
                .onSuccess { result ->
                    applyOcrResult(result)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isExtractingOcr = false,
                            snackbarMessage = error.message ?: "Falha ao processar nota fiscal de exemplo."
                        )
                    }
                }
        }
    }

    fun extractFromFile(uri: String, fileName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExtractingOcr = true, snackbarMessage = null) }
            runCatching { ocrService.extractFromUri(uri, fileName) }
                .onSuccess { result ->
                    applyOcrResult(result)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isExtractingOcr = false,
                            snackbarMessage = error.message ?: "Falha ao extrair dados do arquivo."
                        )
                    }
                }
        }
    }

    private fun applyOcrResult(result: com.garantiavault.app.domain.model.OcrExtractionResult) {
        _uiState.update { current ->
            val updatedAttachments = (listOf(result.attachment) + current.attachments)
                .distinctBy { it.id }
            current.copy(
                isExtractingOcr = false,
                ocrConfidence = result.confidence,
                name = result.name,
                brand = result.brand,
                model = result.model,
                category = result.category,
                purchaseDate = result.purchaseDate,
                priceInput = CurrencyFormatter.formatInputFromCents(result.purchasePriceCents),
                storeName = result.storeName,
                invoiceNumber = result.invoiceNumber,
                manufacturerWarrantyMonthsInput = result.suggestedWarrantyMonths.toString(),
                attachments = updatedAttachments,
                nameError = null,
                brandError = null,
                modelError = null,
                priceError = null,
                storeError = null,
                warrantyError = null,
                snackbarMessage = "Dados extraídos da nota fiscal com ${(result.confidence * 100).toInt()}% de confiança."
            )
        }
    }

    fun updateName(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun updateBrand(value: String) = _uiState.update { it.copy(brand = value, brandError = null) }
    fun updateModel(value: String) = _uiState.update { it.copy(model = value, modelError = null) }
    fun updateSerialNumber(value: String) = _uiState.update { it.copy(serialNumber = value) }
    fun updateCategory(value: AssetCategory) = _uiState.update { it.copy(category = value) }
    fun updatePurchaseDate(value: LocalDate) = _uiState.update { it.copy(purchaseDate = value) }
    fun updatePriceInput(value: String) = _uiState.update { it.copy(priceInput = value, priceError = null) }
    fun updateStoreName(value: String) = _uiState.update { it.copy(storeName = value, storeError = null) }
    fun updateInvoiceNumber(value: String) = _uiState.update { it.copy(invoiceNumber = value) }
    fun updateManufacturerWarranty(value: String) = _uiState.update {
        it.copy(
            manufacturerWarrantyMonthsInput = value.filter { ch -> ch.isDigit() }.take(3),
            warrantyError = null
        )
    }

    fun toggleExtendedWarranty(enabled: Boolean) = _uiState.update {
        it.copy(hasExtendedWarranty = enabled, warrantyError = null)
    }

    fun updateExtendedWarranty(value: String) = _uiState.update {
        it.copy(
            extendedWarrantyMonthsInput = value.filter { ch -> ch.isDigit() }.take(3),
            warrantyError = null
        )
    }

    fun updateNotes(value: String) = _uiState.update { it.copy(notes = value) }
    fun updateRoomLocation(value: String) = _uiState.update { it.copy(roomLocation = value) }
    fun updateTagsInput(value: String) = _uiState.update { it.copy(tagsInput = value) }
    fun toggleInsurance(enabled: Boolean) = _uiState.update { it.copy(hasInsurance = enabled) }
    fun updateInsurerName(value: String) = _uiState.update { it.copy(insurerName = value) }
    fun updatePolicyNumber(value: String) = _uiState.update { it.copy(policyNumber = value) }
    fun updateInsuranceEndDate(value: LocalDate) = _uiState.update { it.copy(insuranceEndDate = value) }
    fun updateInsurancePremium(value: String) = _uiState.update { it.copy(insurancePremiumInput = value) }

    fun removeAttachment(attachmentId: String) = _uiState.update { state ->
        state.copy(attachments = state.attachments.filterNot { it.id == attachmentId })
    }

    fun addMaintenancePlanDraft(title: String, intervalMonths: Int, estimatedCostCents: Long?) {
        val nextDue = LocalDate.now().plusMonths(intervalMonths.coerceAtLeast(1).toLong())
        val draft = MaintenancePlanDraft(
            title = title.trim(),
            intervalMonths = intervalMonths.coerceAtLeast(1),
            nextDueDate = nextDue,
            estimatedCostCents = estimatedCostCents
        )
        _uiState.update { it.copy(maintenancePlans = it.maintenancePlans + draft) }
    }

    fun removeMaintenancePlanDraft(planId: String) = _uiState.update { state ->
        state.copy(maintenancePlans = state.maintenancePlans.filterNot { it.id == planId })
    }

    fun save() {
        val current = _uiState.value
        val nameErr = if (current.name.trim().isEmpty()) "Informe o nome do bem" else null
        val brandErr = if (current.brand.trim().isEmpty()) "Informe a marca" else null
        val modelErr = if (current.model.trim().isEmpty()) "Informe o modelo" else null
        val storeErr = if (current.storeName.trim().isEmpty()) "Informe a loja ou vendedor" else null

        val parsedPrice = CurrencyFormatter.parseBrlToCents(current.priceInput)
        val priceErr = when {
            current.priceInput.isBlank() -> "Informe o valor pago"
            parsedPrice == null || parsedPrice <= 0L -> "Valor inválido (ex.: 2.499,00)"
            else -> null
        }

        val manufacturerMonths = current.manufacturerWarrantyMonthsInput.toIntOrNull()
        val extendedMonths = if (current.hasExtendedWarranty) {
            current.extendedWarrantyMonthsInput.toIntOrNull()
        } else {
            0
        }
        val warrantyErr = when {
            manufacturerMonths == null || manufacturerMonths < 0 -> "Informe os meses de garantia (0 se não houver)"
            current.hasExtendedWarranty && (extendedMonths == null || extendedMonths <= 0) -> {
                "Informe os meses da garantia estendida"
            }
            else -> null
        }

        if (listOf(nameErr, brandErr, modelErr, storeErr, priceErr, warrantyErr).any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    brandError = brandErr,
                    modelError = modelErr,
                    storeError = storeErr,
                    priceError = priceErr,
                    warrantyError = warrantyErr,
                    snackbarMessage = "Revise os campos destacados antes de salvar."
                )
            }
            return
        }

        val parsedTags = current.tagsInput
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        val parsedInsurance = if (current.hasInsurance && current.insurerName.isNotBlank()) {
            InsurancePolicy(
                insurerName = current.insurerName.trim(),
                policyNumber = current.policyNumber.trim().ifBlank { "Sem número" },
                coverageEndDate = current.insuranceEndDate,
                annualPremiumCents = CurrencyFormatter.parseBrlToCents(current.insurancePremiumInput) ?: 0L
            )
        } else {
            null
        }

        val finalAssetId = assetId ?: "asset_${UUID.randomUUID().toString().take(8)}"
        val nowIso = Instant.now().toString()
        val asset = Asset(
            id = finalAssetId,
            name = current.name.trim(),
            brand = current.brand.trim(),
            model = current.model.trim(),
            serialNumber = current.serialNumber.trim().takeIf { it.isNotBlank() },
            category = current.category,
            purchaseDate = current.purchaseDate,
            purchasePriceCents = parsedPrice!!,
            storeName = current.storeName.trim(),
            invoiceNumber = current.invoiceNumber.trim().takeIf { it.isNotBlank() },
            manufacturerWarrantyMonths = manufacturerMonths!!,
            extendedWarrantyMonths = extendedMonths ?: 0,
            attachments = current.attachments,
            maintenancePlans = current.maintenancePlans.map { draft ->
                MaintenancePlan(
                    id = draft.id,
                    assetId = finalAssetId,
                    title = draft.title,
                    intervalMonths = draft.intervalMonths,
                    lastPerformedAt = draft.lastPerformedAt,
                    nextDueDate = draft.nextDueDate,
                    estimatedCostCents = draft.estimatedCostCents
                )
            },
            maintenanceLogs = current.existingLogs,
            notes = current.notes.trim().takeIf { it.isNotBlank() },
            roomLocation = current.roomLocation.trim().takeIf { it.isNotBlank() },
            tags = parsedTags,
            insurancePolicy = parsedInsurance,
            createdAtIso = current.existingCreatedAtIso ?: nowIso,
            updatedAtIso = nowIso
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            runCatching {
                if (current.isEditMode) {
                    repository.update(asset)
                } else {
                    repository.create(asset)
                }
            }
                .onSuccess { saved ->
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            savedAssetId = saved.id
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            snackbarMessage = error.message ?: "Não foi possível salvar o bem."
                        )
                    }
                }
        }
    }

    fun consumeSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }

    companion object {
        fun factory(container: AppContainer, assetId: String?): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AssetFormViewModel(
                        assetId = assetId,
                        repository = container.assetRepository,
                        ocrService = container.ocrInvoiceService,
                        onDataMutated = container::notifyDataChanged
                    ) as T
                }
            }
    }
}
