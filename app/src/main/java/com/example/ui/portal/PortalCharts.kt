package com.example.ui.portal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun DualLineAreaChart(
    labels: List<String>,
    primarySeries: List<Float>,
    secondarySeries: List<Float>,
    primaryLabel: String = "Deposits",
    secondaryLabel: String = "Withdrawals",
    primaryColor: Color = PortalColors.RoyalBlue,
    secondaryColor: Color = PortalColors.Orange,
    yMax: Float = 150f,
    ySuffix: String = "K",
    height: Dp = 186.dp
) {
    var selectedIdx by remember { mutableIntStateOf(primarySeries.lastIndex.coerceAtLeast(0)) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = primaryColor, label = primaryLabel)
            Spacer(modifier = Modifier.width(16.dp))
            ChartLegendDot(color = secondaryColor, label = secondaryLabel)
        }

        // Interactive selected day readout pill
        val safeIdx = selectedIdx.coerceIn(0, (labels.size - 1).coerceAtLeast(0))
        if (labels.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PortalColors.SurfaceMuted)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = labels[safeIdx],
                    color = PortalColors.DeepNavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "$primaryLabel: ৳${primarySeries.getOrElse(safeIdx) { 0f }.toInt()}$ySuffix",
                        color = primaryColor,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp
                    )
                    Text(
                        text = "$secondaryLabel: ৳${secondarySeries.getOrElse(safeIdx) { 0f }.toInt()}$ySuffix",
                        color = secondaryColor,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(34.dp)
                    .height(height - 20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf(yMax.toInt(), (yMax * 2f / 3f).toInt(), (yMax / 3f).toInt(), 0).forEach { v ->
                    Text(
                        text = if (v == 0) "0" else "$v$ySuffix",
                        color = PortalColors.TextMuted,
                        fontSize = 9.5.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 4.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    for (i in 0..3) {
                        val y = h * (i / 3f)
                        drawLine(
                            color = PortalColors.BorderLight,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (i == 3) null else dashEffect
                        )
                    }

                    fun drawSmoothArea(values: List<Float>, strokeColor: Color) {
                        if (values.size < 2) return
                        val stepX = w / (values.size - 1).coerceAtLeast(1)
                        val pts = values.mapIndexed { idx, v ->
                            val nx = idx * stepX
                            val ny = h - (v.coerceIn(0f, yMax) / yMax) * h
                            Offset(nx, ny)
                        }
                        val linePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 0 until pts.size - 1) {
                                val p0 = pts[i]
                                val p1 = pts[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }
                        val areaPath = Path().apply {
                            addPath(linePath)
                            lineTo(pts.last().x, h)
                            lineTo(pts.first().x, h)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                listOf(strokeColor.copy(alpha = 0.22f), strokeColor.copy(alpha = 0.02f))
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = strokeColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        pts.forEachIndexed { idx, p ->
                            val isSel = idx == safeIdx
                            drawCircle(
                                color = Color.White,
                                radius = if (isSel) 5.5.dp.toPx() else 3.8.dp.toPx(),
                                center = p
                            )
                            drawCircle(
                                color = strokeColor,
                                radius = if (isSel) 3.8.dp.toPx() else 2.5.dp.toPx(),
                                center = p
                            )
                        }
                    }

                    drawSmoothArea(primarySeries, primaryColor)
                    drawSmoothArea(secondarySeries, secondaryColor)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    labels.forEachIndexed { idx, lbl ->
                        Text(
                            text = lbl,
                            color = if (idx == safeIdx) PortalColors.RoyalBlue else PortalColors.TextMuted,
                            fontWeight = if (idx == safeIdx) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { selectedIdx = idx }
                                .padding(horizontal = 3.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyGroupedBarChart(
    labels: List<String>,
    seriesA: List<Float>,
    seriesB: List<Float>,
    labelA: String = "New Users",
    labelB: String = "Transactions",
    colorA: Color = PortalColors.RoyalBlue,
    colorB: Color = PortalColors.EmeraldBright,
    yMax: Float = 3000f,
    height: Dp = 186.dp
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = colorA, label = labelA)
            Spacer(modifier = Modifier.width(16.dp))
            ChartLegendDot(color = colorB, label = labelB)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(28.dp)
                    .height(height - 20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                val tickMax = yMax.toInt().coerceAtLeast(1)
                val labelsY = listOf(tickMax, (tickMax * 2) / 3, tickMax / 3, 0).map { v ->
                    if (v >= 1000) "${v / 1000}K" else "$v"
                }
                labelsY.forEach { lbl ->
                    Text(
                        text = lbl,
                        color = PortalColors.TextMuted,
                        fontSize = 9.5.sp,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 4.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    for (i in 0..3) {
                        val y = h * (i / 3f)
                        drawLine(
                            color = PortalColors.BorderLight,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (i == 3) null else dashEffect
                        )
                    }
                    val count = labels.size.coerceAtLeast(1)
                    val slotW = w / count
                    val barW = (slotW * 0.28f).coerceAtMost(14.dp.toPx())
                    val gap = (barW * 0.35f).coerceAtLeast(2.dp.toPx())
                    for (i in 0 until count) {
                        val center = slotW * i + slotW / 2f
                        val hA = ((seriesA.getOrElse(i) { 0f } / yMax).coerceIn(0f, 1f)) * h
                        val hB = ((seriesB.getOrElse(i) { 0f } / yMax).coerceIn(0f, 1f)) * h
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(colorA, colorA.copy(alpha = 0.72f))),
                            topLeft = Offset(center - barW - gap / 2f, h - hA),
                            size = Size(barW, hA),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(colorB, colorB.copy(alpha = 0.72f))),
                            topLeft = Offset(center + gap / 2f, h - hB),
                            size = Size(barW, hB),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    labels.forEach { lbl ->
                        Text(
                            text = lbl,
                            color = PortalColors.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklySummaryDonutChart(
    deposits: Double,
    withdrawals: Double,
    pending: Double,
    totalLabel: String = "৳ 1.40M",
    modifier: Modifier = Modifier
) {
    val total = (deposits + withdrawals + pending).coerceAtLeast(1.0)
    val depSweep = (deposits / total * 360.0).toFloat()
    val wdSweep = (withdrawals / total * 360.0).toFloat()
    val pendSweep = (pending / total * 360.0).toFloat()

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(128.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val strokeWidth = 18.dp.toPx()
                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                var start = -90f
                drawArc(
                    color = PortalColors.RoyalBlue,
                    startAngle = start,
                    sweepAngle = depSweep,
                    useCenter = false,
                    style = stroke
                )
                start += depSweep
                drawArc(
                    color = PortalColors.Orange,
                    startAngle = start,
                    sweepAngle = wdSweep,
                    useCenter = false,
                    style = stroke
                )
                start += wdSweep
                drawArc(
                    color = PortalColors.EmeraldBright,
                    startAngle = start,
                    sweepAngle = pendSweep,
                    useCenter = false,
                    style = stroke
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = totalLabel,
                    color = PortalColors.DeepNavy,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1
                )
                Text(
                    text = "Total",
                    color = PortalColors.TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DonutLegendItem(color = PortalColors.RoyalBlue, title = "Deposits", value = formatTaka(deposits))
            DonutLegendItem(color = PortalColors.Orange, title = "Withdrawals", value = formatTaka(withdrawals))
            DonutLegendItem(color = PortalColors.EmeraldBright, title = "Pending", value = formatTaka(pending))
        }
    }
}

@Composable
private fun DonutLegendItem(color: Color, title: String, value: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Column {
            Text(text = title, color = PortalColors.TextSecondary, fontSize = 11.sp, maxLines = 1)
            Text(
                text = value,
                color = PortalColors.DeepNavy,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun HealthSparkline(
    points: List<Float>,
    color: Color = PortalColors.EmeraldBright,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val maxVal = (points.maxOrNull() ?: 100f).coerceAtLeast(1f)
        val step = w / (points.size - 1)
        val path = Path().apply {
            points.forEachIndexed { idx, v ->
                val x = idx * step
                val y = h - (v / maxVal) * (h * 0.85f) - 2.dp.toPx()
                if (idx == 0) moveTo(x, y) else {
                    val px = (idx - 1) * step
                    val py = h - (points[idx - 1] / maxVal) * (h * 0.85f) - 2.dp.toPx()
                    cubicTo((px + x) / 2f, py, (px + x) / 2f, y, x, y)
                }
            }
        }
        val fill = Path().apply {
            addPath(path)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = PortalColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
