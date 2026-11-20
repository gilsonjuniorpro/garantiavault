package com.garantiavault.app.ui.detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.data.local.AttachmentStorage
import com.garantiavault.app.data.pdf.AssetDossierPdfGenerator
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.MaintenancePlan
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.rules.DepreciationEstimate
import com.garantiavault.app.domain.rules.DepreciationEstimator
import com.garantiavault.app.domain.rules.WarrantyCalculator
import com.garantiavault.app.domain.rules.WarrantySummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class AssetDetailUiState(
    val isLoading: Boolean = true,
    val isProcessingAction: Boolean = false,
    val asset: Asset? = null,
    val warranty: WarrantySummary? = null,
    val depreciation: DepreciationEstimate? = null,
    val errorMessage: String? = null,
    val snackbarEvent: DetailSnackbarEvent? = null,
    val exportedPdfUri: Uri? = null,
    val duplicatedAssetId: String? = null,
    val deleted: Boolean = false
)

data class DetailSnackbarEvent(
    val message: String,
    val isRetryableError: Boolean = false
)

class AssetDetailViewModel(
    private val assetId: String,
    private val repository: AssetRepository,
    private val attachmentStorage: AttachmentStorage,
    private val pdfGenerator: AssetDossierPdfGenerator,
    private val dataChanges: SharedFlow<Unit>,
    private val onDataMutated: () -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssetDetailUiState())
    val uiState: StateFlow<AssetDetailUiState> = _uiState.asStateFlow()

    init {
        loadAsset()
        viewModelScope.launch {
            dataChanges.collect {
                if (!_uiState.value.deleted) {
                    loadAsset(showSkeleton = false)
                }
            }
        }
    }

    fun loadAsset(showSkeleton: Boolean = true) {
        viewModelScope.launch {
            if (showSkeleton) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            runCatching { repository.getById(assetId) }
                .onSuccess { asset ->
                    if (asset == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                asset = null,
                                errorMessage = "Bem não encontrado no cofre."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                asset = asset,
                                warranty = WarrantyCalculator.evaluate(asset),
                                depreciation = DepreciationEstimator.estimate(asset),
                                errorMessage = null
                            )
                        }
                    }
                }
                .onFailure { error ->
                    val message = error.message ?: "Erro ao carregar detalhes do bem."
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            errorMessage = if (current.asset == null) message else null,
                            snackbarEvent = DetailSnackbarEvent(message, isRetryableError = true)
                        )
                    }
                }
        }
    }

    fun addAttachment(sourceUri: String, fileName: String) {
        val currentAsset = _uiState.value.asset ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching {
                val attachment = withContext(Dispatchers.IO) {
                    attachmentStorage.importFromUri(sourceUri, fileName)
                }
                val updated = currentAsset.copy(attachments = currentAsset.attachments + attachment)
                repository.update(updated)
            }
                .onSuccess { updated ->
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            asset = updated,
                            warranty = WarrantyCalculator.evaluate(updated),
                            snackbarEvent = DetailSnackbarEvent("Comprovante anexado com sucesso.")
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Falha ao anexar arquivo.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun removeAttachment(attachmentId: String) {
        val currentAsset = _uiState.value.asset ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching {
                val updated = currentAsset.copy(
                    attachments = currentAsset.attachments.filterNot { it.id == attachmentId }
                )
                repository.update(updated)
            }
                .onSuccess { updated ->
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            asset = updated,
                            warranty = WarrantyCalculator.evaluate(updated),
                            snackbarEvent = DetailSnackbarEvent("Comprovante removido.")
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Falha ao remover anexo.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun logMaintenance(log: MaintenanceLog) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching { repository.logMaintenance(assetId, log) }
                .onSuccess { updated ->
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            asset = updated,
                            warranty = WarrantyCalculator.evaluate(updated),
                            snackbarEvent = DetailSnackbarEvent("Manutenção registrada no histórico.")
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Não foi possível registrar a manutenção.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun addMaintenancePlan(title: String, intervalMonths: Int, estimatedCostCents: Long?) {
        val currentAsset = _uiState.value.asset ?: return
        val newPlan = MaintenancePlan(
            id = "plan_${UUID.randomUUID().toString().take(8)}",
            assetId = currentAsset.id,
            title = title.trim(),
            intervalMonths = intervalMonths.coerceAtLeast(1),
            lastPerformedAt = null,
            nextDueDate = LocalDate.now().plusMonths(intervalMonths.coerceAtLeast(1).toLong()),
            estimatedCostCents = estimatedCostCents
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching {
                repository.update(
                    currentAsset.copy(maintenancePlans = currentAsset.maintenancePlans + newPlan)
                )
            }
                .onSuccess { updated ->
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            asset = updated,
                            snackbarEvent = DetailSnackbarEvent("Plano de manutenção adicionado.")
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Erro ao adicionar plano.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun removeMaintenancePlan(planId: String) {
        val currentAsset = _uiState.value.asset ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching {
                repository.update(
                    currentAsset.copy(
                        maintenancePlans = currentAsset.maintenancePlans.filterNot { it.id == planId }
                    )
                )
            }
                .onSuccess { updated ->
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            asset = updated,
                            snackbarEvent = DetailSnackbarEvent("Plano de manutenção removido.")
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Erro ao remover plano.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun removeMaintenanceLog(logId: String) {
        val currentAsset = _uiState.value.asset ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching {
                repository.update(
                    currentAsset.copy(
                        maintenanceLogs = currentAsset.maintenanceLogs.filterNot { it.id == logId }
                    )
                )
            }
                .onSuccess { updated ->
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            asset = updated,
                            snackbarEvent = DetailSnackbarEvent("Registro removido do histórico.")
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Erro ao remover registro.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun exportDossierPdf() {
        val currentAsset = _uiState.value.asset ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching {
                withContext(Dispatchers.IO) {
                    pdfGenerator.generateDossierUri(currentAsset)
                }
            }
                .onSuccess { uri ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            exportedPdfUri = uri
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Erro ao gerar o Dossiê em PDF."
                            )
                        )
                    }
                }
        }
    }

    fun togglePinned() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching { repository.togglePinned(assetId) }
                .onSuccess { updated ->
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            asset = updated,
                            snackbarEvent = DetailSnackbarEvent(
                                if (updated.isPinned) "Bem fixado no topo da lista." else "Bem desafixado."
                            )
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Não foi possível atualizar fixação.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun duplicateAsset() {
        val currentAsset = _uiState.value.asset ?: return
        val newId = "asset_${UUID.randomUUID().toString().take(8)}"
        val nowIso = Instant.now().toString()
        val copy = currentAsset.copy(
            id = newId,
            name = "${currentAsset.name} (Cópia)",
            serialNumber = null,
            isPinned = false,
            maintenancePlans = currentAsset.maintenancePlans.map { plan ->
                plan.copy(
                    id = "plan_${UUID.randomUUID().toString().take(8)}",
                    assetId = newId
                )
            },
            maintenanceLogs = emptyList(),
            createdAtIso = nowIso,
            updatedAtIso = nowIso
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching { repository.create(copy) }
                .onSuccess { saved ->
                    onDataMutated()
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            duplicatedAssetId = saved.id,
                            snackbarEvent = DetailSnackbarEvent("Bem duplicado com sucesso.")
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Erro ao duplicar bem.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun consumeDuplicatedAsset() = _uiState.update { it.copy(duplicatedAssetId = null) }

    fun deleteAsset() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true) }
            runCatching { repository.delete(assetId) }
                .onSuccess {
                    onDataMutated()
                    _uiState.update { it.copy(isProcessingAction = false, deleted = true) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            snackbarEvent = DetailSnackbarEvent(
                                error.message ?: "Não foi possível excluir o bem.",
                                isRetryableError = true
                            )
                        )
                    }
                }
        }
    }

    fun consumeExportedPdf() = _uiState.update { it.copy(exportedPdfUri = null) }
    fun consumeSnackbar() = _uiState.update { it.copy(snackbarEvent = null) }

    companion object {
        fun factory(container: AppContainer, assetId: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AssetDetailViewModel(
                        assetId = assetId,
                        repository = container.assetRepository,
                        attachmentStorage = container.attachmentStorage,
                        pdfGenerator = container.pdfGenerator,
                        dataChanges = container.dataChanges,
                        onDataMutated = container::notifyDataChanged
                    ) as T
                }
            }
    }
}
