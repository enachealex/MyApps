package com.family.kidview

import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONException

internal data class GamePass(
    val reason: String = "",
    val together: Boolean = false,
    val remaining: Int = -1,
    val started: Long = 0,
    val expires: Long = Long.MAX_VALUE,
) {
    fun left(now: Long) = if (remaining < 0) -1 else
        (remaining - ((now - started).coerceAtLeast(0) / 1000).toInt()).coerceAtLeast(0)

    fun block(now: Long): String = when {
        reason.isNotEmpty() -> reason
        left(now) == 0 -> "limit"
        now >= expires -> "network"
        else -> ""
    }
}

/** Only a foreground Play tab requests time. A late reply cannot extend the grant. */
@Composable
internal fun GameTime(api: Api, active: Boolean, onVideos: () -> Unit,
                      content: @Composable (Boolean, Int) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var pass by remember(api) { mutableStateOf<GamePass?>(null) }
    var clock by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(active) {
        while (active) {
            clock = SystemClock.elapsedRealtime()
            delay(250)
        }
    }
    LaunchedEffect(api, active) {
        while (active && api.token == prefs.token) {
            val start = SystemClock.elapsedRealtime()
            val result = try {
                withTimeoutOrNull(2500) { api.gameTime() }?.let { data ->
                    if (api.token != prefs.token) return@LaunchedEffect
                    val grant = data.getInt("seconds").coerceIn(0, 6)
                    prefs.saveGamePolicy(data.getBoolean("offline_ok"), data.getLong("policy_us"))
                    GamePass(data.getString("reason"), data.getBoolean("together"),
                        data.getInt("remaining"), start, start + grant * 1000L)
                }
            } catch (e: ApiException) {
                when {
                    e.code == 404 && !prefs.gameManaged -> GamePass(together = true) // Older home server
                    e.code == 401 || e.code == 403 -> GamePass("paused")
                    else -> null
                }
            } catch (_: JSONException) { GamePass("network") }
            if (api.token != prefs.token) break
            val now = SystemClock.elapsedRealtime()
            clock = now
            val previous = pass
            pass = when {
                result != null -> result
                previous?.reason?.isNotEmpty() == true && previous.reason != "network" -> previous
                prefs.gameOffline && Watching.offlineTimeLeft(context) -> GamePass()
                previous != null && now < previous.expires && previous.expires != Long.MAX_VALUE -> previous
                else -> GamePass("network")
            }
            delay(2000)
        }
    }
    val p = pass
    if (p == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val back = "Back to videos" to onVideos
    when (p.block(clock)) {
        "" -> content(p.together, p.left(clock))
        "limit" -> BigMessage("🌙", "All done for today", "Your game is saved. You'll have more time tomorrow.", back)
        "hours", "schedule" -> BigMessage("🕓", "Outside play hours", "Come back at play time. Your adventure is saved.", back)
        "network" -> BigMessage("📡", "Connect to play", "Connect to your home server to check game time.", back)
        else -> BigMessage("⏸", "Game paused", "A grown-up paused the game. Your adventure is saved.", back)
    }
}
