package com.veloplayer.app.player

import android.app.PictureInPictureParams
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.LayoutInflater
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.veloplayer.app.R
import com.veloplayer.app.VeloApp
import com.veloplayer.app.data.EnhancePreset
import com.veloplayer.app.data.PictureEnhance
import com.veloplayer.app.data.PlaybackItem
import com.veloplayer.app.data.SavedStream
import com.veloplayer.app.ui.components.FormatBadge
import com.veloplayer.app.ui.theme.ElectricCyan
import com.veloplayer.app.ui.theme.LiveCrimson
import com.veloplayer.app.ui.theme.ObsidianBg
import com.veloplayer.app.ui.theme.ObsidianCard
import com.veloplayer.app.ui.theme.ObsidianElevated
import com.veloplayer.app.ui.theme.TextPrimary
import com.veloplayer.app.ui.theme.TextSecondary
import com.veloplayer.app.ui.theme.VeloPlayerTheme
import com.veloplayer.app.ui.theme.VividViolet
import com.veloplayer.app.util.FormatUtils
import com.veloplayer.app.util.StreamUtils
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.abs

@OptIn(UnstableApi::class)
class PlayerActivity : AppCompatActivity() {

    private var exoPlayer: ExoPlayer? = null
    private var trackSelector: DefaultTrackSelector? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var playerViewRef: PlayerView? = null
    private var isInPip by mutableStateOf(false)
    private var currentItemState by mutableStateOf<PlaybackItem?>(null)
    private var videoAspectRatio by mutableFloatStateOf(16f / 9f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        val app = application as VeloApp
        if (app.store.settings.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        handleIncomingIntent(intent)

        val (player, selector) = PlayerFactory.createExoPlayer(this)
        exoPlayer = player
        trackSelector = selector

        val startItem = PlayerQueue.items.getOrNull(PlayerQueue.currentIndex)
        currentItemState = startItem

        setContent {
            VeloPlayerTheme {
                PlayerScreen(
                    player = player,
                    trackSelector = selector,
                    store = app.store,
                    isInPip = isInPip,
                    onVideoAspectChanged = { videoAspectRatio = it },
                    onPlayerViewReady = { pv -> playerViewRef = pv },
                    onAudioBoostChanged = { boostPercent -> applyAudioBoost(player, boostPercent) },
                    onEnterPip = { enterPipMode() },
                    onToggleOrientation = { toggleOrientation() },
                    onFinish = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
        val item = PlayerQueue.items.getOrNull(PlayerQueue.currentIndex) ?: return
        currentItemState = item
        exoPlayer?.let { p ->
            val src = PlayerFactory.buildMediaSource(this, item)
            p.setMediaSource(src)
            p.prepare()
            p.playWhenReady = true
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val dataUri = intent.data

        if (action == Intent.ACTION_VIEW && dataUri != null) {
            val urlStr = dataUri.toString()
            val scheme = dataUri.scheme?.lowercase().orEmpty()
            val isOnline = scheme == "http" || scheme == "https" || scheme == "rtsp" ||
                scheme == "rtmp" || scheme == "rtmps" || scheme == "mms"
            val title = intent.getStringExtra("title")
                ?: dataUri.lastPathSegment?.substringBeforeLast('.')?.ifBlank { null }
                ?: StreamUtils.inferTitleFromUrl(urlStr)

            val item = PlaybackItem(
                id = if (isOnline) "ext_${urlStr.hashCode()}" else "local_ext_${urlStr.hashCode()}",
                uri = urlStr,
                title = title,
                isOnline = isOnline,
                isLiveHint = isOnline && StreamUtils.isLikelyLive(urlStr)
            )
            if (isOnline) {
                (application as VeloApp).store.upsertStream(
                    SavedStream(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        url = urlStr,
                        formatBadge = StreamUtils.detectFormatBadge(urlStr),
                        isLiveLikely = item.isLiveHint
                    )
                )
            }
            PlayerQueue.items = listOf(item)
            PlayerQueue.currentIndex = 0
        } else if (action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            val url = StreamUtils.extractUrlFromText(sharedText) ?: return
            val title = StreamUtils.inferTitleFromUrl(url)
            val item = PlaybackItem(
                id = "shared_${url.hashCode()}",
                uri = url,
                title = title,
                isOnline = true,
                isLiveHint = StreamUtils.isLikelyLive(url)
            )
            (application as VeloApp).store.upsertStream(
                SavedStream(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    url = url,
                    formatBadge = StreamUtils.detectFormatBadge(url),
                    isLiveLikely = item.isLiveHint
                )
            )
            PlayerQueue.items = listOf(item)
            PlayerQueue.currentIndex = 0
        }
    }

    private fun applyAudioBoost(player: ExoPlayer, boostPercent: Int) {
        runCatching {
            val sessionId = player.audioSessionId
            if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
            if (boostPercent <= 100) {
                loudnessEnhancer?.enabled = false
                return
            }
            if (loudnessEnhancer == null) {
                loudnessEnhancer = LoudnessEnhancer(sessionId)
            }
            val gainMb = ((boostPercent - 100) * 10).coerceIn(0, 1000)
            loudnessEnhancer?.setTargetGain(gainMb)
            loudnessEnhancer?.enabled = true
        }
    }

    private fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val safeRatio = videoAspectRatio.coerceIn(0.5f, 2.35f)
                val rational = Rational((safeRatio * 100).toInt().coerceAtLeast(100), 100)
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(rational)
                    .build()
                enterPictureInPictureMode(params)
            }
        } else {
            Toast.makeText(this, "PiP requires Android 8.0+", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleOrientation() {
        val current = resources.configuration.orientation
        requestedOrientation = if (current == Configuration.ORIENTATION_LANDSCAPE) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
        if (!isInPictureInPictureMode) hideSystemBars()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (exoPlayer?.isPlaying == true && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPipMode()
        }
    }

    override fun onStop() {
        super.onStop()
        exoPlayer?.let { p ->
            saveCurrentProgress(p)
            if (!isInPip) p.pause()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        exoPlayer?.let { p ->
            saveCurrentProgress(p)
            p.release()
        }
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        exoPlayer = null
    }

    private fun saveCurrentProgress(player: ExoPlayer) {
        val item = PlayerQueue.items.getOrNull(PlayerQueue.currentIndex) ?: return
        if (!player.isCurrentMediaItemLive && player.duration > 0L) {
            (application as VeloApp).store.saveProgress(
                id = item.id,
                positionMs = player.currentPosition,
                durationMs = player.duration
            )
        }
    }
}

private data class AspectOption(val mode: Int, val labelRes: Int, val shortTag: String)

private val ASPECT_OPTIONS = listOf(
    AspectOption(AspectRatioFrameLayout.RESIZE_MODE_FIT, R.string.aspect_fit, "FIT"),
    AspectOption(AspectRatioFrameLayout.RESIZE_MODE_FILL, R.string.aspect_fill, "FILL"),
    AspectOption(AspectRatioFrameLayout.RESIZE_MODE_ZOOM, R.string.aspect_zoom, "ZOOM")
)

private val SPEED_OPTIONS = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f, 4.0f)

@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
private fun PlayerScreen(
    player: ExoPlayer,
    trackSelector: DefaultTrackSelector,
    store: com.veloplayer.app.data.VeloStore,
    isInPip: Boolean,
    onVideoAspectChanged: (Float) -> Unit,
    onPlayerViewReady: (PlayerView) -> Unit,
    onAudioBoostChanged: (Int) -> Unit,
    onEnterPip: () -> Unit,
    onToggleOrientation: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? AppCompatActivity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var queueIndex by remember { mutableIntStateOf(PlayerQueue.currentIndex) }
    val currentItem = PlayerQueue.items.getOrNull(queueIndex)

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var isLive by remember { mutableStateOf(false) }
    var currentPos by remember { mutableLongStateOf(0L) }
    var bufferedPos by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var speed by remember { mutableFloatStateOf(store.settings.defaultSpeed) }
    var isBoost2x by remember { mutableStateOf(false) }
    var aspectIndex by remember { mutableIntStateOf(0) }
    var audioBoostPercent by remember { mutableIntStateOf(100) }
    var externalSubUri by remember { mutableStateOf<Uri?>(null) }

    var enhance by remember {
        mutableStateOf(EnhancePreset.fromKey(store.settings.defaultPresetKey).config)
    }

    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var sleepEndOfVideo by remember { mutableStateOf(false) }

    // Dialog states
    var showEnhanceDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showSubDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }

    // Gesture HUD states
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudIcon by remember { mutableStateOf<String?>(null) } // "bright", "vol", "seek"
    var gestureHudFraction by remember { mutableFloatStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var doubleTapHint by remember { mutableStateOf<String?>(null) }

    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var videoSizeInfo by remember { mutableStateOf(VideoSize.UNKNOWN) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && currentItem != null) {
            externalSubUri = uri
            val pos = player.currentPosition
            val src = PlayerFactory.buildMediaSource(context, currentItem, uri)
            player.setMediaSource(src)
            player.prepare()
            if (!isLive && pos > 0L) player.seekTo(pos)
            player.playWhenReady = true
            Toast.makeText(context, "Subtitle loaded", Toast.LENGTH_SHORT).show()
        }
    }

    fun applyColorFilterToTextureView(pv: PlayerView?, cfg: PictureEnhance) {
        val tv = pv?.videoSurfaceView as? TextureView ?: return
        val isNeutral = abs(cfg.brightness) < 0.005f &&
            abs(cfg.contrast - 1f) < 0.005f &&
            abs(cfg.saturation - 1f) < 0.005f
        if (isNeutral) {
            tv.setLayerType(View.LAYER_TYPE_NONE, null)
            return
        }
        val cm = ColorMatrix()
        // Saturation
        val sat = ColorMatrix().apply { setSaturation(cfg.saturation.coerceIn(0f, 2f)) }
        cm.postConcat(sat)
        // Contrast + Brightness
        val c = cfg.contrast.coerceIn(0.5f, 2.0f)
        val b = cfg.brightness.coerceIn(-0.5f, 0.5f) * 255f
        val offset = (-0.5f * c + 0.5f) * 255f + b
        val cb = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, offset,
                0f, c, 0f, 0f, offset,
                0f, 0f, c, 0f, offset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(cb)
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        tv.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
    }

    LaunchedEffect(enhance, playerViewRef, isPlaying) {
        applyColorFilterToTextureView(playerViewRef, enhance)
    }

    fun loadIndex(idx: Int) {
        val item = PlayerQueue.items.getOrNull(idx) ?: return
        PlayerQueue.currentIndex = idx
        queueIndex = idx
        errorMessage = null
        externalSubUri = null
        isBuffering = true
        store.incrementViewCount(item.id)
        val src = PlayerFactory.buildMediaSource(context, item)
        player.setMediaSource(src)
        player.prepare()
        if (store.settings.autoResume && !item.isLiveHint) {
            val saved = store.getPosition(item.id)
            if (saved > 3000L) player.seekTo(saved)
        }
        player.setPlaybackSpeed(speed)
        player.playWhenReady = true
    }

    LaunchedEffect(Unit) {
        loadIndex(queueIndex)
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                isLive = player.isCurrentMediaItemLive
                if (state == Player.STATE_READY) {
                    duration = player.duration.coerceAtLeast(0L)
                    onAudioBoostChanged(audioBoostPercent)
                    applyColorFilterToTextureView(playerViewRef, enhance)
                }
                if (state == Player.STATE_ENDED) {
                    if (sleepEndOfVideo) {
                        sleepEndOfVideo = false
                        player.pause()
                    } else if (queueIndex < PlayerQueue.items.lastIndex) {
                        loadIndex(queueIndex + 1)
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) lastInteraction = System.currentTimeMillis()
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                videoSizeInfo = videoSize
                if (videoSize.width > 0 && videoSize.height > 0) {
                    onVideoAspectChanged(videoSize.width.toFloat() / videoSize.height.toFloat())
                }
                applyColorFilterToTextureView(playerViewRef, enhance)
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = "${error.errorCodeName}: ${error.localizedMessage ?: "Stream error"}"
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // Periodic UI position & sleep timer updater
    LaunchedEffect(Unit) {
        while (true) {
            currentPos = player.currentPosition.coerceAtLeast(0L)
            bufferedPos = player.bufferedPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            isLive = player.isCurrentMediaItemLive
            if (sleepRemainingSec > 0) {
                sleepRemainingSec -= 1
                if (sleepRemainingSec == 0) {
                    player.pause()
                    Toast.makeText(context, "Sleep timer finished", Toast.LENGTH_SHORT).show()
                }
            }
            if (showControls && isPlaying && !isLocked && System.currentTimeMillis() - lastInteraction > 4200L) {
                showControls = false
            }
            delay(1000L)
        }
    }

    // Clear gesture HUD quickly
    LaunchedEffect(gestureHudText) {
        if (gestureHudText != null) {
            delay(900L)
            gestureHudText = null
            gestureHudIcon = null
        }
    }

    LaunchedEffect(doubleTapHint) {
        if (doubleTapHint != null) {
            delay(650L)
            doubleTapHint = null
        }
    }

    val gesturesEnabled = store.settings.gesturesEnabled && !isLocked && !isInPip

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
    ) {
        // Video Surface (TextureView)
        AndroidView(
            factory = { ctx ->
                val pv = LayoutInflater.from(ctx).inflate(R.layout.view_player, null) as PlayerView
                pv.player = player
                pv.resizeMode = ASPECT_OPTIONS[aspectIndex].mode
                playerViewRef = pv
                onPlayerViewReady(pv)
                pv
            },
            update = { pv ->
                pv.resizeMode = ASPECT_OPTIONS[aspectIndex].mode
                applyColorFilterToTextureView(pv, enhance)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Warmth / Night color tint overlay
        if (enhance.warmth > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF8C1A).copy(alpha = enhance.warmth.coerceIn(0f, 0.4f)))
            )
        }

        // Gesture capture layer
        if (!isInPip) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked) {
                        detectTapGestures(
                            onTap = {
                                showControls = !showControls
                                lastInteraction = System.currentTimeMillis()
                            },
                            onDoubleTap = { offset ->
                                if (isLocked) return@detectTapGestures
                                val w = containerSize.width.coerceAtLeast(1)
                                if (offset.x < w * 0.42f) {
                                    player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                                    doubleTapHint = "-10s"
                                } else if (offset.x > w * 0.58f) {
                                    val target = player.currentPosition + 10_000L
                                    player.seekTo(if (duration > 0L) target.coerceAtMost(duration) else target)
                                    doubleTapHint = "+10s"
                                } else {
                                    if (player.isPlaying) player.pause() else player.play()
                                }
                            },
                            onLongPress = {
                                if (!isLocked && player.isPlaying) {
                                    isBoost2x = true
                                    player.setPlaybackSpeed(2.0f)
                                }
                            },
                            onPress = {
                                tryAwaitRelease()
                                if (isBoost2x) {
                                    isBoost2x = false
                                    player.setPlaybackSpeed(speed)
                                }
                            }
                        )
                    }
                    .then(
                        if (gesturesEnabled) {
                            Modifier
                                .pointerInput(Unit) {
                                    var dragAccum = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { dragAccum = 0f },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            val h = containerSize.height.coerceAtLeast(1).toFloat()
                                            val delta = -dragAmount / (h * 0.7f)
                                            if (change.position.x < containerSize.width * 0.5f) {
                                                val lp = activity?.window?.attributes
                                                val curr = if (lp != null && lp.screenBrightness >= 0f) lp.screenBrightness else 0.5f
                                                val next = (curr + delta).coerceIn(0.02f, 1.0f)
                                                if (lp != null) {
                                                    lp.screenBrightness = next
                                                    activity.window.attributes = lp
                                                }
                                                gestureHudIcon = "bright"
                                                gestureHudFraction = next
                                                gestureHudText = "${(next * 100).toInt()}%"
                                            } else {
                                                dragAccum += delta
                                                val currVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                                val frac = ((currVol.toFloat() / maxVolume) + delta * 1.15f).coerceIn(0f, 1f)
                                                val nextVol = (frac * maxVolume).toInt().coerceIn(0, maxVolume)
                                                if (nextVol != currVol) {
                                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                                }
                                                gestureHudIcon = "vol"
                                                gestureHudFraction = frac
                                                gestureHudText = "${(frac * 100).toInt()}%"
                                            }
                                        }
                                    )
                                }
                                .pointerInput(duration, isLive) {
                                    var startPos = 0L
                                    var targetPos = 0L
                                    var totalDrag = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            if (!isLive && duration > 0L) {
                                                startPos = player.currentPosition
                                                targetPos = startPos
                                                totalDrag = 0f
                                            }
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            if (isLive || duration <= 0L) return@detectHorizontalDragGestures
                                            change.consume()
                                            totalDrag += dragAmount
                                            val w = containerSize.width.coerceAtLeast(1).toFloat()
                                            val seekDeltaMs = ((totalDrag / w) * 90_000f).toLong()
                                            targetPos = (startPos + seekDeltaMs).coerceIn(0L, duration)
                                            val sign = if (seekDeltaMs >= 0) "+" else "-"
                                            gestureHudIcon = "seek"
                                            gestureHudFraction = targetPos.toFloat() / duration.toFloat()
                                            gestureHudText = "${FormatUtils.formatDuration(targetPos)} ($sign${FormatUtils.formatDuration(abs(seekDeltaMs))})"
                                        },
                                        onDragEnd = {
                                            if (!isLive && duration > 0L && abs(totalDrag) > 20f) {
                                                player.seekTo(targetPos)
                                            }
                                        }
                                    )
                                }
                        } else Modifier
                    )
            )
        }

        // Buffering spinner
        if (isBuffering && errorMessage == null) {
            CircularProgressIndicator(
                color = ElectricCyan,
                strokeWidth = 3.dp,
                modifier = Modifier.size(48.dp).align(Alignment.Center)
            )
        }

        // Error card
        if (errorMessage != null && !isInPip) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard.copy(alpha = 0.94f))
                    .border(1.dp, LiveCrimson.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.playback_error), style = MaterialTheme.typography.titleMedium, color = LiveCrimson)
                Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                if (currentItem?.isOnline == true) {
                    Text(stringResource(R.string.error_retry_headers), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { loadIndex(queueIndex) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.retry))
                    }
                    OutlinedButton(onClick = onFinish) {
                        Text(stringResource(R.string.close), color = TextPrimary)
                    }
                }
            }
        }

        // 2× Long-press Speed Pill
        if (isBoost2x && !isInPip) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 18.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ElectricCyan)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.FastForward, null, tint = ObsidianBg, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.speed_2x_hold), color = ObsidianBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // Double-tap seek feedback
        if (doubleTapHint != null && !isInPip) {
            val isBack = doubleTapHint!!.startsWith("-")
            Box(
                modifier = Modifier
                    .align(if (isBack) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 38.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        if (isBack) Icons.Default.FastRewind else Icons.Default.FastForward,
                        null,
                        tint = ElectricCyan
                    )
                    Text(doubleTapHint!!, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Gesture HUD Pill (Brightness / Volume / Seek)
        if (gestureHudText != null && !isInPip) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (gestureHudIcon == "bright") {
                    Icon(Icons.Default.BrightnessHigh, null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
                } else if (gestureHudIcon == "vol") {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
                }
                Text(gestureHudText!!, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(gestureHudFraction.coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(ElectricCyan)
                    )
                }
            }
        }

        // Lock-only floating unlock button
        if (isLocked && showControls && !isInPip) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .safeDrawingPadding()
                    .padding(20.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .border(1.dp, ElectricCyan, RoundedCornerShape(16.dp))
                    .clickable {
                        isLocked = false
                        lastInteraction = System.currentTimeMillis()
                    }
                    .padding(14.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.unlock_hint), tint = ElectricCyan)
            }
        }

        // Full Controls Overlay
        AnimatedVisibility(
            visible = showControls && !isLocked && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top scrim & bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent))
                        )
                        .safeDrawingPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onFinish) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentItem?.title.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isLive) {
                                FormatBadge(stringResource(R.string.live_badge), isLive = true)
                            } else if (currentItem?.isOnline == true) {
                                FormatBadge(StreamUtils.detectFormatBadge(currentItem.uri))
                            }
                            if (sleepRemainingSec > 0) {
                                Text(
                                    "Sleep ${sleepRemainingSec / 60}:${(sleepRemainingSec % 60).toString().padStart(2, '0')}",
                                    color = VividViolet,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showEnhanceDialog = true; lastInteraction = System.currentTimeMillis() }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = stringResource(R.string.picture_enhance), tint = ElectricCyan)
                    }
                    IconButton(onClick = { showTracksDialog = true; lastInteraction = System.currentTimeMillis() }) {
                        Icon(Icons.Default.HighQuality, contentDescription = stringResource(R.string.tracks_quality), tint = Color.White)
                    }
                    IconButton(onClick = { showSubDialog = true; lastInteraction = System.currentTimeMillis() }) {
                        Icon(Icons.Default.ClosedCaption, contentDescription = stringResource(R.string.subtitles), tint = Color.White)
                    }
                    Box {
                        IconButton(onClick = { moreMenuOpen = true }) {
                            Icon(Icons.Default.MoreVert, null, tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = moreMenuOpen,
                            onDismissRequest = { moreMenuOpen = false },
                            modifier = Modifier.background(ObsidianElevated)
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.sleep_timer)) },
                                leadingIcon = { Icon(Icons.Default.Bedtime, null, tint = VividViolet) },
                                onClick = { moreMenuOpen = false; showSleepDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.video_info)) },
                                leadingIcon = { Icon(Icons.Default.HighQuality, null, tint = ElectricCyan) },
                                onClick = { moreMenuOpen = false; showInfoDialog = true }
                            )
                            if (currentItem?.isOnline == true) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.copy_url)) },
                                    onClick = {
                                        moreMenuOpen = false
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("url", currentItem.uri))
                                        Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }

                // Bottom scrim & controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)))
                        )
                        .safeDrawingPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Timeline row
                    if (isLive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FormatBadge(stringResource(R.string.live_badge), isLive = true)
                            TextButton(onClick = { player.seekToDefaultPosition() }) {
                                Text(stringResource(R.string.go_live), color = ElectricCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(FormatUtils.formatDuration(currentPos), color = Color.White, fontSize = 12.sp)
                            Slider(
                                value = if (duration > 0L) (currentPos.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                                onValueChange = { frac ->
                                    if (duration > 0L) {
                                        player.seekTo((frac * duration).toLong())
                                        lastInteraction = System.currentTimeMillis()
                                    }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = ElectricCyan,
                                    activeTrackColor = ElectricCyan,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            )
                            Text(FormatUtils.formatDuration(duration), color = Color.White, fontSize = 12.sp)
                        }
                    }

                    // Action buttons row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { isLocked = true }) {
                                Icon(Icons.Default.LockOpen, null, tint = Color.White)
                            }
                            IconButton(onClick = {
                                aspectIndex = (aspectIndex + 1) % ASPECT_OPTIONS.size
                                lastInteraction = System.currentTimeMillis()
                            }) {
                                Icon(Icons.Default.AspectRatio, null, tint = Color.White)
                            }
                            Text(
                                text = FormatUtils.formatSpeed(speed),
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable { showSpeedDialog = true; lastInteraction = System.currentTimeMillis() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }

                        // Playback transport controls
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (queueIndex > 0) loadIndex(queueIndex - 1) },
                                enabled = queueIndex > 0
                            ) {
                                Icon(Icons.Default.SkipPrevious, null, tint = if (queueIndex > 0) Color.White else Color.Gray, modifier = Modifier.size(30.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (player.isPlaying) player.pause() else player.play()
                                    lastInteraction = System.currentTimeMillis()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(ElectricCyan)
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    null,
                                    tint = ObsidianBg,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            IconButton(
                                onClick = { if (queueIndex < PlayerQueue.items.lastIndex) loadIndex(queueIndex + 1) },
                                enabled = queueIndex < PlayerQueue.items.lastIndex
                            ) {
                                Icon(Icons.Default.SkipNext, null, tint = if (queueIndex < PlayerQueue.items.lastIndex) Color.White else Color.Gray, modifier = Modifier.size(30.dp))
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onToggleOrientation) {
                                Icon(Icons.Default.ScreenRotation, null, tint = Color.White)
                            }
                            IconButton(onClick = onEnterPip) {
                                Icon(Icons.Default.PictureInPictureAlt, null, tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- Picture Quality & Audio Boost Dialog (LPlayer-style) ----
    if (showEnhanceDialog) {
        val isAr = FormatUtils.isArabicLocale()
        AlertDialog(
            onDismissRequest = { showEnhanceDialog = false },
            containerColor = ObsidianCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, null, tint = ElectricCyan)
                    Text(stringResource(R.string.picture_enhance), color = TextPrimary)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EnhancePreset.entries.forEach { p ->
                            FilterChip(
                                selected = enhance.presetName == p.key,
                                onClick = { enhance = p.config },
                                label = { Text(if (isAr) p.labelAr else p.labelEn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = ObsidianElevated,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                    EnhanceSlider(
                        label = "${stringResource(R.string.brightness)} (${(enhance.brightness * 100).toInt()}%)",
                        value = enhance.brightness,
                        range = -0.5f..0.5f
                    ) { enhance = enhance.copy(brightness = it, presetName = "Custom") }
                    EnhanceSlider(
                        label = "${stringResource(R.string.contrast)} (${String.format("%.2f", enhance.contrast)}×)",
                        value = enhance.contrast,
                        range = 0.5f..2.0f
                    ) { enhance = enhance.copy(contrast = it, presetName = "Custom") }
                    EnhanceSlider(
                        label = "${stringResource(R.string.saturation)} (${String.format("%.2f", enhance.saturation)}×)",
                        value = enhance.saturation,
                        range = 0.0f..2.0f
                    ) { enhance = enhance.copy(saturation = it, presetName = "Custom") }
                    EnhanceSlider(
                        label = "${stringResource(R.string.warmth)} (${(enhance.warmth * 100).toInt()}%)",
                        value = enhance.warmth,
                        range = 0.0f..0.4f
                    ) { enhance = enhance.copy(warmth = it, presetName = "Custom") }
                    EnhanceSlider(
                        label = "${stringResource(R.string.audio_boost)} ($audioBoostPercent%)",
                        value = audioBoostPercent.toFloat(),
                        range = 100f..200f
                    ) {
                        audioBoostPercent = it.toInt()
                        onAudioBoostChanged(audioBoostPercent)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showEnhanceDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    enhance = EnhancePreset.NORMAL.config
                    audioBoostPercent = 100
                    onAudioBoostChanged(100)
                }) { Text(stringResource(R.string.reset), color = TextSecondary) }
            }
        )
    }

    // ---- Playback Speed Dialog ----
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = ObsidianCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Speed, null, tint = ElectricCyan)
                    Text(stringResource(R.string.playback_speed), color = TextPrimary)
                }
            },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SPEED_OPTIONS.forEach { sp ->
                        FilterChip(
                            selected = abs(speed - sp) < 0.01f,
                            onClick = {
                                speed = sp
                                player.setPlaybackSpeed(sp)
                                showSpeedDialog = false
                            },
                            label = { Text(FormatUtils.formatSpeed(sp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = ObsidianBg,
                                containerColor = ObsidianElevated,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text(stringResource(R.string.close), color = TextSecondary) }
            }
        )
    }

    // ---- Video Quality & Audio Track Selector ----
    if (showTracksDialog) {
        AlertDialog(
            onDismissRequest = { showTracksDialog = false },
            containerColor = ObsidianCard,
            title = { Text(stringResource(R.string.tracks_quality), color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Video Quality", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    OutlinedButton(
                        onClick = {
                            trackSelector.setParameters(
                                trackSelector.buildUponParameters()
                                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                            )
                            showTracksDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Auto (Adaptive)", color = TextPrimary) }
                    currentTracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }.forEach { group ->
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val label = buildString {
                                if (fmt.height > 0) append("${fmt.height}p") else append("Track ${i + 1}")
                                if (fmt.bitrate > 0) append(" • ${fmt.bitrate / 1000} kbps")
                            }
                            val selected = group.isTrackSelected(i)
                            OutlinedButton(
                                onClick = {
                                    trackSelector.setParameters(
                                        trackSelector.buildUponParameters()
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, listOf(i)))
                                    )
                                    showTracksDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(label, color = if (selected) ElectricCyan else TextPrimary)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text("Audio Track", style = MaterialTheme.typography.labelMedium, color = VividViolet)
                    currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.forEachIndexed { idx, group ->
                        val fmt = group.getTrackFormat(0)
                        val label = fmt.label ?: fmt.language?.uppercase() ?: "Audio ${idx + 1}"
                        val selected = group.isTrackSelected(0)
                        OutlinedButton(
                            onClick = {
                                trackSelector.setParameters(
                                    trackSelector.buildUponParameters()
                                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, listOf(0)))
                                )
                                showTracksDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label, color = if (selected) ElectricCyan else TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTracksDialog = false }) { Text(stringResource(R.string.close), color = TextSecondary) }
            }
        )
    }

    // ---- Subtitles Dialog ----
    if (showSubDialog) {
        AlertDialog(
            onDismissRequest = { showSubDialog = false },
            containerColor = ObsidianCard,
            title = { Text(stringResource(R.string.subtitles), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showSubDialog = false
                            subtitlePicker.launch(arrayOf("*/*"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.load_external_sub)) }

                    OutlinedButton(
                        onClick = {
                            trackSelector.setParameters(
                                trackSelector.buildUponParameters()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            )
                            showSubDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.disable_subtitles), color = TextSecondary) }

                    currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }.forEachIndexed { idx, group ->
                        val fmt = group.getTrackFormat(0)
                        val label = fmt.label ?: fmt.language?.uppercase() ?: "Subtitle ${idx + 1}"
                        OutlinedButton(
                            onClick = {
                                trackSelector.setParameters(
                                    trackSelector.buildUponParameters()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, listOf(0)))
                                )
                                showSubDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label, color = if (group.isTrackSelected(0)) ElectricCyan else TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubDialog = false }) { Text(stringResource(R.string.close), color = TextSecondary) }
            }
        )
    }

    // ---- Sleep Timer Dialog ----
    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = ObsidianCard,
            title = { Text(stringResource(R.string.sleep_timer), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { sleepRemainingSec = 0; sleepEndOfVideo = false; showSleepDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.sleep_off), color = TextSecondary) }
                    listOf(15, 30, 45, 60).forEach { min ->
                        OutlinedButton(
                            onClick = { sleepRemainingSec = min * 60; sleepEndOfVideo = false; showSleepDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("$min min", color = TextPrimary) }
                    }
                    OutlinedButton(
                        onClick = { sleepRemainingSec = 0; sleepEndOfVideo = true; showSleepDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.sleep_end_of_video), color = VividViolet) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text(stringResource(R.string.close), color = TextSecondary) }
            }
        )
    }

    // ---- Video Info Dialog ----
    if (showInfoDialog && currentItem != null) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = ObsidianCard,
            title = { Text(stringResource(R.string.video_info), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Title: ${currentItem.title}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("Format: ${StreamUtils.detectFormatBadge(currentItem.uri)}", color = ElectricCyan, style = MaterialTheme.typography.bodySmall)
                    if (videoSizeInfo.width > 0 && videoSizeInfo.height > 0) {
                        Text("Resolution: ${videoSizeInfo.width} × ${videoSizeInfo.height}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Mode: ${if (currentItem.isOnline) (if (isLive) "Live Stream" else "Online") else "Offline Local"}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Text("Source: ${currentItem.uri}", color = TextSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            },
            confirmButton = {
                Button(
                    onClick = { showInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                ) { Text(stringResource(R.string.ok)) }
            }
        )
    }
}

@Composable
private fun EnhanceSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ElectricCyan,
                activeTrackColor = ElectricCyan,
                inactiveTrackColor = ObsidianElevated
            )
        )
    }
}
