package com.archimede.drivevideo.core

data class VideoEntry(
    val uri: String,
    val name: String,
    val folder: String,
    val sizeBytes: Long,
    val modifiedMs: Long,
    val subtitleUris: List<String> = emptyList(),
)

enum class SortOrder { NAME, DATE, SIZE }
enum class LibraryFilter { ALL, FAVORITES, HISTORY, PLAYLIST }

object Library {
    private val videoExtensions = setOf("mp4", "m4v", "mkv", "webm", "3gp", "ts", "mov", "avi", "mpg", "mpeg", "flv")
    private val subtitleExtensions = setOf("srt", "vtt", "ass", "ssa")

    fun extension(name: String) = name.substringAfterLast('.', "").lowercase()

    /** An extension only makes a file a candidate: decoding support depends on the device. */
    fun isVideo(name: String, mimeType: String?) =
        mimeType?.startsWith("video/") == true || extension(name) in videoExtensions

    /** Matches "film.srt" and "film.it.srt" to "film.mkv". */
    fun isSubtitleFor(subtitle: String, video: String): Boolean {
        if (extension(subtitle) !in subtitleExtensions) return false
        val base = video.substringBeforeLast('.').lowercase()
        val sub = subtitle.substringBeforeLast('.').lowercase()
        return sub == base || (sub.startsWith("$base.") && sub.length - base.length <= 4)
    }

    fun select(
        all: List<VideoEntry>,
        query: String,
        filter: LibraryFilter,
        sort: SortOrder,
        favorites: Set<String>,
        history: List<String>,
        playlist: List<String>,
    ): List<VideoEntry> {
        val byUri = all.associateBy { it.uri }
        val base = when (filter) {
            LibraryFilter.ALL -> sorted(all, sort)
            LibraryFilter.FAVORITES -> sorted(all.filter { it.uri in favorites }, sort)
            LibraryFilter.HISTORY -> history.mapNotNull(byUri::get)
            LibraryFilter.PLAYLIST -> playlist.mapNotNull(byUri::get)
        }
        val needle = query.trim()
        return if (needle.isEmpty()) base else base.filter { it.name.contains(needle, ignoreCase = true) }
    }

    private fun sorted(list: List<VideoEntry>, sort: SortOrder) = when (sort) {
        SortOrder.NAME -> list.sortedBy { it.name.lowercase() }
        SortOrder.DATE -> list.sortedByDescending { it.modifiedMs }
        SortOrder.SIZE -> list.sortedByDescending { it.sizeBytes }
    }
}
