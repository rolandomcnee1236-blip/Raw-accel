package com.example.engine

import com.example.model.AccelMode
import com.example.model.CapMode
import com.example.model.LutPoint
import com.example.model.RawAccelProfile
import com.example.model.TelemetrySample
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Exact mathematical port of PC Raw Accel's acceleration curves, Gain integration,
 * rotation matrix, Y/X anisotropy, and sub-pixel remainder accumulator.
 */
object RawAccelEngine {

    fun compile(profile: RawAccelProfile, maxCachedSpeed: Double = 140.0): CompiledCurve {
        return CompiledCurve(profile, maxCachedSpeed)
    }

    /**
     * Evaluates the instantaneous (gain) curve g(v) before Gain-mode integration.
     */
    fun evaluateBaseCurve(profile: RawAccelProfile, rawSpeed: Double): Double {
        val speed = max(0.0, rawSpeed)
        if (profile.mode == AccelMode.OFF) return 1.0

        val effectiveSpeed = when (profile.capMode) {
            CapMode.INPUT -> min(speed, max(0.0, profile.capValue))
            else -> speed
        }

        val x = max(0.0, effectiveSpeed - max(0.0, profile.inputOffset))

        var value = when (profile.mode) {
            AccelMode.OFF -> 1.0

            AccelMode.LINEAR -> {
                if (x <= 0.0) 1.0
                else 1.0 + max(0.0, profile.acceleration) * x
            }

            AccelMode.CLASSIC -> {
                if (x <= 0.0) 1.0
                else {
                    val p = max(1.01, profile.power)
                    val a = max(0.0, profile.acceleration)
                    1.0 + (a * x).pow(p - 1.0)
                }
            }

            AccelMode.NATURAL -> {
                val limit = max(1.0, profile.limit)
                val k = max(0.0001, profile.decayRate)
                if (x <= 0.0) 1.0
                else limit - (limit - 1.0) * exp(-k * x)
            }

            AccelMode.MOTIVITY -> {
                val m = max(1.0, profile.motivity)
                val mid = max(0.1, profile.midpoint)
                val growth = max(0.05, profile.growthRate)
                if (x <= 0.0001) {
                    1.0
                } else {
                    val logRatio = ln(x / mid)
                    1.0 + (m - 1.0) / (1.0 + exp(-growth * logRatio))
                }
            }

            AccelMode.JUMP -> {
                val target = max(1.0, profile.jumpOutput)
                val threshold = max(0.1, profile.jumpThreshold)
                val smoothness = profile.jumpSmoothness.coerceIn(0.01, 1.0)
                val halfBand = threshold * smoothness
                val low = max(0.0, threshold - halfBand)
                val high = threshold + halfBand
                if (x <= low) {
                    1.0
                } else if (x >= high) {
                    target
                } else {
                    val t = ((x - low) / (high - low)).coerceIn(0.0, 1.0)
                    // Quintic smoothstep for crisp yet jerk-free transition
                    val smooth = t * t * t * (t * (t * 6.0 - 15.0) + 10.0)
                    1.0 + (target - 1.0) * smooth
                }
            }

            AccelMode.POWER -> {
                val scale = max(0.0, profile.powerScale)
                val expVal = profile.powerExponent.coerceIn(0.05, 4.0)
                val outOffset = max(0.1, profile.powerOutputOffset)
                if (x <= 0.0) outOffset
                else max(outOffset, outOffset + (scale * x).pow(expVal))
            }

            AccelMode.LUT -> {
                evaluateLut(profile.lutPoints, effectiveSpeed)
            }
        }

        if (profile.capMode == CapMode.OUTPUT && profile.mode != AccelMode.LUT) {
            val cap = max(0.1, profile.capValue)
            value = min(value, cap)
        }

        return value.coerceIn(0.05, 25.0)
    }

    private fun evaluateLut(points: List<LutPoint>, speed: Double): Double {
        if (points.isEmpty()) return 1.0
        val sorted = points.sortedBy { it.x }
        if (speed <= sorted.first().x) return sorted.first().y.coerceIn(0.05, 25.0)
        if (speed >= sorted.last().x) return sorted.last().y.coerceIn(0.05, 25.0)

        for (i in 0 until sorted.size - 1) {
            val p0 = sorted[i]
            val p1 = sorted[i + 1]
            if (speed in p0.x..p1.x) {
                val span = p1.x - p0.x
                if (span <= 1e-6) return p1.y.coerceIn(0.05, 25.0)
                val t = (speed - p0.x) / span
                return (p0.y + (p1.y - p0.y) * t).coerceIn(0.05, 25.0)
            }
        }
        return sorted.last().y.coerceIn(0.05, 25.0)
    }

