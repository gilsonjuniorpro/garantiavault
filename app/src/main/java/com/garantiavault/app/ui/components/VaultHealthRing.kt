package com.garantiavault.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garantiavault.app.ui.theme.LocalVaultStatusColors

/**
 * Native Jetpack Compose Canvas radial gauge displaying the 0–100 vault readiness score.
 */
@Composable
fun VaultHealthRing(
    score: Int,
    gradeLabel: String,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalVaultStatusColors.current
    val ringColor = when {
        score >= 80 -> statusColors.active
        score >= 55 -> statusColors.warning
        else -> statusColors.danger
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    var played by remember { mutableStateOf(false) }
    LaunchedEffect(score) { played = true }

    val animatedSweep by animateFloatAsState(
        targetValue = if (played) (score.coerceIn(0, 100) / 100f) * 280f else 0f,
        animationSpec = tween(durationMillis = 750),
        label = "vaultHealthSweep"
    )

    Box(
        modifier = modifier.size(164.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(164.dp)) {
            val strokePx = 16.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 130f,
                sweepAngle = 280f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            drawArc(
                color = ringColor,
                startAngle = 130f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = ringColor
            )
            Text(
                text = gradeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
