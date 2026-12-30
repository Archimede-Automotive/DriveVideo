package com.archimede.drivevideo

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.archimede.drivevideo.core.Library
import com.archimede.drivevideo.core.VideoEntry
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class ScanResult(val videos: List<VideoEntry>, val unavailableFolders: Int)

/** Walks only the folders the user granted through the system picker. */
class MediaScanner(private val resolver: ContentResolver) {
    private data class Child(val id: String, val name: String, val mime: String, val size: Long, val modified: Long)

    suspend fun scan(trees: Set<String>): ScanResult = withContext(Dispatchers.IO) {
        val videos = LinkedHashMap<String, VideoEntry>()
        var unavailable = 0
        for (tree in trees) {
            val uri = Uri.parse(tree)
            try {
                walk(uri, DocumentsContract.getTreeDocumentId(uri), "", 0, videos)
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                // Removed drive or revoked grant: providers throw a variety of exceptions.
                unavailable++
            }
        }
        ScanResult(videos.values.toList(), unavailable)
    }

    private suspend fun walk(tree: Uri, parentId: String, path: String, depth: Int, out: MutableMap<String, VideoEntry>) {
        coroutineContext.ensureActive()
        if (depth > MAX_DEPTH || out.size >= MAX_FILES) return
        val children = children(tree, parentId)
        val files = children.filter { it.mime != Document.MIME_TYPE_DIR }
        for (file in files) {
            if (out.size >= MAX_FILES) return
            if (!Library.isVideo(file.name, file.mime)) continue
            val uri = DocumentsContract.buildDocumentUriUsingTree(tree, file.id).toString()
            val subtitles = files.filter { Library.isSubtitleFor(it.name, file.name) }
                .map { DocumentsContract.buildDocumentUriUsingTree(tree, it.id).toString() + "#" + Library.extension(it.name) }
            out[uri] = VideoEntry(uri, file.name, path, file.size, file.modified, subtitles)
        }
        for (dir in children.filter { it.mime == Document.MIME_TYPE_DIR && !it.name.startsWith(".") }) {
            walk(tree, dir.id, if (path.isEmpty()) dir.name else "$path/${dir.name}", depth + 1, out)
        }
    }

    private fun children(tree: Uri, parentId: String): List<Child> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val columns = arrayOf(
            Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED,
        )
        val cursor = checkNotNull(resolver.query(uri, columns, null, null, null)) { "Folder unavailable" }
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    val id = it.getString(0) ?: continue
                    add(Child(id, it.getString(1) ?: continue, it.getString(2) ?: "", it.getLong(3), it.getLong(4)))
                }
            }
        }
    }

    private companion object {
        const val MAX_DEPTH = 8
        const val MAX_FILES = 5000
    }
}
