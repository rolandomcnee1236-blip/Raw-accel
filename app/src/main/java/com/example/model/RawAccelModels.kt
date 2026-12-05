package com.example.model

enum class AccelMode(val displayName: String, val shortLabel: String, val jsonKey: String) {
    OFF("Off (Flat 1:1)", "Off", "off"),
    LINEAR("Linear", "Linear", "linear"),
    CLASSIC("Classic (Quake)", "Classic", "classic"),
    NATURAL("Natural", "Natural", "natural"),
    MOTIVITY("Motivity (S-Curve)", "Motivity", "motivity"),
    JUMP("Jump", "Jump", "jump"),
    POWER("Power", "Power", "power"),
    LUT("Look Up Table", "LUT", "lookup")
}

enum class CapMode(val displayName: String, val jsonKey: String) {
    OUTPUT("Output Cap", "output"),
    INPUT("Input Cap", "input"),
    NONE("No Cap", "none")
}

data class LutPoint(
    val x: Double,
    val y: Double
)

data class RawAccelProfile(
    val id: String = "custom",
    val name: String = "Custom Profile",
    val description: String = "Tuned acceleration curve",
    val mode: AccelMode = AccelMode.NATURAL,
    val gainEnabled: Boolean = true,
    val inputOffset: Double = 0.0,
    val acceleration: Double = 0.035,
    val power: Double = 2.0,
    val decayRate: Double = 0.08,
    val limit: Double = 2.2,
    val motivity: Double = 1.85,
    val growthRate: Double = 1.15,
    val midpoint: Double = 14.0,
    val jumpOutput: Double = 1.8,
    val jumpThreshold: Double = 16.0,
    val jumpSmoothness: Double = 0.45,
    val powerScale: Double = 0.045,
    val powerExponent: Double = 0.7,
    val powerOutputOffset: Double = 1.0,
    val capMode: CapMode = CapMode.OUTPUT,
    val capValue: Double = 2.5,
    val sensitivityMultiplier: Double = 1.0,
    val yxRatio: Double = 1.0,
    val rotationDegrees: Double = 0.0,
    val dpi: Int = 800,
    val pollingRateHz: Int = 1000,
    val lutPoints: List<LutPoint> = listOf(
        LutPoint(0.0, 1.0),
        LutPoint(6.0, 1.0),
        LutPoint(18.0, 1.45),
        LutPoint(35.0, 1.95),
        LutPoint(55.0, 2.2)
    )
)

data class TelemetrySample(
    val inputSpeed: Double = 0.0,
    val multiplier: Double = 1.0,
    val gainValue: Double = 1.0,
    val outputSpeed: Double = 0.0,
    val rawDx: Double = 0.0,
    val rawDy: Double = 0.0,
    val rotatedDx: Double = 0.0,
    val rotatedDy: Double = 0.0,
    val outputDx: Double = 0.0,
    val outputDy: Double = 0.0,
    val sourceLabel: String = "IDLE",
    val timestampMs: Long = 0L
)
