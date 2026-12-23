package com.family.kidview

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** One player for the filtered queue. Each transition requires a fresh permission check. */
@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private var playerView: PlayerView? = null
    private val state = mutableStateOf<UiState>(UiState.Loading)
    private val controlsVisible = mutableStateOf(false)
    /** Whether this video is in the Saved tab (the heart, top right). */
    private val saved = mutableStateOf(false)
    /** The "⏩ 20 seconds" bubble while skipping with taps. */
    private val seekBubble = mutableStateOf<SeekBubble?>(null)

    // Taps on the video: one shows/hides the controls; a double tap on the left or right half skips
    // 10 seconds back or forward, and each further tap on that side within a second skips 10 more.
    private var downAt = 0L
    private var downX = 0f
    private var downY = 0f
    private var lastTapAt = 0L
    private var lastTapSide = 0
    private var seekSide = 0
    private var lastSeekAt = 0L
    private var pendingToggle: Job? = null
    private var bubbleJob: Job? = null

    data class SeekBubble(val side: Int, val seconds: Int)

    sealed interface UiState {
        data object Loading : UiState
        data object Playing : UiState
        data class Message(val emoji: String, val title: String, val sub: String,
                           val locked: Boolean = false) : UiState
        data class Ended(val seconds: Int? = null) : UiState
    }

    private lateinit var api: Api
    private lateinit var initial: VideoQueue
    private var queue by mutableStateOf<VideoQueue?>(null)
    private var loadJob: Job? = null
    private var watchJob: Job? = null
    private var recommendationsJob: Job? = null
    private var recommendations by mutableStateOf(emptyList<Video>())
    private var contentRev: String? = null
    private var warmJob: Job? = null
    private var countdownJob: Job? = null
    private var local = false
    private var foreground = false
    private var autoplay = false
    private var autoplayCancelled = false
    private var warmed: String? = null
    private val saving = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the phone's bars, so the video doesn't jump when they appear.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        showSystemBars(false)
        api = Api.from(this) ?: return finish()
        val source = savedInstanceState ?: intent.extras ?: return finish()
        val id = source.getString("id") ?: return finish()
        val ids = source.getStringArrayList("ids") ?: return finish()
        val titles = source.getStringArrayList("titles") ?: return finish()
        initial = VideoQueue.start(ids.mapIndexed { i, vid ->
            Video(vid, titles.getOrNull(i).orEmpty(), "", null)
        }, id) ?: return finish()
        autoplayCancelled = source.getBoolean("cancelled")
        contentRev = source.getString("contentRev")

        // A shorter initial buffer on the home network, with the usual recovery buffer after a stall.
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 30_000, 500, 2_000).build()
        val exo = ExoPlayer.Builder(this).setLoadControl(loadControl).build().also { player = it }
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(s: Int) {
                if (s == Player.STATE_READY && state.value == UiState.Loading) {
                    state.value = UiState.Playing
                    playerView?.hideController()
                    loadRecommendations()
                    monitorPlayback()
                }
                if (s == Player.STATE_ENDED && state.value == UiState.Playing) ended()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) warmNext()
            }

            override fun onPlayerError(error: PlaybackException) {
                if (state.value == UiState.Playing || state.value == UiState.Loading) {
                    showMessage(if (Watching.pausedNow(this@PlayerActivity)) timeIsOver()
                        else UiState.Message("🙈", "This video stopped", "Try again or pick another video."))
                }
            }
        })

        setContent {
            val current = queue ?: initial
            MaterialTheme {
                PlayerScreen(
                    exo = exo,
                    state = state.value,
                    controlsVisible = controlsVisible.value,
                    queue = current,
                    recommendations = recommendations,
                    api = api,
                    seekBubble = seekBubble.value,
                    saved = saved.value,
                    onToggleSaved = { toggleSaved(api, current.current.id) },
                    onPlayerView = { view ->
                        playerView = view
                        view.setOnTouchListener(::onPlayerTouch)
                        view.setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { visibility ->
                            val visible = visibility == View.VISIBLE
                            controlsVisible.value = visible
                            showSystemBars(visible)
                        })
                    },
                    onKeepControls = { keep ->
                        playerView?.apply {
                            controllerShowTimeoutMs = if (keep) 0 else CONTROLS_TIMEOUT_MS
                            showController()
                        }
                    },
                    onPlay = { if (queue === current && state.value !is UiState.Message) select(current.pick(it)) },
                    onPrevious = { select(current.back()) },
                    onNext = { select(current.forward()) },
                    onReplay = { select(current) },
                    onCancelAutoplay = { autoplayCancelled = true; showMessage(UiState.Ended()) },
                    onClose = { finish() },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!::initial.isInitialized) return
        val current = queue ?: initial
        outState.putString("id", current.current.id)
        outState.putStringArrayList("ids", ArrayList(current.items.map { it.id }))
        outState.putStringArrayList("titles", ArrayList(current.items.map { it.title }))
        outState.putBoolean("cancelled", autoplayCancelled)
        outState.putString("contentRev", contentRev)
    }

    private fun select(target: VideoQueue, automatic: Boolean = false) {
        val exo = player ?: return
        if (!foreground || isFinishing) return
        cancelPending()
        recommendationsJob?.cancel()
        recommendations = emptyList()
        exo.stop()
        exo.clearMediaItems()
        playerView?.controllerShowTimeoutMs = CONTROLS_TIMEOUT_MS
        playerView?.hideController()
        controlsVisible.value = false
        queue = target
        state.value = UiState.Loading
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val id = target.current.id
        saved.value = id in Prefs(this).savedIds
        val file = Library.videoFile(this, id)
        local = file.isFile && id in Watching.permitted(this)
        warmed = null
        loadJob = lifecycleScope.launch {
            try {
                if (local) {
                    val video = withContext(Dispatchers.IO) { Library.saved(this@PlayerActivity).firstOrNull { it.id == id } }
                    if (video == null) { showMessage(unavailable()); return@launch }
                    val stop = checkAccess(id, true)
                    if (stop != null) { showMessage(stop); return@launch }
                    if (automatic && !autoplay) { showMessage(UiState.Ended()); return@launch }
                    exo.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                    exo.prepare()
                    exo.playWhenReady = true
                    Library.recordWatched(this@PlayerActivity, video)
                    runCatching { Library.uploadWatched(this@PlayerActivity, api) }
                } else if (intent.getBooleanExtra("offline", false)) {
                    showMessage(unavailable())
                } else {
                    val play = api.play(id, automatic)
                    if (play.raw.has("off_periods")) updatePolicy(play.raw)
                    if (play.allowed && !play.raw.has("policy_us")) {
                        showMessage(UiState.Message("🔒", "Update the home computer", "Ask a grown-up to update the KidView server."))
                        return@launch
                    }
                    autoplay = play.raw.optBoolean("autoplay", false)
                    when {
                        play.paused || Watching.pausedNow(this@PlayerActivity) -> showMessage(timeIsOver())
                        automatic && !autoplay && play.raw.has("autoplay") -> showMessage(UiState.Ended())
                        !play.allowed || play.streams.isEmpty() -> showMessage(unavailable())
                        else -> {
                            saved.value = play.saved
                            start(exo, api, play)
                        }
                    }
                }
            } catch (e: ApiException) {
                showMessage(connectionError(e))
            }
        }
    }

    /** Always ask again at a transition. Only connection loss permits the cached offline policy. */
    private suspend fun checkAccess(id: String, fromDevice: Boolean): UiState.Message? {
        val status = try {
            api.playbackStatus(id, fromDevice)
        } catch (e: ApiException) {
            if (e.code != 0) return connectionError(e)
            null
        }
        if (status != null) updatePolicy(status)
        val prefs = Prefs(this)
        if (fromDevice && id !in Watching.permitted(this)) return unavailable()
        autoplay = prefs.autoplay && prefs.periodsUntil > System.currentTimeMillis() / 1000
        return when {
            status?.optBoolean("paused") == true || Watching.pausedNow(this) -> timeIsOver()
            status?.optBoolean("allowed", true) == false -> unavailable()
            else -> null
        }
    }

    private fun updatePolicy(status: org.json.JSONObject) {
        if (!Watching.save(this, status, api)) return
        val rev = status.optString("content_rev")
        if (rev.isNotEmpty() && !contentRev.isNullOrEmpty() && rev != contentRev) {
            // The original list may now contain blocked titles. Discard it before showing new choices.
            val video = queue?.current ?: return
            queue = VideoQueue.start(listOf(video), video.id)
            warmJob?.cancel()
            recommendationsJob?.cancel()
            recommendations = emptyList()
            if (state.value is UiState.Ended) {
                countdownJob?.cancel()
                state.value = UiState.Ended()
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            if (state.value == UiState.Playing || state.value is UiState.Ended) loadRecommendations()
        }
        contentRev = rev
    }

    private fun loadRecommendations() {
        recommendationsJob?.cancel()
        recommendationsJob = lifecycleScope.launch {
            val offlineOnly = intent.getBooleanExtra("offline", false)
            try {
                if (offlineOnly) {
                    Library.refresh(this@PlayerActivity, api)
                    recommendations = Library.saved(this@PlayerActivity)
                } else {
                    val home = api.home()
                    if (home.paused) { showMessage(timeIsOver()); return@launch }
                    recommendations = home.picks
                    if (home.searchEnabled) recommendations = api.recommended().flatMap { it.second } + home.picks
                }
            } catch (e: ApiException) {
                if (e.code == 401) showMessage(connectionError(e))
                else if (e.code == 0) recommendations = Library.saved(this@PlayerActivity)
            }
        }
    }

    private fun warmNext() {
        val next = queue?.next ?: return
        if (!foreground || !autoplay || autoplayCancelled || warmed == next.id ||
            player?.isPlaying != true || intent.getBooleanExtra("offline", false) ||
            Library.videoFile(this, next.id).isFile) return
        warmed = next.id
        warmJob = lifecycleScope.launch {
            try { api.prepare(next.id) } catch (_: ApiException) { /* Play will retry normally. */ }
        }
    }

    private fun ended() {
        val current = queue ?: return
        pendingToggle?.cancel()
        seekBubble.value = null
        if (Watching.pausedNow(this)) { showMessage(timeIsOver()); return }
        if (!foreground || !autoplay || autoplayCancelled || current.next == null) { showMessage(UiState.Ended()); return }
        countdownJob = lifecycleScope.launch {
            for (remaining in 5 downTo 1) {
                state.value = UiState.Ended(remaining)
                delay(1000)
            }
            if (Watching.pausedNow(this@PlayerActivity)) showMessage(timeIsOver())
            else if (foreground && autoplay && !autoplayCancelled) select(current.forward(), automatic = true)
            else showMessage(UiState.Ended())
        }
        monitorPlayback(immediate = true)
    }

    private fun unavailable() = UiState.Message("🙈", "This one isn't available", "Let's pick a different video.")
    private fun connectionError(e: ApiException): UiState.Message {
        if (e.code == 401) {
            Prefs(this).token = null
            return UiState.Message("🔒", "Please reconnect this device", "Ask a grown-up for help.", locked = true)
        }
        return UiState.Message("📡", "Can't connect", e.message.orEmpty())
    }

    private fun cancelPending() {
        watchJob?.cancel()
        loadJob?.cancel()
        warmJob?.cancel()
        countdownJob?.cancel()
        pendingToggle?.cancel()
        bubbleJob?.cancel()
        seekBubble.value = null
        seekSide = 0
    }

    private fun showMessage(message: UiState) {
        cancelPending()
        if (message is UiState.Message) recommendationsJob?.cancel()
        state.value = message
        player?.stop()
        player?.clearMediaItems()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (message is UiState.Ended && foreground) monitorPlayback(immediate = true)
    }

    override fun onResume() {
        super.onResume()
        foreground = true
        if (!::initial.isInitialized) return
        if (queue == null) select(initial)
        else if (state.value == UiState.Playing || state.value is UiState.Ended) monitorPlayback(immediate = true)
    }

    private fun monitorPlayback(immediate: Boolean = false) {
        watchJob?.cancel()
        watchJob = lifecycleScope.launch {
            if (!immediate) delay(POLICY_CHECK_MS)
            while (true) {
                val current = queue
                if (current == null || (state.value != UiState.Playing && state.value !is UiState.Ended)) break
                val stop = checkAccess(current.current.id, local)
                if (stop != null) { showMessage(stop); break }
                if ((state.value as? UiState.Ended)?.seconds != null && !autoplay) {
                    showMessage(UiState.Ended())
                    break
                }
                warmNext()
                delay(POLICY_CHECK_MS)
            }
        }
    }

    override fun onPause() {
        foreground = false
        watchJob?.cancel()
        player?.pause()
        if (countdownJob?.isActive == true) showMessage(UiState.Ended())
        else if (state.value == UiState.Loading) {
            showMessage(UiState.Message("⏸", "Video paused", "Tap Play to start again."))
        }
        super.onPause()
    }

    /** The heart: adds the video to the Saved tab, or takes it out. */
    private fun toggleSaved(api: Api, id: String) {
        if (!saving.add(id)) return
        val want = !saved.value
        saved.value = want
        playerView?.showController()   // keep the controls up a little longer
        lifecycleScope.launch {
            try {
                api.setSaved(id, want)
                val prefs = Prefs(this@PlayerActivity)
                prefs.savedIds = if (want) prefs.savedIds + id else prefs.savedIds - id
            } catch (e: ApiException) {
                if (queue?.current?.id == id) saved.value = !want
                Toast.makeText(this@PlayerActivity,
                    if (e.code == 0) "Can't reach home right now. Try again on home Wi-Fi." else e.message, Toast.LENGTH_SHORT).show()
            } finally {
                saving.remove(id)
            }
        }
    }

    /** Taps on the video itself (the control buttons and the row of videos handle their own). */
    @SuppressLint("ClickableViewAccessibility")
    private fun onPlayerTouch(v: View, e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downAt = e.eventTime; downX = e.x; downY = e.y }
            MotionEvent.ACTION_UP -> {
                val slop = ViewConfiguration.get(this).scaledTouchSlop * 2
                val isTap = e.eventTime - downAt < ViewConfiguration.getLongPressTimeout() &&
                    abs(e.x - downX) < slop && abs(e.y - downY) < slop
                if (isTap) onTap(side = if (e.x < v.width / 2f) -1 else 1, now = e.eventTime)
            }
        }
        return true
    }

    private fun onTap(side: Int, now: Long) {
        val doubleTapMs = ViewConfiguration.getDoubleTapTimeout()
        if (state.value != UiState.Playing) { toggleControls(); return }
        // Already skipping on this side, and this tap came within a second: skip again.
        if (seekSide == side && now - lastSeekAt <= SEEK_CHAIN_MS) { seekBy(side, now); return }
        // The second tap of a double tap on the same side: start skipping (and don't toggle the controls).
        if (pendingToggle?.isActive == true && side == lastTapSide && now - lastTapAt <= doubleTapMs) {
            pendingToggle?.cancel()
            seekSide = side
            seekBy(side, now)
            return
        }
        // A single tap, unless a second one follows quickly: show or hide the controls.
        seekSide = 0
        lastTapAt = now
        lastTapSide = side
        pendingToggle?.cancel()
        pendingToggle = lifecycleScope.launch { delay(doubleTapMs.toLong()); toggleControls() }
    }

    private fun seekBy(side: Int, now: Long) {
        val exo = player ?: return
        val continuing = now - lastSeekAt <= SEEK_CHAIN_MS && seekBubble.value?.side == side
        lastSeekAt = now
        val end = exo.duration.takeIf { it > 0 }
        var target = exo.currentPosition + side * SEEK_STEP_MS
        if (end != null) target = target.coerceAtMost(end - 500)
        exo.seekTo(target.coerceAtLeast(0))
        seekBubble.value = SeekBubble(side, if (continuing) (seekBubble.value?.seconds ?: 0) + 10 else 10)
        bubbleJob?.cancel()
        bubbleJob = lifecycleScope.launch { delay(SEEK_CHAIN_MS); seekBubble.value = null }
    }

    private fun toggleControls() {
        playerView?.let { if (it.isControllerFullyVisible) it.hideController() else it.showController() }
    }

    private fun showSystemBars(show: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            if (show) show(WindowInsetsCompat.Type.systemBars()) else hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun timeIsOver() =
        UiState.Message("🌙", "Video time is over for now", Watching.backText(Watching.backAt(this)), locked = true)

    private fun start(exo: ExoPlayer, api: Api, play: Play) {
        val http = OkHttpDataSource.Factory(api.connection.client)
            .setDefaultRequestProperties(mapOf("Authorization" to "Bearer ${api.token}"))
        val factory = ProgressiveMediaSource.Factory(http)
        // Higher quality videos come as separate picture and sound streams; play them together.
        val sources = play.streams.map { factory.createMediaSource(MediaItem.fromUri(it)) }
        val source = if (sources.size == 1) sources[0] else MergingMediaSource(true, true, *sources.toTypedArray())
        exo.setMediaSource(source)
        exo.prepare()
        exo.playWhenReady = true
    }

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        playerView = null
        super.onDestroy()
    }

    companion object {
        const val POLICY_CHECK_MS = 5_000L
        const val CONTROLS_TIMEOUT_MS = 3000
        const val SEEK_STEP_MS = 10_000L
        /** How soon the next tap must come to keep skipping. */
        const val SEEK_CHAIN_MS = 1000L
    }
}

