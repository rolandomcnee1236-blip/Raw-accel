package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AccelMode
import com.example.model.CapMode
import com.example.model.RawAccelProfile
import com.example.model.TelemetrySample
import com.example.ui.components.AccelCurveChart
import com.example.ui.components.PrecisionParameterSlider
import com.example.ui.components.QuickTestTrackpad
import com.example.ui.components.RotationDialPreview
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateContainerHighest
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.RawAccelUiState
import java.util.Locale

@Composable
fun CurveLabScreen(
    uiState: RawAccelUiState,
    telemetry: TelemetrySample,
    onSelectMode: (AccelMode) -> Unit,
    onUpdateProfile: ((RawAccelProfile) -> RawAccelProfile) -> Unit,
    onResetMode: () -> Unit,
    onSetMaxGraphSpeed: (Double) -> Unit,
    onToggleInchesPerSec: () -> Unit,
    onToggleGainOverlay: () -> Unit,
    onAddLutPoint: (Double, Double) -> Unit,
    onUpdateLutPoint: (Int, Double, Double) -> Unit,
    onRemoveLutPoint: (Int) -> Unit,
    onMotionInput: (Double, Double, Double, String) -> Unit,
    onIdle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = uiState.activeProfile

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GraphToolbarRow(
                        maxGraphSpeed = uiState.maxGraphSpeed,
                        showInchesPerSec = uiState.showInchesPerSec,
                        showGainOverlay = uiState.showGainOverlay,
                        onSetMaxGraphSpeed = onSetMaxGraphSpeed,
                        onToggleInchesPerSec = onToggleInchesPerSec,
                        onToggleGainOverlay = onToggleGainOverlay,
                        onResetMode = onResetMode
                    )
                    AccelCurveChart(
                        compiledCurve = uiState.compiledCurve,
                        maxSpeedX = uiState.maxGraphSpeed,
                        showInchesPerSec = uiState.showInchesPerSec,
                        showGainOverlay = uiState.showGainOverlay,
                        bypassEnabled = uiState.bypassEnabled,
                        telemetry = telemetry,
                        onLutPointDragged = onUpdateLutPoint
                    )
                    QuickTestTrackpad(
                        telemetry = telemetry,
                        onMotionInput = onMotionInput,
                        onIdle = onIdle
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ModeSelectorStrip(
                            selectedMode = profile.mode,
                            onSelectMode = onSelectMode
                        )
                    }
                    item {
                        ModeParametersCard(
                            profile = profile,
                            maxGraphSpeed = uiState.maxGraphSpeed,
                            onUpdateProfile = onUpdateProfile,
                            onAddLutPoint = onAddLutPoint,
                            onUpdateLutPoint = onUpdateLutPoint,
                            onRemoveLutPoint = onRemoveLutPoint
                        )
                    }
                    item {
                        GlobalPostProcessCard(
                            profile = profile,
                            onUpdateProfile = onUpdateProfile
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ModeSelectorStrip(
                        selectedMode = profile.mode,
                        onSelectMode = onSelectMode
                    )
                }
                item {
                    GraphToolbarRow(
                        maxGraphSpeed = uiState.maxGraphSpeed,
                        showInchesPerSec = uiState.showInchesPerSec,
                        showGainOverlay = uiState.showGainOverlay,
                        onSetMaxGraphSpeed = onSetMaxGraphSpeed,
                        onToggleInchesPerSec = onToggleInchesPerSec,
                        onToggleGainOverlay = onToggleGainOverlay,
                        onResetMode = onResetMode
                    )
                }
                item {
                    AccelCurveChart(
                        compiledCurve = uiState.compiledCurve,
                        maxSpeedX = uiState.maxGraphSpeed,
                        showInchesPerSec = uiState.showInchesPerSec,
                        showGainOverlay = uiState.showGainOverlay,
                        bypassEnabled = uiState.bypassEnabled,
                        telemetry = telemetry,
                        onLutPointDragged = onUpdateLutPoint
                    )
                }
                item {
                    QuickTestTrackpad(
                        telemetry = telemetry,
                        onMotionInput = onMotionInput,
                        onIdle = onIdle
                    )
                }
                item {
                    ModeParametersCard(
                        profile = profile,
                        maxGraphSpeed = uiState.maxGraphSpeed,
                        onUpdateProfile = onUpdateProfile,
                        onAddLutPoint = onAddLutPoint,
                        onUpdateLutPoint = onUpdateLutPoint,
                        onRemoveLutPoint = onRemoveLutPoint
                    )
                }
                item {
                    GlobalPostProcessCard(
                        profile = profile,
                        onUpdateProfile = onUpdateProfile
                    )
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun ModeSelectorStrip(
    selectedMode: AccelMode,
    onSelectMode: (AccelMode) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(AccelMode.entries) { mode ->
            val selected = mode == selectedMode
            FilterChip(
                selected = selected,
                onClick = { onSelectMode(mode) },
                label = {
                    Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = if (mode == AccelMode.LUT) Icons.Default.LinearScale else Icons.Default.ShowChart,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = CarbonSurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = CyanContainer,
                    selectedLabelColor = ElectricCyan,
                    selectedLeadingIconColor = ElectricCyan
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = HairlineBorder,
                    selectedBorderColor = ElectricCyan
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mode_chip_${mode.jsonKey}")
            )
        }
    }
}

@Composable
private fun GraphToolbarRow(
    maxGraphSpeed: Double,
    showInchesPerSec: Boolean,
    showGainOverlay: Boolean,
    onSetMaxGraphSpeed: (Double) -> Unit,
    onToggleInchesPerSec: () -> Unit,
    onToggleGainOverlay: () -> Unit,
    onResetMode: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(30.0, 60.0, 120.0).forEach { range ->
            val active = maxGraphSpeed == range
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (active) CyanContainer else CarbonSurface,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(
                        1.dp,
                        if (active) ElectricCyan else HairlineBorder,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { onSetMaxGraphSpeed(range) }
                    .minimumInteractiveComponentSize()
                    .testTag("range_${range.toInt()}")
            ) {
                Text(
                    text = "${range.toInt()} cts/ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) ElectricCyan else TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (showInchesPerSec) CyanContainer else CarbonSurface,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .border(
                    1.dp,
                    if (showInchesPerSec) ElectricCyan else HairlineBorder,
                    RoundedCornerShape(8.dp)
                )
                .clickable(onClick = onToggleInchesPerSec)
                .minimumInteractiveComponentSize()
                .testTag("toggle_ips_units")
        ) {
            Text(
                text = if (showInchesPerSec) "UNIT: in/s" else "UNIT: cts/ms",
                style = MaterialTheme.typography.labelSmall,
                color = if (showInchesPerSec) ElectricCyan else TextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (showGainOverlay) SlateContainerHighest else CarbonSurface,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .border(
                    1.dp,
                    if (showGainOverlay) SignalAmber else HairlineBorder,
                    RoundedCornerShape(8.dp)
                )
                .clickable(onClick = onToggleGainOverlay)
                .minimumInteractiveComponentSize()
                .testTag("toggle_gain_overlay")
        ) {
            Text(
                text = "GAIN OVERLAY",
                style = MaterialTheme.typography.labelSmall,
                color = if (showGainOverlay) SignalAmber else TextMuted,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }

        IconButton(
            onClick = onResetMode,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("reset_mode_button")
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Reset curve parameters to defaults",
                tint = TextSecondary
            )
        }
    }
}

@Composable
private fun ModeParametersCard(
    profile: RawAccelProfile,
    maxGraphSpeed: Double,
    onUpdateProfile: ((RawAccelProfile) -> RawAccelProfile) -> Unit,
    onAddLutPoint: (Double, Double) -> Unit,
    onUpdateLutPoint: (Int, Double, Double) -> Unit,
    onRemoveLutPoint: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CarbonSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${profile.mode.displayName} Parameters",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
        }

        if (profile.mode == AccelMode.OFF) {
            Text(
                text = "Acceleration is disabled (1.0x flat curve). Global Sensitivity Multiplier, Y/X Ratio, and Rotation below still apply.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            return@Column
        }

        if (profile.mode != AccelMode.LUT) {
            // Gain Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GraphiteElevated)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gain Mode (Integral)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = if (profile.gainEnabled)
                            "Curve defines instantaneous gain; velocity is smoothly integrated"
                        else
                            "Curve directly maps input speed to sensitivity multiplier",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = profile.gainEnabled,
                    onCheckedChange = { checked ->
                        onUpdateProfile { it.copy(gainEnabled = checked) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = SignalAmber
                    ),
                    modifier = Modifier.testTag("gain_mode_switch")
                )
            }
        }

        when (profile.mode) {
            AccelMode.LINEAR -> {
                PrecisionParameterSlider(
                    label = "Acceleration",
                    value = profile.acceleration,
                    min = 0.001,
                    max = 0.25,
                    step = 0.005,
                    decimals = 3,
                    testTagPrefix = "param_accel",
                    onValueChange = { v -> onUpdateProfile { it.copy(acceleration = v) } }
                )
                PrecisionParameterSlider(
                    label = "Input Offset",
                    value = profile.inputOffset,
                    min = 0.0,
                    max = 30.0,
                    step = 0.5,
                    unitSuffix = " cts/ms",
                    decimals = 1,
                    accentColor = SignalAmber,
                    testTagPrefix = "param_offset",
                    onValueChange = { v -> onUpdateProfile { it.copy(inputOffset = v) } }
                )
            }

            AccelMode.CLASSIC -> {
                PrecisionParameterSlider(
                    label = "Acceleration",
                    value = profile.acceleration,
                    min = 0.002,
                    max = 0.20,
                    step = 0.005,
                    decimals = 3,
                    testTagPrefix = "param_classic_accel",
                    onValueChange = { v -> onUpdateProfile { it.copy(acceleration = v) } }
                )
                PrecisionParameterSlider(
                    label = "Power",
                    value = profile.power,
                    min = 1.1,
                    max = 4.0,
                    step = 0.1,
                    decimals = 2,
                    testTagPrefix = "param_classic_power",
                    onValueChange = { v -> onUpdateProfile { it.copy(power = v) } }
                )
                PrecisionParameterSlider(
                    label = "Input Offset",
                    value = profile.inputOffset,
                    min = 0.0,
                    max = 30.0,
                    step = 0.5,
                    unitSuffix = " cts/ms",
                    decimals = 1,
                    accentColor = SignalAmber,
                    testTagPrefix = "param_classic_offset",
                    onValueChange = { v -> onUpdateProfile { it.copy(inputOffset = v) } }
                )
            }

            AccelMode.NATURAL -> {
                PrecisionParameterSlider(
                    label = "Decay Rate",
                    value = profile.decayRate,
                    min = 0.005,
                    max = 0.40,
                    step = 0.005,
                    decimals = 3,
                    testTagPrefix = "param_natural_decay",
                    onValueChange = { v -> onUpdateProfile { it.copy(decayRate = v) } }
                )
                PrecisionParameterSlider(
                    label = "Limit (Max Mult)",
                    value = profile.limit,
                    min = 1.05,
                    max = 5.0,
                    step = 0.05,
                    unitSuffix = "x",
                    decimals = 2,
                    testTagPrefix = "param_natural_limit",
                    onValueChange = { v -> onUpdateProfile { it.copy(limit = v) } }
                )
                PrecisionParameterSlider(
                    label = "Input Offset",
                    value = profile.inputOffset,
                    min = 0.0,
                    max = 30.0,
                    step = 0.5,
                    unitSuffix = " cts/ms",
                    decimals = 1,
                    accentColor = SignalAmber,
                    testTagPrefix = "param_natural_offset",
                    onValueChange = { v -> onUpdateProfile { it.copy(inputOffset = v) } }
                )
            }

            AccelMode.MOTIVITY -> {
                PrecisionParameterSlider(
                    label = "Motivity (Upper)",
                    value = profile.motivity,
                    min = 1.05,
                    max = 4.5,
                    step = 0.05,
                    unitSuffix = "x",
                    decimals = 2,
                    testTagPrefix = "param_motivity",
                    onValueChange = { v -> onUpdateProfile { it.copy(motivity = v) } }
                )
                PrecisionParameterSlider(
                    label = "Growth Rate",
                    value = profile.growthRate,
                    min = 0.2,
                    max = 4.0,
                    step = 0.05,
                    decimals = 2,
                    testTagPrefix = "param_growth",
                    onValueChange = { v -> onUpdateProfile { it.copy(growthRate = v) } }
                )
                PrecisionParameterSlider(
                    label = "Midpoint",
                    value = profile.midpoint,
                    min = 1.0,
                    max = 60.0,
                    step = 0.5,
                    unitSuffix = " cts/ms",
                    decimals = 1,
                    accentColor = SignalAmber,
                    testTagPrefix = "param_midpoint",
                    onValueChange = { v -> onUpdateProfile { it.copy(midpoint = v) } }
                )
            }

            AccelMode.JUMP -> {
                PrecisionParameterSlider(
                    label = "Jump Output",
                    value = profile.jumpOutput,
                    min = 1.05,
                    max = 4.5,
                    step = 0.05,
                    unitSuffix = "x",
                    decimals = 2,
                    testTagPrefix = "param_jump_out",
                    onValueChange = { v -> onUpdateProfile { it.copy(jumpOutput = v) } }
                )
                PrecisionParameterSlider(
                    label = "Threshold",
                    value = profile.jumpThreshold,
                    min = 1.0,
                    max = 60.0,
                    step = 0.5,
                    unitSuffix = " cts/ms",
                    decimals = 1,
                    accentColor = SignalAmber,
                    testTagPrefix = "param_jump_thresh",
                    onValueChange = { v -> onUpdateProfile { it.copy(jumpThreshold = v) } }
                )
                PrecisionParameterSlider(
                    label = "Smoothness",
                    value = profile.jumpSmoothness,
                    min = 0.02,
                    max = 1.0,
                    step = 0.02,
                    decimals = 2,
                    testTagPrefix = "param_jump_smooth",
                    onValueChange = { v -> onUpdateProfile { it.copy(jumpSmoothness = v) } }
                )
            }

            AccelMode.POWER -> {
                PrecisionParameterSlider(
                    label = "Scale",
                    value = profile.powerScale,
                    min = 0.005,
                    max = 0.30,
                    step = 0.005,
                    decimals = 3,
                    testTagPrefix = "param_power_scale",
                    onValueChange = { v -> onUpdateProfile { it.copy(powerScale = v) } }
                )
                PrecisionParameterSlider(
                    label = "Exponent",
                    value = profile.powerExponent,
                    min = 0.1,
                    max = 2.5,
                    step = 0.05,
                    decimals = 2,
                    testTagPrefix = "param_power_exp",
                    onValueChange = { v -> onUpdateProfile { it.copy(powerExponent = v) } }
                )
                PrecisionParameterSlider(
                    label = "Output Offset",
                    value = profile.powerOutputOffset,
                    min = 0.4,
                    max = 2.0,
                    step = 0.05,
                    unitSuffix = "x",
                    decimals = 2,
                    accentColor = SignalAmber,
                    testTagPrefix = "param_power_out_offset",
                    onValueChange = { v -> onUpdateProfile { it.copy(powerOutputOffset = v) } }
                )
            }

            AccelMode.LUT -> {
                LutEditorSection(
                    profile = profile,
                    maxGraphSpeed = maxGraphSpeed,
                    onAddLutPoint = onAddLutPoint,
                    onUpdateLutPoint = onUpdateLutPoint,
                    onRemoveLutPoint = onRemoveLutPoint
                )
            }

            AccelMode.OFF -> Unit
        }

        // Cap Mode controls (for non-LUT, non-OFF modes)
        if (profile.mode != AccelMode.LUT && profile.mode != AccelMode.OFF) {
            HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = "Cap Mode",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CapMode.entries.forEachIndexed { idx, cap ->
                    SegmentedButton(
                        selected = profile.capMode == cap,
                        onClick = {
                            onUpdateProfile { current ->
                                val defaultCap = when (cap) {
                                    CapMode.OUTPUT -> if (current.capMode == CapMode.INPUT) 2.5 else current.capValue
                                    CapMode.INPUT -> if (current.capMode == CapMode.OUTPUT) 45.0 else current.capValue
                                    CapMode.NONE -> current.capValue
                                }
                                current.copy(capMode = cap, capValue = defaultCap)
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = idx,
                            count = CapMode.entries.size
                        ),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = CyanContainer,
                            activeContentColor = ElectricCyan,
                            inactiveContainerColor = GraphiteElevated,
                            inactiveContentColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("cap_mode_${cap.jsonKey}")
                    ) {
                        Text(
                            text = cap.displayName.removeSuffix(" Cap"),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (profile.capMode != CapMode.NONE) {
                val isOutputCap = profile.capMode == CapMode.OUTPUT
                PrecisionParameterSlider(
                    label = if (isOutputCap) "Output Cap" else "Input Cap",
                    value = profile.capValue,
                    min = if (isOutputCap) 1.0 else 5.0,
                    max = if (isOutputCap) 6.0 else 120.0,
                    step = if (isOutputCap) 0.1 else 2.0,
                    unitSuffix = if (isOutputCap) "x" else " cts/ms",
                    decimals = if (isOutputCap) 2 else 1,
                    accentColor = SignalAmber,
                    testTagPrefix = "param_cap_value",
                    onValueChange = { v -> onUpdateProfile { it.copy(capValue = v) } }
                )
            }
        }
    }
}

@Composable
private fun LutEditorSection(
    profile: RawAccelProfile,
    maxGraphSpeed: Double,
    onAddLutPoint: (Double, Double) -> Unit,
    onUpdateLutPoint: (Int, Double, Double) -> Unit,
    onRemoveLutPoint: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LUT Control Points (${profile.lutPoints.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            OutlinedButton(
                onClick = {
                    val lastX = profile.lutPoints.lastOrNull()?.x ?: 10.0
                    val nextX = (lastX + 8.0).coerceAtMost(maxGraphSpeed)
                    val nextY = (profile.lutPoints.lastOrNull()?.y ?: 1.2) + 0.15
                    onAddLutPoint(nextX, nextY.coerceAtMost(4.5))
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_lut_point_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Node", style = MaterialTheme.typography.labelMedium)
            }
        }

        profile.lutPoints.forEachIndexed { index, pt ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(GraphiteElevated)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "#%d  %.1f cts/ms → %.2fx", index + 1, pt.x, pt.y),
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { onUpdateLutPoint(index, pt.x, (pt.y + 0.1).coerceAtMost(6.0)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase node multiplier", tint = TextSecondary)
                    }
                    IconButton(
                        onClick = { onRemoveLutPoint(index) },
                        enabled = profile.lutPoints.size > 2,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Remove LUT control point",
                            tint = if (profile.lutPoints.size > 2) SignalAmber else TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalPostProcessCard(
    profile: RawAccelProfile,
    onUpdateProfile: ((RawAccelProfile) -> RawAccelProfile) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CarbonSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Output Scaling & Sensor Transform",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )

        PrecisionParameterSlider(
            label = "Sensitivity Multiplier",
            value = profile.sensitivityMultiplier,
            min = 0.1,
            max = 3.0,
            step = 0.05,
            unitSuffix = "x",
            decimals = 2,
            testTagPrefix = "global_sens",
            onValueChange = { v -> onUpdateProfile { it.copy(sensitivityMultiplier = v) } }
        )

        PrecisionParameterSlider(
            label = "Y/X Anisotropy Ratio",
            value = profile.yxRatio,
            min = 0.25,
            max = 2.0,
            step = 0.05,
            unitSuffix = "x",
            decimals = 2,
            testTagPrefix = "global_yx",
            onValueChange = { v -> onUpdateProfile { it.copy(yxRatio = v) } }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RotationDialPreview(rotationDegrees = profile.rotationDegrees)
            Box(modifier = Modifier.weight(1f)) {
                PrecisionParameterSlider(
                    label = "Sensor Rotation",
                    value = profile.rotationDegrees,
                    min = -45.0,
                    max = 45.0,
                    step = 1.0,
                    unitSuffix = "°",
                    decimals = 1,
                    accentColor = SignalAmber,
                    testTagPrefix = "global_rotation",
                    onValueChange = { v -> onUpdateProfile { it.copy(rotationDegrees = v) } }
                )
            }
        }

        HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 4.dp))

        Text(
            text = "Reference Mouse DPI",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(400, 800, 1600, 3200).forEach { dpiOption ->
                val active = profile.dpi == dpiOption
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) CyanContainer else GraphiteElevated,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, if (active) ElectricCyan else HairlineBorder, RoundedCornerShape(10.dp))
                        .clickable { onUpdateProfile { it.copy(dpi = dpiOption) } }
                        .minimumInteractiveComponentSize()
                        .testTag("dpi_$dpiOption")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = "$dpiOption",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) ElectricCyan else TextSecondary
                        )
                    }
                }
            }
        }
    }
}
