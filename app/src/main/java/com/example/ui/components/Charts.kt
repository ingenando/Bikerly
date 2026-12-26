package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExpenseCategory
import com.example.domain.Formatters
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosIndigo
import com.example.ui.theme.IosMint
import com.example.ui.theme.IosPurple
import com.example.ui.theme.IosRed
import com.example.ui.theme.IosTeal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tabular

@Composable
fun EfficiencyLineChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Registra al menos 2 tanques llenos para graficar tu rendimiento.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextTertiary
            )
        }
        return
    }

    val minVal = (data.minOf { it.second } * 0.88).coerceAtLeast(0.0)
    val maxVal = (data.maxOf { it.second } * 1.12).coerceAtLeast(minVal + 5.0)
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Máx ${Formatters.efficiency(data.maxOf { it.second })}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = TextTertiary
            )
            Text(
                text = "Mín ${Formatters.efficiency(data.minOf { it.second })}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = TextTertiary
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val w = size.width
            val h = size.height
            val padX = 14.dp.toPx()
            val padY = 12.dp.toPx()
            val drawW = (w - padX * 2).coerceAtLeast(1f)
            val drawH = (h - padY * 2).coerceAtLeast(1f)

            // Subtle dashed horizontal guide lines
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = padY + drawH * frac
                drawLine(
                    color = TextPrimary.copy(alpha = 0.08f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
            }

            if (data.size == 1) {
                val pt = Offset(w / 2f, padY + drawH * 0.45f)
                drawCircle(color = IosBlue.copy(alpha = 0.25f), radius = 14.dp.toPx(), center = pt)
                drawCircle(color = IosBlue, radius = 5.dp.toPx(), center = pt)
                return@Canvas
            }

            val points = data.mapIndexed { idx, (_, value) ->
                val x = padX + (idx.toFloat() / (data.size - 1)) * drawW
                val normY = ((value - minVal) / range).toFloat()
                val y = padY + drawH * (1f - normY)
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, h)
                lineTo(points.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(IosBlue.copy(alpha = 0.32f), Color.Transparent),
                    startY = padY,
                    endY = h
                )
            )
            drawPath(
                path = linePath,
                color = IosBlue,
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )
            points.forEach { pt ->
                drawCircle(color = Color.Black, radius = 5.5.dp.toPx(), center = pt)
                drawCircle(color = IosBlue, radius = 3.8.dp.toPx(), center = pt)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            data.forEachIndexed { idx, (label, _) ->
                if (data.size <= 5 || idx == 0 || idx == data.lastIndex || idx == data.size / 2) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlySpendBarChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(120.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sin gastos de gasolina para mostrar aún.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextTertiary
            )
        }
        return
    }
    val maxVal = data.maxOf { it.second }.coerceAtLeast(1.0)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val count = data.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.42f).coerceAtMost(36.dp.toPx()).coerceAtLeast(12.dp.toPx())
            val maxBarH = size.height - 10.dp.toPx()

            data.forEachIndexed { idx, (_, value) ->
                val frac = (value / maxVal).toFloat().coerceIn(0.06f, 1f)
                val barH = maxBarH * frac
                val x = slotW * idx + (slotW - barW) / 2f
                val y = size.height - barH
                val isLast = idx == data.lastIndex
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        if (isLast) listOf(IosCyan, IosBlue)
                        else listOf(TextPrimary.copy(alpha = 0.24f), TextPrimary.copy(alpha = 0.12f))
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEach { (label, amount) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1
                    )
                    Text(
                        text = Formatters.currencyWhole(amount),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).tabular(),
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

fun categoryColor(category: ExpenseCategory): Color = when (category) {
    ExpenseCategory.GASOLINA -> IosBlue
    ExpenseCategory.SERVICIOS -> IosMint
    ExpenseCategory.REFACCIONES -> IosCyan
    ExpenseCategory.ACCESORIOS -> IosIndigo
    ExpenseCategory.MULTAS -> IosRed
    ExpenseCategory.SEGURO -> IosTeal
    ExpenseCategory.OTROS -> IosPurple
}

@Composable
fun CategoryDonutChart(
    totalsByCategory: Map<ExpenseCategory, Double>,
    total: Double,
    modifier: Modifier = Modifier
) {
    val active = totalsByCategory.entries.filter { it.value > 0.0 }.sortedByDescending { it.value }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 16.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                if (total <= 0.0 || active.isEmpty()) {
                    drawArc(
                        color = TextPrimary.copy(alpha = 0.09f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                } else {
                    var startAngle = -90f
                    active.forEach { (cat, value) ->
                        val sweep = ((value / total) * 360.0).toFloat()
                        drawArc(
                            color = categoryColor(cat),
                            startAngle = startAngle,
                            sweepAngle = (sweep - if (active.size > 1) 3f else 0f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "TOTAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
                Text(
                    text = Formatters.currencyWhole(total),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                    color = com.example.ui.theme.TextPrimary
                )
            }
        }
        Spacer(Modifier.width(18.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (active.isEmpty()) {
                Text(
                    text = "Aún no hay gastos registrados este mes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary
                )
            } else {
                active.take(5).forEach { (cat, amount) ->
                    val pct = if (total > 0) (amount / total * 100).toInt() else 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(categoryColor(cat))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = TextTertiary
                        )
                    }
                }
            }
        }
    }
}
