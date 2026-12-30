package com.archimede.drivevideo

import com.archimede.drivevideo.core.MotionSample

/** Read-only source of vehicle speed. Implementations must return only real observations. */
fun interface MotionSource {
    fun latest(): MotionSample?
}

/**
 * Production source for 0.1.0: DriveCAN exposes no authenticated speed contract yet,
 * so there is no data and video stays locked. Do not replace with GPS or simulated values.
 */
object UnavailableMotionSource : MotionSource {
    override fun latest(): MotionSample? = null
}
