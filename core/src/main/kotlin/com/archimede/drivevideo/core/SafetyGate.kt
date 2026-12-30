package com.archimede.drivevideo.core

/** One real observation of vehicle speed. Times are on the monotonic elapsed-realtime clock. */
data class MotionSample(val speedKmh: Double, val observedAtMs: Long, val authenticated: Boolean)

enum class LockReason { NO_DATA, UNVERIFIED_SOURCE, INVALID_DATA, STALE, MOVING, SETTLING }

sealed interface GateState {
    data object Unlocked : GateState
    data class Locked(val reason: LockReason) : GateState
}

/**
 * Fail-closed video gate. Video is visible only after [settleMs] of continuous, fresh,
 * authenticated zero-speed samples. Anything else locks immediately.
 * Not thread safe: call from a single thread.
 */
class SafetyGate(private val maxAgeMs: Long = 2_000, private val settleMs: Long = 3_000) {
    private var stoppedSince: Long? = null
    private var lastObservedAt: Long? = null

    fun evaluate(sample: MotionSample?, nowMs: Long): GateState {
        val reason = when {
            sample == null -> LockReason.NO_DATA
            !sample.authenticated -> LockReason.UNVERIFIED_SOURCE
            !sample.speedKmh.isFinite() || sample.speedKmh < 0.0 -> LockReason.INVALID_DATA
            sample.observedAtMs > nowMs -> LockReason.INVALID_DATA
            sample.observedAtMs < (lastObservedAt ?: Long.MIN_VALUE) -> LockReason.INVALID_DATA
            nowMs - sample.observedAtMs > maxAgeMs -> LockReason.STALE
            sample.speedKmh != 0.0 -> LockReason.MOVING
            else -> null
        }
        if (sample == null || reason != null) {
            stoppedSince = null
            return GateState.Locked(reason ?: LockReason.NO_DATA)
        }
        // A gap between observations breaks continuity: start settling again.
        val previous = lastObservedAt
        if (previous != null && sample.observedAtMs - previous > maxAgeMs) stoppedSince = null
        lastObservedAt = sample.observedAtMs
        val since = stoppedSince ?: sample.observedAtMs.also { stoppedSince = it }
        return if (sample.observedAtMs - since >= settleMs) GateState.Unlocked
        else GateState.Locked(LockReason.SETTLING)
    }
}
