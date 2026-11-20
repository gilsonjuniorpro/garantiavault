package com.garantiavault.app.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.Attachment
import com.garantiavault.app.domain.model.AttachmentType
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.MaintenancePlan
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.domain.rules.DepreciationEstimate
import com.garantiavault.app.domain.rules.InsuranceCoverageEvaluator
import com.garantiavault.app.domain.rules.InsuranceStatus
import com.garantiavault.app.domain.rules.MaintenanceRules
import com.garantiavault.app.domain.rules.MaintenanceUrgency
import com.garantiavault.app.domain.rules.WarrantyCalculator
import com.garantiavault.app.domain.rules.WarrantySummary
import com.garantiavault.app.ui.components.AssetDetailSkeleton
import com.garantiavault.app.ui.components.CategoryIconBadge
import com.garantiavault.app.ui.components.ErrorStateCard
import com.garantiavault.app.ui.components.LogMaintenanceBottomSheet
import com.garantiavault.app.ui.components.WarrantyProgressSection
import com.garantiavault.app.ui.components.WarrantyStatusBadge
import com.garantiavault.app.ui.theme.LocalVaultStatusColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailScreen(
    viewModel: AssetDetailViewModel,
    onNavigateBack: () -> Unit,
    onEditAsset: (String) -> Unit,
    onOpenDuplicatedAsset: (String) -> Unit = {},
    onShowSnackbar: (message: String, retryAction: (() -> Unit)?) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var previewAttachment by remember { mutableStateOf<Attachment?>(null) }
    var showWarrantyClaimSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showLogMaintenanceSheet by remember { mutableStateOf(false) }
    var selectedPlanForLog by remember { mutableStateOf<MaintenancePlan?>(null) }
    var showAddPlanDialog by remember { mutableStateOf(false) }

    val resolveFileName: (Uri) -> String = { uri ->
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment ?: "comprovante.jpg"
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.addAttachment(uri.toString(), resolveFileName(uri))
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.addAttachment(uri.toString(), resolveFileName(uri))
        }
    }

    LaunchedEffect(state.deleted) {
        if (state.deleted) {
            onShowSnackbar("Bem excluído do cofre.", null)
            onNavigateBack()
        }
    }

    LaunchedEffect(state.duplicatedAssetId) {
        val dupId = state.duplicatedAssetId ?: return@LaunchedEffect
        viewModel.consumeDuplicatedAsset()
        onOpenDuplicatedAsset(dupId)
    }

    LaunchedEffect(state.snackbarEvent) {
        val event = state.snackbarEvent ?: return@LaunchedEffect
        onShowSnackbar(
            event.message,
            if (event.isRetryableError) ({ viewModel.loadAsset() }) else null
        )
        viewModel.consumeSnackbar()
    }

    LaunchedEffect(state.exportedPdfUri) {
        val uri = state.exportedPdfUri ?: return@LaunchedEffect
        val assetName = state.asset?.name ?: "Bem"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, "Dossiê GarantiaVault — $assetName")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Exportar Dossiê (PDF)"))
        viewModel.consumeExportedPdf()
    }

    previewAttachment?.let { att ->
        AttachmentViewerDialog(
            attachment = att,
            onDismiss = { previewAttachment = null }
        )
    }

    val asset = state.asset
    val warranty = state.warranty

    if (showWarrantyClaimSheet && asset != null) {
        WarrantyClaimBottomSheet(
            asset = asset,
            onCopiedMessage = { onShowSnackbar("Texto para SAC copiado para a área de transferência.", null) },
            onDismiss = { showWarrantyClaimSheet = false }
        )
    }

    if (showLogMaintenanceSheet && asset != null) {
        LogMaintenanceBottomSheet(
            assetName = asset.name,
            plan = selectedPlanForLog,
            onConfirm = { log ->
                showLogMaintenanceSheet = false
                selectedPlanForLog = null
                viewModel.logMaintenance(log)
            },
            onDismiss = {
                showLogMaintenanceSheet = false
                selectedPlanForLog = null
            }
        )
    }

    if (showAddPlanDialog) {
        DetailAddPlanDialog(
            onConfirm = { title, interval, cost ->
                showAddPlanDialog = false
                viewModel.addMaintenancePlan(title, interval, cost)
            },
            onDismiss = { showAddPlanDialog = false }
        )
    }

    if (showDeleteDialog && asset != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Excluir bem do cofre?") },
            text = {
                Text("Tem certeza que deseja excluir \"${asset.name}\"? Todos os anexos e históricos de manutenção vinculados serão removidos.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteAsset()
                    }
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = asset?.name ?: "Detalhe do Bem",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    if (asset != null) {
                        IconButton(onClick = viewModel::togglePinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (asset.isPinned) "Desafixar bem" else "Fixar bem",
                                tint = if (asset.isPinned) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(onClick = viewModel::duplicateAsset) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicar bem")
                        }
                        IconButton(onClick = { onEditAsset(asset.id) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isProcessingAction) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            when {
                state.isLoading -> AssetDetailSkeleton()
                state.errorMessage != null || asset == null || warranty == null -> {
                    ErrorStateCard(
                        message = state.errorMessage ?: "Bem não encontrado.",
                        onRetry = { viewModel.loadAsset() }
                    )
                }
                else -> {
                    AssetDetailContent(
                        asset = asset,
                        warranty = warranty,
                        depreciation = state.depreciation,
                        onOpenWarrantyClaim = { showWarrantyClaimSheet = true },
                        onExportDossier = viewModel::exportDossierPdf,
                        onShareTextSummary = {
                            val summaryText = buildString {
                                appendLine("GarantiaVault — ${asset.name}")
                                appendLine("Marca/Modelo: ${asset.brand} ${asset.model}")
                                appendLine("Valor pago: ${CurrencyFormatter.formatBrl(asset.purchasePriceCents)}")
                                appendLine("Compra: ${WarrantyCalculator.formatDatePtBr(asset.purchaseDate)} (${asset.storeName})")
                                appendLine("Garantia: ${warranty.status.displayNamePt} (${warranty.countdownLabel})")
                                asset.serialNumber?.let { appendLine("Série: $it") }
                                asset.invoiceNumber?.let { appendLine("NF-e: $it") }
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Resumo do Bem — ${asset.name}")
                                putExtra(Intent.EXTRA_TEXT, summaryText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Compartilhar resumo"))
                        },
                        onOpenAttachment = { previewAttachment = it },
                        onRemoveAttachment = viewModel::removeAttachment,
                        onAddPhotoAttachment = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onAddPdfAttachment = {
                            docPicker.launch(arrayOf("application/pdf", "image/*"))
                        },
                        onRegisterMaintenanceForPlan = { plan ->
                            selectedPlanForLog = plan
                            showLogMaintenanceSheet = true
                        },
                        onRegisterAdHocMaintenance = {
                            selectedPlanForLog = null
                            showLogMaintenanceSheet = true
                        },
                        onAddPlan = { showAddPlanDialog = true },
                        onRemovePlan = viewModel::removeMaintenancePlan,
                        onRemoveLog = viewModel::removeMaintenanceLog,
                        onCopyField = { label, value ->
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
                            onShowSnackbar("$label copiado para a área de transferência.", null)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssetDetailContent(
    asset: Asset,
    warranty: WarrantySummary,
    depreciation: DepreciationEstimate?,
    onOpenWarrantyClaim: () -> Unit,
    onExportDossier: () -> Unit,
    onShareTextSummary: () -> Unit,
    onOpenAttachment: (Attachment) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onAddPhotoAttachment: () -> Unit,
    onAddPdfAttachment: () -> Unit,
    onRegisterMaintenanceForPlan: (MaintenancePlan) -> Unit,
    onRegisterAdHocMaintenance: () -> Unit,
    onAddPlan: () -> Unit,
    onRemovePlan: (String) -> Unit,
    onRemoveLog: (String) -> Unit,
    onCopyField: (label: String, value: String) -> Unit
) {
    val totalMaintenanceCents = remember(asset.maintenanceLogs) {
        asset.maintenanceLogs.sumOf { it.costCents }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Cabeçalho com resumo completo do bem e garantia
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CategoryIconBadge(category = asset.category, size = 50.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = asset.category.displayNamePt,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = asset.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${asset.brand} • ${asset.model}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        WarrantyStatusBadge(status = warranty.status)
                    }

                    WarrantyProgressSection(
                        summary = warranty,
                        barHeight = 10.dp,
                        showPercentage = true
                    )

                    if (warranty.endDate != null) {
                        val breakdown = buildString {
                            append("Fabricante: ${asset.manufacturerWarrantyMonths}m")
                            if (asset.extendedWarrantyMonths > 0) {
                                append(" + Estendida: ${asset.extendedWarrantyMonths}m")
                            }
                            append(" • Término: ${WarrantyCalculator.formatDatePtBr(warranty.endDate)}")
                        }
                        Text(
                            text = breakdown,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetadataField(
                            label = "Valor pago",
                            value = CurrencyFormatter.formatBrl(asset.purchasePriceCents),
                            emphasized = true,
                            modifier = Modifier.weight(1f)
                        )
                        MetadataField(
                            label = "Data da compra",
                            value = WarrantyCalculator.formatDatePtBr(asset.purchaseDate),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetadataField(
                            label = "Loja / Vendedor",
                            value = asset.storeName,
                            modifier = Modifier.weight(1f)
                        )
                        MetadataField(
                            label = "Nº de série",
                            value = asset.serialNumber ?: "Não informado",
                            copyableValue = asset.serialNumber,
                            onCopy = onCopyField,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    MetadataField(
                        label = "Nota Fiscal / Chave NF-e",
                        value = asset.invoiceNumber ?: "Não informada",
                        copyableValue = asset.invoiceNumber,
                        onCopy = onCopyField
                    )

                    asset.notes?.let { notes ->
                        MetadataField(label = "Observações", value = notes)
                    }

                    if (!asset.roomLocation.isNullOrBlank() || asset.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            asset.roomLocation?.takeIf { it.isNotBlank() }?.let { room ->
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = room,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            asset.tags.forEach { tag ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Botões principais: Acionar Garantia + Exportar Dossiê (PDF)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onOpenWarrantyClaim,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Acionar Garantia", maxLines = 1)
                }

                FilledTonalButton(
                    onClick = onExportDossier,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dossiê (PDF)", maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onShareTextSummary,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Compartilhar Resumo Rápido (Texto)")
            }
        }

        // Card de Seguro / Apólice vinculada
        asset.insurancePolicy?.let { policy ->
            item {
                val statusColors = LocalVaultStatusColors.current
                val evaluation = InsuranceCoverageEvaluator.evaluate(policy)
                val (badgeBg, badgeFg) = when (evaluation.status) {
                    InsuranceStatus.ACTIVE -> statusColors.activeContainer to statusColors.active
                    InsuranceStatus.EXPIRING_SOON -> statusColors.warningContainer to statusColors.warning
                    InsuranceStatus.EXPIRED -> statusColors.dangerContainer to statusColors.danger
                    InsuranceStatus.UNINSURED -> statusColors.neutralContainer to statusColors.neutral
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Seguro • ${policy.insurerName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = evaluation.labelPt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeFg,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Apólice ${policy.policyNumber} • Prêmio anual: ${CurrencyFormatter.formatBrl(policy.annualPremiumCents)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Estimativa de valor atual / depreciação
        if (depreciation != null) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Valor Estimado Atual (${depreciation.retainedPercent}%)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatBrl(depreciation.estimatedCurrentValueCents),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Depreciação média de ${depreciation.annualRatePercent}%/ano para ${asset.category.displayNamePt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Seção de Anexos
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Comprovantes (${asset.attachments.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                        Row {
                            TextButton(onClick = onAddPhotoAttachment) {
                                Text("+ Foto")
                            }
                            TextButton(onClick = onAddPdfAttachment) {
                                Text("+ PDF")
                            }
                        }
                    }

                    if (asset.attachments.isEmpty()) {
                        Text(
                            text = "Nenhum comprovante anexado. Adicione a foto ou PDF da nota fiscal para acesso rápido.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(asset.attachments, key = { it.id }) { attachment ->
                                AttachmentPreviewCard(
                                    attachment = attachment,
                                    onClick = { onOpenAttachment(attachment) },
                                    onRemove = { onRemoveAttachment(attachment.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Seção Planos e Histórico de Manutenções
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Manutenções",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Gasto: ${CurrencyFormatter.formatBrl(totalMaintenanceCents)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onAddPlan,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Novo plano", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onRegisterAdHocMaintenance,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Registrar avulsa", maxLines = 1)
                        }
                    }

                    if (asset.maintenancePlans.isNotEmpty()) {
                        Text(
                            text = "Planos Recorrentes Ativos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        asset.maintenancePlans.forEach { plan ->
                            DetailMaintenancePlanCard(
                                plan = plan,
                                onRegister = { onRegisterMaintenanceForPlan(plan) },
                                onRemove = { onRemovePlan(plan.id) }
                            )
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = "Histórico Cronológico (${asset.maintenanceLogs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (asset.maintenanceLogs.isEmpty()) {
                        Text(
                            text = "Nenhuma manutenção registrada até agora.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        asset.maintenanceLogs.sortedByDescending { it.performedAt }.forEach { log ->
                            MaintenanceTimelineItem(
                                log = log,
                                onRemove = { onRemoveLog(log.id) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun MetadataField(
    label: String,
    value: String,
    emphasized: Boolean = false,
    copyableValue: String? = null,
    onCopy: ((label: String, value: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = value,
                style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
                color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (!copyableValue.isNullOrBlank() && onCopy != null) {
                IconButton(
                    onClick = { onCopy(label, copyableValue) },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copiar $label",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachmentPreviewCard(
    attachment: Attachment,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    var thumbBitmap by remember(attachment.localUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(attachment.localUri) {
        thumbBitmap = withContext(Dispatchers.IO) {
            loadAttachmentPreviewBitmap(context, attachment)
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .width(142.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(102.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap!!.asImageBitmap(),
                        contentDescription = attachment.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (attachment.fileType == AttachmentType.PDF) {
                            Icons.Rounded.PictureAsPdf
                        } else {
                            Icons.Rounded.Image
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remover anexo",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = attachment.fileName,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun DetailMaintenancePlanCard(
    plan: MaintenancePlan,
    onRegister: () -> Unit,
    onRemove: () -> Unit
) {
    val statusColors = LocalVaultStatusColors.current
    val urgency = MaintenanceRules.classifyUrgency(plan.nextDueDate)
    val dueLabel = MaintenanceRules.formatDueLabel(plan.nextDueDate)
    val (bg, fg) = when (urgency) {
        MaintenanceUrgency.OVERDUE -> statusColors.dangerContainer to statusColors.danger
        MaintenanceUrgency.DUE_SOON -> statusColors.warningContainer to statusColors.warning
        MaintenanceUrgency.UPCOMING -> statusColors.activeContainer to statusColors.active
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = dueLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remover plano",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = buildString {
                    append("Próxima: ${WarrantyCalculator.formatDatePtBr(plan.nextDueDate)}")
                    append(" • A cada ${plan.intervalMonths} meses")
                    plan.estimatedCostCents?.let { append(" • Est. ${CurrencyFormatter.formatBrl(it)}") }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FilledTonalButton(
                onClick = onRegister,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Registrar Manutenção")
            }
        }
    }
}

@Composable
private fun MaintenanceTimelineItem(
    log: MaintenanceLog,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(44.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = log.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = CurrencyFormatter.formatBrl(log.costCents),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remover registro",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = buildString {
                    append(WarrantyCalculator.formatDatePtBr(log.performedAt))
                    log.providerName?.let { append(" • $it") }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            log.notes?.let { notes ->
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DetailAddPlanDialog(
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
                    placeholder = { Text("Ex.: Troca de filtro, revisão anual") },
                    isError = error != null,
                    supportingText = error?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = intervalText,
                    onValueChange = { intervalText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Intervalo (meses)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("Custo estimado (R$)") },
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
                        error = "Informe a descrição"
                        return@Button
                    }
                    if (months == null || months <= 0) {
                        error = "Informe um intervalo válido"
                        return@Button
                    }
                    val cost = if (costText.isBlank()) null else CurrencyFormatter.parseBrlToCents(costText)
                    onConfirm(title.trim(), months, cost)
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