// Sizes of the row of other videos.
private val THUMB_W = 168.dp
private val THUMB_H = THUMB_W * 9 / 16
private val HANDLE_H = 22.dp
private val TITLE_H = 40.dp
/** Closed: the handle plus the top quarter of the thumbnails. */
private val ROW_PEEK = HANDLE_H + THUMB_H / 4
/** Open: whole thumbnails and their names. */
private val ROW_OPEN = HANDLE_H + THUMB_H + 6.dp + TITLE_H + 12.dp

@OptIn(UnstableApi::class)
@Composable
private fun PlayerScreen(
    exo: ExoPlayer,
    state: PlayerActivity.UiState,
    controlsVisible: Boolean,
    queue: VideoQueue,
    recommendations: List<Video>,
    api: Api,
    seekBubble: PlayerActivity.SeekBubble?,
    saved: Boolean,
    onToggleSaved: () -> Unit,
    onPlayerView: (PlayerView) -> Unit,
    onKeepControls: (Boolean) -> Unit,
    onPlay: (Video) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onCancelAutoplay: () -> Unit,
    onClose: () -> Unit,
) {
    val more = remember(queue, recommendations) { queue.suggestions(recommendations) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val showRow = controlsVisible && state == PlayerActivity.UiState.Playing && more.isNotEmpty()
    var rowOpen by remember(queue) { mutableStateOf(false) }
    LaunchedEffect(showRow) { if (!showRow) rowOpen = false }

    // Keep the player's own controls clear of the phone's bars and of the row of videos.
    val padLeft = with(density) { bars.getLeft(this, layoutDirection) }
    val padTop = with(density) { bars.getTop(this) }
    val padRight = with(density) { bars.getRight(this, layoutDirection) }
    val padBottom = with(density) { bars.getBottom(this) + if (more.isNotEmpty()) ROW_PEEK.roundToPx() else 0 }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exo
                    setShowNextButton(false)
                    setShowPreviousButton(false)
                    setShowSubtitleButton(true)
                    controllerShowTimeoutMs = PlayerActivity.CONTROLS_TIMEOUT_MS
                    onPlayerView(this)
                }
            },
            update = { view ->
                view.useController = state == PlayerActivity.UiState.Playing
                view.visibility = if (state == PlayerActivity.UiState.Playing || state == PlayerActivity.UiState.Loading) View.VISIBLE else View.INVISIBLE
                view.findViewById<View>(androidx.media3.ui.R.id.exo_controller)
                    ?.setPadding(padLeft, padTop, padRight, padBottom)
            },
            modifier = Modifier.fillMaxSize(),
        )

        when (state) {
            PlayerActivity.UiState.Loading -> Column(
                Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = Color.White)
                Spacer(Modifier.height(16.dp))
                Text("Getting your video ready…", color = Color.White, fontSize = 18.sp)
            }
            is PlayerActivity.UiState.Ended -> EndScreen(
                queue, state.seconds, more, api, bars, onPlay, onPrevious, onNext, onReplay, onCancelAutoplay, onClose,
            )
            is PlayerActivity.UiState.Message -> Column(
                Modifier.fillMaxSize().background(Color(0xFF140F2B)).windowInsetsPadding(bars)
                    .verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(state.emoji, fontSize = 38.sp, color = Sunny)
                Spacer(Modifier.height(8.dp))
                Text(state.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(state.sub, color = Color(0xFFCFC8F0), fontSize = 17.sp, textAlign = TextAlign.Center,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(16.dp))
                if (!state.locked) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        QueueButton(false, queue.previous != null, onPrevious)
                        Button(onClick = onReplay, colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                            Text("Try again", fontSize = 16.sp)
                        }
                        QueueButton(true, queue.next != null, onNext)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Button(onClick = onClose, shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC93C), contentColor = Color(0xFF3B2A8C))) {
                    Text("Back to videos", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            PlayerActivity.UiState.Playing -> {}
        }

        // "⏩ 20 seconds" on the side being tapped.
        if (seekBubble != null) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(0.5f)
                    .align(if (seekBubble.side > 0) Alignment.CenterEnd else Alignment.CenterStart),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier.size(150.dp).clip(CircleShape).background(Color(0x77000000)),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text(if (seekBubble.side > 0) "⏩" else "⏪", fontSize = 34.sp)
                    Text("${seekBubble.seconds} seconds", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // The close button: only with the other controls (and while the video is loading).
        AnimatedVisibility(
            visible = state == PlayerActivity.UiState.Loading || (controlsVisible && state == PlayerActivity.UiState.Playing),
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopStart).windowInsetsPadding(bars),
        ) {
            FilledIconButton(
                onClick = onClose,
                modifier = Modifier.padding(16.dp).size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0x66000000), contentColor = Color.White),
            ) { Icon(painterResource(R.drawable.ic_close), "Close") }
        }

        AnimatedVisibility(
            visible = controlsVisible && state == PlayerActivity.UiState.Playing && queue.items.size > 1,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(bars),
        ) {
            Row(
                Modifier.padding(top = 16.dp).clip(CircleShape).background(Color(0x99000000)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QueueButton(false, queue.previous != null, onPrevious)
                Text("${queue.index + 1} / ${queue.items.size}", color = Color.White,
                    fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 6.dp))
                QueueButton(true, queue.next != null, onNext)
            }
        }

        // Save it to the Saved tab: top right, with the other controls.
        AnimatedVisibility(
            visible = controlsVisible && state == PlayerActivity.UiState.Playing,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd).windowInsetsPadding(bars),
        ) {
            Surface(
                onClick = onToggleSaved,
                modifier = Modifier.padding(16.dp).height(48.dp),
                shape = CircleShape,
                color = Color(0x66000000),
                contentColor = Color.White,
            ) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(if (saved) R.drawable.ic_heart else R.drawable.ic_heart_outline),
                        contentDescription = null,
                        tint = if (saved) Color(0xFFFF5C7C) else Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (saved) "Saved" else "Save", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Other videos, peeking up from the bottom.
        if (state == PlayerActivity.UiState.Playing) AnimatedVisibility(
            visible = showRow,
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            MoreVideos(
                videos = more,
                open = rowOpen,
                api = api,
                onOpen = { rowOpen = it; onKeepControls(it) },
                onPlay = onPlay,
                bottomInset = bars,
            )
        }
    }
}

