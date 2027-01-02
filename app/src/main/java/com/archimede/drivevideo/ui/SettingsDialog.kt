package com.archimede.drivevideo.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.archimede.drivevideo.GpsStatus
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.archimede.drivevideo.MainViewModel
import com.archimede.drivevideo.R
import com.archimede.drivevideo.core.LockMode

@Composable
fun SettingsDialog(model: MainViewModel, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.lock_setting), style = MaterialTheme.typography.titleMedium)
                Choice(stringResource(R.string.mode_sensor), model.lockMode == LockMode.SENSOR_ONLY) {
                    model.chooseLockMode(LockMode.SENSOR_ONLY)
                }
                Choice(stringResource(R.string.mode_manual), model.lockMode == LockMode.MANUAL_PARKED) {
                    model.chooseLockMode(LockMode.MANUAL_PARKED)
                }
                Text(stringResource(R.string.legal_note), style = MaterialTheme.typography.bodySmall)
                GpsSetting(model)
                Text(stringResource(R.string.passenger_setting), Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.titleMedium)
                val chosen = model.displays.any { it.displayId == model.passengerDisplayId }
                Choice(stringResource(R.string.passenger_none), !chosen) { model.choosePassengerDisplay(-1) }
                model.displays.forEach { display ->
                    Choice(stringResource(R.string.passenger_use, display.name), display.displayId == model.passengerDisplayId) {
                        model.choosePassengerDisplay(display.displayId)
                    }
                }
                if (model.displays.isEmpty()) Text(stringResource(R.string.passenger_missing))
            }
        },
        confirmButton = { TextButton(onClose) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun GpsSetting(model: MainViewModel) {
    var denied by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        denied = !granted
        model.chooseGps(granted)
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).toggleable(model.gpsEnabled, role = Role.Switch) { on ->
        if (on) request.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        else model.chooseGps(false)
    }, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.gps_setting), Modifier.weight(1f).padding(end = 12.dp))
        Switch(model.gpsEnabled, onCheckedChange = null)
    }
    Text(stringResource(R.string.gps_note), style = MaterialTheme.typography.bodySmall)
    if (denied) Text(stringResource(R.string.gps_no_permission), color = MaterialTheme.colorScheme.primary)
    else if (model.gpsEnabled) Text(gpsStatusText(model.gpsStatus))
}

@Composable
fun gpsStatusText(status: GpsStatus) = stringResource(
    when (status) {
        GpsStatus.OFF -> R.string.gps_off
        GpsStatus.NO_PERMISSION -> R.string.gps_no_permission
        GpsStatus.UNAVAILABLE -> R.string.gps_unavailable
        GpsStatus.SEARCHING -> R.string.gps_searching
        GpsStatus.ACTIVE -> R.string.gps_active
    },
)

@Composable
private fun Choice(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(selected, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected, onClick = null)
        Text(label, Modifier.padding(start = 12.dp))
    }
}
