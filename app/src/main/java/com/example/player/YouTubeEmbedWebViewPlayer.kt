package com.example.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.MutableContextWrapper
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.remote.WorldVideoItem
import com.example.data.remote.WorldVideosApi
import org.json.JSONObject

fun WorldVideoItem.isYouTubeFamily(): Boolean =
    videoId.trim().length == 11 &&
        source in setOf("YouTube", "Piped", "Invidious")

/**
 * Stable controller managing an Android WebView running YouTube's official
 * IFrame Player API (`https://www.youtube.com/iframe_api`) with third-party cookies
 * enabled, explicit `strict-origin-when-cross-origin` referrer policy, and an
 * automatic muted-to-unmuted autoplay recovery watchdog so videos never freeze at 0:00.
 */
@Stable
class YouTubeEmbedController(
    context: Context
) {
    private val appContext = context.applicationContext
    private val webContextWrapper = MutableContextWrapper(context)
    private val mainHandler = Handler(Looper.getMainLooper())

    var isReady by mutableStateOf(false)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var hasRenderedFirstFrame by mutableStateOf(false)
        private set
    var currentPositionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var qualityHeight by mutableIntStateOf(720)
        private set
    var playbackSpeed by mutableFloatStateOf(1.0f)
        private set
    var isMuted by mutableStateOf(false)
        private set

    var onEnded: (() -> Unit)? = null
    var onError: ((Int) -> Unit)? = null

    private var webView: WebView? = null
    private var pageBootstrapped = false
    private var bootstrappedVideoId: String? = null
    private var jsPlayerReady = false
    private var desiredPlaying = true
    private var pendingVideoId: String? = null
    private var pendingStartSec: Int = 0
    private var desiredZoomFit = false
    private var released = false
    private var lastReportedPosMs = -1L

    fun getOrCreateWebView(): WebView {
        webView?.let { return it }
        return createConfiguredWebView().also { created ->
            webView = created
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    private fun createConfiguredWebView(): WebView {
        return WebView(webContextWrapper).apply {
            setBackgroundColor(AndroidColor.BLACK)
            // Keep default LAYER_TYPE_NONE so window hardware acceleration handles video
            // directly without extra offscreen FBO/rendernode allocations.
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER

            runCatching {
                val cm = CookieManager.getInstance()
                cm.setAcceptCookie(true)
                cm.setAcceptThirdPartyCookies(this, true)
            }

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                useWideViewPort = true
                loadWithOverviewMode = true
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
                // Strip any "; wv" marker by using real mobile Chrome UA
                userAgentString = WorldVideosApi.MWEB_UA
            }

            addJavascriptInterface(JsBridge(), "AndroidBridge")

            webChromeClient = object : WebChromeClient() {
                override fun getDefaultVideoPoster(): android.graphics.Bitmap {
                    return android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    if (request == null) return
                    val protected = request.resources.filter {
                        it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                    }.toTypedArray()
                    if (protected.isNotEmpty()) {
                        request.grant(protected)
                    } else {
                        request.deny()
                    }
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    // Keep navigation strictly inside the embed player; never kick out to browser
                    return true
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        runOnMain {
                            val currentPending = pendingVideoId
                            val currentPos = currentPositionMs
                            val wasPlaying = desiredPlaying
                            runCatching {
                                (webView?.parent as? ViewGroup)?.removeView(webView)
                                webView?.destroy()
                            }
                            webView = null
                            pageBootstrapped = false
                            jsPlayerReady = false
                            isReady = false
                            if (!released && currentPending != null) {
                                loadVideo(
                                    videoId = currentPending,
                                    startPosMs = currentPos,
                                    autoPlay = wasPlaying,
                                    muted = isMuted,
                                    speed = playbackSpeed
                                )
                            }
                        }
                        return true
                    }
                    return false
                }
            }
        }
    }

    fun loadVideo(
        videoId: String,
        startPosMs: Long = 0L,
        autoPlay: Boolean = true,
        muted: Boolean = isMuted,
        speed: Float = playbackSpeed
    ) {
        val cleanId = videoId.trim()
        if (cleanId.length != 11 || released) return
        val startSec = (startPosMs / 1000L).coerceAtLeast(0L).toInt()

        runOnMain {
            if (released) return@runOnMain
            pendingVideoId = cleanId
            pendingStartSec = startSec
            desiredPlaying = autoPlay
            isMuted = muted
            playbackSpeed = speed
            hasRenderedFirstFrame = false
            isBuffering = autoPlay
            isPlaying = false
            currentPositionMs = startPosMs.coerceAtLeast(0L)
            durationMs = 0L
            lastReportedPosMs = -1L

            val view = getOrCreateWebView()
            view.onResume()
            view.resumeTimers()

            if (!pageBootstrapped) {
                pageBootstrapped = true
                bootstrappedVideoId = cleanId
                jsPlayerReady = false
                isReady = false
                val html = buildEmbedHtml(
                    initialVideoId = cleanId,
                    startSec = startSec,
                    autoPlay = autoPlay,
                    muted = muted,
                    speed = speed,
                    zoomFit = desiredZoomFit
                )
                view.loadDataWithBaseURL(
                    EMBED_ORIGIN,
                    html,
                    "text/html",
                    "UTF-8",
                    EMBED_ORIGIN
                )
            } else if (jsPlayerReady) {
                bootstrappedVideoId = cleanId
                val escapedId = JSONObject.quote(cleanId)
                view.evaluateJavascript(
                    "window.slLoadVideo && window.slLoadVideo($escapedId, $startSec, $autoPlay, $muted, $speed);",
                    null
                )
            } else {
                // Player still bootstrapping: reload fresh HTML with latest videoId so taps never get stuck
                bootstrappedVideoId = cleanId
                val html = buildEmbedHtml(
                    initialVideoId = cleanId,
                    startSec = startSec,
                    autoPlay = autoPlay,
                    muted = muted,
                    speed = speed,
                    zoomFit = desiredZoomFit
                )
                view.loadDataWithBaseURL(
                    EMBED_ORIGIN,
                    html,
                    "text/html",
                    "UTF-8",
                    EMBED_ORIGIN
                )
            }
        }
    }

    fun play() {
        desiredPlaying = true
        runOnMain {
            if (released) return@runOnMain
            webView?.onResume()
            webView?.resumeTimers()
            if (jsPlayerReady) {
                webView?.evaluateJavascript("window.slPlay && window.slPlay();", null)
            } else {
                pendingVideoId?.let { id ->
                    loadVideo(id, currentPositionMs, autoPlay = true, muted = isMuted, speed = playbackSpeed)
                }
            }
        }
    }

    fun pause() {
        desiredPlaying = false
        runOnMain {
            if (released) return@runOnMain
            isPlaying = false
            isBuffering = false
            if (jsPlayerReady) {
                webView?.evaluateJavascript("window.slPause && window.slPause();", null)
            }
        }
    }

    fun stopAndReset() {
        desiredPlaying = false
        pendingVideoId = null
        runOnMain {
            if (released) return@runOnMain
            isPlaying = false
            isBuffering = false
            hasRenderedFirstFrame = false
            currentPositionMs = 0L
            lastReportedPosMs = -1L
            if (jsPlayerReady) {
                webView?.evaluateJavascript("window.slStop && window.slStop();", null)
            }
        }
    }

    fun seekToMs(targetMs: Long) {
        val clampedMs = if (durationMs > 0L) targetMs.coerceIn(0L, durationMs) else targetMs.coerceAtLeast(0L)
        currentPositionMs = clampedMs
        val sec = clampedMs / 1000.0
        runOnMain {
            if (released || !jsPlayerReady) return@runOnMain
            webView?.evaluateJavascript("window.slSeek && window.slSeek($sec);", null)
        }
    }

    fun setMutedState(muted: Boolean) {
        isMuted = muted
        runOnMain {
            if (released || !jsPlayerReady) return@runOnMain
            webView?.evaluateJavascript("window.slSetMuted && window.slSetMuted($muted);", null)
        }
    }

    fun setPlaybackRate(speed: Float) {
        playbackSpeed = speed
        runOnMain {
            if (released || !jsPlayerReady) return@runOnMain
            webView?.evaluateJavascript("window.slSetRate && window.slSetRate($speed);", null)
        }
    }

    fun setZoomFit(zoom: Boolean) {
        desiredZoomFit = zoom
        runOnMain {
            if (released || !pageBootstrapped) return@runOnMain
            webView?.evaluateJavascript("window.slSetZoom && window.slSetZoom($zoom);", null)
        }
    }

    fun setPreferredQuality(maxHeight: Int) {
        val ytQuality = when {
            maxHeight >= 1080 -> "hd1080"
            maxHeight >= 720 -> "hd720"
            maxHeight >= 480 -> "large"
            else -> "medium"
        }
        runOnMain {
            if (released || !jsPlayerReady) return@runOnMain
            webView?.evaluateJavascript("window.slSetQuality && window.slSetQuality('$ytQuality');", null)
        }
    }

    fun release() {
        if (released) return
        released = true
        onEnded = null
        onError = null
        runOnMain {
            webContextWrapper.baseContext = appContext
            webView?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.clearHistory()
                    wv.removeJavascriptInterface("AndroidBridge")
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.destroy()
                }
            }
            webView = null
            jsPlayerReady = false
            pageBootstrapped = false
            bootstrappedVideoId = null
            isReady = false
            isPlaying = false
            isBuffering = false
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private inner class JsBridge {
        @JavascriptInterface
        fun onPlayerReady(durationSec: Double, quality: String) {
            runOnMain {
                if (released) return@runOnMain
                jsPlayerReady = true
                isReady = true
                val latestPending = pendingVideoId
                if (latestPending != null && latestPending != bootstrappedVideoId) {
                    bootstrappedVideoId = latestPending
                    val escapedId = JSONObject.quote(latestPending)
                    webView?.evaluateJavascript(
                        "window.slLoadVideo && window.slLoadVideo($escapedId, $pendingStartSec, $desiredPlaying, $isMuted, $playbackSpeed);",
                        null
                    )
                    return@runOnMain
                }
                if (durationSec > 0) {
                    durationMs = (durationSec * 1000.0).toLong()
                }
                parseQualityHeight(quality)?.let { qualityHeight = it }
                if (isMuted) {
                    webView?.evaluateJavascript("window.slSetMuted && window.slSetMuted(true);", null)
                }
                if (playbackSpeed != 1.0f) {
                    webView?.evaluateJavascript("window.slSetRate && window.slSetRate($playbackSpeed);", null)
                }
                if (desiredPlaying) {
                    webView?.evaluateJavascript("window.slPlay && window.slPlay();", null)
                } else {
                    webView?.evaluateJavascript("window.slPause && window.slPause();", null)
                }
            }
        }

        @JavascriptInterface
        fun onStateChange(state: Int, posSec: Double, durSec: Double, quality: String) {
            runOnMain {
                if (released) return@runOnMain
                if (durSec > 0) durationMs = (durSec * 1000.0).toLong()
                if (posSec >= 0) currentPositionMs = (posSec * 1000.0).toLong()
                parseQualityHeight(quality)?.let { qualityHeight = it }

                when (state) {
                    1 -> { // PLAYING
                        isPlaying = true
                        isBuffering = false
                        hasRenderedFirstFrame = true
                    }
                    2 -> { // PAUSED
                        isPlaying = false
                        isBuffering = false
                    }
                    3 -> { // BUFFERING
                        isBuffering = true
                    }
                    0 -> { // ENDED
                        isPlaying = false
                        isBuffering = false
                        onEnded?.invoke()
                    }
                    5 -> { // CUED
                        isBuffering = false
                        if (desiredPlaying) {
                            webView?.evaluateJavascript("window.slPlay && window.slPlay();", null)
                        }
                    }
                    -1 -> { // UNSTARTED
                        if (desiredPlaying) {
                            isBuffering = true
                        }
                    }
                }
            }
        }

        @JavascriptInterface
        fun onTimeUpdate(posMs: Long, durMs: Long, quality: String) {
            runOnMain {
                if (released) return@runOnMain
                if (posMs >= 0L) {
                    if (posMs > 0L && posMs != lastReportedPosMs && desiredPlaying) {
                        isPlaying = true
                        isBuffering = false
                        hasRenderedFirstFrame = true
                    }
                    lastReportedPosMs = posMs
                    currentPositionMs = posMs
                }
                if (durMs > 0L) durationMs = durMs
                parseQualityHeight(quality)?.let { qualityHeight = it }
            }
        }

        @JavascriptInterface
        fun onPlayerError(code: Int) {
            runOnMain {
                if (released) return@runOnMain
                isPlaying = false
                isBuffering = false
                onError?.invoke(code)
            }
        }
    }

    private fun parseQualityHeight(label: String?): Int? = when (label) {
        "highres" -> 2160
        "hd1440" -> 1440
        "hd1080" -> 1080
        "hd720" -> 720
        "large" -> 480
        "medium" -> 360
        "small", "tiny" -> 240
        else -> null
    }

    private fun buildEmbedHtml(
        initialVideoId: String,
        startSec: Int,
        autoPlay: Boolean,
        muted: Boolean,
        speed: Float,
        zoomFit: Boolean
    ): String {
        val safeId = JSONObject.quote(initialVideoId)
        val scaleCss = if (zoomFit) "scale(1.18)" else "none"
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8" />
              <meta name="referrer" content="strict-origin-when-cross-origin" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
              <style>
                html, body {
                  margin: 0;
                  padding: 0;
                  width: 100%;
                  height: 100%;
                  background-color: #000000;
                  overflow: hidden;
                }
                #playerWrap {
                  position: fixed;
                  inset: 0;
                  width: 100%;
                  height: 100%;
                  transform: $scaleCss;
                  transform-origin: center center;
                }
                #player, #playerWrap iframe {
                  width: 100%;
                  height: 100%;
                  border: 0;
                  display: block;
                }
              </style>
            </head>
            <body>
              <div id="playerWrap"><div id="player"></div></div>
              <script>
                var player = null;
                var pendingCfg = {
                  videoId: $safeId,
                  start: $startSec,
                  autoPlay: $autoPlay,
                  muted: $muted,
                  speed: $speed
                };
                var pollTimer = null;
                var retryTimers = [];
                var autoUnmuteOnPlay = false;

                function clearRetryTimers() {
                  for (var i = 0; i < retryTimers.length; i++) {
                    clearTimeout(retryTimers[i]);
                  }
                  retryTimers = [];
                }

                function scheduleAutoplayRecovery() {
                  clearRetryTimers();
                  if (!pendingCfg.autoPlay) return;
                  retryTimers.push(setTimeout(function() {
                    if (!pendingCfg.autoPlay || !player || typeof player.getPlayerState !== 'function') return;
                    var st = player.getPlayerState();
                    if (st === -1 || st === 5 || st === 2) {
                      try { player.playVideo(); } catch (e) {}
                    }
                  }, 600));
                  retryTimers.push(setTimeout(function() {
                    if (!pendingCfg.autoPlay || !player || typeof player.getPlayerState !== 'function') return;
                    var st = player.getPlayerState();
                    if (st === -1 || st === 5 || st === 2) {
                      try {
                        if (!pendingCfg.muted) {
                          autoUnmuteOnPlay = true;
                          player.mute();
                        }
                        player.playVideo();
                      } catch (e) {}
                    }
                  }, 1400));
                  retryTimers.push(setTimeout(function() {
                    if (!pendingCfg.autoPlay || !player || typeof player.getPlayerState !== 'function') return;
                    var st = player.getPlayerState();
                    if (st === -1) {
                      try { AndroidBridge.onPlayerError(150); } catch (e) {}
                    }
                  }, 5200));
                }

                function startPolling() {
                  if (pollTimer) clearInterval(pollTimer);
                  pollTimer = setInterval(function() {
                    if (!player || typeof player.getCurrentTime !== 'function') return;
                    try {
                      var t = Math.floor((player.getCurrentTime() || 0) * 1000);
                      var d = Math.floor((player.getDuration() || 0) * 1000);
                      var q = (typeof player.getPlaybackQuality === 'function') ? (player.getPlaybackQuality() || '') : '';
                      AndroidBridge.onTimeUpdate(t, d, q);
                    } catch (e) {}
                  }, 300);
                }

                function createPlayer() {
                  if (typeof YT === 'undefined' || !YT.Player || player) return;
                  player = new YT.Player('player', {
                    width: '100%',
                    height: '100%',
                    host: '$EMBED_ORIGIN',
                    videoId: pendingCfg.videoId,
                    playerVars: {
                      autoplay: pendingCfg.autoPlay ? 1 : 0,
                      controls: 1,
                      disablekb: 1,
                      enablejsapi: 1,
                      fs: 0,
                      iv_load_policy: 3,
                      modestbranding: 1,
                      playsinline: 1,
                      rel: 0,
                      start: pendingCfg.start,
                      origin: '$EMBED_ORIGIN'
                    },
                    events: {
                      onReady: function(event) {
                        try {
                          var ifr = event.target.getIframe && event.target.getIframe();
                          if (ifr) {
                            ifr.setAttribute('allow', 'autoplay; encrypted-media; picture-in-picture');
                            ifr.setAttribute('referrerpolicy', 'strict-origin-when-cross-origin');
                          }
                          if (pendingCfg.muted) event.target.mute();
                          else event.target.unMute();
                          if (pendingCfg.speed && pendingCfg.speed !== 1.0) {
                            event.target.setPlaybackRate(pendingCfg.speed);
                          }
                          var dur = event.target.getDuration ? (event.target.getDuration() || 0) : 0;
                          var q = event.target.getPlaybackQuality ? (event.target.getPlaybackQuality() || '') : '';
                          AndroidBridge.onPlayerReady(dur, q);
                          if (pendingCfg.autoPlay) {
                            event.target.playVideo();
                            scheduleAutoplayRecovery();
                          }
                          startPolling();
                        } catch (e) {}
                      },
                      onStateChange: function(event) {
                        try {
                          if (event.data === 1) {
                            clearRetryTimers();
                            if (autoUnmuteOnPlay && !pendingCfg.muted) {
                              autoUnmuteOnPlay = false;
                              player.unMute();
                            }
                          }
                          var pos = player.getCurrentTime ? (player.getCurrentTime() || 0) : 0;
                          var dur = player.getDuration ? (player.getDuration() || 0) : 0;
                          var q = player.getPlaybackQuality ? (player.getPlaybackQuality() || '') : '';
                          AndroidBridge.onStateChange(event.data, pos, dur, q);
                        } catch (e) {}
                      },
                      onError: function(event) {
                        clearRetryTimers();
                        try {
                          AndroidBridge.onPlayerError(event.data || 0);
                        } catch (e) {}
                      }
                    }
                  });
                }

                function onYouTubeIframeAPIReady() {
                  createPlayer();
                }

                setTimeout(function() {
                  if (!player && typeof YT !== 'undefined' && YT.Player) {
                    createPlayer();
                  } else if (!player && typeof YT === 'undefined') {
                    var s = document.createElement('script');
                    s.src = 'https://www.youtube.com/iframe_api';
                    document.body.appendChild(s);
                  }
                }, 2200);

                window.slLoadVideo = function(vid, startSec, autoPlay, muted, speed) {
                  pendingCfg = { videoId: vid, start: startSec || 0, autoPlay: !!autoPlay, muted: !!muted, speed: speed || 1.0 };
                  autoUnmuteOnPlay = false;
                  clearRetryTimers();
                  if (!player || typeof player.loadVideoById !== 'function') return;
                  try {
                    if (muted) player.mute(); else player.unMute();
                    if (autoPlay) {
                      player.loadVideoById({ videoId: vid, startSeconds: startSec || 0 });
                      scheduleAutoplayRecovery();
                    } else {
                      player.cueVideoById({ videoId: vid, startSeconds: startSec || 0 });
                    }
                    if (speed && speed !== 1.0) player.setPlaybackRate(speed);
                  } catch (e) {}
                };

                window.slPlay = function() {
                  pendingCfg.autoPlay = true;
                  if (player && typeof player.playVideo === 'function') {
                    try {
                      player.playVideo();
                      scheduleAutoplayRecovery();
                    } catch (e) {}
                  }
                };

                window.slPause = function() {
                  pendingCfg.autoPlay = false;
                  clearRetryTimers();
                  if (player && typeof player.pauseVideo === 'function') {
                    try { player.pauseVideo(); } catch (e) {}
                  }
                };

                window.slStop = function() {
                  pendingCfg.autoPlay = false;
                  clearRetryTimers();
                  if (player && typeof player.stopVideo === 'function') {
                    try { player.stopVideo(); } catch (e) {}
                  }
                };

                window.slSeek = function(sec) {
                  if (player && typeof player.seekTo === 'function') {
                    try { player.seekTo(sec, true); } catch (e) {}
                  }
                };

                window.slSetMuted = function(muted) {
                  pendingCfg.muted = !!muted;
                  autoUnmuteOnPlay = false;
                  if (player) {
                    try {
                      if (muted) player.mute(); else player.unMute();
                    } catch (e) {}
                  }
                };

                window.slSetRate = function(rate) {
                  pendingCfg.speed = rate || 1.0;
                  if (player && typeof player.setPlaybackRate === 'function') {
                    try { player.setPlaybackRate(rate); } catch (e) {}
                  }
                };

                window.slSetQuality = function(q) {
                  if (player && typeof player.setPlaybackQuality === 'function') {
                    try { player.setPlaybackQuality(q); } catch (e) {}
                  }
                };

                window.slSetZoom = function(zoom) {
                  var wrap = document.getElementById('playerWrap');
                  if (wrap) {
                    wrap.style.transform = zoom ? 'scale(1.18)' : 'none';
                  }
                };
              </script>
              <script src="https://www.youtube.com/iframe_api"></script>
            </body>
            </html>
        """.trimIndent()
    }

    companion object {
        private const val EMBED_ORIGIN = "https://www.youtube-nocookie.com"
    }
}

@Composable
fun YouTubeEmbedWebView(
    controller: YouTubeEmbedController,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = {
            controller.getOrCreateWebView().also { wv ->
                (wv.parent as? ViewGroup)?.removeView(wv)
            }
        },
        update = { wv ->
            wv.onResume()
            wv.resumeTimers()
        },
        modifier = modifier
    )
}
