package com.archimede.drivevideo.core

enum class LockMode {
    /** Driver display shows video only with a verified stopped-vehicle signal. */
    SENSOR_ONLY,

    /** Without any speed source, the user may declare the car parked, one video at a time. */
    MANUAL_PARKED,
}

enum class DriverVideo { VISIBLE, NEEDS_CONFIRMATION, LOCKED }

/**
 * Decides what the driver-visible display may show. Audio is never affected.
 * A speed source, once it has delivered data, always outranks the user's declaration.
 */
class VideoPolicy {
    private var sourceSeen = false
    var parkedConfirmed = false
        private set

    fun confirmParked() { parkedConfirmed = true }

    /** Call for every new video and whenever the app leaves the foreground. */
    fun revokeConfirmation() { parkedConfirmed = false }

    fun evaluate(gate: GateState, mode: LockMode, gpsMoving: Boolean = false): DriverVideo {
        if (gpsMoving) {
            parkedConfirmed = false
            return DriverVideo.LOCKED
        }
        val noData = gate == GateState.Locked(LockReason.NO_DATA)
        if (!noData) sourceSeen = true
        if (gate == GateState.Unlocked) return DriverVideo.VISIBLE
        if (mode != LockMode.MANUAL_PARKED || sourceSeen) {
            parkedConfirmed = false
            return DriverVideo.LOCKED
        }
        return if (parkedConfirmed) DriverVideo.VISIBLE else DriverVideo.NEEDS_CONFIRMATION
    }
}
