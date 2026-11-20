package com.garantiavault.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.domain.rules.MonthlyForecastPoint

/**
 * Native Jetpack Compose Canvas bar chart visualizing 12-month projected maintenance expenses.
 */
@Composable
fun MonthlyCostBarChart(
    points: List<MonthlyForecastPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val maxCents = points.maxOf { it.estimatedCostCents }.coerceAtLeast(1L)
    val barColor = MaterialTheme.colorScheme.primary
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val highlightColor = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val totalProjected = points.sumOf { it.estimatedCostCents }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Projeção 12 meses",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = CurrencyFormatter.formatBrl(totalProjected),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val count = points.size
            val slotWidth = size.width / count.toFloat()
            val barWidth = (slotWidth * 0.56f).coerceAtLeast(8f)
            val cornerRadius = CornerRadius(8f, 8f)

            points.forEachIndexed { index, point ->
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val ratio = (point.estimatedCostCents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f)
                val barHeight = if (point.estimatedCostCents > 0L) {
                    (size.height * ratio).coerceAtLeast(12f)
                } else {
                    8f
                }
                val top = size.height - barHeight
                val fill = when {
                    point.estimatedCostCents == 0L -> emptyBarColor
                    index == 0 -> highlightColor
                    else -> barColor
                }
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = cornerRadius
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { point ->
                Text(
                    text = point.labelPt.take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
