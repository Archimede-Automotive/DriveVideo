package com.archimede.drivevideo

import android.content.Context
import com.archimede.drivevideo.core.LockMode
import org.json.JSONArray

/** Local, app-private preferences. Never backed up or transmitted. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("drivevideo", Context.MODE_PRIVATE)

    var lockMode: LockMode
        get() = LockMode.entries.firstOrNull { it.name == prefs.getString("lockMode", null) } ?: LockMode.SENSOR_ONLY
        set(value) = prefs.edit().putString("lockMode", value.name).apply()

    /** Id of the display the user declared as reserved to passengers, or -1. */
    var passengerDisplayId: Int
        get() = prefs.getInt("passengerDisplay", -1)
        set(value) = prefs.edit().putInt("passengerDisplay", value).apply()

    var gpsEnabled: Boolean
        get() = prefs.getBoolean("gps", false)
        set(value) = prefs.edit().putBoolean("gps", value).apply()

    var folders: Set<String>
        get() = prefs.getStringSet("folders", emptySet()).orEmpty().toSet()
        set(value) = prefs.edit().putStringSet("folders", value).apply()

    var favorites: Set<String>
        get() = prefs.getStringSet("favorites", emptySet()).orEmpty().toSet()
        set(value) = prefs.edit().putStringSet("favorites", value).apply()

    var history: List<String>
        get() = readList("history")
        set(value) = writeList("history", value)

    var playlist: List<String>
        get() = readList("playlist")
        set(value) = writeList("playlist", value)

    fun position(uri: String): Long = prefs.getLong("pos:$uri", 0L)

    fun savePosition(uri: String, positionMs: Long) = prefs.edit().putLong("pos:$uri", positionMs).apply()

    private fun readList(key: String): List<String> = runCatching {
        val json = JSONArray(prefs.getString(key, "[]"))
        List(json.length()) { json.getString(it) }
    }.getOrDefault(emptyList())

    private fun writeList(key: String, value: List<String>) =
        prefs.edit().putString(key, JSONArray(value).toString()).apply()
}
