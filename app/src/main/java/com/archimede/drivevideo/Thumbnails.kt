package com.archimede.drivevideo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import com.archimede.drivevideo.core.VideoEntry
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** Thumbnails are generated on the device and kept in the app cache. */
object Thumbnails {
    private val memory = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val decoding = Semaphore(2)

    suspend fun load(context: Context, video: VideoEntry): Bitmap? = withContext(Dispatchers.IO) {
        val key = MessageDigest.getInstance("SHA-256")
            .digest("${video.uri}|${video.modifiedMs}|${video.sizeBytes}".toByteArray())
            .joinToString("") { "%02x".format(it) }
        memory.get(key) ?: decoding.withPermit {
            val file = File(context.cacheDir, "$key.jpg")
            val bitmap = BitmapFactory.decodeFile(file.path) ?: extract(context, Uri.parse(video.uri))?.also { frame ->
                runCatching { file.outputStream().use { frame.compress(Bitmap.CompressFormat.JPEG, 80, it) } }
            }
            bitmap?.also { memory.put(key, it) }
        }
    }

    private fun extract(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.getScaledFrameAtTime(5_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 180)
        } catch (e: Exception) {
            null
        } finally {
            retriever.release()
        }
    }
}
