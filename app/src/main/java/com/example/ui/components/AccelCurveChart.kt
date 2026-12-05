package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CompiledCurve
import com.example.engine.RawAccelEngine
import com.example.model.AccelMode
import com.example.model.CapMode
import com.example.model.TelemetrySample
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun AccelCurveChart(
    compiledCurve: CompiledCurve,
    maxSpeedX: Double,
    showInchesPerSec: Boolean,
    showGainOverlay: Boolean,
    bypassEnabled: Boolean,
    telemetry: TelemetrySample,
    onLutPointDragged: (index: Int, newX: Double, newY: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = compiledCurve.profile
    val textMeasurer = rememberTextMeasurer()

    // Compute clean dynamic Y max from sampled curve
    val maxY = remember(compiledCurve, maxSpeedX, showGainOverlay, bypassEnabled) {
        if (bypassEnabled) {
            2.0
        } else {
            var peak = 1.8
            val steps = 80
            for (i in 0..steps) {
                val x = (i.toDouble() / steps) * maxSpeedX
                peak = max(peak, compiledCurve.evaluateVelocityMultiplier(x))
                if (showGainOverlay) {
                    peak = max(peak, compiledCurve.evaluateGain(x))
                }
            }
            if (profile.mode == AccelMode.LUT) {
                profile.lutPoints.forEach { peak = max(peak, it.y * profile.sensitivityMultiplier) }
            }
            ceil(peak * 2.0 + 0.3) / 2.0
        }.coerceIn(2.0, 8.0)
    }

    var draggingLutIndex by remember { mutableIntStateOf(-1) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CarbonSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .semantics { contentDescription = "Interactive mouse acceleration curve graph" }
            .testTag("accel_curve_chart")
    ) {
        // Legend strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(
                    color = if (bypassEnabled) TextMuted else ElectricCyan,
                    label = if (bypassEnabled) "Bypass (1.0x)" else "Sensitivity"
                )
                if (showGainOverlay && !bypassEnabled && profile.gainEnabled &&
                    profile.mode != AccelMode.OFF && profile.mode != AccelMode.LUT
                ) {
                    LegendDot(color = SignalAmber, label = "Gain (dOut/dIn)")
                }
            }
            Text(
                text = if (showInchesPerSec) "X: in/s (${profile.dpi} DPI)" else "X: counts/ms",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(232.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianVoid)
                .border(1.dp, HairlineBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(profile.mode, profile.lutPoints, maxSpeedX, maxY) {
                        if (profile.mode != AccelMode.LUT) return@pointerInput
                        val leftPad = 42.dp.toPx()
                        val rightPad = 14.dp.toPx()
                        val topPad = 14.dp.toPx()
                        val bottomPad = 26.dp.toPx()
                        val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                        val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                        detectDragGestures(
                            onDragStart = { offset ->
                                var bestIdx = -1
                                var bestDist = 36.dp.toPx()
                                profile.lutPoints.forEachIndexed { idx, pt ->
                                    val px = leftPad + ((pt.x / maxSpeedX).toFloat().coerceIn(0f, 1f)) * plotW
                                    val py = topPad + (1f - ((pt.y * profile.sensitivityMultiplier / maxY).toFloat().coerceIn(0f, 1f))) * plotH
                                    val dist = hypot(offset.x - px, offset.y - py)
                                    if (dist < bestDist) {
                                        bestDist = dist
                                        bestIdx = idx
                                    }
                                }
                                draggingLutIndex = bestIdx
                            },
                            onDragEnd = { draggingLutIndex = -1 },
                            onDragCancel = { draggingLutIndex = -1 },
                            onDrag = { change, _ ->
                                val idx = draggingLutIndex
                                if (idx in profile.lutPoints.indices) {
                                    change.consume()
                                    val nx = (((change.position.x - leftPad) / plotW).coerceIn(0f, 1f)) * maxSpeedX
                                    val nyDisplay = (1f - ((change.position.y - topPad) / plotH).coerceIn(0f, 1f)) * maxY
                                    val ny = (nyDisplay / max(0.05, profile.sensitivityMultiplier)).coerceIn(0.1, 6.0)
                                    onLutPointDragged(idx, nx, ny)
                                }
                            }
                        )
                    }
            ) {
                val leftPad = 42.dp.toPx()
                val rightPad = 14.dp.toPx()
                val topPad = 14.dp.toPx()
                val bottomPad = 26.dp.toPx()
                val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                fun toScreenX(speed: Double): Float {
                    return leftPad + ((speed / maxSpeedX).toFloat().coerceIn(0f, 1f)) * plotW
                }

                fun toScreenY(mult: Double): Float {
                    return topPad + (1f - ((mult / maxY).toFloat().coerceIn(0f, 1f))) * plotH
                }

                val axisTextStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    color = TextMuted
                )

                // Horizontal gridlines
                val yTicks = 4
                for (i in 0..yTicks) {
                    val v = (i.toDouble() / yTicks) * maxY
                    val y = toScreenY(v)
                    drawLine(
                        color = HairlineBorder.copy(alpha = 0.55f),
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + plotW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    val label = String.format(Locale.US, "%.1fx", v)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = label,
                        topLeft = Offset(4.dp.toPx(), y - 6.dp.toPx()),
                        style = axisTextStyle
                    )
                }

                // Vertical gridlines
                val xTicks = 5
                for (i in 0..xTicks) {
                    val speed = (i.toDouble() / xTicks) * maxSpeedX
                    val x = toScreenX(speed)
                    drawLine(
                        color = HairlineBorder.copy(alpha = 0.45f),
                        start = Offset(x, topPad),
                        end = Offset(x, topPad + plotH),
                        strokeWidth = 1.dp.toPx()
                    )
                    val displayVal = if (showInchesPerSec) {
                        RawAccelEngine.countsPerMsToInchesPerSec(speed, profile.dpi)
                    } else {
                        speed
                    }
                    val label = if (displayVal >= 10.0) {
                        String.format(Locale.US, "%.0f", displayVal)
                    } else {
                        String.format(Locale.US, "%.1f", displayVal)
                    }
                    drawText(
                        textMeasurer = textMeasurer,
                        text = label,
                        topLeft = Offset(x - 8.dp.toPx(), topPad + plotH + 6.dp.toPx()),
                        style = axisTextStyle
                    )
                }

                // 1.0x reference baseline
                if (maxY >= 1.0) {
                    val yOne = toScreenY(1.0)
                    drawLine(
                        color = TextMuted.copy(alpha = 0.6f),
                        start = Offset(leftPad, yOne),
                        end = Offset(leftPad + plotW, yOne),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                }

                // Input offset marker
                if (!bypassEnabled && profile.mode != AccelMode.OFF &&
                    profile.mode != AccelMode.LUT && profile.inputOffset > 0.05 &&
                    profile.inputOffset <= maxSpeedX
                ) {
                    val xOff = toScreenX(profile.inputOffset)
                    drawLine(
                        color = SignalAmber.copy(alpha = 0.45f),
                        start = Offset(xOff, topPad),
                        end = Offset(xOff, topPad + plotH),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }

                // Cap threshold indicator
                if (!bypassEnabled && profile.mode != AccelMode.OFF && profile.mode != AccelMode.LUT) {
                    when (profile.capMode) {
                        CapMode.OUTPUT -> {
                            val capYVal = profile.capValue * profile.sensitivityMultiplier
                            if (capYVal in 0.1..maxY) {
                                val yCap = toScreenY(capYVal)
                                drawLine(
                                    color = SignalAmber.copy(alpha = 0.4f),
                                    start = Offset(leftPad, yCap),
                                    end = Offset(leftPad + plotW, yCap),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f))
                                )
                            }
                        }
                        CapMode.INPUT -> {
                            if (profile.capValue in 0.1..maxSpeedX) {
                                val xCap = toScreenX(profile.capValue)
                                drawLine(
                                    color = SignalAmber.copy(alpha = 0.4f),
                                    start = Offset(xCap, topPad),
                                    end = Offset(xCap, topPad + plotH),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f))
                                )
                            }
                        }
                        CapMode.NONE -> Unit
                    }
                }

                // Gain overlay curve (dashed amber)
                val curveColor = if (bypassEnabled) TextMuted else ElectricCyan
                if (showGainOverlay && !bypassEnabled && profile.gainEnabled &&
                    profile.mode != AccelMode.OFF && profile.mode != AccelMode.LUT
                ) {
                    val gainPath = Path()
                    val steps = 140
                    for (i in 0..steps) {
                        val s = (i.toDouble() / steps) * maxSpeedX
                        val gy = compiledCurve.evaluateGain(s)
                        val px = toScreenX(s)
                        val py = toScreenY(gy)
                        if (i == 0) gainPath.moveTo(px, py) else gainPath.lineTo(px, py)
                    }
                    drawPath(
                        path = gainPath,
                        color = SignalAmber.copy(alpha = 0.85f),
                        style = Stroke(
                            width = 1.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    )
                }

                // Primary velocity sensitivity curve + fill
                val curvePath = Path()
                val fillPath = Path()
                val steps = 160
                for (i in 0..steps) {
                    val s = (i.toDouble() / steps) * maxSpeedX
                    val yVal = if (bypassEnabled) 1.0 else compiledCurve.evaluateVelocityMultiplier(s)
                    val px = toScreenX(s)
                    val py = toScreenY(yVal)
                    if (i == 0) {
                        curvePath.moveTo(px, py)
                        fillPath.moveTo(px, topPad + plotH)
                        fillPath.lineTo(px, py)
                    } else {
                        curvePath.lineTo(px, py)
                        fillPath.lineTo(px, py)
                    }
                    if (i == steps) {
                        fillPath.lineTo(px, topPad + plotH)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            curveColor.copy(alpha = 0.24f),
                            curveColor.copy(alpha = 0.0f)
                        ),
                        startY = topPad,
                        endY = topPad + plotH
                    )
                )

                drawPath(
                    path = curvePath,
                    color = curveColor,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Draggable LUT control points
                if (profile.mode == AccelMode.LUT && !bypassEnabled) {
                    profile.lutPoints.forEachIndexed { idx, pt ->
                        val px = toScreenX(pt.x)
                        val py = toScreenY(pt.y * profile.sensitivityMultiplier)
                        val isActive = idx == draggingLutIndex
                        drawCircle(
                            color = ObsidianVoid,
                            radius = if (isActive) 8.dp.toPx() else 6.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = if (isActive) SignalAmber else ElectricCyan,
                            radius = if (isActive) 8.dp.toPx() else 6.dp.toPx(),
                            center = Offset(px, py),
                            style = Stroke(width = 2.2.dp.toPx())
                        )
                    }
                }

                // Live telemetry dot on curve
                if (telemetry.inputSpeed > 0.05) {
                    val liveX = toScreenX(telemetry.inputSpeed)
                    val liveMult = if (bypassEnabled) 1.0 else telemetry.multiplier
                    val liveY = toScreenY(liveMult)

                    // Drop crosshair lines
                    drawLine(
                        color = PhosphorMint.copy(alpha = 0.4f),
                        start = Offset(liveX, topPad),
                        end = Offset(liveX, topPad + plotH),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = PhosphorMint.copy(alpha = 0.4f),
                        start = Offset(leftPad, liveY),
                        end = Offset(leftPad + plotW, liveY),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Pulsing telemetry glow
                    drawCircle(
                        color = PhosphorMint.copy(alpha = 0.28f),
                        radius = 12.dp.toPx(),
                        center = Offset(liveX, liveY)
                    )
                    drawCircle(
                        color = PhosphorMint,
                        radius = 5.dp.toPx(),
                        center = Offset(liveX, liveY)
                    )
                }
            }

            if (profile.mode == AccelMode.LUT) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    color = GraphiteElevated.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Drag nodes on graph",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
fun MiniCurveSparkline(
    compiledCurve: CompiledCurve,
    modifier: Modifier = Modifier,
    lineColor: Color = ElectricCyan
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val maxSpeed = 60.0
        var maxY = 2.4
        val steps = 40
        for (i in 0..steps) {
            maxY = max(maxY, compiledCurve.evaluateVelocityMultiplier((i.toDouble() / steps) * maxSpeed))
        }

        val path = Path()
        for (i in 0..steps) {
            val s = (i.toDouble() / steps) * maxSpeed
            val yVal = compiledCurve.evaluateVelocityMultiplier(s)
            val px = (i.toFloat() / steps) * w
            val py = (1f - (yVal / maxY).toFloat().coerceIn(0f, 1f)) * (h - 6f) + 3f
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
