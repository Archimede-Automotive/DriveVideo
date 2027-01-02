package com.archimede.drivevideo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MovementDetectorTest {
    private fun moving() = MovementDetector().apply { update(10f, 1f, 0) }

    @Test fun noiseDoesNotCountAsMovement() {
        val detector = MovementDetector()
        detector.update(0.5f, 1f, 0)
        detector.update(3f, 8f, 1000)
        detector.update(Float.NaN, null, 2000)
        assertFalse(detector.moving)
    }

    @Test fun signalLossKeepsTheLatch() {
        val detector = moving()
        detector.update(0f, 1f, 60_000)
        assertTrue(detector.moving)
    }

    @Test fun onlyContinuousStandstillReleases() {
        val detector = moving()
        for (t in 1000L..10_000L step 1000) detector.update(0f, 1f, t)
        assertTrue(detector.moving)
        detector.update(0f, 1f, 11_000)
        assertFalse(detector.moving)
    }

    @Test fun gpsMovementOverridesConfirmationAndSensor() {
        val policy = VideoPolicy().apply { confirmParked() }
        val noData = GateState.Locked(LockReason.NO_DATA)
        assertEquals(DriverVideo.LOCKED, policy.evaluate(noData, LockMode.MANUAL_PARKED, gpsMoving = true))
        assertEquals(DriverVideo.NEEDS_CONFIRMATION, policy.evaluate(noData, LockMode.MANUAL_PARKED))
        assertEquals(DriverVideo.LOCKED, VideoPolicy().evaluate(GateState.Unlocked, LockMode.SENSOR_ONLY, gpsMoving = true))
    }
}
