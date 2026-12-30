package com.archimede.drivevideo.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SafetyGateTest {
    private fun stopped(at: Long) = MotionSample(0.0, at, authenticated = true)
    private fun locked(reason: LockReason) = GateState.Locked(reason)

    private fun unlockedGate() = SafetyGate().also { gate ->
        for (t in 0L..3000L step 1000) gate.evaluate(stopped(t), t)
    }

    @Test fun missingDataLocks() = assertEquals(locked(LockReason.NO_DATA), SafetyGate().evaluate(null, 0))

    @Test fun unauthenticatedLocks() = assertEquals(
        locked(LockReason.UNVERIFIED_SOURCE), SafetyGate().evaluate(MotionSample(0.0, 0, false), 0))

    @Test fun needsContinuousStop() {
        val gate = SafetyGate()
        assertEquals(locked(LockReason.SETTLING), gate.evaluate(stopped(0), 0))
        assertEquals(locked(LockReason.SETTLING), gate.evaluate(stopped(2000), 2000))
        assertEquals(GateState.Unlocked, gate.evaluate(stopped(3000), 3000))
    }

    @Test fun repeatedSampleNeverUnlocksAndGoesStale() {
        val gate = SafetyGate()
        assertEquals(locked(LockReason.SETTLING), gate.evaluate(stopped(0), 1500))
        assertEquals(locked(LockReason.STALE), gate.evaluate(stopped(0), 3000))
    }

    @Test fun movementLocksAtOnceAndRestartsSettling() {
        val gate = unlockedGate()
        assertEquals(locked(LockReason.MOVING), gate.evaluate(MotionSample(0.1, 4000, true), 4000))
        assertEquals(locked(LockReason.SETTLING), gate.evaluate(stopped(5000), 5000))
    }

    @Test fun gapRestartsSettling() =
        assertEquals(locked(LockReason.SETTLING), unlockedGate().evaluate(stopped(20000), 20000))

    @Test fun badValuesLock() {
        for (speed in listOf(Double.NaN, -1.0, Double.POSITIVE_INFINITY)) {
            assertEquals(locked(LockReason.INVALID_DATA), SafetyGate().evaluate(MotionSample(speed, 0, true), 0))
        }
        assertEquals(locked(LockReason.INVALID_DATA), SafetyGate().evaluate(stopped(10), 0))
        assertEquals(locked(LockReason.INVALID_DATA), unlockedGate().evaluate(stopped(1000), 3500))
    }
}
