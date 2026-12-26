@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.wearcast.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal val VisualAccentTeal = Color(0xFF79CFB7)
internal val VisualAccentSky = Color(0xFF7FBAF4)
internal val VisualAccentGold = Color(0xFFE7CB78)
internal val VisualAccentAmber = Color(0xFFEFB766)
internal val VisualAccentCoral = Color(0xFFED8373)
internal val VisualAccentGreen = Color(0xFF78C893)
internal val VisualAccentPurple = Color(0xFF9B78C9)
internal val VisualAccentMaroon = Color(0xFF9C4160)
internal val VisualUnknownGray = Color(0xFF6B7B80)

/**
 * Dual-series hourly line chart with vertical Y-axis min/mid/max labels, horizontal gridlines,
 * current-value indicator, soft area shading, gap breaks, and interactive tap inspection.
 * Never fabricates missing points.
 */
@Composable
internal fun DualHourlyLineChart(
    labels: List<String>,
    primary: List<Double?>,
    primaryLabel: String,
    primaryColor: Color,
    secondary: List<Double?>? = null,
    secondaryLabel: String? = null,
    secondaryColor: Color = VisualAccentSky,
    unit: String,
    chartDescription: String
) {
    val allSamples = (primary + secondary.orEmpty()).filterNotNull()
    if (allSamples.isEmpty()) {
        Text("No hourly values available in cache.", style = MaterialTheme.typography.bodySmall)
        return
    }
    var selectedIndex by remember(labels) { mutableStateOf<Int?>(null) }
    val rawMin = allSamples.min()
    val rawMax = allSamples.max()
    val axisPad = if (rawMax - rawMin < 1.0) 1.0 else (rawMax - rawMin) * 0.12
    val minVal = rawMin - axisPad
    val maxVal = rawMax + axisPad
    val midVal = (minVal + maxVal) / 2.0
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val nowPrimary = primary.firstOrNull()
    val nowSecondary = secondary?.firstOrNull()

    fun fmt(v: Double): String = if (abs(v) >= 100.0 || unit == "%") "${v.roundToInt()}" else "%.1f".format(Locale.ROOT, v)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LegendDot(primaryColor, if (nowPrimary != null) "$primaryLabel (${fmt(nowPrimary)} $unit)" else primaryLabel)
            if (secondary != null && secondaryLabel != null) {
                LegendDot(secondaryColor, if (nowSecondary != null) "$secondaryLabel (${fmt(nowSecondary)} $unit)" else secondaryLabel)
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Vertical Y-axis labels aligned to top/mid/bottom gridlines
            val topLabel = if (unit.length <= 2) "${fmt(maxVal)}$unit" else fmt(maxVal)
            Column(
                Modifier.width(48.dp).height(124.dp).padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(topLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(fmt(midVal), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(fmt(minVal), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Canvas(
                Modifier
                    .weight(1f)
                    .height(124.dp)
                    .semantics {
                        contentDescription = "$chartDescription. Range ${fmt(rawMin)} to ${fmt(rawMax)} $unit." +
                            (nowPrimary?.let { " Current $primaryLabel ${fmt(it)} $unit." }.orEmpty())
                    }
            ) {
                val padTop = 10.dp.toPx()
                val padBottom = 10.dp.toPx()
                val padX = 8.dp.toPx()
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val chartW = (size.width - padX * 2).coerceAtLeast(1f)
                val span = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                // Horizontal gridlines (top, mid, bottom)
                for (step in 0..2) {
                    val y = padTop + chartH * step / 2f
                    drawLine(
                        gridColor.copy(alpha = if (step == 2) 0.9f else 0.55f),
                        Offset(padX, y),
                        Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (step == 2) null else dash
                    )
                }

                // Current-hour vertical reference guide (index 0)
                drawLine(
                    primaryColor.copy(alpha = 0.45f),
                    Offset(padX, padTop),
                    Offset(padX, padTop + chartH),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dash
                )

                fun pointFor(idx: Int, count: Int, value: Double): Offset {
                    val x = padX + chartW * idx / (count - 1).coerceAtLeast(1)
                    val y = padTop + chartH - (((value - minVal) / span).toFloat() * chartH)
                    return Offset(x, y)
                }

                // Soft gradient area under primary contiguous segments
                val pCount = primary.size.coerceAtLeast(2)
                var segStart: Int? = null
                val segPoints = mutableListOf<Offset>()
                fun flushArea() {
                    if (segPoints.size >= 2) {
                        val area = Path().apply {
                            moveTo(segPoints.first().x, padTop + chartH)
                            segPoints.forEach { lineTo(it.x, it.y) }
                            lineTo(segPoints.last().x, padTop + chartH)
                            close()
                        }
                        drawPath(
                            area,
                            brush = Brush.verticalGradient(
                                listOf(primaryColor.copy(alpha = 0.22f), primaryColor.copy(alpha = 0.02f)),
                                startY = padTop,
                                endY = padTop + chartH
                            )
                        )
                    }
                    segPoints.clear()
                    segStart = null
                }
                primary.forEachIndexed { idx, value ->
                    if (value == null) flushArea()
                    else {
                        if (segStart == null) segStart = idx
                        segPoints += pointFor(idx, pCount, value)
                    }
                }
                flushArea()

                fun plotSeries(values: List<Double?>, color: Color, highlightCurrent: Boolean) {
                    val count = values.size.coerceAtLeast(2)
                    var prev: Offset? = null
                    values.forEachIndexed { idx, value ->
                        if (value == null) {
                            prev = null
                        } else {
                            val pt = pointFor(idx, count, value)
                            prev?.let { drawLine(color, it, pt, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round) }
                            val isCurrent = idx == 0 && highlightCurrent
                            val isSelected = selectedIndex == idx
                            if (isCurrent) {
                                drawCircle(color.copy(alpha = 0.28f), radius = 7.5.dp.toPx(), center = pt)
                                drawCircle(onSurface, radius = 4.5.dp.toPx(), center = pt)
                                drawCircle(color, radius = 3.2.dp.toPx(), center = pt)
                            } else {
                                drawCircle(color, radius = if (isSelected) 4.8.dp.toPx() else 2.4.dp.toPx(), center = pt)
                            }
                            prev = pt
                        }
                    }
                }

                if (secondary != null) plotSeries(secondary, secondaryColor, highlightCurrent = false)
                plotSeries(primary, primaryColor, highlightCurrent = true)
            }
        }
        // Tappable time ticks aligned with chart width
        val stride = (labels.size / 6).coerceAtLeast(1)
        Row(Modifier.fillMaxWidth().padding(start = 50.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEachIndexed { idx, tick ->
                if (idx % stride == 0 || idx == labels.lastIndex) {
                    Text(
                        if (idx == 0) "Now" else tick,
                        modifier = Modifier.clickable { selectedIndex = if (selectedIndex == idx) null else idx },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedIndex == idx || idx == 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedIndex == idx || idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        selectedIndex?.let { idx ->
            val pVal = primary.getOrNull(idx)?.let { "${fmt(it)} $unit" } ?: "Unavailable"
            val sVal = secondary?.getOrNull(idx)?.let { " · $secondaryLabel ${fmt(it)} $unit" }.orEmpty()
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    "${labels.getOrNull(idx).orEmpty()} · $primaryLabel $pVal$sVal",
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * True-north wind compass showing direction wind blows FROM (0°=N, 90°=E, 180°=S, 270°=W),
 * plus sustained vs gust shared-axis comparison bars with scale ticks. Never invents direction for calm/missing data.
 */
@Composable
internal fun WindCompassVisual(
    speedDisplay: Double?,
    gustDisplay: Double?,
    unit: String,
    directionFromDeg: Double?,
    cardinal: String?,
    beaufortLabel: String?,
    travelHeadingDeg: Int? = null
) {
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val dialFill = MaterialTheme.colorScheme.surfaceContainerLowest
    val onSurface = MaterialTheme.colorScheme.onSurface
    val validDir = directionFromDeg?.takeUnless { speedDisplay != null && speedDisplay < 0.5 }
    val compassLabel = when {
        directionFromDeg == null -> "Wind direction unavailable"
        validDir == null -> "Calm wind; direction not meaningful"
        else -> "Wind from ${cardinal ?: ""} ${validDir.roundToInt()} degrees true north"
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(134.dp).semantics { contentDescription = compassLabel },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerR = size.minDimension * 0.41f
                val innerR = size.minDimension * 0.29f
                val hubR = size.minDimension * 0.16f

                drawCircle(dialFill, outerR, Offset(cx, cy))
                drawCircle(ringColor, outerR, Offset(cx, cy), style = Stroke(2.dp.toPx()))
                drawCircle(ringColor.copy(alpha = 0.45f), innerR, Offset(cx, cy), style = Stroke(1.dp.toPx()))

                // 16 graduated ticks (cardinal, intercardinal, intermediate)
                for (i in 0 until 16) {
                    val rad = Math.toRadians(i * 22.5 - 90.0)
                    val len = when {
                        i % 4 == 0 -> 8.dp.toPx()
                        i % 2 == 0 -> 5.5.dp.toPx()
                        else -> 3.5.dp.toPx()
                    }
                    val start = Offset(cx + (outerR - len) * cos(rad).toFloat(), cy + (outerR - len) * sin(rad).toFloat())
                    val end = Offset(cx + outerR * cos(rad).toFloat(), cy + outerR * sin(rad).toFloat())
                    drawLine(
                        if (i == 0) VisualAccentCoral else ringColor,
                        start,
                        end,
                        strokeWidth = if (i % 4 == 0) 2.2.dp.toPx() else 1.1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Stylized wind FROM shaft + arrowhead pointing inward from the origin bearing
                if (validDir != null) {
                    val rad = Math.toRadians(validDir - 90.0)
                    val outerTip = Offset(cx + (outerR * 0.94f) * cos(rad).toFloat(), cy + (outerR * 0.94f) * sin(rad).toFloat())
                    val innerNeck = Offset(cx + (hubR * 1.15f) * cos(rad).toFloat(), cy + (hubR * 1.15f) * sin(rad).toFloat())
                    val leftWing = Offset(cx + (outerR * 0.68f) * cos(rad - 0.24).toFloat(), cy + (outerR * 0.68f) * sin(rad - 0.24).toFloat())
                    val rightWing = Offset(cx + (outerR * 0.68f) * cos(rad + 0.24).toFloat(), cy + (outerR * 0.68f) * sin(rad + 0.24).toFloat())
                    val tailEnd = Offset(cx - (outerR * 0.72f) * cos(rad).toFloat(), cy - (outerR * 0.72f) * sin(rad).toFloat())

                    // Subtle downwind tail line
                    drawLine(VisualAccentSky.copy(alpha = 0.45f), Offset(cx, cy), tailEnd, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    // Prominent wind-origin wedge
                    val arrow = Path().apply {
                        moveTo(outerTip.x, outerTip.y)
                        lineTo(leftWing.x, leftWing.y)
                        lineTo(innerNeck.x, innerNeck.y)
                        lineTo(rightWing.x, rightWing.y)
                        close()
                    }
                    drawPath(arrow, color = VisualAccentSky)
                } else {
                    drawCircle(VisualAccentTeal.copy(alpha = 0.35f), hubR * 1.2f, Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                }

                // Center medallion backdrop
                drawCircle(dialFill, hubR, Offset(cx, cy))
                drawCircle(ringColor.copy(alpha = 0.6f), hubR, Offset(cx, cy), style = Stroke(1.dp.toPx()))

                // Optional travel heading marker on outer bezel
                if (travelHeadingDeg != null && travelHeadingDeg in 0..359) {
                    val hRad = Math.toRadians(travelHeadingDeg.toDouble() - 90.0)
                    val marker = Offset(cx + outerR * cos(hRad).toFloat(), cy + outerR * sin(hRad).toFloat())
                    drawCircle(VisualAccentTeal, radius = 4.5.dp.toPx(), center = marker)
                }
            }
            Text("N", Modifier.align(Alignment.TopCenter), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VisualAccentCoral)
            Text("S", Modifier.align(Alignment.BottomCenter), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text("W", Modifier.align(Alignment.CenterStart), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            Text("E", Modifier.align(Alignment.CenterEnd), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (validDir == null) "Calm" else cardinal ?: "${validDir.roundToInt()}°",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = onSurface
                )
                if (validDir != null && cardinal != null) {
                    Text(
                        "${validDir.roundToInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val axisMax = maxOf(speedDisplay ?: 0.0, gustDisplay ?: 0.0, if (unit == "mph") 40.0 else 60.0)
            val gustDelta = if (speedDisplay != null && gustDisplay != null && gustDisplay > speedDisplay) {
                "+${(gustDisplay - speedDisplay).roundToInt()} $unit peak"
            } else null
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    speedDisplay?.let { "${it.roundToInt()} $unit" } ?: "Unavailable",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (validDir != null && !cardinal.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(6.dp), color = VisualAccentSky.copy(alpha = 0.18f)) {
                        Text(
                            "From $cardinal",
                            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Text(
                buildString {
                    append("Sustained")
                    if (validDir != null) append(" · ${validDir.roundToInt()}° true")
                    if (!beaufortLabel.isNullOrBlank()) append(" · $beaufortLabel")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SharedAxisBar(fraction = ((speedDisplay ?: 0.0) / axisMax).toFloat().coerceIn(0f, 1f), color = VisualAccentSky)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    gustDisplay?.let { "Gusts · ${it.roundToInt()} $unit" } ?: "Gusts · Unavailable",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (gustDelta != null) {
                    Text(gustDelta, style = MaterialTheme.typography.labelSmall, color = VisualAccentAmber, fontWeight = FontWeight.Medium)
                }
            }
            SharedAxisBar(fraction = ((gustDisplay ?: 0.0) / axisMax).toFloat().coerceIn(0f, 1f), color = VisualAccentAmber)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(axisMax / 2.0).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${axisMax.roundToInt()} $unit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SharedAxisBar(fraction: Float, color: Color) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(Modifier.fillMaxWidth().height(9.dp)) {
        drawRoundRect(track, cornerRadius = CornerRadius(4.5.dp.toPx()))
        if (fraction > 0f) {
            drawRoundRect(color, size = Size(size.width * fraction, size.height), cornerRadius = CornerRadius(4.5.dp.toPx()))
        }
    }
}

/**
 * Separate precipitation probability (%) bars with Y-axis 0/50/100% reference scale —
 * never conflates percentage with rainfall mm/in volume.
 */
@Composable
internal fun PrecipProbabilityBars(
    hours: List<Pair<String, Double?>>,
    amountsMm: List<Double?>
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val hasAnyProb = hours.any { it.second != null }
    if (!hasAnyProb) {
        Text("Hourly precipitation probability unavailable in cache.", style = MaterialTheme.typography.bodySmall)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Hourly precipitation probability (%) & rainfall volume (mm)", style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(
                Modifier.width(34.dp).padding(top = 18.dp).height(78.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("100%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("50%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("0%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                hours.forEachIndexed { idx, (label, prob) ->
                    val mm = amountsMm.getOrNull(idx)
                    val isNow = idx == 0
                    Column(
                        Modifier.width(42.dp).semantics {
                            contentDescription = "$label: ${prob?.roundToInt()?.let { "$it percent chance" } ?: "unavailable"}${mm?.takeIf { it > 0 }?.let { ", ${"%.1f".format(Locale.ROOT, it)} mm" }.orEmpty()}"
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            prob?.let { "${it.roundToInt()}%" } ?: "—",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isNow || (prob ?: 0.0) >= 50.0) FontWeight.Bold else FontWeight.Normal,
                            color = if ((prob ?: 0.0) >= 50.0) VisualAccentSky else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Canvas(Modifier.width(24.dp).height(78.dp)) {
                            drawRoundRect(track, cornerRadius = CornerRadius(4.dp.toPx()))
                            // 50% reference line
                            drawLine(gridColor.copy(alpha = 0.6f), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1.dp.toPx())
                            if (prob != null && prob > 0.0) {
                                val h = (size.height * (prob / 100.0).toFloat().coerceIn(0f, 1f)).coerceAtLeast(3.dp.toPx())
                                drawRoundRect(
                                    if (prob >= 70.0) VisualAccentSky else VisualAccentSky.copy(alpha = 0.75f),
                                    topLeft = Offset(0f, size.height - h),
                                    size = Size(size.width, h),
                                    cornerRadius = CornerRadius(4.dp.toPx())
                                )
                            }
                        }
                        Text(
                            if (isNow) "Now" else label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isNow) FontWeight.Bold else FontWeight.Normal,
                            color = if (isNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        if (mm != null && mm > 0.0) {
                            Text("${"%.1f".format(Locale.ROOT, mm)}mm", style = MaterialTheme.typography.labelSmall, color = VisualAccentTeal)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Circular percentage ring strictly for true 0–100% measurements (Humidity, Cloud cover).
 * NEVER used for pressure or visibility.
 */
@Composable
internal fun CircularPercentRing(
    percent: Double?,
    label: String,
    ringColor: Color,
    ringSize: Dp = 88.dp
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics {
            contentDescription = "$label: ${percent?.roundToInt()?.let { "$it percent" } ?: "Unavailable"}"
        }
    ) {
        Box(Modifier.size(ringSize), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                val stroke = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round)
                drawArc(track, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
                if (percent != null && percent.isFinite()) {
                    val sweep = (percent.coerceIn(0.0, 100.0) / 100.0 * 360.0).toFloat()
                    drawArc(ringColor, startAngle = -90f, sweepAngle = sweep, useCenter = false, style = stroke)
                }
            }
            Text(
                percent?.let { "${it.roundToInt()}%" } ?: "—",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Vertical cloud layer diagram (High / Mid / Low cloud percentages).
 */
@Composable
internal fun CloudLayerDiagram(lowPct: Double?, midPct: Double?, highPct: Double?) {
    if (lowPct == null && midPct == null && highPct == null) return
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("Cloud altitude layers", style = MaterialTheme.typography.labelMedium)
        listOf(
            Triple("High clouds", highPct, VisualAccentSky.copy(alpha = 0.65f)),
            Triple("Mid clouds", midPct, VisualAccentSky.copy(alpha = 0.85f)),
            Triple("Low clouds", lowPct, VisualAccentTeal)
        ).forEach { (name, pct, color) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, Modifier.width(86.dp), style = MaterialTheme.typography.labelSmall)
                Box(Modifier.weight(1f)) {
                    SharedAxisBar(fraction = ((pct ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f), color = color)
                }
                Text(pct?.let { "${it.roundToInt()}%" } ?: "—", Modifier.width(42.dp), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End)
            }
        }
    }
}

/**
 * Calibrated US AQI 6-segment scale bar with active-band highlight, high-contrast pointer, and text legend.
 */
@Composable
internal fun UsAqiScaleVisual(aqi: Int?, category: UsAqiCategory?) {
    val segments = listOf(
        UsAqiCategory.GOOD to Color(0xFF54B873),
        UsAqiCategory.MODERATE to Color(0xFFE0C448),
        UsAqiCategory.UNHEALTHY_FOR_SENSITIVE to Color(0xFFE69B50),
        UsAqiCategory.UNHEALTHY to Color(0xFFE56D60),
        UsAqiCategory.VERY_UNHEALTHY to Color(0xFF9B78C9),
        UsAqiCategory.HAZARDOUS to Color(0xFF9C4160)
    )
    val markerFraction = aqi?.let { value ->
        when {
            value <= 50 -> (value / 50f) * (1f / 6f)
            value <= 100 -> (1f / 6f) + ((value - 50) / 50f) * (1f / 6f)
            value <= 150 -> (2f / 6f) + ((value - 100) / 50f) * (1f / 6f)
            value <= 200 -> (3f / 6f) + ((value - 150) / 50f) * (1f / 6f)
            value <= 300 -> (4f / 6f) + ((value - 200) / 100f) * (1f / 6f)
            else -> (5f / 6f) + ((value - 300).coerceAtMost(200) / 200f) * (1f / 6f)
        }.coerceIn(0.01f, 0.99f)
    }
    val pointerColor = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics {
            contentDescription = if (aqi != null && category != null) "US AQI $aqi, ${category.label}" else "US AQI unavailable"
        }
    ) {
        Canvas(Modifier.fillMaxWidth().height(30.dp)) {
            val gap = 3.dp.toPx()
            val segW = (size.width - gap * (segments.size - 1)) / segments.size
            val barTop = 12.dp.toPx()
            val barH = 14.dp.toPx()
            segments.forEachIndexed { idx, (cat, color) ->
                val isActive = cat == category
                val left = idx * (segW + gap)
                drawRoundRect(
                    color = if (isActive || category == null) color else color.copy(alpha = 0.62f),
                    topLeft = Offset(left, barTop),
                    size = Size(segW, barH),
                    cornerRadius = CornerRadius(3.5.dp.toPx())
                )
                if (isActive) {
                    drawRoundRect(
                        color = pointerColor,
                        topLeft = Offset(left, barTop),
                        size = Size(segW, barH),
                        cornerRadius = CornerRadius(3.5.dp.toPx()),
                        style = Stroke(1.5.dp.toPx())
                    )
                }
            }
            if (markerFraction != null) {
                val x = size.width * markerFraction
                val tri = Path().apply {
                    moveTo(x, barTop - 1.dp.toPx())
                    lineTo(x - 6.5.dp.toPx(), 1.5.dp.toPx())
                    lineTo(x + 6.5.dp.toPx(), 1.5.dp.toPx())
                    close()
                }
                drawPath(tri, pointerColor)
                drawPath(tri, surfaceColor, style = Stroke(1.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("0", "50", "100", "150", "200", "300+").forEach { tick ->
                Text(tick, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Separate European AQI 6-segment scale bar (0–20–40–60–80–100+). Never mixed with US AQI.
 */
@Composable
internal fun EuAqiScaleVisual(eaqi: Double?, category: EuAqiCategory?) {
    val segments = listOf(
        EuAqiCategory.GOOD to Color(0xFF50F0E6),
        EuAqiCategory.FAIR to Color(0xFF50CCAA),
        EuAqiCategory.MODERATE to Color(0xFFF0E641),
        EuAqiCategory.POOR to Color(0xFFFF5050),
        EuAqiCategory.VERY_POOR to Color(0xFF960032),
        EuAqiCategory.EXTREMELY_POOR to Color(0xFF7D2181)
    )
    val markerFraction = eaqi?.let { value ->
        (value.coerceIn(0.0, 120.0) / 120.0).toFloat().coerceIn(0.01f, 0.99f)
    }
    val pointerColor = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics {
            contentDescription = if (eaqi != null && category != null) "European AQI ${eaqi.roundToInt()}, ${category.label}" else "European AQI unavailable"
        }
    ) {
        Canvas(Modifier.fillMaxWidth().height(30.dp)) {
            val gap = 3.dp.toPx()
            val segW = (size.width - gap * (segments.size - 1)) / segments.size
            val barTop = 12.dp.toPx()
            val barH = 14.dp.toPx()
            segments.forEachIndexed { idx, (cat, color) ->
                val isActive = cat == category
                val left = idx * (segW + gap)
                drawRoundRect(
                    color = if (isActive || category == null) color else color.copy(alpha = 0.62f),
                    topLeft = Offset(left, barTop),
                    size = Size(segW, barH),
                    cornerRadius = CornerRadius(3.5.dp.toPx())
                )
                if (isActive) {
                    drawRoundRect(
                        color = pointerColor,
                        topLeft = Offset(left, barTop),
                        size = Size(segW, barH),
                        cornerRadius = CornerRadius(3.5.dp.toPx()),
                        style = Stroke(1.5.dp.toPx())
                    )
                }
            }
            if (markerFraction != null) {
                val x = size.width * markerFraction
                val tri = Path().apply {
                    moveTo(x, barTop - 1.dp.toPx())
                    lineTo(x - 6.5.dp.toPx(), 1.5.dp.toPx())
                    lineTo(x + 6.5.dp.toPx(), 1.5.dp.toPx())
                    close()
                }
                drawPath(tri, pointerColor)
                drawPath(tri, surfaceColor, style = Stroke(1.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("0", "20", "40", "60", "80", "100+").forEach { tick ->
                Text(tick, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Dynamic solar arc driven by Astronomy Engine sunrise, solar noon, sunset, and actual sun elevation.
 * Includes a daylight sky dome tint, elevation badge, and 24-hour twilight/daylight/night timeline bar.
 */
@Composable
internal fun SolarArcVisual(
    sunriseEpoch: Long?,
    sunsetEpoch: Long?,
    solarNoonEpoch: Long?,
    civilDawnEpoch: Long?,
    civilDuskEpoch: Long?,
    sunElevationDeg: Double?,
    nowEpoch: Long,
    zone: ZoneId
) {
    val horizonColor = MaterialTheme.colorScheme.outlineVariant
    val format = DateTimeFormatter.ofPattern("HH:mm")
    val dayStart = Instant.ofEpochSecond(nowEpoch).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().epochSecond
    val dayEnd = Instant.ofEpochSecond(nowEpoch).atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().epochSecond
    val daySpan = (dayEnd - dayStart).coerceAtLeast(1L).toFloat()

    val progress = when {
        sunriseEpoch != null && sunsetEpoch != null && sunsetEpoch > sunriseEpoch ->
            ((nowEpoch - sunriseEpoch).toFloat() / (sunsetEpoch - sunriseEpoch).toFloat()).coerceIn(0f, 1f)
        else -> null
    }
    val aboveHorizon = (sunElevationDeg ?: -1.0) >= 0.0

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (sunElevationDeg != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (aboveHorizon) VisualAccentGold.copy(alpha = 0.22f) else VisualAccentSky.copy(alpha = 0.18f)
                ) {
                    Text(
                        "${if (aboveHorizon) "Above horizon" else "Below horizon"} · ${"%.1f".format(Locale.ROOT, sunElevationDeg)}°",
                        Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    "Now ${Instant.ofEpochSecond(nowEpoch).atZone(zone).format(format)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(132.dp)
                .semantics {
                    contentDescription = "Solar arc. Sun elevation ${sunElevationDeg?.let { "${"%.1f".format(Locale.ROOT, it)} degrees" } ?: "unavailable"}."
                }
        ) {
            val padX = 16.dp.toPx()
            val horizonY = size.height * 0.76f
            val peakY = size.height * 0.14f
            val leftX = padX
            val rightX = size.width - padX
            val midX = size.width / 2f
            val ctrlY = peakY * 2f - horizonY + size.height * 0.10f
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

            // Subtle sky dome fill under the solar arc
            val fillPath = Path().apply {
                moveTo(leftX, horizonY)
                quadraticTo(midX, ctrlY, rightX, horizonY)
                close()
            }
            drawPath(
                fillPath,
                brush = Brush.verticalGradient(
                    listOf(VisualAccentGold.copy(alpha = 0.20f), VisualAccentGold.copy(alpha = 0.02f)),
                    startY = peakY,
                    endY = horizonY
                )
            )

            // Solar noon vertical dashed guide
            drawLine(horizonColor.copy(alpha = 0.5f), Offset(midX, peakY), Offset(midX, horizonY), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            // Horizon line
            drawLine(horizonColor, Offset(leftX, horizonY), Offset(rightX, horizonY), strokeWidth = 1.6.dp.toPx())

            // Schematic quadratic daylight arc
            val arcPath = Path().apply {
                moveTo(leftX, horizonY)
                quadraticTo(midX, ctrlY, rightX, horizonY)
            }
            drawPath(
                arcPath,
                color = VisualAccentGold,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Sunrise / sunset horizon dots
            drawCircle(VisualAccentGold, 4.5.dp.toPx(), Offset(leftX, horizonY))
            drawCircle(VisualAccentAmber, 4.5.dp.toPx(), Offset(rightX, horizonY))

            // Sun position marker
            if (progress != null && aboveHorizon) {
                val t = progress
                val sunX = (1 - t) * (1 - t) * leftX + 2 * (1 - t) * t * midX + t * t * rightX
                val sunY = (1 - t) * (1 - t) * horizonY + 2 * (1 - t) * t * ctrlY + t * t * horizonY
                drawLine(VisualAccentGold.copy(alpha = 0.45f), Offset(sunX, sunY), Offset(sunX, horizonY), strokeWidth = 1.2.dp.toPx(), pathEffect = dash)
                drawCircle(VisualAccentGold.copy(alpha = 0.22f), 16.dp.toPx(), Offset(sunX, sunY))
                drawCircle(VisualAccentGold.copy(alpha = 0.40f), 11.dp.toPx(), Offset(sunX, sunY))
                drawCircle(VisualAccentGold, 7.5.dp.toPx(), Offset(sunX, sunY))
            } else if (sunElevationDeg != null) {
                val belowY = if (aboveHorizon) peakY + 20.dp.toPx() else (horizonY + 16.dp.toPx()).coerceAtMost(size.height - 9.dp.toPx())
                val markerX = ((nowEpoch - dayStart) / daySpan).coerceIn(0.08f, 0.92f) * (rightX - leftX) + leftX
                drawLine(VisualAccentSky.copy(alpha = 0.45f), Offset(markerX, horizonY), Offset(markerX, belowY), strokeWidth = 1.2.dp.toPx(), pathEffect = dash)
                drawCircle(if (aboveHorizon) VisualAccentGold else VisualAccentSky.copy(alpha = 0.26f), 12.dp.toPx(), Offset(markerX, belowY))
                drawCircle(if (aboveHorizon) VisualAccentGold else VisualAccentSky, 6.5.dp.toPx(), Offset(markerX, belowY))
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                sunriseEpoch?.let { "Sunrise ${Instant.ofEpochSecond(it).atZone(zone).format(format)}" }
                    ?: if (aboveHorizon) "Polar day (no sunrise)" else "Polar night (no sunrise)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            solarNoonEpoch?.let {
                Text("Noon ${Instant.ofEpochSecond(it).atZone(zone).format(format)}", style = MaterialTheme.typography.labelSmall)
            }
            Text(
                sunsetEpoch?.let { "Sunset ${Instant.ofEpochSecond(it).atZone(zone).format(format)}" }
                    ?: "No sunset",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        // 24-hour twilight / daylight timeline bar
        val nightColor = Color(0xFF2D3952)
        val twilightColor = Color(0xFF7B93BE)
        Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            drawRoundRect(nightColor, cornerRadius = CornerRadius(6.dp.toPx()))
            fun drawSpan(fromEpoch: Long?, toEpoch: Long?, color: Color) {
                if (fromEpoch == null || toEpoch == null || toEpoch <= fromEpoch) return
                val x0 = ((fromEpoch - dayStart) / daySpan).coerceIn(0f, 1f) * size.width
                val x1 = ((toEpoch - dayStart) / daySpan).coerceIn(0f, 1f) * size.width
                if (x1 > x0) drawRect(color, Offset(x0, 0f), Size(x1 - x0, size.height))
            }
            drawSpan(civilDawnEpoch, civilDuskEpoch, twilightColor)
            drawSpan(sunriseEpoch, sunsetEpoch, VisualAccentGold)
            // Current time marker needle + dot
            val nowX = ((nowEpoch - dayStart) / daySpan).coerceIn(0.01f, 0.99f) * size.width
            drawLine(Color.White, Offset(nowX, 0f), Offset(nowX, size.height), strokeWidth = 2.4.dp.toPx())
            drawCircle(Color.White, 3.dp.toPx(), Offset(nowX, size.height / 2f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("12 AM", "6 AM", "Noon", "6 PM", "12 AM").forEach { tick ->
                Text(tick, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendDot(nightColor, "Night")
            LegendDot(twilightColor, "Twilight")
            LegendDot(VisualAccentGold, "Daylight")
        }
    }
}

/**
 * 12-segment EPA/WHO UV Index scale (0–2 Low, 3–5 Moderate, 6–7 High, 8–10 Very High, 11+ Extreme).
 */
@Composable
internal fun UvScaleBarVisual(currentUv: Double?, category: UvCategory?) {
    val colors = listOf(
        VisualAccentGreen, VisualAccentGreen, VisualAccentGreen,
        VisualAccentGold, VisualAccentGold, VisualAccentGold,
        VisualAccentAmber, VisualAccentAmber,
        VisualAccentCoral, VisualAccentCoral, VisualAccentCoral,
        VisualAccentPurple
    )
    val highlighted = currentUv?.roundToInt()?.coerceIn(0, 11)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            colors.forEachIndexed { idx, color ->
                val active = highlighted == idx
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(if (active) 20.dp else 13.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (active) color else color.copy(alpha = 0.68f))
                            .then(
                                if (active) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(3.dp))
                                else Modifier
                            )
                    )
                    Text(
                        if (idx == 11) "11+" else "$idx",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (category != null) {
            Text(
                "Category: ${category.label} · Shade, UPF clothing, wide-brim hat, UV400 sunglasses, SPF 30+ sunscreen",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Dynamic geometric lunar phase disc rendered on Canvas from Astronomy Engine illumination fraction
 * and phase code (0..7) — with subtle lunar maria shading & limb glow, never a generic static emoji.
 */
@Composable
internal fun MoonPhaseDiscVisual(
    illuminationPct: Double?,
    phaseCode: Int?,
    phaseLabel: String?,
    discSize: Dp = 96.dp
) {
    val litColor = Color(0xFFE4E9E1)
    val mariaTint = Color(0xFFBAC4BD)
    val darkColor = Color(0xFF242E3E)
    val limbColor = Color(0xFF7D95A0)
    val pct = illuminationPct?.coerceIn(0.0, 100.0)
    val waxing = (phaseCode ?: 0) in 1..4
    Box(
        Modifier.size(discSize).semantics {
            contentDescription = "${phaseLabel ?: "Moon phase"}, ${pct?.roundToInt()?.let { "$it percent illuminated" } ?: "illumination unavailable"}"
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 4.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height / 2f
            // Subtle halo glow when illuminated
            if ((pct ?: 0.0) > 15.0 && discSize >= 48.dp) {
                drawCircle(litColor.copy(alpha = 0.14f), r + 3.dp.toPx(), Offset(cx, cy))
            }
            drawCircle(darkColor, r, Offset(cx, cy))
            if (pct != null && pct > 1.0) {
                if (pct >= 99.0) {
                    drawCircle(litColor, r, Offset(cx, cy))
                } else {
                    val f = (pct / 100.0).toFloat()
                    val oval = Rect(cx - r, cy - r, cx + r, cy + r)
                    val startAngle = if (waxing) -90f else 90f
                    drawArc(litColor, startAngle = startAngle, sweepAngle = 180f, useCenter = true, topLeft = oval.topLeft, size = oval.size)
                    val rx = abs(1f - 2f * f) * r
                    val termRect = Rect(cx - rx, cy - r, cx + rx, cy + r)
                    val fillColor = if (f > 0.5f) litColor else darkColor
                    drawOval(fillColor, topLeft = termRect.topLeft, size = termRect.size)
                }
                // Subtle lunar surface texture hints on larger disc
                if (discSize >= 56.dp) {
                    drawCircle(mariaTint.copy(alpha = 0.25f), r * 0.19f, Offset(cx - r * 0.22f, cy - r * 0.18f))
                    drawCircle(mariaTint.copy(alpha = 0.20f), r * 0.14f, Offset(cx + r * 0.18f, cy + r * 0.12f))
                    drawCircle(mariaTint.copy(alpha = 0.16f), r * 0.10f, Offset(cx + r * 0.10f, cy - r * 0.28f))
                }
            }
            drawCircle(limbColor, r, Offset(cx, cy), style = Stroke(1.4.dp.toPx()))
        }
    }
}

/**
 * 8-phase upcoming lunar cycle strip with compact phase labels and active highlight.
 */
@Composable
internal fun LunarEightPhaseStrip(currentPhaseCode: Int?) {
    val phases = listOf(
        Triple(0, 0.0, "New"),
        Triple(1, 25.0, "WxC"),
        Triple(2, 50.0, "1Q"),
        Triple(3, 75.0, "WxG"),
        Triple(4, 100.0, "Full"),
        Triple(5, 75.0, "WnG"),
        Triple(6, 50.0, "3Q"),
        Triple(7, 25.0, "WnC")
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        phases.forEach { (code, pct, shortLabel) ->
            val active = code == currentPhaseCode
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .then(
                            if (active) Modifier.border(1.2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            else Modifier
                        )
                        .padding(3.dp)
                ) {
                    MoonPhaseDiscVisual(pct, code, null, discSize = 24.dp)
                }
                Text(
                    shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun HazardTier.glyph(): String = when (this) {
    HazardTier.FAVORABLE -> "✓"
    HazardTier.CAUTION -> "!"
    HazardTier.UNFAVORABLE -> "×"
    HazardTier.DISQUALIFYING -> "‼"
    HazardTier.UNKNOWN -> "?"
}

/**
 * Multi-hazard hourly heatmap for Outdoor Activity Advisor & Better Outdoor Window
 * with color-independent symbols inside every cell, highlighted best-window frame, and crisp hour labels.
 */
@Composable
internal fun ActivityHazardHeatmapVisual(
    rows: List<HourlyHazardRow>,
    zone: ZoneId,
    bestWindow: OutdoorWindowCandidate?
) {
    if (rows.isEmpty()) {
        Text("No hourly hazard data available.", style = MaterialTheme.typography.bodySmall)
        return
    }
    val timeFormat = DateTimeFormatter.ofPattern("ha")
    var selectedRow by remember(rows) { mutableStateOf<HourlyHazardRow?>(null) }
    val displayRows = rows.take(16)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Column(Modifier.width(54.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.height(22.dp), contentAlignment = Alignment.CenterStart) {
                    Text("Hour", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                listOf("Air", "UV", "Rain", "Wind", "Temp", "Overall").forEach { label ->
                    Box(Modifier.height(24.dp), contentAlignment = Alignment.CenterStart) {
                        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (label == "Overall") FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
            displayRows.forEach { row ->
                val inBest = bestWindow != null && !row.start.isBefore(bestWindow.start) && row.start.isBefore(bestWindow.end)
                val isSelected = selectedRow == row
                val timeLabel = row.start.atZone(zone).format(timeFormat).lowercase()
                Column(
                    Modifier
                        .width(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (inBest) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                        .then(
                            when {
                                isSelected -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(8.dp))
                                inBest -> Modifier.border(1.2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                else -> Modifier
                            }
                        )
                        .clickable { selectedRow = if (isSelected) null else row }
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                        .semantics {
                            contentDescription = "$timeLabel${if (inBest) " (comparatively favorable window)" else ""}: overall ${row.overall.label}"
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.height(20.dp), contentAlignment = Alignment.Center) {
                        Text(
                            timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (inBest || isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (inBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                    listOf(row.air, row.uv, row.rain, row.wind, row.thermal, row.overall).forEach { tier ->
                        val cellInk = when (tier) {
                            HazardTier.DISQUALIFYING, HazardTier.UNKNOWN -> Color.White
                            else -> Color(0xFF10191C)
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(24.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(tier.colorHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tier.glyph(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = cellInk
                            )
                        }
                    }
                }
            }
        }
        Text(
            "✓ Favorable · ! Caution · × Unfavorable · ‼ Alert/disqualifying · ? Unknown (highlighted border = best window; tap any hour)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        selectedRow?.let { row ->
            val stamp = row.start.atZone(zone).format(DateTimeFormatter.ofPattern("EEE HH:mm"))
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    "$stamp · Overall: ${row.overall.label}" +
                        (if (row.reasons.isNotEmpty()) " · ${row.reasons.joinToString("; ")}" else "") +
                        (if (row.missingFields.isNotEmpty()) " · Missing: ${row.missingFields.joinToString()}" else ""),
                    Modifier.padding(10.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/**
 * Reusable protective gear recommendation cards with distinct vector icons, color-coded priority badge,
 * clear why/when/wardrobe hierarchy, and expandable limitations/certification/contraindications.
 */
@Composable
internal fun ProtectiveGearSection(gear: List<RecommendedGear>, compact: Boolean = false) {
    if (gear.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Recommended protective gear", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        gear.forEach { rec ->
            var showLimits by remember(rec.gear.id) { mutableStateOf(false) }
            val badgeBg = when (rec.status) {
                GearRecommendationStatus.CONDITIONAL -> VisualAccentAmber.copy(alpha = 0.24f)
                GearRecommendationStatus.RECOMMENDED -> MaterialTheme.colorScheme.primaryContainer
                GearRecommendationStatus.OPTIONAL -> MaterialTheme.colorScheme.surfaceContainerHighest
            }
            val badgeFg = when (rec.status) {
                GearRecommendationStatus.CONDITIONAL -> MaterialTheme.colorScheme.onSurface
                GearRecommendationStatus.RECOMMENDED -> MaterialTheme.colorScheme.onPrimaryContainer
                GearRecommendationStatus.OPTIONAL -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val iconBg = when (rec.status) {
                GearRecommendationStatus.CONDITIONAL -> VisualAccentAmber.copy(alpha = 0.20f)
                GearRecommendationStatus.RECOMMENDED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                GearRecommendationStatus.OPTIONAL -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
            }
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 1.dp
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            WearIcon(rec.gear.iconRes, rec.gear.displayName, size = 24)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    rec.gear.displayName,
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.width(6.dp))
                                Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                                    Text(
                                        rec.status.label,
                                        Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = badgeFg
                                    )
                                }
                            }
                            Text(rec.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!compact) {
                        Text("When: ${rec.whenToUse}", style = MaterialTheme.typography.bodySmall)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (rec.ownedMatchName != null) VisualAccentTeal.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    rec.ownershipLabel,
                                    Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (rec.ownedMatchName != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { showLimits = !showLimits }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                                Text(if (showLimits) "Hide standard" else "Standard & limits")
                            }
                        }
                        if (showLimits) {
                            HorizontalDivider()
                            Text("Standard: ${rec.gear.certificationStandard}", style = MaterialTheme.typography.bodySmall)
                            Text("Limitations: ${rec.limitations}", style = MaterialTheme.typography.bodySmall)
                            if (rec.gear.contraindications.isNotEmpty()) {
                                rec.gear.contraindications.forEach { item ->
                                    Text("• $item", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
