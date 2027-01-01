package com.family.kidview.parent

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.util.Calendar

@Composable
internal fun FamilyGames(vm: ParentViewModel) {
    val state = vm.state ?: return
    val paused = state.optBoolean("games_paused")
    Section("Games", "Control Lantern Bay separately. Watching schedules still apply.") {
        if (!state.has("games_paused")) {
            Text("Update the home server and kids’ apps to 1.8.1 or later for game limits.")
            return@Section
        }
        Button(onClick = { vm.pauseGames(!paused) }, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = if (paused) Purple else Bad)) {
            Text(if (paused) "Lift family pause" else "Pause games for everyone")
        }
        Text("Connected games stop within seconds. Offline changes take effect on reconnect. Choose a device to manage play time.",
            fontSize = 13.sp, color = Muted)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            vm.devices.forEach { device ->
                OutlinedButton(onClick = {
                    vm.kidTab = "game"
                    vm.selectKid(device.str("id"))
                    vm.tab = Tab.Kids
                }) { Text(device.str("name")) }
            }
        }
    }
}

private fun playDuration(seconds: Int) = "${seconds / 60}m ${seconds % 60}s"

@Composable
internal fun GameControls(vm: ParentViewModel, g: JSONObject?) {
    if (g == null) {
        Text("Update your home server to use game controls.")
        return
    }
    val limit = g.getInt("minutes")
    val paused = g.getBoolean("paused")
    val start = g.getInt("start")
    val end = g.getInt("end")
    val restricted = start != 0 || end != 1440 || limit > 0
    val status = when (g.str("reason")) {
        "paused" -> if (g.optBoolean("family")) "Family pause" else "Paused"
        "schedule" -> "Watching off"
        "limit" -> "Time’s up"
        "hours" -> "Outside hours"
        else -> if (g.optBoolean("playing")) "Playing now" else "Available"
    }
    var editing by remember { mutableStateOf(false) }
    Section("Lantern Bay", vm.kidName, action = {
        Tag(status, if (g.str("reason").isEmpty()) Tone.Ok else Tone.Warn)
    }) {
        val used = g.optInt("used")
        val left = g.optInt("remaining")
        Text(if (left < 0) "${playDuration(used)} online today" else "${playDuration(left)} left today",
            fontWeight = FontWeight.Bold, fontSize = 22.sp)
        if (left >= 0) {
            LinearProgressIndicator(progress = { used.toFloat() / (used + left).coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
            Text("${playDuration(used)} used  ·  $limit min daily  ·  +${g.optInt("bonus")} min today", color = Muted, fontSize = 13.sp)
        }
        Button(onClick = { vm.gameSetting("paused", !paused) }, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = if (paused) Purple else Bad)) {
            Text(if (paused) "Resume games for ${vm.kidName}" else "Pause now")
        }
        if (g.optBoolean("family")) Text("Lift the family pause under Watching to allow games.", color = Bad)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Daily allowance", Modifier.weight(1f), fontWeight = FontWeight.Bold)
            TextButton(onClick = { editing = true }) { Text("Custom") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val presets = listOf(0, 15, 30, 60)
            (presets + limit).distinct().forEach { minutes ->
                FilterChip(selected = minutes == limit, onClick = { vm.gameSetting("minutes", minutes) },
                    label = { Text(if (minutes == 0) "No limit" else "$minutes min") })
            }
        }
        if (limit > 0) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (extra in listOf(5, 15)) FilledTonalButton(onClick = { vm.gameSetting("extra", extra) }) {
                Text("+$extra min today")
            }
        }
        HorizontalDivider()
        Text("Daily play hours", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameHour("From", start, false, Modifier.weight(1f)) { vm.gameSetting("start", it) }
            GameHour("Until", end, true, Modifier.weight(1f)) { vm.gameSetting("end", it) }
        }
        Text("Home server time. Allowance resets at midnight. Watching must also be on.", color = Muted, fontSize = 13.sp)
        GameToggle("Play together", g.optBoolean("together")) { vm.gameSetting("together", it) }
        GameToggle("Allow offline solo play", !restricted && g.optBoolean("offline"), !restricted) {
            vm.gameSetting("offline", it)
        }
        Text(if (restricted) "A daily limit or play hours require a connection. Removing both restores your offline setting."
             else "Offline sessions follow the saved offline deadline. Pauses take effect when the device reconnects.",
             color = Muted, fontSize = 13.sp)
        Text("Kids need KidView 1.8.1 or later. Time includes menus and counts in short intervals, up to six seconds after leaving.",
            color = Muted, fontSize = 12.sp)
    }
    if (editing) {
        var text by remember { mutableStateOf(limit.takeIf { it > 0 }?.toString().orEmpty()) }
        val minutes = text.toIntOrNull() ?: 0
        AlertDialog(onDismissRequest = { editing = false }, title = { Text("Daily game time") },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it.filter(Char::isDigit).take(4) },
                    label = { Text("Minutes, 1–1440") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }, confirmButton = {
                TextButton(enabled = minutes in 1..1440, onClick = {
                    vm.gameSetting("minutes", minutes)
                    editing = false
                }) { Text("Save") }
            }, dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } })
    }
}

@Composable
private fun GameHour(label: String, value: Int, end: Boolean, modifier: Modifier, set: (Int) -> Unit) {
    val context = LocalContext.current
    val hour = (value / 60) % 24
    val minute = value % 60
    val display = clock(Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute) }.timeInMillis)
    OutlinedButton(modifier = modifier, contentPadding = PaddingValues(6.dp), onClick = {
        TimePickerDialog(context, { _, h, m ->
            val minutes = h * 60 + m
            set(if (end && minutes == 0) 1440 else minutes)
        }, hour, minute, DateFormat.is24HourFormat(context)).show()
    }) { Text("$label $display") }
}

@Composable
private fun GameToggle(label: String, value: Boolean, enabled: Boolean = true, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = value, enabled = enabled, onCheckedChange = change)
    }
}
