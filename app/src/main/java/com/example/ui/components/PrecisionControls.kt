package com.example.ui.components

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.TelemetrySample
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateContainerHighest
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PrecisionParameterSlider(
    label: String,
    value: Double,
    min: Double,
    max: Double,
    step: Double,
    unitSuffix: String = "",
    decimals: Int = 3,
    accentColor: Color = ElectricCyan,
    testTagPrefix: String,
    onValueChange: (Double) -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { onValueChange((value - step).coerceIn(min, max)) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .testTag("${testTagPrefix}_dec")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Decrease $label",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SlateContainerHighest,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showEditDialog = true }
                        .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                        .testTag("${testTagPrefix}_value")
                ) {
                    Text(
                        text = String.format(Locale.US, "%.${decimals}f%s", value, unitSuffix),
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = { onValueChange((value + step).coerceIn(min, max)) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .testTag("${testTagPrefix}_inc")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increase $label",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Slider(
            value = value.toFloat().coerceIn(min.toFloat(), max.toFloat()),
            onValueChange = { onValueChange(it.toDouble().coerceIn(min, max)) },
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = SlateContainerHighest
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_slider")
        )
    }

    if (showEditDialog) {
        var textValue by remember(value) {
            mutableStateOf(String.format(Locale.US, "%.${decimals}f", value))
        }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = GraphiteElevated,
            title = {
                Text(
                    text = "Set $label",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text("Value ($min .. $max)") },
                    textStyle = MaterialTheme.typography.labelLarge
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        textValue.toDoubleOrNull()?.let { parsed ->
                            onValueChange(parsed.coerceIn(min, max))
                        }
                        showEditDialog = false
                    }
                ) {
                    Text("Apply", color = ElectricCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun RotationDialPreview(
    rotationDegrees: Double,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianVoid)
            .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
            .semantics { contentDescription = "Sensor rotation angle dial preview" }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.36f

        // Reference unrotated axes
        drawLine(
            color = TextMuted.copy(alpha = 0.4f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
        )
        drawLine(
            color = TextMuted.copy(alpha = 0.4f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
        )

        val rad = (rotationDegrees * PI / 180.0).toFloat()
        val cosR = cos(rad)
        val sinR = sin(rad)

        // Rotated X axis (ElectricCyan)
        drawLine(
            color = ElectricCyan,
            start = Offset(center.x - radius * cosR, center.y - radius * sinR),
            end = Offset(center.x + radius * cosR, center.y + radius * sinR),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Rotated Y axis (SignalAmber)
        drawLine(
            color = SignalAmber,
            start = Offset(center.x + radius * sinR, center.y - radius * cosR),
            end = Offset(center.x - radius * sinR, center.y + radius * cosR),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = TextPrimary,
            radius = 2.5.dp.toPx(),
            center = center
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun QuickTestTrackpad(
    telemetry: TelemetrySample,
    onMotionInput: (rawDx: Double, rawDy: Double, dtMs: Double, source: String) -> Unit,
    onIdle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var lastEventMs by remember { mutableLongStateOf(0L) }
    var lastHoverX by remember { mutableFloatStateOf(Float.NaN) }
    var lastHoverY by remember { mutableFloatStateOf(Float.NaN) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CarbonSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag("quick_test_trackpad")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "LIVE CURVE TEST PAD",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
            Text(
                text = telemetry.sourceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (telemetry.inputSpeed > 0.05) PhosphorMint else TextMuted
            )
        }

        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianVoid)
                .border(1.dp, CyanContainer, RoundedCornerShape(12.dp))
                .pointerInteropFilter { motionEvent ->
                    val now = motionEvent.eventTime
                    if (motionEvent.actionMasked == MotionEvent.ACTION_HOVER_MOVE) {
                        val dt = if (lastEventMs > 0L) (now - lastEventMs).coerceAtLeast(1L).toDouble() else 8.0
                        if (!lastHoverX.isNaN()) {
                            val dx = (motionEvent.x - lastHoverX).toDouble()
                            val dy = (motionEvent.y - lastHoverY).toDouble()
                            onMotionInput(dx, dy, dt, "MOUSE HOVER")
                        }
                        lastHoverX = motionEvent.x
                        lastHoverY = motionEvent.y
                        lastEventMs = now
                        true
                    } else if (motionEvent.actionMasked == MotionEvent.ACTION_HOVER_EXIT) {
                        lastHoverX = Float.NaN
                        lastHoverY = Float.NaN
                        onIdle()
                        false
                    } else {
                        false
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { lastEventMs = System.currentTimeMillis() },
                        onDragEnd = { onIdle() },
                        onDragCancel = { onIdle() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val now = System.currentTimeMillis()
                            val dt = (now - lastEventMs).coerceIn(2L, 50L).toDouble()
                            lastEventMs = now
                            onMotionInput(
                                dragAmount.x.toDouble(),
                                dragAmount.y.toDouble(),
                                dt,
                                "TOUCHPAD"
                            )
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TelemetryReadoutCell(
                    label = "IN SPEED",
                    value = String.format(Locale.US, "%.1f cts/ms", telemetry.inputSpeed),
                    color = TextPrimary
                )
                TelemetryReadoutCell(
                    label = "MULT",
                    value = String.format(Locale.US, "%.2fx", telemetry.multiplier),
                    color = ElectricCyan
                )
                TelemetryReadoutCell(
                    label = "OUT SPEED",
                    value = String.format(Locale.US, "%.1f cts/ms", telemetry.outputSpeed),
                    color = PhosphorMint
                )
            }
        }
    }
}

@Composable
private fun TelemetryReadoutCell(
    label: String,
    value: String,
    color: Color
) {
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
