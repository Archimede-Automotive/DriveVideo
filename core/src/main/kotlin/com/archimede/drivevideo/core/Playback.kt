package com.archimede.drivevideo.core

object ResumePolicy {
    private const val MIN_POSITION_MS = 10_000L
    private const val END_MARGIN_MS = 15_000L

    /** Position worth offering to the user, or null. Never applied without their choice. */
    fun offer(savedMs: Long, durationMs: Long): Long? = when {
        savedMs < MIN_POSITION_MS -> null
        durationMs > 0 && savedMs > durationMs - END_MARGIN_MS -> null
        else -> savedMs
    }
}

object History {
    fun add(history: List<String>, uri: String, limit: Int = 50) =
        (listOf(uri) + history.filter { it != uri }).take(limit)
}

val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
fun nextSpeed(current: Float) = PLAYBACK_SPEEDS.firstOrNull { it > current + 0.001f } ?: PLAYBACK_SPEEDS.first()

fun formatTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0)) / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    fun two(v: Long) = v.toString().padStart(2, '0')
    return if (h > 0) "$h:${two(m)}:${two(s)}" else "${two(m)}:${two(s)}"
}
