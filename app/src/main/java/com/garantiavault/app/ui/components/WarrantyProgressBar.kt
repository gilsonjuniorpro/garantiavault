package com.garantiavault.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.garantiavault.app.domain.model.WarrantyStatus
import com.garantiavault.app.domain.rules.WarrantySummary
import com.garantiavault.app.ui.theme.LocalVaultStatusColors

@Composable
fun WarrantyStatusBadge(
    status: WarrantyStatus,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalVaultStatusColors.current
    val (bg, fg) = when (status) {
        WarrantyStatus.ACTIVE -> statusColors.activeContainer to statusColors.active
        WarrantyStatus.EXPIRING_SOON -> statusColors.warningContainer to statusColors.warning
        WarrantyStatus.EXPIRED -> statusColors.dangerContainer to statusColors.danger
        WarrantyStatus.NONE -> statusColors.neutralContainer to statusColors.neutral
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = status.displayNamePt,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Barra visual de progresso da garantia com transição cromática (verde -> amarelo -> vermelho)
 * e rótulo legível do tempo restante ou expirado.
 */
@Composable
fun WarrantyProgressSection(
    summary: WarrantySummary,
    modifier: Modifier = Modifier,
    barHeight: Dp = 8.dp,
    showPercentage: Boolean = false
) {
    val statusColors = LocalVaultStatusColors.current
    val animatedFraction by animateFloatAsState(
        targetValue = if (summary.status == WarrantyStatus.NONE) 0f else summary.consumedFraction.coerceIn(0.03f, 1f),
        animationSpec = tween(durationMillis = 550),
        label = "warrantyProgress"
    )

    val labelColor = when (summary.status) {
        WarrantyStatus.ACTIVE -> statusColors.active
        WarrantyStatus.EXPIRING_SOON -> statusColors.warning
        WarrantyStatus.EXPIRED -> statusColors.danger
        WarrantyStatus.NONE -> statusColors.neutral
    }

    val barBrush = when (summary.status) {
        WarrantyStatus.ACTIVE -> {
            if (summary.consumedFraction > 0.72f) {
                Brush.horizontalGradient(listOf(statusColors.active, statusColors.warning))
            } else {
                Brush.horizontalGradient(listOf(statusColors.active, statusColors.active.copy(alpha = 0.85f)))
            }
        }
        WarrantyStatus.EXPIRING_SOON -> Brush.horizontalGradient(
            listOf(statusColors.active, statusColors.warning)
        )
        WarrantyStatus.EXPIRED -> Brush.horizontalGradient(
            listOf(statusColors.warning, statusColors.danger)
        )
        WarrantyStatus.NONE -> Brush.horizontalGradient(
            listOf(statusColors.neutral, statusColors.neutral)
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = summary.countdownLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = labelColor
            )
            if (showPercentage && summary.status != WarrantyStatus.NONE) {
                val pct = (summary.consumedFraction * 100).toInt().coerceIn(0, 100)
                Text(
                    text = "$pct% decorrido",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (summary.status != WarrantyStatus.NONE) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(barBrush)
                )
            }
        }
    }
}
