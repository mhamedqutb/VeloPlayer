package com.veloplayer.app.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.datasource.rtmp.RtmpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.exoplayer.smoothstreaming.SsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.veloplayer.app.data.PlaybackItem
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
object PlayerFactory {

    private const val DEFAULT_USER_AGENT = "VeloPlayer/1.0 (Linux; Android) ExoPlayer/1.5.1"

    fun createExoPlayer(context: Context): Pair<ExoPlayer, DefaultTrackSelector> {
        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowAudioMixedMimeTypeAdaptiveness(true)
                    .setAllowInvalidateSelectionsOnRendererCapabilitiesChange(true)
            )
        }

        // Fast start + resilient buffering for both offline 4K and live IPTV streams
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // min buffer
                50_000, // max buffer
                1_500,  // buffer for playback start
                3_000   // buffer after rebuffer
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        return player to trackSelector
    }

    fun buildMediaSource(
        context: Context,
        item: PlaybackItem,
        extraSubtitleUri: Uri? = null
    ): MediaSource {
        val uri = Uri.parse(item.uri.trim())
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
        val pathLower = item.uri.lowercase(Locale.US).substringBefore('?').substringBefore('#')

        val mediaItemBuilder = MediaItem.Builder()
            .setMediaId(item.id)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(item.title)
                    .build()
            )

        // Infer MIME type hint for extensionless IPTV/HLS/DASH streams
        when {
            item.mimeTypeHint != null -> mediaItemBuilder.setMimeType(item.mimeTypeHint)
            pathLower.endsWith(".m3u8") || pathLower.contains("/hls") ->
                mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            pathLower.endsWith(".mpd") || pathLower.contains("/dash") ->
                mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
            pathLower.endsWith(".ism/manifest") || pathLower.endsWith(".isml") ->
                mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_SS)
        }

        // Attach external subtitle if selected
        val subUri = extraSubtitleUri ?: item.subtitleUri?.let { Uri.parse(it) }
        if (subUri != null) {
            val subMime = guessSubtitleMime(subUri.toString())
            val subConfig = MediaItem.SubtitleConfiguration.Builder(subUri)
                .setMimeType(subMime)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .setLabel("External Subtitle")
                .build()
            mediaItemBuilder.setSubtitleConfigurations(listOf(subConfig))
        }

        val mediaItem = mediaItemBuilder.build()

        // RTMP live streams
        if (scheme == "rtmp" || scheme == "rtmps") {
            return ProgressiveMediaSource.Factory(RtmpDataSource.Factory())
                .createMediaSource(mediaItem)
        }

        // RTSP live streams
        if (scheme == "rtsp" || scheme == "rtsps") {
            val ua = item.headers["User-Agent"] ?: DEFAULT_USER_AGENT
            return RtspMediaSource.Factory()
                .setUserAgent(ua)
                .setForceUseRtpTcp(true)
                .setTimeoutMs(12_000L)
                .createMediaSource(mediaItem)
        }

        // HTTP/HTTPS via OkHttp with full custom headers & cross-protocol redirect support
        val httpFactory = buildOkHttpDataSourceFactory(item.headers)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        return when {
            pathLower.endsWith(".m3u8") || pathLower.contains("/hls") -> {
                HlsMediaSource.Factory(dataSourceFactory)
                    .setAllowChunklessPreparation(true)
                    .createMediaSource(mediaItem)
            }
            pathLower.endsWith(".mpd") || pathLower.contains("/dash") -> {
                DashMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(mediaItem)
            }
            pathLower.endsWith(".ism/manifest") || pathLower.endsWith(".isml") -> {
                SsMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(mediaItem)
            }
            else -> {
                DefaultMediaSourceFactory(dataSourceFactory)
                    .createMediaSource(mediaItem)
            }
        }
    }

    private fun buildOkHttpDataSourceFactory(headers: Map<String, String>): OkHttpDataSource.Factory {
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()

        val ua = headers["User-Agent"]?.takeIf { it.isNotBlank() } ?: DEFAULT_USER_AGENT
        val sanitized = headers.filterKeys { !it.equals("User-Agent", ignoreCase = true) }

        return OkHttpDataSource.Factory(okHttp)
            .setUserAgent(ua)
            .apply {
                if (sanitized.isNotEmpty()) {
                    setDefaultRequestProperties(sanitized)
                }
            }
    }

    private fun guessSubtitleMime(uriStr: String): String {
        val lower = uriStr.lowercase(Locale.US)
        return when {
            lower.contains(".vtt") -> MimeTypes.TEXT_VTT
            lower.contains(".ass") || lower.contains(".ssa") -> MimeTypes.TEXT_SSA
            lower.contains(".ttml") || lower.contains(".xml") -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }
}