@Composable
private fun EndScreen(
    queue: VideoQueue,
    seconds: Int?,
    more: List<Video>,
    api: Api,
    bars: WindowInsets,
    onPlay: (Video) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onCancelAutoplay: () -> Unit,
    onClose: () -> Unit,
) {
    val background = Brush.verticalGradient(listOf(Color(0xFF352471), Color(0xFF140F2B)))
    BoxWithConstraints(Modifier.fillMaxSize().background(background).windowInsetsPadding(bars)) {
        val narrow = maxWidth < 520.dp
        val panel = remember { MutableTransitionState(false).apply { targetState = true } }
        val headerHeight = if (more.isEmpty()) maxHeight else
            (maxHeight - ROW_OPEN - 22.dp).coerceAtLeast(if (narrow) 144.dp else 92.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().heightIn(min = headerHeight).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center) {
                val title: @Composable () -> Unit = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledIconButton(
                            onClick = onClose, modifier = Modifier.size(48.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color(0x44000000), contentColor = Color.White),
                        ) { Icon(painterResource(R.drawable.ic_close), "Back to videos") }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(if (seconds == null) "All done!" else "Up next in $seconds",
                                color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            if (seconds != null) {
                                Text(queue.next?.title.orEmpty(), color = Color(0xFFE4DDFE), fontSize = 15.sp,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                val actions: @Composable () -> Unit = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (seconds == null) QueueButton(false, queue.previous != null, onPrevious)
                        Button(onClick = if (seconds == null) onReplay else onNext,
                            colors = ButtonDefaults.buttonColors(containerColor = Sunny, contentColor = PurpleDark)) {
                            Text(if (seconds == null) "Play again" else "Play now", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        if (seconds != null) {
                            TextButton(onClick = onCancelAutoplay) { Text("Stop autoplay", fontSize = 16.sp, color = Color.White) }
                        } else QueueButton(true, queue.next != null, onNext)
                    }
                }
                if (narrow) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        title()
                        actions()
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.weight(1f)) { title() }
                        actions()
                    }
                }
            }
            if (more.isNotEmpty()) {
                AnimatedVisibility(
                    visibleState = panel,
                    enter = slideInVertically(tween(360)) { it } + fadeIn(tween(240)),
                ) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(Color(0xFF211847))) {
                        Text("More to watch", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White,
                            modifier = Modifier.padding(start = 18.dp, top = 10.dp, bottom = 8.dp))
                        VideoStrip(more, api, onPlay)
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueButton(forward: Boolean, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White, disabledContentColor = Color.White.copy(alpha = .35f)),
    ) {
        Icon(painterResource(if (forward) R.drawable.ic_next else R.drawable.ic_previous),
            if (forward) "Next video" else "Previous video", Modifier.size(28.dp))
    }
}

@Composable
private fun MoreVideos(
    videos: List<Video>,
    open: Boolean,
    api: Api,
    onOpen: (Boolean) -> Unit,
    onPlay: (Video) -> Unit,
    bottomInset: WindowInsets,
) {
    val height by animateDpAsState(if (open) ROW_OPEN else ROW_PEEK, label = "row height")
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0x00000000), Color(0xCC000000))))
            .windowInsetsPadding(bottomInset.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .height(height)
            .clipToBounds(),
    ) {
        Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).requiredHeight(ROW_OPEN)) {
            // The handle: tap to open or close the row.
            Box(
                Modifier.fillMaxWidth().height(HANDLE_H).clickable { onOpen(!open) },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(width = 44.dp, height = 5.dp).clip(CircleShape).background(Color(0xCCFFFFFF)))
            }
            VideoStrip(videos, api, onPlay, enabled = open)
        }
        // Closed: the whole strip is one big "open" button, so small fingers can't miss.
        if (!open) {
            Box(
                Modifier.matchParentSize().clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null,
                ) { onOpen(true) },
            )
        }
    }
}

@Composable
private fun VideoStrip(videos: List<Video>, api: Api, onPlay: (Video) -> Unit, enabled: Boolean = true) {
    val context = LocalContext.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = enabled,
    ) {
        items(videos, key = { it.id }) { v ->
            Column(
                Modifier.width(THUMB_W).clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled) { onPlay(v) },
            ) {
                val saved = remember(v.id) { Library.thumbFile(context, v.id).takeIf { it.exists() } }
                AsyncImage(
                    imageLoader = api.connection.loader(context),
                    model = saved ?: api.thumbnail(context, v.id),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(THUMB_W, THUMB_H).clip(RoundedCornerShape(12.dp)).background(Color(0xFF2A2546)),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    v.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp,
                    modifier = Modifier.height(TITLE_H),
                )
            }
        }
    }
}
