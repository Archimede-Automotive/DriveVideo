@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.archimede.drivevideo.ui

import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.archimede.drivevideo.MainViewModel
import com.archimede.drivevideo.PassengerPresentation
import com.archimede.drivevideo.PlayerError
import com.archimede.drivevideo.R
import com.archimede.drivevideo.core.DriverVideo
import com.archimede.drivevideo.core.GateState
import com.archimede.drivevideo.core.LockReason
import com.archimede.drivevideo.core.formatTime

private val aspectModes = listOf(
    AspectRatioFrameLayout.RESIZE_MODE_FIT to R.string.aspect_fit,
    AspectRatioFrameLayout.RESIZE_MODE_ZOOM to R.string.aspect_zoom,
    AspectRatioFrameLayout.RESIZE_MODE_FILL to R.string.aspect_fill,
)

@Composable
fun PlayerScreen(model: MainViewModel) {
    BackHandler { model.closePlayer() }
    var aspect by remember { mutableIntStateOf(0) }
    var tracks by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    KeepScreenOn(model.playing && model.driverVideo == DriverVideo.VISIBLE)

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton({ model.closePlayer() }, Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.back)) }
            Text(model.current?.name.orEmpty(), Modifier.padding(start = 12.dp), maxLines = 1,
                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
            val error = model.error
            val passenger = model.displays.firstOrNull { it.displayId == model.passengerDisplayId }
            if (passenger != null && error == null) PassengerOutput(model, passenger)
            // A single surface at a time: the passenger screen takes the picture.
            if (model.driverVideo != DriverVideo.VISIBLE) LockPanel(model, passenger != null)
            else if (passenger != null && error == null) Text(stringResource(R.string.on_passenger),
                Modifier.padding(24.dp), color = Color.White, textAlign = TextAlign.Center)
            else if (error != null) Text(
                stringResource(if (error == PlayerError.CODEC) R.string.error_codec else R.string.error_source),
                Modifier.padding(24.dp), color = Color.White, textAlign = TextAlign.Center)
            // The driver surface exists only while the policy allows it.
            else AndroidView(
                factory = { PlayerView(it).apply { useController = false; player = model.player } },
                modifier = Modifier.fillMaxSize(),
                update = { it.resizeMode = aspectModes[aspect].first },
                onRelease = { it.player = null },
            )
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            val duration = model.durationMs.coerceAtLeast(1)
            Slider(
                value = if (dragging) dragValue else (model.positionMs.toFloat() / duration).coerceIn(0f, 1f),
                onValueChange = { dragging = true; dragValue = it },
                onValueChangeFinished = { model.seekTo((dragValue * duration).toLong()); dragging = false },
                enabled = model.durationMs > 0,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(model.positionMs))
                Text(formatTime(model.durationMs))
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                Control(R.drawable.ic_previous, R.string.previous, 72) { model.previous() }
                Control(if (model.playing) R.drawable.ic_pause else R.drawable.ic_play,
                    if (model.playing) R.string.pause else R.string.play, 96) { model.togglePlay() }
                Control(R.drawable.ic_next, R.string.next, 72) { model.next() }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val size = Modifier.heightIn(min = 56.dp)
                OutlinedButton({ model.cycleSpeed() }, size) { Text("${model.speed}×") }
                OutlinedButton({ aspect = (aspect + 1) % aspectModes.size }, size) {
                    Text(stringResource(aspectModes[aspect].second))
                }
                OutlinedButton({ tracks = true }, size) { Text(stringResource(R.string.tracks)) }
            }
        }
    }
    val offer = model.resumeOfferMs
    if (offer != null) AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.resume_title)) },
        confirmButton = { Button({ model.chooseResume(true) }) { Text(stringResource(R.string.resume_from, formatTime(offer))) } },
        dismissButton = { TextButton({ model.chooseResume(false) }) { Text(stringResource(R.string.restart)) } },
    )
    if (tracks) TrackDialog(model) { tracks = false }
}

@Composable
private fun Control(icon: Int, label: Int, size: Int, enabled: Boolean = true, onClick: () -> Unit) {
    FilledIconButton(onClick, Modifier.size(size.dp), enabled = enabled) {
        Icon(painterResource(icon), stringResource(label), Modifier.size((size / 2).dp))
    }
}

@Composable
private fun LockPanel(model: MainViewModel, onPassenger: Boolean) {
    val reason = (model.gateState as? GateState.Locked)?.reason ?: LockReason.NO_DATA
    val message = if (model.gpsMoving) R.string.lock_moving else when (reason) {
        LockReason.NO_DATA -> R.string.lock_no_data
        LockReason.UNVERIFIED_SOURCE -> R.string.lock_unverified
        LockReason.INVALID_DATA -> R.string.lock_invalid
        LockReason.STALE -> R.string.lock_stale
        LockReason.MOVING -> R.string.lock_moving
        LockReason.SETTLING -> R.string.lock_settling
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp).testTag("lock"),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.lock_title), color = Color.White, style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(message), color = Color.White, textAlign = TextAlign.Center)
        Text(stringResource(if (onPassenger) R.string.on_passenger else R.string.audio_continues),
            color = Color.White, textAlign = TextAlign.Center)
        if (model.gpsEnabled) Text(gpsStatusText(model.gpsStatus), color = Color.White)
        if (model.driverVideo == DriverVideo.NEEDS_CONFIRMATION) {
            Text(stringResource(R.string.parked_warning), color = Color.White, textAlign = TextAlign.Center)
            Button({ model.confirmParked() }, Modifier.heightIn(min = 64.dp).testTag("parked")) {
                Text(stringResource(R.string.parked_confirm))
            }
        }
    }
}

@Composable
private fun PassengerOutput(model: MainViewModel, display: Display) {
    val context = LocalContext.current
    DisposableEffect(display.displayId) {
        val window = PassengerPresentation(context, display, model.player)
        // The display can vanish between listing and showing it.
        val shown = runCatching { window.show() }.isSuccess
        onDispose { if (shown) window.dismiss() }
    }
}

@Composable
private fun TrackDialog(model: MainViewModel, onClose: () -> Unit) {
    val audio = stringResource(R.string.audio_track)
    val subtitle = stringResource(R.string.subtitle_track)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.tracks)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                model.tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO || it.type == C.TRACK_TYPE_TEXT }.forEach { group ->
                    for (index in 0 until group.length) {
                        if (!group.isTrackSupported(index)) continue
                        val format = group.getTrackFormat(index)
                        val kind = if (group.type == C.TRACK_TYPE_AUDIO) audio else subtitle
                        val name = format.label ?: format.language ?: "${index + 1}"
                        val mark = if (group.isTrackSelected(index)) "✓ " else ""
                        TextButton({ model.selectTrack(group, index); onClose() }, Modifier.heightIn(min = 56.dp)) {
                            Text("$mark$kind: $name")
                        }
                    }
                }
                TextButton({ model.disableSubtitles(); onClose() }, Modifier.heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.subtitles_off))
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun KeepScreenOn(on: Boolean) {
    val window = (LocalContext.current as? ComponentActivity)?.window
    DisposableEffect(on) {
        if (on) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}
