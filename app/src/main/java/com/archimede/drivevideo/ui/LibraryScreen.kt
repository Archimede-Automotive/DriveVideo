package com.archimede.drivevideo.ui

import android.graphics.Bitmap
import android.media.MediaCodecList
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.archimede.drivevideo.MainViewModel
import com.archimede.drivevideo.R
import com.archimede.drivevideo.Thumbnails
import com.archimede.drivevideo.core.Library
import com.archimede.drivevideo.core.LibraryFilter
import com.archimede.drivevideo.core.SortOrder
import com.archimede.drivevideo.core.VideoEntry

private val touch = Modifier.heightIn(min = 56.dp)

@Composable
fun LibraryScreen(model: MainViewModel, onAddFolder: () -> Unit) {
    val visible = remember(model.videos, model.query, model.filter, model.sort, model.favorites, model.history, model.playlist) {
        Library.select(model.videos, model.query, model.filter, model.sort, model.favorites, model.history, model.playlist)
    }
    var options by remember { mutableStateOf<VideoEntry?>(null) }
    var codecs by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onAddFolder, touch) { Text(stringResource(R.string.add_folder)) }
            OutlinedButton({ model.forgetFolders() }, touch) { Text(stringResource(R.string.remove_folders)) }
            OutlinedButton({ settings = true }, touch) { Text(stringResource(R.string.settings)) }
            OutlinedButton({ codecs = true }, touch) { Text(stringResource(R.string.codecs)) }
        }
        OutlinedTextField(model.query, { model.query = it }, Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text(stringResource(R.string.search)) }, singleLine = true)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LibraryFilter.entries.forEach { filter ->
                val label = when (filter) {
                    LibraryFilter.ALL -> R.string.all
                    LibraryFilter.FAVORITES -> R.string.favorites
                    LibraryFilter.HISTORY -> R.string.history
                    LibraryFilter.PLAYLIST -> R.string.playlist
                }
                FilterChip(model.filter == filter, { model.filter = filter }, { Text(stringResource(label)) }, touch)
            }
            val sortLabel = when (model.sort) {
                SortOrder.NAME -> R.string.sort_name
                SortOrder.DATE -> R.string.sort_date
                SortOrder.SIZE -> R.string.sort_size
            }
            OutlinedButton({ model.sort = SortOrder.entries[(model.sort.ordinal + 1) % SortOrder.entries.size] }, touch) {
                Text(stringResource(sortLabel))
            }
        }
        if (model.unavailableFolders > 0) Text(stringResource(R.string.unavailable), color = MaterialTheme.colorScheme.primary)
        if (model.scanning) Text(stringResource(R.string.scanning))
        else if (visible.isEmpty()) Text(stringResource(R.string.empty), Modifier.padding(vertical = 24.dp))
        LazyVerticalGrid(GridCells.Adaptive(220.dp), Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(visible, key = { it.uri }) { video ->
                VideoCard(video, video.uri in model.favorites,
                    onOpen = { model.open(video, visible, startWhenReady = true) }, onOptions = { options = video })
            }
        }
    }
    options?.let { video ->
        AlertDialog(
            onDismissRequest = { options = null },
            title = { Text(video.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ model.toggleFavorite(video.uri); options = null }, touch.fillMaxWidth()) {
                        Text(stringResource(if (video.uri in model.favorites) R.string.favorite_remove else R.string.favorite_add))
                    }
                    Button({ model.togglePlaylist(video.uri); options = null }, touch.fillMaxWidth()) {
                        Text(stringResource(if (video.uri in model.playlist) R.string.playlist_remove else R.string.playlist_add))
                    }
                }
            },
            confirmButton = { TextButton({ options = null }) { Text(stringResource(R.string.close)) } },
        )
    }
    if (codecs) CodecDialog { codecs = false }
    if (settings) SettingsDialog(model) { settings = false }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoCard(video: VideoEntry, favorite: Boolean, onOpen: () -> Unit, onOptions: () -> Unit) {
    val context = LocalContext.current
    var thumbnail by remember(video.uri, video.modifiedMs) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(video.uri, video.modifiedMs) { thumbnail = Thumbnails.load(context, video) }
    Card(Modifier.combinedClickable(onClick = onOpen, onLongClick = onOptions)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentAlignment = Alignment.Center) {
            thumbnail?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                ?: Image(painterResource(R.drawable.ic_launcher_foreground), null)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(8.dp)) {
                Text((if (favorite) "★ " else "") + video.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (video.folder.isNotEmpty()) Text(video.folder, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            TextButton(onOptions, touch) { Text("⋮", style = MaterialTheme.typography.headlineSmall) }
        }
    }
}

@Composable
private fun CodecDialog(onClose: () -> Unit) {
    val hardware = stringResource(R.string.hardware)
    val software = stringResource(R.string.software)
    val lines = remember {
        MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { !it.isEncoder }.flatMap { info ->
            info.supportedTypes.filter { it.startsWith("video/") }
                .map { "${it.removePrefix("video/")} · ${if (info.isHardwareAccelerated) hardware else software} · ${info.name}" }
        }.sorted()
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.codecs)) },
        text = {
            LazyColumn {
                item { Text(stringResource(R.string.codecs_note), Modifier.padding(bottom = 8.dp)) }
                items(lines) { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = { TextButton(onClose) { Text(stringResource(R.string.close)) } },
    )
}
