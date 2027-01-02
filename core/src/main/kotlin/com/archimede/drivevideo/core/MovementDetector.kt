package com.archimede.drivevideo.core

/**
 * Supplementary movement detection from satellite speed. It can only lock video, never unlock it.
 * Movement is latched: losing the signal keeps the lock, and only [clearMs] of continuous
 * near-zero samples release it.
 */
class MovementDetector(
    private val moveMps: Float = 1.5f,
    private val stillMps: Float = 0.8f,
    private val clearMs: Long = 10_000,
    private val maxGapMs: Long = 5_000,
) {
    var moving = false
        private set
    private var stillSince: Long? = null
    private var lastAt: Long? = null

    fun update(speedMps: Float, accuracyMps: Float?, atMs: Long) {
        if (!speedMps.isFinite() || speedMps < 0f) return
        val previous = lastAt
        if (previous != null && atMs <= previous) return
        if (previous != null && atMs - previous > maxGapMs) stillSince = null
        lastAt = atMs
        if (speedMps >= moveMps && (accuracyMps == null || accuracyMps < speedMps)) {
            moving = true
            stillSince = null
        } else if (speedMps <= stillMps) {
            val since = stillSince ?: atMs.also { stillSince = it }
            if (atMs - since >= clearMs) moving = false
        } else {
            stillSince = null
        }
    }
}
