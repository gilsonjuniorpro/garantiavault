package com.garantiavault.app.di

import android.content.Context
import com.garantiavault.app.data.local.AndroidAttachmentStorageManager
import com.garantiavault.app.data.local.AttachmentStorage
import com.garantiavault.app.data.local.JsonFileAssetStore
import com.garantiavault.app.data.local.SharedPreferencesRepository
import com.garantiavault.app.data.local.VaultBackupService
import com.garantiavault.app.data.network.MockNetworkSimulator
import com.garantiavault.app.data.pdf.AssetDossierPdfGenerator
import com.garantiavault.app.data.repository.MockAssetRepository
import com.garantiavault.app.data.service.MockOcrInvoiceService
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.repository.PreferencesRepository
import com.garantiavault.app.domain.service.OcrInvoiceService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.File

/**
 * Contêiner de injeção de dependência manual da aplicação.
 *
 * Ponto único de substituição para a Fase 2:
 * - Trocar [MockAssetRepository] por uma implementação com Room + API REST.
 * - Trocar [MockOcrInvoiceService] por integração real com serviço de OCR/NF-e.
 * - Trocar [AndroidAttachmentStorageManager] por upload em Cloud Storage com URLs assinadas.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val networkSimulator: MockNetworkSimulator = MockNetworkSimulator()

    val preferencesRepository: PreferencesRepository = SharedPreferencesRepository(appContext)

    val attachmentStorage: AttachmentStorage = AndroidAttachmentStorageManager(appContext)

    private val assetLocalStore = JsonFileAssetStore(
        targetFile = File(appContext.filesDir, "garantiavault_v1.json")
    )

    val assetRepository: AssetRepository = MockAssetRepository(
        localStore = assetLocalStore,
        networkSimulator = networkSimulator,
        attachmentStorage = attachmentStorage
    )

    val ocrInvoiceService: OcrInvoiceService = MockOcrInvoiceService(
        attachmentStorage = attachmentStorage
    )

    val pdfGenerator: AssetDossierPdfGenerator = AssetDossierPdfGenerator(
        context = appContext,
        attachmentStorage = attachmentStorage
    )

    val backupService: VaultBackupService = VaultBackupService(assetRepository)

    val applicationContext: Context = appContext

    private val _dataChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val dataChanges: SharedFlow<Unit> = _dataChanges.asSharedFlow()

    fun notifyDataChanged() {
        _dataChanges.tryEmit(Unit)
    }
}
