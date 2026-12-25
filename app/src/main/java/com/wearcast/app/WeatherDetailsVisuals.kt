@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.wearcast.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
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
 * Dual-series hourly line chart with clean gap breaks, local-time tick labels,
 * and interactive tap selection revealing exact values. Never fabricates missing points.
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
    val minVal = allSamples.min()
    val maxVal = allSamples.max()
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(primaryColor, primaryLabel)
            if (secondary != null && secondaryLabel != null) LegendDot(secondaryColor, secondaryLabel)
            Spacer(Modifier.weight(1f))
            Text(
                "${"%.1f".format(java.util.Locale.ROOT, minVal)}–${"%.1f".format(java.util.Locale.ROOT, maxVal)} $unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(112.dp)
                .semantics { contentDescription = "$chartDescription. Range ${"%.1f".format(java.util.Locale.ROOT, minVal)} to ${"%.1f".format(java.util.Locale.ROOT, maxVal)} $unit." }
        ) {
            val padTop = 10.dp.toPx()
            val padBottom = 10.dp.toPx()
            val padX = 8.dp.toPx()
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val chartW = (size.width - padX * 2).coerceAtLeast(1f)
            val span = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0

            // Horizontal gridlines
            for (step in 0..3) {
                val y = padTop + chartH * step / 3f
                drawLine(gridColor, Offset(padX, y), Offset(size.width - padX, y), strokeWidth = 1.dp.toPx())
            }

            fun plotSeries(values: List<Double?>, color: Color) {
                val count = values.size.coerceAtLeast(2)
                var prev: Offset? = null
                values.forEachIndexed { idx, value ->
                    if (value == null) {
                        prev = null
                    } else {
                        val x = padX + chartW * idx / (count - 1).coerceAtLeast(1)
                        val y = padTop + chartH - (((value - minVal) / span).toFloat() * chartH)
                        val pt = Offset(x, y)
                        prev?.let { drawLine(color, it, pt, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round) }
                        drawCircle(color, radius = if (selectedIndex == idx) 4.5.dp.toPx() else 2.5.dp.toPx(), center = pt)
                        prev = pt
                    }
                }
            }

            if (secondary != null) plotSeries(secondary, secondaryColor)
            plotSeries(primary, primaryColor)
        }
        // Tappable time ticks (every few intervals for clean spacing)
        val stride = (labels.size / 6).coerceAtLeast(1)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEachIndexed { idx, tick ->
                if (idx % stride == 0 || idx == labels.lastIndex) {
                    Text(
                        tick,
                        modifier = Modifier.clickable { selectedIndex = if (selectedIndex == idx) null else idx },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedIndex == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        selectedIndex?.let { idx ->
            val pVal = primary.getOrNull(idx)?.let { "${"%.1f".format(java.util.Locale.ROOT, it)} $unit" } ?: "Unavailable"
            val sVal = secondary?.getOrNull(idx)?.let { " · $secondaryLabel ${"%.1f".format(java.util.Locale.ROOT, it)} $unit" }.orEmpty()
            Text("${labels.getOrNull(idx).orEmpty()} · $primaryLabel $pVal$sVal", style = MaterialTheme.typography.bodySmall)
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
 * plus sustained vs gust shared-axis comparison bars. Never invents direction for calm/missing data.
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
    val onSurface = MaterialTheme.colorScheme.onSurface
    val calmOrMissing = directionFromDeg == null || (speedDisplay != null && speedDisplay < 0.5)
    val compassLabel = when {
        directionFromDeg == null -> "Wind direction unavailable"
        calmOrMissing -> "Calm wind; direction not meaningful"
        else -> "Wind from ${cardinal ?: ""} ${directionFromDeg.roundToInt()} degrees true north"
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(124.dp).semantics { contentDescription = compassLabel },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerR = size.minDimension * 0.42f
                val innerR = size.minDimension * 0.30f
                drawCircle(ringColor, outerR, Offset(cx, cy), style = Stroke(2.dp.toPx()))
                drawCircle(ringColor.copy(alpha = 0.6f), innerR, Offset(cx, cy), style = Stroke(1.dp.toPx()))

                for (i in 0 until 12) {
                    val rad = Math.toRadians(i * 30.0 - 90.0)
                    val start = Offset(cx + (innerR + 4.dp.toPx()) * cos(rad).toFloat(), cy + (innerR + 4.dp.toPx()) * sin(rad).toFloat())
                    val end = Offset(cx + outerR * cos(rad).toFloat(), cy + outerR * sin(rad).toFloat())
                    drawLine(ringColor, start, end, strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.dp.toPx())
                }

                // Wind FROM arrow (points from outer compass bearing toward center)
                if (!calmOrMissing && directionFromDeg != null) {
                    val rad = Math.toRadians(directionFromDeg - 90.0)
                    val tip = Offset(cx + (outerR * 0.92f) * cos(rad).toFloat(), cy + (outerR * 0.92f) * sin(rad).toFloat())
                    val left = Offset(cx + (innerR * 0.72f) * cos(rad - 0.32).toFloat(), cy + (innerR * 0.72f) * sin(rad - 0.32).toFloat())
                    val right = Offset(cx + (innerR * 0.72f) * cos(rad + 0.32).toFloat(), cy + (innerR * 0.72f) * sin(rad + 0.32).toFloat())
                    val arrow = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(left.x, left.y)
                        lineTo(cx, cy)
                        lineTo(right.x, right.y)
                        close()
                    }
                    drawPath(arrow, color = VisualAccentSky)
                }

                // Optional travel heading marker
                if (travelHeadingDeg != null && travelHeadingDeg in 0..359) {
                    val hRad = Math.toRadians(travelHeadingDeg.toDouble() - 90.0)
                    val marker = Offset(cx + outerR * cos(hRad).toFloat(), cy + outerR * sin(hRad).toFloat())
                    drawCircle(VisualAccentTeal, radius = 4.dp.toPx(), center = marker)
                }
            }
            Text("N", Modifier.align(Alignment.TopCenter), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text("S", Modifier.align(Alignment.BottomCenter), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text("W", Modifier.align(Alignment.CenterStart), style = MaterialTheme.typography.labelSmall)
            Text("E", Modifier.align(Alignment.CenterEnd), style = MaterialTheme.typography.labelSmall)
            Text(
                if (calmOrMissing) "Calm" else cardinal ?: "${directionFromDeg?.roundToInt()}°",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = onSurface
            )
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val axisMax = maxOf(speedDisplay ?: 0.0, gustDisplay ?: 0.0, if (unit == "mph") 40.0 else 60.0)
            Text(
                speedDisplay?.let { "${it.roundToInt()} $unit" } ?: "Unavailable",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                buildString {
                    append("Sustained")
                    if (!calmOrMissing && directionFromDeg != null) append(" · ${directionFromDeg.roundToInt()}° from ${cardinal.orEmpty()}")
                    if (!beaufortLabel.isNullOrBlank()) append(" · $beaufortLabel")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SharedAxisBar(fraction = ((speedDisplay ?: 0.0) / axisMax).toFloat().coerceIn(0f, 1f), color = VisualAccentSky)
            Text(
                gustDisplay?.let { "Gusts · ${it.roundToInt()} $unit" } ?: "Gusts · Unavailable",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            SharedAxisBar(fraction = ((gustDisplay ?: 0.0) / axisMax).toFloat().coerceIn(0f, 1f), color = VisualAccentAmber)
        }
    }
}

@Composable
private fun SharedAxisBar(fraction: Float, color: Color) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(Modifier.fillMaxWidth().height(8.dp)) {
        drawRoundRect(track, cornerRadius = CornerRadius(4.dp.toPx()))
        if (fraction > 0f) {
            drawRoundRect(color, size = Size(size.width * fraction, size.height), cornerRadius = CornerRadius(4.dp.toPx()))
        }
    }
}

/**
 * Separate precipitation probability (%) bars — never conflates percentage with rainfall mm/in volume.
 */
@Composable
internal fun PrecipProbabilityBars(
    hours: List<Pair<String, Double?>>,
    amountsMm: List<Double?>
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val hasAnyProb = hours.any { it.second != null }
    if (!hasAnyProb) {
        Text("Hourly precipitation probability unavailable in cache.", style = MaterialTheme.typography.bodySmall)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Hourly precipitation probability (%)", style = MaterialTheme.typography.labelMedium)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            hours.forEachIndexed { idx, (label, prob) ->
                val mm = amountsMm.getOrNull(idx)
                Column(
                    Modifier.width(42.dp).semantics {
                        contentDescription = "$label: ${prob?.roundToInt()?.let { "$it percent chance" } ?: "unavailable"}${mm?.takeIf { it > 0 }?.let { ", ${"%.1f".format(java.util.Locale.ROOT, it)} mm" }.orEmpty()}"
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        prob?.let { "${it.roundToInt()}%" } ?: "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Canvas(Modifier.width(22.dp).height(76.dp)) {
                        drawRoundRect(track, cornerRadius = CornerRadius(4.dp.toPx()))
                        if (prob != null && prob > 0.0) {
                            val h = (size.height * (prob / 100.0).toFloat().coerceIn(0f, 1f)).coerceAtLeast(3.dp.toPx())
                            drawRoundRect(
                                VisualAccentSky,
                                topLeft = Offset(0f, size.height - h),
                                size = Size(size.width, h),
                                cornerRadius = CornerRadius(4.dp.toPx())
                            )
                        }
                    }
                    Text(label, style = MaterialTheme.typography.labelSmall)
                    if (mm != null && mm > 0.0) {
                        Text("${"%.1f".format(java.util.Locale.ROOT, mm)}", style = MaterialTheme.typography.labelSmall, color = VisualAccentTeal)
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
    ringSize: Dp = 84.dp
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
                val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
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
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Cloud altitude layers", style = MaterialTheme.typography.labelMedium)
        listOf("High clouds" to highPct, "Mid clouds" to midPct, "Low clouds" to lowPct).forEach { (name, pct) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, Modifier.width(86.dp), style = MaterialTheme.typography.labelSmall)
                Box(Modifier.weight(1f)) {
                    SharedAxisBar(fraction = ((pct ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f), color = VisualAccentSky.copy(alpha = 0.8f))
                }
                Text(pct?.let { "${it.roundToInt()}%" } ?: "—", Modifier.width(42.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/**
 * Calibrated US AQI 6-segment scale bar with accurate marker placement + text legend.
 */
@Composable
internal fun UsAqiScaleVisual(aqi: Int?, category: UsAqiCategory?) {
    val segments = listOf(
        Color(0xFF54B873) to "0–50",
        Color(0xFFE0C448) to "51–100",
        Color(0xFFE69B50) to "101–150",
        Color(0xFFE56D60) to "151–200",
        Color(0xFF9B78C9) to "201–300",
        Color(0xFF9C4160) to "301+"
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
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics {
            contentDescription = if (aqi != null && category != null) "US AQI $aqi, ${category.label}" else "US AQI unavailable"
        }
    ) {
        Canvas(Modifier.fillMaxWidth().height(26.dp)) {
            val gap = 3.dp.toPx()
            val segW = (size.width - gap * (segments.size - 1)) / segments.size
            val barTop = 10.dp.toPx()
            val barH = 12.dp.toPx()
            segments.forEachIndexed { idx, (color, _) ->
                drawRoundRect(
                    color = color,
                    topLeft = Offset(idx * (segW + gap), barTop),
                    size = Size(segW, barH),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
            if (markerFraction != null) {
                val x = size.width * markerFraction
                val tri = Path().apply {
                    moveTo(x, barTop - 1.dp.toPx())
                    lineTo(x - 6.dp.toPx(), 1.dp.toPx())
                    lineTo(x + 6.dp.toPx(), 1.dp.toPx())
                    close()
                }
                drawPath(tri, pointerColor)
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
        Color(0xFF50F0E6), Color(0xFF50CCAA), Color(0xFFF0E641),
        Color(0xFFFF5050), Color(0xFF960032), Color(0xFF7D2181)
    )
    val markerFraction = eaqi?.let { value ->
        (value.coerceIn(0.0, 120.0) / 120.0).toFloat().coerceIn(0.01f, 0.99f)
    }
    val pointerColor = MaterialTheme.colorScheme.onSurface
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics {
            contentDescription = if (eaqi != null && category != null) "European AQI ${eaqi.roundToInt()}, ${category.label}" else "European AQI unavailable"
        }
    ) {
        Canvas(Modifier.fillMaxWidth().height(26.dp)) {
            val gap = 3.dp.toPx()
            val segW = (size.width - gap * (segments.size - 1)) / segments.size
            val barTop = 10.dp.toPx()
            val barH = 12.dp.toPx()
            segments.forEachIndexed { idx, color ->
                drawRoundRect(
                    color = color,
                    topLeft = Offset(idx * (segW + gap), barTop),
                    size = Size(segW, barH),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
            if (markerFraction != null) {
                val x = size.width * markerFraction
                val tri = Path().apply {
                    moveTo(x, barTop - 1.dp.toPx())
                    lineTo(x - 6.dp.toPx(), 1.dp.toPx())
                    lineTo(x + 6.dp.toPx(), 1.dp.toPx())
                    close()
                }
                drawPath(tri, pointerColor)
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
 * Includes a 24-hour twilight/daylight/night timeline bar and handles polar day/night cleanly.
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
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(126.dp)
                .semantics {
                    contentDescription = "Solar arc. Sun elevation ${sunElevationDeg?.let { "${"%.1f".format(java.util.Locale.ROOT, it)} degrees" } ?: "unavailable"}."
                }
        ) {
            val padX = 16.dp.toPx()
            val horizonY = size.height * 0.78f
            val peakY = size.height * 0.14f
            val leftX = padX
            val rightX = size.width - padX
            val midX = size.width / 2f

            // Horizon line
            drawLine(horizonColor, Offset(leftX, horizonY), Offset(rightX, horizonY), strokeWidth = 1.5.dp.toPx())

            // Schematic quadratic daylight arc
            val arcPath = Path().apply {
                moveTo(leftX, horizonY)
                quadraticTo(midX, peakY * 2f - horizonY + size.height * 0.12f, rightX, horizonY)
            }
            drawPath(
                arcPath,
                color = VisualAccentGold,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Sunrise / sunset dots
            drawCircle(VisualAccentGold, 4.dp.toPx(), Offset(leftX, horizonY))
            drawCircle(VisualAccentGold, 4.dp.toPx(), Offset(rightX, horizonY))

            // Sun position marker
            if (progress != null && aboveHorizon) {
                val t = progress
                val ctrlY = peakY * 2f - horizonY + size.height * 0.12f
                val sunX = (1 - t) * (1 - t) * leftX + 2 * (1 - t) * t * midX + t * t * rightX
                val sunY = (1 - t) * (1 - t) * horizonY + 2 * (1 - t) * t * ctrlY + t * t * horizonY
                drawCircle(VisualAccentGold.copy(alpha = 0.28f), 14.dp.toPx(), Offset(sunX, sunY))
                drawCircle(VisualAccentGold, 8.dp.toPx(), Offset(sunX, sunY))
            } else if (sunElevationDeg != null) {
                val belowY = if (aboveHorizon) peakY + 20.dp.toPx() else (horizonY + 14.dp.toPx()).coerceAtMost(size.height - 8.dp.toPx())
                drawCircle(if (aboveHorizon) VisualAccentGold else VisualAccentSky, 7.dp.toPx(), Offset(midX, belowY))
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
                    ?: if (aboveHorizon) "No sunset" else "No sunset",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        // 24-hour twilight / daylight timeline bar
        val nightColor = Color(0xFF34425E)
        val twilightColor = Color(0xFF8095BF)
        Canvas(Modifier.fillMaxWidth().height(14.dp)) {
            drawRoundRect(nightColor, cornerRadius = CornerRadius(5.dp.toPx()))
            fun drawSpan(fromEpoch: Long?, toEpoch: Long?, color: Color) {
                if (fromEpoch == null || toEpoch == null || toEpoch <= fromEpoch) return
                val x0 = ((fromEpoch - dayStart) / daySpan).coerceIn(0f, 1f) * size.width
                val x1 = ((toEpoch - dayStart) / daySpan).coerceIn(0f, 1f) * size.width
                if (x1 > x0) drawRect(color, Offset(x0, 0f), Size(x1 - x0, size.height))
            }
            drawSpan(civilDawnEpoch, civilDuskEpoch, twilightColor)
            drawSpan(sunriseEpoch, sunsetEpoch, VisualAccentGold)
            // Current time needle
            val nowX = ((nowEpoch - dayStart) / daySpan).coerceIn(0f, 1f) * size.width
            drawLine(Color.White, Offset(nowX, 0f), Offset(nowX, size.height), strokeWidth = 2.dp.toPx())
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("12 AM", "6 AM", "Noon", "6 PM", "12 AM").forEach { tick ->
                Text(tick, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
                            .height(if (active) 18.dp else 13.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (active) color else color.copy(alpha = 0.72f))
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
 * and phase code (0..7) — never a generic static emoji!
 */
@Composable
internal fun MoonPhaseDiscVisual(
    illuminationPct: Double?,
    phaseCode: Int?,
    phaseLabel: String?,
    discSize: Dp = 92.dp
) {
    val litColor = Color(0xFFDDE2DC)
    val darkColor = Color(0xFF2D3849)
    val pct = illuminationPct?.coerceIn(0.0, 100.0)
    val waxing = (phaseCode ?: 0) in 1..4
    Box(
        Modifier.size(discSize).semantics {
            contentDescription = "${phaseLabel ?: "Moon phase"}, ${pct?.roundToInt()?.let { "$it percent illuminated" } ?: "illumination unavailable"}"
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 2.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height / 2f
            drawCircle(darkColor, r, Offset(cx, cy))
            if (pct != null && pct > 1.0) {
                if (pct >= 99.0) {
                    drawCircle(litColor, r, Offset(cx, cy))
                } else {
                    val f = (pct / 100.0).toFloat()
                    // Draw lit hemisphere + terminator ellipse
                    val oval = Rect(cx - r, cy - r, cx + r, cy + r)
                    val startAngle = if (waxing) -90f else 90f
                    drawArc(litColor, startAngle = startAngle, sweepAngle = 180f, useCenter = true, topLeft = oval.topLeft, size = oval.size)
                    val rx = kotlin.math.abs(1f - 2f * f) * r
                    val termRect = Rect(cx - rx, cy - r, cx + rx, cy + r)
                    val fillColor = if (f > 0.5f) litColor else darkColor
                    drawOval(fillColor, topLeft = termRect.topLeft, size = termRect.size)
                }
            }
            drawCircle(Color(0xFF6F8790), r, Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
        }
    }
}

/**
 * 8-phase upcoming lunar cycle strip.
 */
@Composable
internal fun LunarEightPhaseStrip(currentPhaseCode: Int?) {
    val phases = listOf(0 to 0.0, 1 to 25.0, 2 to 50.0, 3 to 75.0, 4 to 100.0, 5 to 75.0, 6 to 50.0, 7 to 25.0)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        phases.forEach { (code, pct) ->
            val active = code == currentPhaseCode
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .padding(3.dp)
                ) {
                    MoonPhaseDiscVisual(pct, code, null, discSize = 24.dp)
                }
            }
        }
    }
}

/**
 * Multi-hazard hourly heatmap for Outdoor Activity Advisor & Better Outdoor Window.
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
            Column(Modifier.width(56.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("", style = MaterialTheme.typography.labelSmall)
                listOf("Air", "UV", "Rain", "Wind", "Temp", "Overall").forEach { label ->
                    Box(Modifier.height(22.dp), contentAlignment = Alignment.CenterStart) {
                        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (label == "Overall") FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            displayRows.forEach { row ->
                val inBest = bestWindow != null && !row.start.isBefore(bestWindow.start) && row.start.isBefore(bestWindow.end)
                val timeLabel = row.start.atZone(zone).format(timeFormat).lowercase()
                Column(
                    Modifier
                        .width(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (inBest) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { selectedRow = if (selectedRow == row) null else row }
                        .padding(2.dp)
                        .semantics { contentDescription = "$timeLabel: overall ${row.overall.label}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(timeLabel, style = MaterialTheme.typography.labelSmall, fontWeight = if (inBest) FontWeight.Bold else FontWeight.Normal)
                    listOf(row.air, row.uv, row.rain, row.wind, row.thermal, row.overall).forEach { tier ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(tier.colorHex))
                        )
                    }
                }
            }
        }
        Text(
            "Green = favorable · Amber = caution · Coral = unfavorable · Maroon = alert/disqualifying · Gray = unknown",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        selectedRow?.let { row ->
            val stamp = row.start.atZone(zone).format(DateTimeFormatter.ofPattern("EEE HH:mm"))
            Text(
                "$stamp · Overall: ${row.overall.label}" +
                    (if (row.reasons.isNotEmpty()) " · ${row.reasons.joinToString("; ")}" else "") +
                    (if (row.missingFields.isNotEmpty()) " · Missing: ${row.missingFields.joinToString()}" else ""),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/**
 * Reusable protective gear recommendation cards with original icons, status, why/when/limitations,
 * and owned-wardrobe badge.
 */
@Composable
internal fun ProtectiveGearSection(gear: List<RecommendedGear>, compact: Boolean = false) {
    if (gear.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Recommended protective gear", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        gear.forEach { rec ->
            var showLimits by remember(rec.gear.id) { mutableStateOf(false) }
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            WearIcon(rec.gear.iconRes, rec.gear.displayName, size = 22)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(rec.gear.displayName, style = MaterialTheme.typography.titleSmall)
                            Text("${rec.status.label} · ${rec.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!compact) {
                        Text("When: ${rec.whenToUse}", style = MaterialTheme.typography.bodySmall)
                        Text(rec.ownershipLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = { showLimits = !showLimits }, contentPadding = PaddingValues(0.dp)) {
                            Text(if (showLimits) "Hide limitations & standard" else "Limitations & standard")
                        }
                        if (showLimits) {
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
