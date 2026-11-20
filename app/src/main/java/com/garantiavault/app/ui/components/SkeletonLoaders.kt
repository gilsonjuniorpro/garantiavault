package com.garantiavault.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Composable
fun rememberShimmerBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerLow
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate, 0f),
        end = Offset(translate + 320f, 180f)
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    brush: Brush = rememberShimmerBrush()
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun DashboardSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Grid 2x2 de KPIs
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(2) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ShimmerBox(Modifier.size(32.dp), CircleShape, brush)
                            ShimmerBox(Modifier.fillMaxWidth(0.7f).height(22.dp), brush = brush)
                            ShimmerBox(Modifier.fillMaxWidth(0.55f).height(14.dp), brush = brush)
                        }
                    }
                }
            }
        }
        // CTA
        ShimmerBox(Modifier.fillMaxWidth().height(56.dp), RoundedCornerShape(16.dp), brush)
        // Gráfico
        ShimmerBox(Modifier.fillMaxWidth().height(210.dp), RoundedCornerShape(20.dp), brush)
        // Atenção imediata
        repeat(3) {
            ShimmerBox(Modifier.fillMaxWidth().height(84.dp), RoundedCornerShape(16.dp), brush)
        }
    }
}

@Composable
fun AssetListSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(5) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ShimmerBox(Modifier.size(44.dp), RoundedCornerShape(12.dp), brush)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShimmerBox(Modifier.fillMaxWidth(0.72f).height(18.dp), brush = brush)
                            ShimmerBox(Modifier.fillMaxWidth(0.48f).height(14.dp), brush = brush)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    ShimmerBox(Modifier.fillMaxWidth().height(8.dp), RoundedCornerShape(999.dp), brush)
                }
            }
        }
    }
}

@Composable
fun AssetDetailSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ShimmerBox(Modifier.fillMaxWidth().height(210.dp), RoundedCornerShape(20.dp), brush)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerBox(Modifier.weight(1f).height(48.dp), RoundedCornerShape(14.dp), brush)
            ShimmerBox(Modifier.weight(1f).height(48.dp), RoundedCornerShape(14.dp), brush)
        }
        ShimmerBox(Modifier.fillMaxWidth().height(130.dp), RoundedCornerShape(18.dp), brush)
        ShimmerBox(Modifier.fillMaxWidth().height(160.dp), RoundedCornerShape(18.dp), brush)
    }
}

@Composable
fun MaintenanceListSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShimmerBox(Modifier.fillMaxWidth(0.45f).height(20.dp), brush = brush)
        repeat(4) {
            ShimmerBox(Modifier.fillMaxWidth().height(92.dp), RoundedCornerShape(16.dp), brush)
        }
    }
}
