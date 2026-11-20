package com.garantiavault.app.ui.form

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.AttachmentType
import com.garantiavault.app.domain.model.DemoInvoicePreset
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.domain.rules.WarrantyCalculator
import com.garantiavault.app.ui.components.AssetDetailSkeleton
import com.garantiavault.app.ui.theme.LocalVaultStatusColors
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssetFormScreen(
    viewModel: AssetFormViewModel,
    onNavigateBack: () -> Unit,
    onSavedSuccess: (assetId: String, isEdit: Boolean) -> Unit,
    onShowSnackbar: (message: String, retryAction: (() -> Unit)?) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showAddPlanDialog by remember { mutableStateOf(false) }

    val resolveFileName: (Uri) -> String = { uri ->
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment ?: "nota_fiscal.jpg"
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.extractFromFile(uri.toString(), resolveFileName(uri))
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.extractFromFile(uri.toString(), resolveFileName(uri))
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage ?: return@LaunchedEffect
        val retry: (() -> Unit)? = if (message.contains("salvar", ignoreCase = true) ||
            message.contains("conexão", ignoreCase = true)
        ) {
            { viewModel.save() }
        } else {
            null
        }
        onShowSnackbar(message, retry)
        viewModel.consumeSnackbar()
    }

    LaunchedEffect(state.savedAssetId) {
        val savedId = state.savedAssetId ?: return@LaunchedEffect
        onSavedSuccess(savedId, state.isEditMode)
    }

    if (showDatePicker) {
        val initialMillis = state.purchaseDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            viewModel.updatePurchaseDate(
                                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            )
                        }
                        showDatePicker = false
                    }
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showAddPlanDialog) {
        AddMaintenancePlanDialog(
            onConfirm = { title, intervalMonths, costCents ->
                viewModel.addMaintenancePlanDraft(title, intervalMonths, costCents)
                showAddPlanDialog = false
            },
            onDismiss = { showAddPlanDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditMode) "Editar Bem" else "Novo Bem",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.isLoadingExisting) {
            AssetDetailSkeleton(modifier = Modifier.padding(innerPadding))
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Passo 1: Scanner / Importação de Nota Fiscal (OCR)
            OcrScannerCard(
                isExtracting = state.isExtractingOcr,
                confidence = state.ocrConfidence,
                onPickPhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickDocument = {
                    documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                },
                onSelectPreset = viewModel::extractFromPreset
            )

            // Passo 2: Formulário revisável
            Text(
                text = "Dados do Bem",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::updateName,
                label = { Text("Nome do bem*") },
                placeholder = { Text("Ex.: MacBook Air M3 13\"") },
                isError = state.nameError != null,
                supportingText = state.nameError?.let { err -> { Text(err) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.brand,
                    onValueChange = viewModel::updateBrand,
                    label = { Text("Marca*") },
                    placeholder = { Text("Ex.: Apple") },
                    isError = state.brandError != null,
                    supportingText = state.brandError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.model,
                    onValueChange = viewModel::updateModel,
                    label = { Text("Modelo*") },
                    placeholder = { Text("Ex.: M3 512GB") },
                    isError = state.modelError != null,
                    supportingText = state.modelError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Categoria",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AssetCategory.entries.forEach { category ->
                        FilterChip(
                            selected = state.category == category,
                            onClick = { viewModel.updateCategory(category) },
                            label = { Text(category.displayNamePt) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.priceInput,
                    onValueChange = viewModel::updatePriceInput,
                    label = { Text("Valor pago (R$)*") },
                    placeholder = { Text("2.499,00") },
                    prefix = { Text("R$ ") },
                    isError = state.priceError != null,
                    supportingText = state.priceError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = WarrantyCalculator.formatDatePtBr(state.purchaseDate),
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Data da compra*") },
                    trailingIcon = {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = "Selecionar data")
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showDatePicker = true }
                )
            }

            OutlinedTextField(
                value = state.storeName,
                onValueChange = viewModel::updateStoreName,
                label = { Text("Loja / Vendedor*") },
                placeholder = { Text("Ex.: Magazine Luiza, Amazon Brasil") },
                isError = state.storeError != null,
                supportingText = state.storeError?.let { err -> { Text(err) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.serialNumber,
                    onValueChange = viewModel::updateSerialNumber,
                    label = { Text("Nº de série") },
                    placeholder = { Text("Opcional") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.invoiceNumber,
                    onValueChange = viewModel::updateInvoiceNumber,
                    label = { Text("Nº / Chave NF-e") },
                    placeholder = { Text("Opcional") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            state.parsedNfeInfo?.let { nfeInfo ->
                if (nfeInfo.isValidStructure) {
                    Text(
                        text = "NF-e válida • UF ${nfeInfo.ufAcronym} • Emissão ${nfeInfo.emissionMonthYear} • CNPJ ${nfeInfo.formattedCnpj}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalVaultStatusColors.current.active,
                        fontWeight = FontWeight.Medium
                    )
                } else if (nfeInfo.normalizedDigits.length >= 12) {
                    Text(
                        text = "Chave NF-e com ${nfeInfo.normalizedDigits.length}/44 dígitos",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Bloco de Garantia
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Cobertura de Garantia",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = state.manufacturerWarrantyMonthsInput,
                        onValueChange = viewModel::updateManufacturerWarranty,
                        label = { Text("Garantia do fabricante (meses)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = state.warrantyError != null,
                        supportingText = state.warrantyError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 3, 12, 24, 36).forEach { months ->
                            AssistChip(
                                onClick = { viewModel.updateManufacturerWarranty(months.toString()) },
                                label = { Text(if (months == 0) "Sem garantia" else "${months}m") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Possui garantia estendida?",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Soma ao prazo original do fabricante",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.hasExtendedWarranty,
                            onCheckedChange = viewModel::toggleExtendedWarranty
                        )
                    }

                    AnimatedVisibility(visible = state.hasExtendedWarranty) {
                        OutlinedTextField(
                            value = state.extendedWarrantyMonthsInput,
                            onValueChange = viewModel::updateExtendedWarranty,
                            label = { Text("Garantia estendida (meses adicionais)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val previewSummary = WarrantyCalculator.evaluate(
                        purchaseDate = state.purchaseDate,
                        manufacturerWarrantyMonths = state.manufacturerWarrantyMonthsInput.toIntOrNull() ?: 0,
                        extendedWarrantyMonths = if (state.hasExtendedWarranty) {
                            state.extendedWarrantyMonthsInput.toIntOrNull() ?: 0
                        } else 0
                    )
                    Text(
                        text = if (previewSummary.endDate != null) {
                            "Previsão de término: ${WarrantyCalculator.formatDatePtBr(previewSummary.endDate)} (${previewSummary.countdownLabel})"
                        } else {
                            "Este bem será salvo sem garantia ativa."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Comprovantes anexados
            if (state.attachments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Comprovantes anexados (${state.attachments.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    state.attachments.forEach { attachment ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (attachment.fileType == AttachmentType.PDF) {
                                        Icons.Rounded.PictureAsPdf
                                    } else {
                                        Icons.Rounded.Image
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = attachment.fileName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.removeAttachment(attachment.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remover anexo")
                                }
                            }
                        }
                    }
                }
            }

            // Planos de Manutenção Recorrente
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Manutenções Recorrentes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = { showAddPlanDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Adicionar plano")
                        }
                    }

                    if (state.maintenancePlans.isEmpty()) {
                        Text(
                            text = "Opcional: programe lembretes recorrentes como troca de filtro, higienização ou revisão.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.maintenancePlans.forEach { plan ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = plan.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "A cada ${plan.intervalMonths} meses • Próxima: ${WarrantyCalculator.formatDatePtBr(plan.nextDueDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.removeMaintenancePlanDraft(plan.id) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remover plano")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = state.roomLocation,
                onValueChange = viewModel::updateRoomLocation,
                label = { Text("Cômodo / Localização (opcional)") },
                placeholder = { Text("Ex.: Sala, Escritório, Cozinha, Garagem") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Sala", "Escritório", "Cozinha", "Quarto", "Garagem").forEach { room ->
                    AssistChip(
                        onClick = { viewModel.updateRoomLocation(room) },
                        label = { Text(room) }
                    )
                }
            }

            OutlinedTextField(
                value = state.tagsInput,
                onValueChange = viewModel::updateTagsInput,
                label = { Text("Tags separadas por vírgula (opcional)") },
                placeholder = { Text("Ex.: Trabalho, Essencial, Viagem") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Bloco opcional de Seguro / Apólice
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Possui seguro / apólice?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Registre seguradora, apólice e prêmio anual",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.hasInsurance,
                            onCheckedChange = viewModel::toggleInsurance
                        )
                    }

                    AnimatedVisibility(visible = state.hasInsurance) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = state.insurerName,
                                onValueChange = viewModel::updateInsurerName,
                                label = { Text("Seguradora") },
                                placeholder = { Text("Ex.: Porto Seguro, Allianz") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.policyNumber,
                                    onValueChange = viewModel::updatePolicyNumber,
                                    label = { Text("Nº Apólice") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = state.insurancePremiumInput,
                                    onValueChange = viewModel::updateInsurancePremium,
                                    label = { Text("Prêmio anual (R$)") },
                                    prefix = { Text("R$ ") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = state.notes,
                onValueChange = viewModel::updateNotes,
                label = { Text("Observações (opcional)") },
                placeholder = { Text("Acessórios inclusos, local de instalação, apólice...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = viewModel::save,
                enabled = !state.isSaving && !state.isExtractingOcr,
                contentPadding = PaddingValues(vertical = 15.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Salvando no cofre...")
                } else {
                    Text(
                        text = if (state.isEditMode) "Salvar Alterações" else "Salvar Bem no Cofre",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OcrScannerCard(
    isExtracting: Boolean,
    confidence: Float?,
    onPickPhoto: () -> Unit,
    onPickDocument: () -> Unit,
    onSelectPreset: (DemoInvoicePreset) -> Unit
) {
    val statusColors = LocalVaultStatusColors.current

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Leitura Inteligente de Nota Fiscal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Passo 1 (opcional) — preencha os campos automaticamente",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (confidence != null && !isExtracting) {
                    Surface(
                        color = statusColors.activeContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = statusColors.active,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${(confidence * 100).toInt()}% confiança",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColors.active,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (isExtracting) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "Extraindo dados da nota fiscal...",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onPickPhoto,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Foto / Galeria")
                    }
                    OutlinedButton(
                        onClick = onPickDocument,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Arquivo PDF")
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Usar Nota Fiscal de Exemplo (1 toque):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DemoInvoicePreset.entries.forEach { preset ->
                            AssistChip(
                                onClick = { onSelectPreset(preset) },
                                label = { Text(preset.labelPt) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddMaintenancePlanDialog(
    onConfirm: (title: String, intervalMonths: Int, estimatedCostCents: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var intervalText by remember { mutableStateOf("6") }
    var costText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Plano de Manutenção") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        error = null
                    },
                    label = { Text("Descrição*") },
                    placeholder = { Text("Ex.: Troca de filtro, higienização") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { err -> { Text(err) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = intervalText,
                    onValueChange = { intervalText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Periodicidade (meses)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("Custo estimado (R$ — opcional)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val months = intervalText.toIntOrNull()
                    if (title.trim().isEmpty()) {
                        error = "Informe a descrição do plano"
                        return@Button
                    }
                    if (months == null || months <= 0) {
                        error = "Informe uma periodicidade válida em meses"
                        return@Button
                    }
                    val cost = if (costText.isBlank()) null else CurrencyFormatter.parseBrlToCents(costText)
                    onConfirm(title.trim(), months, cost)
                }
            ) { Text("Adicionar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
