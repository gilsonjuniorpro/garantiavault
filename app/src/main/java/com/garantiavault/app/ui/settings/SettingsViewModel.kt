package com.garantiavault.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garantiavault.app.data.local.VaultBackupService
import com.garantiavault.app.di.AppContainer
import com.garantiavault.app.domain.model.ThemeMode
import com.garantiavault.app.domain.model.UserPreferences
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.repository.PreferencesRepository
import com.garantiavault.app.domain.rules.AssetCsvExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class SettingsActionState(
    val isBusy: Boolean = false,
    val shareCsvUri: Uri? = null,
    val snackbarMessage: String? = null
)

class SettingsViewModel(
    private val appContext: Context,
    private val preferencesRepository: PreferencesRepository,
    private val assetRepository: AssetRepository,
    private val backupService: VaultBackupService,
    private val onDataMutated: () -> Unit
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences

    private val _actionState = MutableStateFlow(SettingsActionState())
    val actionState: StateFlow<SettingsActionState> = _actionState.asStateFlow()

    fun selectThemeMode(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)

    fun selectWarrantyAlertDays(days: Int) = preferencesRepository.setWarrantyAlertDays(days)

    fun setCompactAssetCards(compact: Boolean) = preferencesRepository.setCompactAssetCards(compact)

    fun setRemindersEnabled(enabled: Boolean) = preferencesRepository.setRemindersEnabled(enabled)

    fun exportBackupToUri(destinationUri: Uri) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true) }
            runCatching {
                val jsonPayload = backupService.exportBackupJson()
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(destinationUri)?.use { stream ->
                        stream.write(jsonPayload.toByteArray(Charsets.UTF_8))
                    } ?: error("Não foi possível abrir o arquivo de destino.")
                }
            }
                .onSuccess {
                    _actionState.update {
                        it.copy(isBusy = false, snackbarMessage = "Backup JSON exportado com sucesso.")
                    }
                }
                .onFailure { error ->
                    _actionState.update {
                        it.copy(
                            isBusy = false,
                            snackbarMessage = error.message ?: "Falha ao exportar backup JSON."
                        )
                    }
                }
        }
    }

    fun importBackupFromUri(sourceUri: Uri) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true) }
            runCatching {
                val rawJson = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(sourceUri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("Não foi possível ler o arquivo selecionado.")
                }
                backupService.importBackupJson(rawJson).getOrThrow()
            }
                .onSuccess { count ->
                    onDataMutated()
                    _actionState.update {
                        it.copy(
                            isBusy = false,
                            snackbarMessage = "Backup restaurado com sucesso ($count bens)."
                        )
                    }
                }
                .onFailure { error ->
                    _actionState.update {
                        it.copy(
                            isBusy = false,
                            snackbarMessage = error.message ?: "Arquivo de backup inválido."
                        )
                    }
                }
        }
    }

    fun exportCsvForShare() {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true) }
            runCatching {
                val assets = assetRepository.list()
                val csvContent = AssetCsvExporter.export(assets)
                withContext(Dispatchers.IO) {
                    val dir = File(appContext.cacheDir, "dossiers").apply { mkdirs() }
                    val file = File(dir, "garantiavault_bens.csv")
                    file.writeText(csvContent, Charsets.UTF_8)
                    FileProvider.getUriForFile(
                        appContext,
                        "${appContext.packageName}.fileprovider",
                        file
                    )
                }
            }
                .onSuccess { uri ->
                    _actionState.update { it.copy(isBusy = false, shareCsvUri = uri) }
                }
                .onFailure { error ->
                    _actionState.update {
                        it.copy(
                            isBusy = false,
                            snackbarMessage = error.message ?: "Erro ao gerar planilha CSV."
                        )
                    }
                }
        }
    }

    fun consumeShareCsv() = _actionState.update { it.copy(shareCsvUri = null) }
    fun consumeSnackbar() = _actionState.update { it.copy(snackbarMessage = null) }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(
                        appContext = container.applicationContext,
                        preferencesRepository = container.preferencesRepository,
                        assetRepository = container.assetRepository,
                        backupService = container.backupService,
                        onDataMutated = container::notifyDataChanged
                    ) as T
                }
            }
    }
}
