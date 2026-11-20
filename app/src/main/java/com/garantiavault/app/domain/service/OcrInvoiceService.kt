package com.garantiavault.app.domain.service

import com.garantiavault.app.domain.model.DemoInvoicePreset
import com.garantiavault.app.domain.model.OcrExtractionResult

/**
 * Contrato de extração estruturada de dados a partir de notas fiscais (imagem ou PDF).
 * Na Fase 2, pode ser implementado via ML Kit, Document AI ou API própria de leitura de NF-e.
 */
interface OcrInvoiceService {
    suspend fun extractFromPreset(preset: DemoInvoicePreset): OcrExtractionResult
    suspend fun extractFromUri(uri: String, fileName: String): OcrExtractionResult
}
