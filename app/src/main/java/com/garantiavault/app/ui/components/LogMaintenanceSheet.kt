package com.garantiavault.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.MaintenancePlan
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.domain.rules.WarrantyCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

/**
 * Bottom sheet reutilizável para registrar uma manutenção concluída (vinculada a um plano ou avulsa).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogMaintenanceBottomSheet(
    assetName: String,
    plan: MaintenancePlan?,
    onConfirm: (MaintenanceLog) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(plan) { mutableStateOf(plan?.title.orEmpty()) }
    var performedAt by remember { mutableStateOf(LocalDate.now()) }
    var costText by remember(plan) {
        mutableStateOf(
            plan?.estimatedCostCents?.let { CurrencyFormatter.formatInputFromCents(it) }.orEmpty()
        )
    }
    var providerName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var costError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val initialMillis = performedAt.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            performedAt = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (plan != null) "Concluir Manutenção" else "Registrar Manutenção",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (plan != null) {
                    "$assetName • ${plan.title}"
                } else {
                    assetName
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (plan == null) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = null
                    },
                    label = { Text("Serviço realizado*") },
                    placeholder = { Text("Ex.: Limpeza interna e troca de pasta térmica") },
                    isError = titleError != null,
                    supportingText = titleError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = WarrantyCalculator.formatDatePtBr(performedAt),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Data realizada") },
                    trailingIcon = {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = "Selecionar data")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showDatePicker = true },
                    enabled = false,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.primary
                    )
                )

                OutlinedTextField(
                    value = costText,
                    onValueChange = {
                        costText = it
                        costError = null
                    },
                    label = { Text("Custo (R$)") },
                    placeholder = { Text("0,00") },
                    prefix = { Text("R$ ") },
                    isError = costError != null,
                    supportingText = costError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = providerName,
                onValueChange = { providerName = it },
                label = { Text("Prestador / Oficina (opcional)") },
                placeholder = { Text("Ex.: Assistência Autorizada") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Observações (opcional)") },
                placeholder = { Text("Peças substituídas, garantia do serviço, etc.") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            if (plan != null) {
                val nextDate = performedAt.plusMonths(plan.intervalMonths.coerceAtLeast(1).toLong())
                Text(
                    text = "Próximo vencimento será recalculado para ${WarrantyCalculator.formatDatePtBr(nextDate)} (+${plan.intervalMonths} meses).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        val finalTitle = (plan?.title ?: title).trim()
                        if (finalTitle.isBlank()) {
                            titleError = "Informe o serviço realizado"
                            return@Button
                        }
                        val parsedCost = if (costText.isBlank()) {
                            0L
                        } else {
                            CurrencyFormatter.parseBrlToCents(costText)
                        }
                        if (parsedCost == null || parsedCost < 0L) {
                            costError = "Valor inválido"
                            return@Button
                        }

                        onConfirm(
                            MaintenanceLog(
                                id = "log_${UUID.randomUUID().toString().take(8)}",
                                planId = plan?.id,
                                title = finalTitle,
                                performedAt = performedAt,
                                costCents = parsedCost,
                                providerName = providerName.trim().takeIf { it.isNotBlank() },
                                notes = notes.trim().takeIf { it.isNotBlank() }
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Salvar registro")
                }
            }
        }
    }
}
