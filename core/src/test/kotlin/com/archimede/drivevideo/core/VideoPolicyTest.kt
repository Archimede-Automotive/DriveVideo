package com.archimede.drivevideo.core

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoPolicyTest {
    private val noData = GateState.Locked(LockReason.NO_DATA)
    private val moving = GateState.Locked(LockReason.MOVING)
    private val manual = LockMode.MANUAL_PARKED

    @Test fun sensorOnlyIgnoresConfirmation() {
        val policy = VideoPolicy().apply { confirmParked() }
        assertEquals(DriverVideo.LOCKED, policy.evaluate(noData, LockMode.SENSOR_ONLY))
    }

    @Test fun manualModeNeedsConfirmationAndCanBeRevoked() {
        val policy = VideoPolicy()
        assertEquals(DriverVideo.NEEDS_CONFIRMATION, policy.evaluate(noData, manual))
        policy.confirmParked()
        assertEquals(DriverVideo.VISIBLE, policy.evaluate(noData, manual))
        policy.revokeConfirmation()
        assertEquals(DriverVideo.NEEDS_CONFIRMATION, policy.evaluate(noData, manual))
    }

    @Test fun movementAlwaysWinsAndLosingTheSensorDoesNotReopen() {
        val policy = VideoPolicy().apply { confirmParked() }
        assertEquals(DriverVideo.LOCKED, policy.evaluate(moving, manual))
        policy.confirmParked()
        assertEquals(DriverVideo.LOCKED, policy.evaluate(moving, manual))
        policy.confirmParked()
        assertEquals(DriverVideo.LOCKED, policy.evaluate(noData, manual))
    }

    @Test fun sensorStopShowsVideoInBothModes() {
        for (mode in LockMode.entries) {
            assertEquals(DriverVideo.VISIBLE, VideoPolicy().evaluate(GateState.Unlocked, mode))
        }
    }
}
