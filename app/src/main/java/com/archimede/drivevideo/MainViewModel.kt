@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.archimede.drivevideo

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.SystemClock
import android.view.Display
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import com.archimede.drivevideo.core.DriverVideo
import com.archimede.drivevideo.core.GateState
import com.archimede.drivevideo.core.LockMode
import com.archimede.drivevideo.core.VideoPolicy
import com.archimede.drivevideo.core.History
import com.archimede.drivevideo.core.LibraryFilter
import com.archimede.drivevideo.core.LockReason
import com.archimede.drivevideo.core.ResumePolicy
import com.archimede.drivevideo.core.SafetyGate
import com.archimede.drivevideo.core.SortOrder
import com.archimede.drivevideo.core.VideoEntry
import com.archimede.drivevideo.core.nextSpeed
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PlayerError { CODEC, SOURCE }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val scanner = MediaScanner(app.contentResolver)
    private val motion: MotionSource = UnavailableMotionSource
    private val gate = SafetyGate()
    private val policy = VideoPolicy()

    private val gps = GpsMonitor(app)
    var gpsEnabled by mutableStateOf(store.gpsEnabled); private set
    var gpsStatus by mutableStateOf(GpsStatus.OFF); private set
    var gpsMoving by mutableStateOf(false); private set
    var lockMode by mutableStateOf(store.lockMode); private set
    var passengerDisplayId by mutableStateOf(store.passengerDisplayId); private set
    var driverVideo by mutableStateOf(DriverVideo.LOCKED); private set
    var displays by mutableStateOf(emptyList<Display>()); private set

    var videos by mutableStateOf(emptyList<VideoEntry>()); private set
    var scanning by mutableStateOf(false); private set
    var unavailableFolders by mutableStateOf(0); private set
    var favorites by mutableStateOf(store.favorites); private set
    var history by mutableStateOf(store.history); private set
    var playlist by mutableStateOf(store.playlist); private set
    var query by mutableStateOf("")
    var filter by mutableStateOf(LibraryFilter.ALL)
    var sort by mutableStateOf(SortOrder.NAME)

    var current by mutableStateOf<VideoEntry?>(null); private set
    var gateState by mutableStateOf<GateState>(GateState.Locked(LockReason.NO_DATA)); private set
    var playing by mutableStateOf(false); private set
    var positionMs by mutableLongStateOf(0L); private set
    var durationMs by mutableLongStateOf(0L); private set
    var speed by mutableFloatStateOf(1f); private set
    var tracks by mutableStateOf(Tracks.EMPTY); private set
    var error by mutableStateOf<PlayerError?>(null); private set
    var resumeOfferMs by mutableStateOf<Long?>(null); private set

    private var queue = emptyList<VideoEntry>()
    private var scanJob: Job? = null
    private var monitorJob: Job? = null

    val player: ExoPlayer = ExoPlayer.Builder(app).build().apply {
        // Media3 handles audio focus: it ducks for navigation prompts and pauses for calls.
        setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
            true,
        )
        setHandleAudioBecomingNoisy(true)
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playing = isPlaying
            if (!isPlaying) savePosition()
        }

        override fun onPlaybackSuppressionReasonChanged(reason: Int) {
            // After a call the user restarts playback: nothing resumes by itself.
            if (reason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) player.pause()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val video = queue.getOrNull(player.currentMediaItemIndex) ?: return
            if (video.uri == current?.uri) return
            current = video
            resumeOfferMs = null
            policy.revokeConfirmation()
            updateVideoAccess()
            remember(video)
        }

        override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) {
            if (old.mediaItemIndex != new.mediaItemIndex) {
                val left = queue.getOrNull(old.mediaItemIndex) ?: return
                val finished = reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION
                store.savePosition(left.uri, if (finished) 0L else old.positionMs)
            }
        }

        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED) current?.let { store.savePosition(it.uri, 0L) }
        }

        override fun onTracksChanged(newTracks: Tracks) {
            tracks = newTracks
            if (newTracks.containsType(C.TRACK_TYPE_VIDEO) && !newTracks.isTypeSupported(C.TRACK_TYPE_VIDEO)) {
                player.pause()
                error = PlayerError.CODEC
            }
        }

        override fun onPlayerError(e: PlaybackException) {
            // Codes 2000-2999 are I/O errors.
            error = if (e.errorCode in 2000..2999) PlayerError.SOURCE else PlayerError.CODEC
        }
    }

    private val storageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_MEDIA_MOUNTED) closePlayer(save = true)
            rescan()
        }
    }

    init {
        player.addListener(listener)
        val storageEvents = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addDataScheme("file")
        }
        ContextCompat.registerReceiver(app, storageReceiver, storageEvents, ContextCompat.RECEIVER_NOT_EXPORTED)
        rescan()
    }

    fun onStart() {
        if (gpsEnabled) gps.start()
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            while (true) {
                updateVideoAccess()
                displays = passengerDisplays(getApplication())
                positionMs = player.currentPosition
                durationMs = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
                delay(250)
            }
        }
    }

    fun onStop() {
        monitorJob?.cancel()
        gps.stop()
        player.pause()
        savePosition()
        // Never keep an old "stopped" verdict while we are not watching.
        gateState = GateState.Locked(LockReason.NO_DATA)
        policy.revokeConfirmation()
        driverVideo = DriverVideo.LOCKED
    }

    private fun updateVideoAccess() {
        gateState = gate.evaluate(motion.latest(), SystemClock.elapsedRealtime())
        gpsMoving = gpsEnabled && gps.moving
        gpsStatus = gps.status(gpsEnabled)
        driverVideo = policy.evaluate(gateState, lockMode, gpsMoving)
    }

    fun chooseGps(enabled: Boolean) {
        gpsEnabled = enabled && gps.hasPermission()
        store.gpsEnabled = gpsEnabled
        if (gpsEnabled) gps.start() else gps.stop()
        policy.revokeConfirmation()
        updateVideoAccess()
    }

    fun confirmParked() {
        policy.confirmParked()
        updateVideoAccess()
    }

    fun chooseLockMode(mode: LockMode) {
        lockMode = mode
        store.lockMode = mode
        policy.revokeConfirmation()
        updateVideoAccess()
    }

    fun choosePassengerDisplay(id: Int) {
        passengerDisplayId = id
        store.passengerDisplayId = id
    }

    fun addFolder(uri: Uri) {
        val resolver = getApplication<Application>().contentResolver
        runCatching { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            .onSuccess {
                store.folders = store.folders + uri.toString()
                rescan()
            }
    }

    fun forgetFolders() {
        val resolver = getApplication<Application>().contentResolver
        store.folders.forEach {
            runCatching { resolver.releasePersistableUriPermission(Uri.parse(it), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        store.folders = emptySet()
        rescan()
    }

    fun rescan() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            scanning = true
            val result = scanner.scan(store.folders)
            videos = result.videos
            unavailableFolders = result.unavailableFolders
            scanning = false
        }
    }

    fun toggleFavorite(uri: String) {
        favorites = if (uri in favorites) favorites - uri else favorites + uri
        store.favorites = favorites
    }

    fun togglePlaylist(uri: String) {
        playlist = if (uri in playlist) playlist - uri else playlist + uri
        store.playlist = playlist
    }

    fun open(video: VideoEntry, list: List<VideoEntry>, startWhenReady: Boolean) {
        savePosition()
        policy.revokeConfirmation()
        updateVideoAccess()
        queue = if (video in list) list else listOf(video)
        current = video
        error = null
        remember(video)
        val saved = ResumePolicy.offer(store.position(video.uri), 0)
        resumeOfferMs = saved
        player.setMediaItems(queue.map(::mediaItem), queue.indexOf(video), 0L)
        player.playWhenReady = false
        player.prepare()
        // A saved position waits for the user's choice.
        if (startWhenReady && saved == null) play()
    }

    /** Video opened by another app (future DriveFiles): loaded paused, never auto-played. */
    fun openExternal(uri: Uri) {
        if (uri.scheme != "content") return
        val name = runCatching {
            getApplication<Application>().contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment.orEmpty()
        val video = VideoEntry(uri.toString(), name, "", 0, 0)
        open(video, listOf(video), startWhenReady = false)
    }

    fun chooseResume(resume: Boolean) {
        val target = resumeOfferMs
        resumeOfferMs = null
        player.seekTo(if (resume && target != null) target else 0L)
        play()
    }

    fun play() {
        if (resumeOfferMs != null || error != null) return
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
        player.play()
    }

    fun togglePlay() = if (player.playWhenReady) player.pause() else play()
    fun previous() = player.seekToPreviousMediaItem()
    fun next() = player.seekToNextMediaItem()

    fun seekTo(ms: Long) {
        player.seekTo(ms)
        positionMs = ms
    }

    fun cycleSpeed() {
        speed = nextSpeed(speed)
        player.setPlaybackSpeed(speed)
    }

    fun selectTrack(group: Tracks.Group, index: Int) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(group.type, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index))
            .build()
    }

    fun disableSubtitles() {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
    }

    fun closePlayer(save: Boolean = true) {
        if (save) savePosition()
        current = null
        policy.revokeConfirmation()
        updateVideoAccess()
        resumeOfferMs = null
        error = null
        queue = emptyList()
        player.stop()
        player.clearMediaItems()
    }

    private fun remember(video: VideoEntry) {
        history = History.add(history, video.uri)
        store.history = history
    }

    private fun savePosition() {
        val video = current ?: return
        // Do not overwrite a saved position before the user has chosen what to do with it.
        if (resumeOfferMs != null || error != null || player.playbackState == Player.STATE_ENDED) return
        if (queue.getOrNull(player.currentMediaItemIndex)?.uri == video.uri) {
            store.savePosition(video.uri, player.currentPosition)
        }
    }

    private fun mediaItem(video: VideoEntry): MediaItem {
        val subtitles = video.subtitleUris.map { entry ->
            val mime = when (entry.substringAfterLast('#')) {
                "vtt" -> MimeTypes.TEXT_VTT
                "ass", "ssa" -> MimeTypes.TEXT_SSA
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(entry.substringBeforeLast('#')))
                .setMimeType(mime).build()
        }
        return MediaItem.Builder().setUri(video.uri).setMediaId(video.uri).setSubtitleConfigurations(subtitles).build()
    }

    override fun onCleared() {
        gps.stop()
        getApplication<Application>().unregisterReceiver(storageReceiver)
        player.release()
    }
}
