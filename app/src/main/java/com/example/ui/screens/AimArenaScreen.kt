package com.example.ui.screens

import android.os.Build
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.TelemetrySample
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MintContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnCyan
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.RawAccelUiState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private enum class ArenaDrill(val label: String) {
    VECTOR("Vector Scope"),
    FLICK("Flick Targets"),
    TRACKING("Tracking Orb")
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AimArenaScreen(
    uiState: RawAccelUiState,
    telemetry: TelemetrySample,
    onMotionInput: (Double, Double, Double, String) -> TelemetrySample,
    onToggleBypass: () -> Unit,
    onIdle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDrill by remember { mutableStateOf(ArenaDrill.FLICK) }
    var captureRequested by remember { mutableStateOf(false) }
    var captureActive by remember { mutableStateOf(false) }

    // Crosshair normalized coordinates (0f..1f) inside arena canvas
    var cursorNormX by remember { mutableFloatStateOf(0.5f) }
    var cursorNormY by remember { mutableFloatStateOf(0.5f) }

    // Motion trail points (normalized)
    val trailPoints = remember { mutableStateListOf<Offset>() }

    // Flick state
    var targetNormX by remember { mutableFloatStateOf(0.72f) }
    var targetNormY by remember { mutableFloatStateOf(0.35f) }
    var targetSpawnMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hits by remember { mutableIntStateOf(0) }
    var shots by remember { mutableIntStateOf(0) }
    var totalReactionMs by remember { mutableLongStateOf(0L) }
    var peakSpeed by remember { mutableDoubleStateOf(0.0) }

    // Tracking state
    var trackingTimeSec by remember { mutableFloatStateOf(0f) }
    var trackingOnTargetFrames by remember { mutableIntStateOf(0) }
    var trackingTotalFrames by remember { mutableIntStateOf(0) }
    var orbNormX by remember { mutableFloatStateOf(0.5f) }
    var orbNormY by remember { mutableFloatStateOf(0.5f) }

    var lastEventMs by remember { mutableLongStateOf(0L) }
    var lastHoverX by remember { mutableFloatStateOf(Float.NaN) }
    var lastHoverY by remember { mutableFloatStateOf(Float.NaN) }
    var captureViewRef by remember { mutableStateOf<View?>(null) }

    fun spawnNextTarget() {
        targetNormX = Random.nextFloat() * 0.72f + 0.14f
        targetNormY = Random.nextFloat() * 0.68f + 0.16f
        targetSpawnMs = System.currentTimeMillis()
    }

    fun resetStats() {
        cursorNormX = 0.5f
        cursorNormY = 0.5f
        trailPoints.clear()
        hits = 0
        shots = 0
        totalReactionMs = 0L
        peakSpeed = 0.0
        trackingOnTargetFrames = 0
        trackingTotalFrames = 0
        spawnNextTarget()
    }

    fun applyProcessedMotion(
        rawDx: Double,
        rawDy: Double,
        dtMs: Double,
        source: String,
        arenaW: Float,
        arenaH: Float
    ) {
        val sample = onMotionInput(rawDx, rawDy, dtMs, source)
        if (sample.inputSpeed > peakSpeed) {
            peakSpeed = sample.inputSpeed
        }
        val safeW = arenaW.coerceAtLeast(1f)
        val safeH = arenaH.coerceAtLeast(1f)
        cursorNormX = (cursorNormX + (sample.outputDx.toFloat() / safeW)).coerceIn(0.02f, 0.98f)
        cursorNormY = (cursorNormY + (sample.outputDy.toFloat() / safeH)).coerceIn(0.02f, 0.98f)
        trailPoints.add(Offset(cursorNormX, cursorNormY))
        if (trailPoints.size > 22) {
            trailPoints.removeAt(0)
        }
    }

    fun handleFire(arenaW: Float, arenaH: Float) {
        if (selectedDrill != ArenaDrill.FLICK) return
        shots += 1
        val cx = cursorNormX * arenaW
        val cy = cursorNormY * arenaH
        val tx = targetNormX * arenaW
        val ty = targetNormY * arenaH
        val dist = hypot(cx - tx, cy - ty)
        val hitRadius = arenaW.coerceAtMost(arenaH) * 0.075f
        if (dist <= hitRadius) {
            hits += 1
            val reaction = (System.currentTimeMillis() - targetSpawnMs).coerceIn(40L, 10000L)
            totalReactionMs += reaction
            spawnNextTarget()
        }
    }

    // Tracking animation loop
    LaunchedEffect(selectedDrill) {
        if (selectedDrill != ArenaDrill.TRACKING) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    trackingTimeSec += dtSec
                    orbNormX = 0.5f + 0.34f * sin(trackingTimeSec * 1.45f) +
                        0.08f * cos(trackingTimeSec * 3.1f)
                    orbNormY = 0.5f + 0.24f * sin(trackingTimeSec * 2.15f + 0.8f)

                    val distNorm = hypot(cursorNormX - orbNormX, cursorNormY - orbNormY)
                    trackingTotalFrames += 1
                    if (distNorm <= 0.085f) {
                        trackingOnTargetFrames += 1
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Drill selector & quick controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ArenaDrill.entries.forEach { drill ->
                    val selected = drill == selectedDrill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) CyanContainer else CarbonSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                1.dp,
                                if (selected) ElectricCyan else HairlineBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedDrill = drill }
                            .minimumInteractiveComponentSize()
                            .testTag("drill_${drill.name.lowercase()}")
                    ) {
                        Text(
                            text = drill.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ElectricCyan else TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = { resetStats() },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("arena_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = "Reset arena stats and center reticle",
                    tint = TextSecondary
                )
            }
        }

        // Arena Metrics Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CarbonSurface)
                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (selectedDrill) {
                ArenaDrill.FLICK -> {
                    val acc = if (shots > 0) (hits * 100.0 / shots) else 100.0
                    val avgMs = if (hits > 0) totalReactionMs / hits else 0L
                    ArenaStatPill("HITS", "$hits / $shots", PhosphorMint)
                    ArenaStatPill("ACC", String.format(Locale.US, "%.0f%%", acc), ElectricCyan)
                    ArenaStatPill("AVG", "${avgMs}ms", SignalAmber)
                }
                ArenaDrill.TRACKING -> {
                    val onPct = if (trackingTotalFrames > 0) {
                        trackingOnTargetFrames * 100.0 / trackingTotalFrames
                    } else 0.0
                    ArenaStatPill("ON TARGET", String.format(Locale.US, "%.1f%%", onPct), PhosphorMint)
                    ArenaStatPill("MULT", String.format(Locale.US, "%.2fx", telemetry.multiplier), ElectricCyan)
                    ArenaStatPill("PEAK", String.format(Locale.US, "%.1f", peakSpeed), SignalAmber)
                }
                ArenaDrill.VECTOR -> {
                    ArenaStatPill("IN", String.format(Locale.US, "%.1f", telemetry.inputSpeed), TextPrimary)
                    ArenaStatPill("MULT", String.format(Locale.US, "%.2fx", telemetry.multiplier), ElectricCyan)
                    ArenaStatPill("OUT", String.format(Locale.US, "%.1f", telemetry.outputSpeed), PhosphorMint)
                }
            }

            // Instant A/B Bypass Pill
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (uiState.bypassEnabled) GraphiteElevated else MintContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(
                        1.dp,
                        if (uiState.bypassEnabled) SignalAmber else PhosphorMint,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onToggleBypass)
                    .minimumInteractiveComponentSize()
                    .testTag("arena_bypass_toggle")
            ) {
                Text(
                    text = if (uiState.bypassEnabled) "1:1 RAW" else "ACCEL ON",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.bypassEnabled) SignalAmber else PhosphorMint,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }

        // Main Interactive Aim Sandbox Surface
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ObsidianVoid)
                .border(
                    1.5.dp,
                    if (captureActive) PhosphorMint else HairlineBorder,
                    RoundedCornerShape(18.dp)
                )
                .testTag("aim_arena_canvas")
        ) {
            val density = LocalDensity.current
            val arenaW = with(density) { maxWidth.toPx() }
            val arenaH = with(density) { maxHeight.toPx() }

            // Hardware Mouse Raw Pointer Capture View (Android O+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AndroidView(
                    factory = { ctx ->
                        View(ctx).apply {
                            isFocusable = true
                            isFocusableInTouchMode = true
                            setOnCapturedPointerListener { _, event ->
                                val now = event.eventTime
                                val dt = if (lastEventMs > 0L) {
                                    (now - lastEventMs).coerceIn(1L, 60L).toDouble()
                                } else 8.0
                                lastEventMs = now

                                if (event.actionMasked == MotionEvent.ACTION_MOVE ||
                                    event.actionMasked == MotionEvent.ACTION_HOVER_MOVE
                                ) {
                                    applyProcessedMotion(
                                        rawDx = event.x.toDouble(),
                                        rawDy = event.y.toDouble(),
                                        dtMs = dt,
                                        source = "RAW MOUSE",
                                        arenaW = arenaW,
                                        arenaH = arenaH
                                    )
                                }
                                if (event.actionMasked == MotionEvent.ACTION_DOWN ||
                                    event.actionMasked == MotionEvent.ACTION_BUTTON_PRESS
                                ) {
                                    handleFire(arenaW, arenaH)
                                }
                                true
                            }
                            captureViewRef = this
                        }
                    },
                    update = { view ->
                        captureViewRef = view
                        if (captureRequested && !view.hasPointerCapture()) {
                            view.requestFocus()
                            view.requestPointerCapture()
                            captureActive = true
                        } else if (!captureRequested && view.hasPointerCapture()) {
                            view.releasePointerCapture()
                            captureActive = false
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Compose pointer & touch drag layer
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInteropFilter { event ->
                        if (captureActive) return@pointerInteropFilter false
                        val now = event.eventTime
                        when (event.actionMasked) {
                            MotionEvent.ACTION_HOVER_MOVE -> {
                                val dt = if (lastEventMs > 0L) (now - lastEventMs).coerceIn(1L, 60L).toDouble() else 8.0
                                if (!lastHoverX.isNaN()) {
                                    applyProcessedMotion(
                                        rawDx = (event.x - lastHoverX).toDouble(),
                                        rawDy = (event.y - lastHoverY).toDouble(),
                                        dtMs = dt,
                                        source = "MOUSE",
                                        arenaW = arenaW,
                                        arenaH = arenaH
                                    )
                                }
                                lastHoverX = event.x
                                lastHoverY = event.y
                                lastEventMs = now
                                true
                            }
                            MotionEvent.ACTION_HOVER_EXIT -> {
                                lastHoverX = Float.NaN
                                lastHoverY = Float.NaN
                                onIdle()
                                false
                            }
                            else -> false
                        }
                    }
                    .pointerInput(selectedDrill, arenaW, arenaH) {
                        detectDragGestures(
                            onDragStart = { lastEventMs = System.currentTimeMillis() },
                            onDragEnd = { onIdle() },
                            onDragCancel = { onIdle() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val now = System.currentTimeMillis()
                                val dt = (now - lastEventMs).coerceIn(2L, 50L).toDouble()
                                lastEventMs = now
                                applyProcessedMotion(
                                    rawDx = dragAmount.x.toDouble(),
                                    rawDy = dragAmount.y.toDouble(),
                                    dtMs = dt,
                                    source = "TRACKPAD",
                                    arenaW = arenaW,
                                    arenaH = arenaH
                                )
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height

                // Calibrated precision background grid
                val gridStep = 44.dp.toPx()
                var gx = gridStep
                while (gx < w) {
                    drawLine(
                        color = HairlineBorder.copy(alpha = 0.28f),
                        start = Offset(gx, 0f),
                        end = Offset(gx, h),
                        strokeWidth = 1.dp.toPx()
                    )
                    gx += gridStep
                }
                var gy = gridStep
                while (gy < h) {
                    drawLine(
                        color = HairlineBorder.copy(alpha = 0.28f),
                        start = Offset(0f, gy),
                        end = Offset(w, gy),
                        strokeWidth = 1.dp.toPx()
                    )
                    gy += gridStep
                }

                // Motion trail
                for (i in 1 until trailPoints.size) {
                    val p0 = Offset(trailPoints[i - 1].x * w, trailPoints[i - 1].y * h)
                    val p1 = Offset(trailPoints[i].x * w, trailPoints[i].y * h)
                    val alpha = (i.toFloat() / trailPoints.size) * 0.55f
                    drawLine(
                        color = ElectricCyan.copy(alpha = alpha),
                        start = p0,
                        end = p1,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Target rendering
                val cx = cursorNormX * w
                val cy = cursorNormY * h

                if (selectedDrill == ArenaDrill.FLICK) {
                    val tx = targetNormX * w
                    val ty = targetNormY * h
                    val r = w.coerceAtMost(h) * 0.068f
                    val isHovered = hypot(cx - tx, cy - ty) <= r * 1.1f
                    val targetColor = if (isHovered) PhosphorMint else CoralCrimson

                    drawCircle(
                        color = targetColor.copy(alpha = 0.16f),
                        radius = r * 1.35f,
                        center = Offset(tx, ty)
                    )
                    drawCircle(
                        color = targetColor.copy(alpha = 0.3f),
                        radius = r,
                        center = Offset(tx, ty)
                    )
                    drawCircle(
                        color = targetColor,
                        radius = r,
                        center = Offset(tx, ty),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = TextPrimary,
                        radius = 3.5.dp.toPx(),
                        center = Offset(tx, ty)
                    )
                } else if (selectedDrill == ArenaDrill.TRACKING) {
                    val ox = orbNormX * w
                    val oy = orbNormY * h
                    val r = w.coerceAtMost(h) * 0.075f
                    val onTarget = hypot(cx - ox, cy - oy) <= r * 1.15f
                    val orbColor = if (onTarget) PhosphorMint else SignalAmber

                    drawCircle(
                        color = orbColor.copy(alpha = 0.22f),
                        radius = r * 1.3f,
                        center = Offset(ox, oy)
                    )
                    drawCircle(
                        color = orbColor,
                        radius = r,
                        center = Offset(ox, oy),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = orbColor,
                        radius = 5.dp.toPx(),
                        center = Offset(ox, oy)
                    )
                }

                // Vector Scope HUD in bottom-left
                val scopeCenter = Offset(58.dp.toPx(), h - 58.dp.toPx())
                val scopeR = 40.dp.toPx()
                drawCircle(
                    color = CarbonSurface.copy(alpha = 0.85f),
                    radius = scopeR,
                    center = scopeCenter
                )
                drawCircle(
                    color = HairlineBorder,
                    radius = scopeR,
                    center = scopeCenter,
                    style = Stroke(width = 1.dp.toPx())
                )
                // Scope axes
                drawLine(
                    color = TextMuted.copy(alpha = 0.4f),
                    start = Offset(scopeCenter.x - scopeR, scopeCenter.y),
                    end = Offset(scopeCenter.x + scopeR, scopeCenter.y),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = TextMuted.copy(alpha = 0.4f),
                    start = Offset(scopeCenter.x, scopeCenter.y - scopeR),
                    end = Offset(scopeCenter.x, scopeCenter.y + scopeR),
                    strokeWidth = 1.dp.toPx()
                )
                if (telemetry.inputSpeed > 0.05) {
                    val scale = 2.2f
                    val rawVec = Offset(
                        (telemetry.rawDx.toFloat() * scale).coerceIn(-scopeR, scopeR),
                        (telemetry.rawDy.toFloat() * scale).coerceIn(-scopeR, scopeR)
                    )
                    val outVec = Offset(
                        (telemetry.outputDx.toFloat() * scale).coerceIn(-scopeR, scopeR),
                        (telemetry.outputDy.toFloat() * scale).coerceIn(-scopeR, scopeR)
                    )
                    drawLine(
                        color = TextSecondary,
                        start = scopeCenter,
                        end = scopeCenter + rawVec,
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )
                    drawLine(
                        color = ElectricCyan,
                        start = scopeCenter,
                        end = scopeCenter + outVec,
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Crosshair Reticle
                val gap = 5.dp.toPx()
                val arm = 14.dp.toPx()
                val reticleColor = if (uiState.bypassEnabled) SignalAmber else ElectricCyan
                drawLine(
                    color = reticleColor,
                    start = Offset(cx - arm, cy),
                    end = Offset(cx - gap, cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = reticleColor,
                    start = Offset(cx + gap, cy),
                    end = Offset(cx + arm, cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = reticleColor,
                    start = Offset(cx, cy - arm),
                    end = Offset(cx, cy - gap),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = reticleColor,
                    start = Offset(cx, cy + gap),
                    end = Offset(cx, cy + arm),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = TextPrimary,
                    radius = 2.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }

            // Top-left hint / Mouse capture badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CarbonSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (captureActive) {
                            "RAW MOUSE CAPTURED (ESC to release)"
                        } else {
                            "Drag anywhere to steer reticle"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (captureActive) PhosphorMint else TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            // Hardware Pointer Capture button (Top-Right)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (captureActive) MintContainer else GraphiteElevated.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            1.dp,
                            if (captureActive) PhosphorMint else HairlineBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            captureRequested = !captureRequested
                            captureViewRef?.let { v ->
                                if (captureRequested) {
                                    v.requestFocus()
                                    v.requestPointerCapture()
                                    captureActive = true
                                } else {
                                    v.releasePointerCapture()
                                    captureActive = false
                                }
                            }
                        }
                        .minimumInteractiveComponentSize()
                        .testTag("capture_mouse_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mouse,
                            contentDescription = "Capture raw hardware mouse input",
                            tint = if (captureActive) PhosphorMint else ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (captureActive) "RELEASE" else "CAPTURE MOUSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (captureActive) PhosphorMint else TextPrimary
                        )
                    }
                }
            }

            // Center Reticle + Tactile Fire Button for Touch Flicking (Bottom-Right)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        cursorNormX = 0.5f
                        cursorNormY = 0.5f
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GraphiteElevated.copy(alpha = 0.9f))
                        .border(1.dp, HairlineBorder, CircleShape)
                        .testTag("center_reticle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = "Center crosshair",
                        tint = TextSecondary
                    )
                }

                if (selectedDrill == ArenaDrill.FLICK) {
                    Button(
                        onClick = { handleFire(arenaW, arenaH) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnCyan
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("fire_target_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "FIRE",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaStatPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = color
        )
    }
}
