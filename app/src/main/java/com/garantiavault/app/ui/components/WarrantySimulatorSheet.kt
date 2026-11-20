package com.garantiavault.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.garantiavault.app.domain.rules.WarrantyCalculator
import java.time.LocalDate

/**
 * Interactive quick calculator helping users preview exact contractual warranty end dates
 * plus the 90-day Brazilian CDC legal warranty baseline before buying extended coverage.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarrantySimulatorBottomSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var manufacturerInput by remember { mutableStateOf("12") }
    var extendedInput by remember { mutableStateOf("24") }

    val today = remember { LocalDate.now() }
    val manufacturerMonths = manufacturerInput.toIntOrNull()?.coerceIn(0, 120) ?: 0
    val extendedMonths = extendedInput.toIntOrNull()?.coerceIn(0, 120) ?: 0

    val summary = remember(manufacturerMonths, extendedMonths) {
        WarrantyCalculator.evaluate(
            purchaseDate = today,
            manufacturerWarrantyMonths = manufacturerMonths,
            extendedWarrantyMonths = extendedMonths,
            today = today
        )
    }
    val legalCdcEnd = remember(today) { today.plusDays(90) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Simulador de Garantia",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Calcule o término considerando compra hoje (${WarrantyCalculator.formatDatePtBr(today)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = manufacturerInput,
                    onValueChange = { manufacturerInput = it.filter(Char::isDigit).take(3) },
                    label = { Text("Fabricante (meses)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = extendedInput,
                    onValueChange = { extendedInput = it.filter(Char::isDigit).take(3) },
                    label = { Text("Estendida (meses)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Cobertura Total: ${summary.totalMonths} meses",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (summary.endDate != null) {
                            "Término da garantia contratual: ${WarrantyCalculator.formatDatePtBr(summary.endDate)}"
                        } else {
                            "Sem garantia contratual informada."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Garantia legal mínima (CDC 90 dias para bens duráveis): até ${WarrantyCalculator.formatDatePtBr(legalCdcEnd)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
