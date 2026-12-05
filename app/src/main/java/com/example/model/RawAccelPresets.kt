package com.example.model

object RawAccelPresets {
    val presets: List<RawAccelProfile> = listOf(
        RawAccelProfile(
            id = "preset_natural_tact",
            name = "Tactical Natural",
            description = "Smooth asymptotic boost from 1.0x to 2.0x — ideal for Valorant & CS2 micro-aim + 180° turns.",
            mode = AccelMode.NATURAL,
            gainEnabled = true,
            inputOffset = 2.0,
            decayRate = 0.075,
            limit = 2.05,
            capMode = CapMode.NONE,
            sensitivityMultiplier = 1.0,
            yxRatio = 1.0,
            rotationDegrees = 0.0
        ),
        RawAccelProfile(
            id = "preset_motivity_apex",
            name = "Apex Motivity S-Curve",
            description = "Controlled low-sens tracking zone with a crisp sigmoid ramp up to 1.9x for fast tracking.",
            mode = AccelMode.MOTIVITY,
            gainEnabled = true,
            inputOffset = 0.0,
            motivity = 1.9,
            growthRate = 1.35,
            midpoint = 14.0,
            capMode = CapMode.OUTPUT,
            capValue = 2.2,
            sensitivityMultiplier = 0.95,
            yxRatio = 1.0,
            rotationDegrees = 0.0
        ),
        RawAccelProfile(
            id = "preset_linear_classic",
            name = "Capped Linear",
            description = "Predictable proportional acceleration ramp with a hard 2.25x ceiling.",
            mode = AccelMode.LINEAR,
            gainEnabled = true,
            inputOffset = 3.0,
            acceleration = 0.042,
            capMode = CapMode.OUTPUT,
            capValue = 2.25,
            sensitivityMultiplier = 1.0,
            yxRatio = 1.0
        ),
        RawAccelProfile(
            id = "preset_quake_classic",
            name = "Quake Classic",
            description = "Exponential classic power curve (p=2.2) with input deadzone for arena shooters.",
            mode = AccelMode.CLASSIC,
            gainEnabled = false,
            inputOffset = 4.0,
            acceleration = 0.032,
            power = 2.2,
            capMode = CapMode.OUTPUT,
            capValue = 2.6,
            sensitivityMultiplier = 1.0,
            yxRatio = 1.0
        ),
        RawAccelProfile(
            id = "preset_jump_flick",
            name = "Smooth Jump Flick",
            description = "Locked 1.0x precision below 16 cts/ms, smoothly stepping to 1.85x for rapid flicks.",
            mode = AccelMode.JUMP,
            gainEnabled = false,
            inputOffset = 0.0,
            jumpOutput = 1.85,
            jumpThreshold = 16.0,
            jumpSmoothness = 0.4,
            capMode = CapMode.NONE,
            sensitivityMultiplier = 1.0
        ),
        RawAccelProfile(
            id = "preset_lut_pro",
            name = "Custom Plateau LUT",
            description = "Two-stage piecewise Look Up Table with flat micro-zone and mid-range plateau.",
            mode = AccelMode.LUT,
            gainEnabled = false,
            sensitivityMultiplier = 1.0,
            lutPoints = listOf(
                LutPoint(0.0, 0.9),
                LutPoint(5.0, 1.0),
                LutPoint(14.0, 1.35),
                LutPoint(28.0, 1.65),
                LutPoint(45.0, 2.1),
                LutPoint(70.0, 2.1)
            )
        ),
        RawAccelProfile(
            id = "preset_raw_flat",
            name = "1:1 Raw Flat",
            description = "Zero acceleration baseline (1.0x flat across all speeds).",
            mode = AccelMode.OFF,
            gainEnabled = false,
            sensitivityMultiplier = 1.0,
            yxRatio = 1.0,
            rotationDegrees = 0.0
        )
    )
}