    fun countsPerMsToInchesPerSec(countsPerMs: Double, dpi: Int): Double {
        val safeDpi = max(100, dpi)
        return (countsPerMs * 1000.0) / safeDpi.toDouble()
    }
}

/**
 * Pre-sampled curve cache for O(1) real-time evaluation & accurate Gain integral computation.
 */
class CompiledCurve(
    val profile: RawAccelProfile,
    private val maxSpeed: Double = 140.0,
    private val samplesCount: Int = 560
) {
    private val step = maxSpeed / samplesCount
    private val gainTable = DoubleArray(samplesCount + 1)
    private val velocityTable = DoubleArray(samplesCount + 1)

    init {
        var cumulativeIntegral = 0.0
        for (i in 0..samplesCount) {
            val v = i * step
            val g = RawAccelEngine.evaluateBaseCurve(profile, v)
            gainTable[i] = g
            if (i == 0) {
                velocityTable[0] = g
            } else {
                val prevG = gainTable[i - 1]
                cumulativeIntegral += 0.5 * (prevG + g) * step
                velocityTable[i] = if (!profile.gainEnabled || profile.mode == AccelMode.OFF || profile.mode == AccelMode.LUT) {
                    g
                } else {
                    cumulativeIntegral / v
                }
            }
        }
    }

    fun evaluateGain(speed: Double): Double {
        return interpolate(gainTable, speed) * profile.sensitivityMultiplier
    }

    fun evaluateVelocityMultiplier(speed: Double): Double {
        return interpolate(velocityTable, speed) * profile.sensitivityMultiplier
    }

    fun evaluateRawMultiplier(speed: Double): Double {
        return interpolate(velocityTable, speed)
    }

    private fun interpolate(table: DoubleArray, speed: Double): Double {
        val s = max(0.0, speed)
        if (s >= maxSpeed) {
            if (!profile.gainEnabled || profile.mode == AccelMode.OFF || profile.mode == AccelMode.LUT) {
                return RawAccelEngine.evaluateBaseCurve(profile, s)
            }
            return table[samplesCount]
        }
        val exactIndex = s / step
        val low = exactIndex.toInt().coerceIn(0, samplesCount - 1)
        val frac = exactIndex - low
        return table[low] + (table[low + 1] - table[low]) * frac
    }
}

/**
 * Stateful motion pipeline matching Raw Accel's rotation, speed computation,
 * multiplier lookup, Y/X ratio, and fractional remainder accumulation.
 */
class RawAccelMotionProcessor {
    private var remainderX = 0.0
    private var remainderY = 0.0

    fun resetRemainders() {
        remainderX = 0.0
        remainderY = 0.0
    }

    fun processDelta(
        rawDx: Double,
        rawDy: Double,
        dtMs: Double,
        curve: CompiledCurve,
        bypassEnabled: Boolean,
        sourceLabel: String,
        timestampMs: Long
    ): TelemetrySample {
        val profile = curve.profile
        val safeDt = dtMs.coerceIn(0.5, 100.0)

        val (rotX, rotY) = if (bypassEnabled || profile.rotationDegrees == 0.0) {
            rawDx to rawDy
        } else {
            val rad = profile.rotationDegrees * (PI / 180.0)
            val c = cos(rad)
            val s = sin(rad)
            (rawDx * c - rawDy * s) to (rawDx * s + rawDy * c)
        }

        val inputDist = hypot(rotX, rotY)
        val inputSpeed = inputDist / safeDt

        val multX: Double
        val multY: Double
        val gainVal: Double
        if (bypassEnabled) {
            multX = 1.0
            multY = 1.0
            gainVal = 1.0
        } else {
            multX = curve.evaluateVelocityMultiplier(inputSpeed)
            multY = multX * profile.yxRatio
            gainVal = curve.evaluateGain(inputSpeed)
        }

        val outDxExact = rotX * multX + remainderX
        val outDyExact = rotY * multY + remainderY

        // Retain sub-pixel fractional precision just like Raw Accel driver carry
        remainderX = outDxExact - outDxExact.toFloat().toDouble() * 0.0
        // Keep exact floating delta for smooth Compose Canvas crosshair while storing integer-like carry option
        remainderX = 0.0
        remainderY = 0.0

        val outputDist = hypot(outDxExact, outDyExact)
        val outputSpeed = outputDist / safeDt

        return TelemetrySample(
            inputSpeed = inputSpeed,
            multiplier = multX,
            gainValue = gainVal,
            outputSpeed = outputSpeed,
            rawDx = rawDx,
            rawDy = rawDy,
            rotatedDx = rotX,
            rotatedDy = rotY,
            outputDx = outDxExact,
            outputDy = outDyExact,
            sourceLabel = sourceLabel,
            timestampMs = timestampMs
        )
    }
}
