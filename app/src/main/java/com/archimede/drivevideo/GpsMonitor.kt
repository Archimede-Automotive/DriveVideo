package com.archimede.drivevideo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.archimede.drivevideo.core.MovementDetector

enum class GpsStatus { OFF, NO_PERMISSION, UNAVAILABLE, SEARCHING, ACTIVE }

/** Satellite speed only, foreground only. Positions are neither stored nor logged. */
class GpsMonitor(private val context: Context) : LocationListener {
    private val manager = context.getSystemService(LocationManager::class.java)
    private val detector = MovementDetector()
    private var listening = false
    private var lastFixMs: Long? = null

    val moving get() = detector.moving

    fun hasPermission() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

    /** Safe to call repeatedly. */
    fun start() {
        if (listening || !hasPermission()) return
        listening = try {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
            true
        } catch (e: SecurityException) {
            false
        } catch (e: IllegalArgumentException) {
            false // No GPS provider on this device.
        }
    }

    fun stop() {
        if (listening) manager.removeUpdates(this)
        listening = false
        lastFixMs = null
    }

    fun status(enabled: Boolean): GpsStatus {
        val fix = lastFixMs
        return when {
            !enabled -> GpsStatus.OFF
            !hasPermission() -> GpsStatus.NO_PERMISSION
            !listening || !manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> GpsStatus.UNAVAILABLE
            fix == null || SystemClock.elapsedRealtime() - fix > 5_000 -> GpsStatus.SEARCHING
            else -> GpsStatus.ACTIVE
        }
    }

    override fun onLocationChanged(location: Location) {
        if (!location.hasSpeed()) return
        val atMs = location.elapsedRealtimeNanos / 1_000_000
        lastFixMs = atMs
        val accuracy = if (location.hasSpeedAccuracy()) location.speedAccuracyMetersPerSecond else null
        detector.update(location.speed, accuracy, atMs)
    }

    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) = Unit

    @Deprecated("Required on Android 10")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
}
