package com.example

import com.example.engine.RawAccelEngine
import com.example.engine.RawAccelMotionProcessor
import com.example.model.AccelMode
import com.example.model.CapMode
import com.example.model.LutPoint
import com.example.model.RawAccelProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RawAccelEngineTest {

    @Test
    fun linearVelocityModeRespectsOffsetAndOutputCap() {
        val profile = RawAccelProfile(
            mode = AccelMode.LINEAR,
            gainEnabled = false,
            inputOffset = 5.0,
            acceleration = 0.1,
            capMode = CapMode.OUTPUT,
            capValue = 2.0,
            sensitivityMultiplier = 1.0
        )
        val compiled = RawAccelEngine.compile(profile)

        assertEquals(1.0, compiled.evaluateVelocityMultiplier(3.0), 0.01)
        assertEquals(1.5, compiled.evaluateVelocityMultiplier(10.0), 0.02)
        assertEquals(2.0, compiled.evaluateVelocityMultiplier(50.0), 0.01)
    }

    @Test
    fun gainIntegralMatchesAnalyticalLinearSolution() {
        val a = 0.04
        val profile = RawAccelProfile(
            mode = AccelMode.LINEAR,
            gainEnabled = true,
            inputOffset = 0.0,
            acceleration = a,
            capMode = CapMode.NONE,
            sensitivityMultiplier = 1.0
        )
        val compiled = RawAccelEngine.compile(profile)
        val speed = 20.0
        val expectedVelocityMult = 1.0 + 0.5 * a * speed
        assertEquals(expectedVelocityMult, compiled.evaluateVelocityMultiplier(speed), 0.01)
        assertEquals(1.0 + a * speed, compiled.evaluateGain(speed), 0.01)
    }

    @Test
    fun naturalCurveApproachesLimitAsymptotically() {
        val profile = RawAccelProfile(
            mode = AccelMode.NATURAL,
            gainEnabled = false,
            inputOffset = 0.0,
            decayRate = 0.1,
            limit = 2.5,
            capMode = CapMode.NONE
        )
        val compiled = RawAccelEngine.compile(profile)
        val slow = compiled.evaluateVelocityMultiplier(2.0)
        val fast = compiled.evaluateVelocityMultiplier(60.0)
        assertTrue(slow in 1.0..2.5)
        assertTrue(fast > slow)
        assertEquals(2.5, fast, 0.02)
    }

    @Test
    fun motivityAndJumpCurvesTransitionSmoothly() {
        val motivityProfile = RawAccelProfile(
            mode = AccelMode.MOTIVITY,
            gainEnabled = false,
            motivity = 2.0,
            growthRate = 1.5,
            midpoint = 15.0,
            capMode = CapMode.NONE
        )
        val motivityCompiled = RawAccelEngine.compile(motivityProfile)
        assertEquals(1.5, motivityCompiled.evaluateVelocityMultiplier(15.0), 0.03)
        assertTrue(motivityCompiled.evaluateVelocityMultiplier(45.0) > 1.8)

        val jumpProfile = RawAccelProfile(
            mode = AccelMode.JUMP,
            gainEnabled = false,
            jumpOutput = 2.2,
            jumpThreshold = 20.0,
            jumpSmoothness = 0.25,
            capMode = CapMode.NONE
        )
        val jumpCompiled = RawAccelEngine.compile(jumpProfile)
        assertEquals(1.0, jumpCompiled.evaluateVelocityMultiplier(5.0), 0.01)
        assertEquals(2.2, jumpCompiled.evaluateVelocityMultiplier(35.0), 0.01)
    }

    @Test
    fun lutInterpolatesBetweenControlPoints() {
        val profile = RawAccelProfile(
            mode = AccelMode.LUT,
            lutPoints = listOf(
                LutPoint(0.0, 1.0),
                LutPoint(10.0, 2.0),
                LutPoint(20.0, 2.0)
            )
        )
        val compiled = RawAccelEngine.compile(profile)
        assertEquals(1.0, compiled.evaluateVelocityMultiplier(0.0), 0.01)
        assertEquals(1.5, compiled.evaluateVelocityMultiplier(5.0), 0.02)
        assertEquals(2.0, compiled.evaluateVelocityMultiplier(15.0), 0.01)
    }

    @Test
    fun motionProcessorAppliesRotationAndYxRatioAndBypass() {
        val profile = RawAccelProfile(
            mode = AccelMode.OFF,
            sensitivityMultiplier = 2.0,
            yxRatio = 0.5,
            rotationDegrees = 90.0
        )
        val compiled = RawAccelEngine.compile(profile)
        val processor = RawAccelMotionProcessor()

        val activeSample = processor.processDelta(
            rawDx = 10.0,
            rawDy = 0.0,
            dtMs = 8.0,
            curve = compiled,
            bypassEnabled = false,
            sourceLabel = "TEST",
            timestampMs = 100L
        )
        assertTrue(abs(activeSample.outputDx) < 0.001)
        assertEquals(10.0, activeSample.outputDy, 0.01)

        val bypassSample = processor.processDelta(
            rawDx = 10.0,
            rawDy = 0.0,
            dtMs = 8.0,
            curve = compiled,
            bypassEnabled = true,
            sourceLabel = "TEST",
            timestampMs = 108L
        )
        assertEquals(10.0, bypassSample.outputDx, 0.001)
        assertEquals(0.0, bypassSample.outputDy, 0.001)
    }
}
