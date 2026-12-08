package se.passagerartv

import android.annotation.SuppressLint
import android.content.Context
import android.content.MutableContextWrapper
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Hjärtat i appen: en enda WebView som visar SVT Play / YouTube.
 *
 * WebView:n flyttas dit den syns – bilskärmen (Android Auto) i första hand,
 * annars mobilens skärm. Här finns också MediaSession för rattknapparna,
 * ljudfokus och "fingret" som skickar tryck och dragningar till sidan.
 */
@SuppressLint("StaticFieldLeak")
object PlayerHub {
    private const val TAG = "PassagerarTV"

    data class State(
        val playing: Boolean = false,
        val title: String = "",
        val url: String = "",
        val positionMs: Long = 0,
        val durationMs: Long = 0,
        val carConnected: Boolean = false,
    ) {
        val site: Site? get() = Site.of(url)
    }

    var state = State()
        private set

    private lateinit var app: Context
    private val main = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArraySet<(State) -> Unit>()

    private var webView: WebView? = null
    private var wrapper: MutableContextWrapper? = null
    private var customView: View? = null
    private var customCallback: WebChromeClient.CustomViewCallback? = null

    private var carHost: FrameLayout? = null
    private var phoneHost: FrameLayout? = null
    private var cursor: View? = null

    /** Anropas när bilskärmens förstoring ändras, så att den kan byggas om. */
    var onCarScaleChanged: (() -> Unit)? = null

    lateinit var session: MediaSessionCompat
        private set

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        session = MediaSessionCompat(app, TAG).apply {
            setCallback(SessionCallback)
            isActive = true
        }
        publishSession()
    }

    // ---------------------------------------------------------------- lyssnare

    fun addListener(l: (State) -> Unit) { listeners += l }
    fun removeListener(l: (State) -> Unit) { listeners -= l }

    private fun update(change: State.() -> State) {
        val new = state.change()
        if (new == state) return
        state = new
        publishSession()
        listeners.forEach { it(new) }
    }

    // ---------------------------------------------------------------- värdar

    fun attachCar(container: FrameLayout) {
        carHost = container
        cursor = makeCursor(container)
        cursorX = -1f
        reattach()
        update { copy(carConnected = true) }
    }

    fun detachCar(container: FrameLayout) {
        if (carHost !== container) return
        endDrag.run()
        carHost = null
        cursor = null
        reattach()
        update { copy(carConnected = false) }
    }

    fun attachPhone(container: FrameLayout) {
        phoneHost = container
        reattach()
    }

    fun detachPhone(container: FrameLayout) {
        if (phoneHost !== container) return
        phoneHost = null
        reattach()
    }

    private fun currentHost(): FrameLayout? = carHost ?: phoneHost

    private fun reattach() {
        val host = currentHost()
        val wv = webView ?: (host?.let { createWebView(it.context) } ?: return)
        (wv.parent as? ViewGroup)?.takeIf { it !== host }?.removeView(wv)
        customView?.let { cv -> (cv.parent as? ViewGroup)?.takeIf { it !== host }?.removeView(cv) }
        wrapper?.setBaseContext(host?.context ?: app)
        if (host == null) return
        val match = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        if (wv.parent == null) host.addView(wv, 0, match)
        customView?.let { if (it.parent == null) host.addView(it, 1, match) }
        cursor?.bringToFront()
    }

    // ---------------------------------------------------------------- WebView

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(base: Context): WebView {
        val w = MutableContextWrapper(base)
        val wv = WebView(w)
        wrapper = w
        webView = wv
        wv.setBackgroundColor(Color.BLACK)
        wv.isFocusable = true
        wv.isFocusableInTouchMode = true
        with(wv.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            // Se ut som vanliga Chrome, så att sidorna inte behandlar oss som en inbäddad vy.
            userAgentString = userAgentString.replace("; wv", "").replace(Regex("Version/[0-9.]+ "), "")
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)
        wv.addJavascriptInterface(JsBridge { playing, title, pos, dur ->
            main.post { onVideoState(playing, title, pos, dur) }
        }, "PTVNative")

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                // Stoppa "öppna i appen"-länkar (intent://, vnd.youtube: …) – allt ska stanna här.
                val scheme = request.url.scheme ?: return true
                return scheme != "http" && scheme != "https"
            }

            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript(PlayerJs.INJECT, null)
                Prefs.setLastUrl(app, url)
                update { copy(url = url, title = view.title ?: title) }
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                // YouTube byter sida utan att ladda om, så spara adressen här också.
                Prefs.setLastUrl(app, url)
                update { copy(url = url) }
            }
        }
        wv.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                removeCustomView()
                view.setBackgroundColor(Color.BLACK)
                customView = view
                customCallback = callback
                reattach()
            }

            override fun onHideCustomView() = removeCustomView()

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (!title.isNullOrBlank()) update { copy(title = title) }
            }

            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (newProgress >= 70) view.evaluateJavascript(PlayerJs.INJECT, null)
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                // Krypterad video (Widevine) behöver detta på vissa program.
                val ok = request.resources.filter { it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID }
                if (ok.isNotEmpty()) request.grant(ok.toTypedArray()) else request.deny()
            }

            // Ta bort den grå "play"-bilden som WebView annars visar före start.
            override fun getDefaultVideoPoster(): Bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
        wv.loadUrl(Prefs.lastUrl(app) ?: Site.SVT.home)
        return wv
    }

    private fun removeCustomView() {
        customView?.let { (it.parent as? ViewGroup)?.removeView(it) }
        customView = null
        customCallback = null
    }

    private fun js(command: String) {
        webView?.evaluateJavascript(PlayerJs.call(command), null)
    }

    private fun ensureWebView(): WebView = webView ?: createWebView(currentHost()?.context ?: app).also { reattach() }

    // ---------------------------------------------------------------- kommandon

    fun open(site: Site) = load(site.home)

    fun search(site: Site, query: String) {
        if (query.isBlank()) return
        load(Site.asUrlOrNull(query) ?: site.searchUrl(query))
    }

    fun load(url: String) {
        ensureWebView().loadUrl(url)
        update { copy(url = url) }
    }

    fun playPause() = js("toggle()")
    fun play() = js("play()")
    fun pause() = js("pause()")
    fun seek(seconds: Int) = js("seek($seconds)")
    fun nextVideo() = js("next()")
    fun reload() = webView?.reload()

    fun goBack() {
        if (customView != null) {
            exitFullscreen()
            return
        }
        webView?.takeIf { it.canGoBack() }?.goBack()
    }

    fun toggleFullscreen() {
        if (customView != null) exitFullscreen() else js("fullscreen()")
    }

    private fun exitFullscreen() {
        val cb = customCallback
        removeCustomView()
        cb?.onCustomViewHidden()
    }

    /** Rattens "nästa": byter video eller hoppar framåt beroende på inställning. */
    fun steeringNext() = if (Prefs.nextChangesVideo(app)) nextVideo() else seek(30)

    /** Rattens "föregående": går tillbaka eller hoppar bakåt beroende på inställning. */
    fun steeringPrevious() = if (Prefs.nextChangesVideo(app)) goBack() else seek(-10)

    fun zoom(factor: Float) {
        webView?.zoomBy(factor.coerceIn(0.5f, 2f))
    }

    fun changeCarScale(delta: Float) {
        val v = (Prefs.carScale(app) + delta).coerceIn(0.5f, 2.5f)
        Prefs.setCarScale(app, v)
        onCarScaleChanged?.invoke()
    }

    // ---------------------------------------------------------------- tryck & dragningar

    private var downTime = 0L
    private var cursorX = -1f
    private var cursorY = -1f
    private var dragging = false
    private var dragX = 0f
    private var dragY = 0f
    private val hideCursor = Runnable { cursor?.visibility = View.INVISIBLE }
    private val endDrag = Runnable {
        if (dragging) {
            dragging = false
            touch(MotionEvent.ACTION_UP, dragX, dragY)
        }
    }

    private fun touch(action: Int, x: Float, y: Float) {
        val host = currentHost() ?: return
        val now = SystemClock.uptimeMillis()
        if (action == MotionEvent.ACTION_DOWN) downTime = now
        val ev = MotionEvent.obtain(downTime, now, action, x, y, 0)
        ev.source = InputDevice.SOURCE_TOUCHSCREEN
        try {
            host.dispatchTouchEvent(ev)
        } catch (e: Exception) {
            Log.w(TAG, "touch", e)
        } finally {
            ev.recycle()
        }
    }

    /** Ett tryck på bilskärmen (från Android Auto). */
    fun tapCar(x: Float, y: Float) {
        endDrag.run()
        cursorX = x
        cursorY = y
        tap(x, y)
    }

    private fun tap(x: Float, y: Float) {
        touch(MotionEvent.ACTION_DOWN, x, y)
        main.postDelayed({ touch(MotionEvent.ACTION_UP, x, y) }, 60)
    }

    /** Bilens panorering: avstånd som innehållet ska rulla (som GestureDetector.onScroll). */
    fun carScroll(distanceX: Float, distanceY: Float) = dragBy(-distanceX, -distanceY)

    /** Drar ett "finger" över sidan, t.ex. för att rulla listor och karuseller. */
    fun dragBy(dx: Float, dy: Float) {
        val host = currentHost() ?: return
        val w = host.width.toFloat()
        val h = host.height.toFloat()
        if (w <= 0f || h <= 0f) return
        ensureCursor(w, h)
        if (!dragging) {
            dragX = cursorX
            dragY = cursorY
            touch(MotionEvent.ACTION_DOWN, dragX, dragY)
            dragging = true
        }
        var nx = dragX + dx
        var ny = dragY + dy
        if (nx < 0f || nx >= w || ny < 0f || ny >= h) {
            // Kanten nådd: lyft fingret och börja om från mitten.
            touch(MotionEvent.ACTION_UP, dragX, dragY)
            dragX = w / 2
            dragY = h / 2
            touch(MotionEvent.ACTION_DOWN, dragX, dragY)
            nx = (dragX + dx).coerceIn(0f, w - 1)
            ny = (dragY + dy).coerceIn(0f, h - 1)
        }
        dragX = nx
        dragY = ny
        touch(MotionEvent.ACTION_MOVE, dragX, dragY)
        main.removeCallbacks(endDrag)
        main.postDelayed(endDrag, 250)
    }

    /** Pekplattan i mobilen flyttar en markör på bilskärmen (dx/dy som andel av plattans bredd). */
    fun moveCursor(fracDx: Float, fracDy: Float) {
        val host = carHost ?: return
        val w = host.width.toFloat()
        val h = host.height.toFloat()
        if (w <= 0f) return
        ensureCursor(w, h)
        cursorX = (cursorX + fracDx * w * 1.3f).coerceIn(0f, w - 1)
        cursorY = (cursorY + fracDy * w * 1.3f).coerceIn(0f, h - 1)
        showCursor()
    }

    fun clickAtCursor() {
        val host = carHost ?: return
        ensureCursor(host.width.toFloat(), host.height.toFloat())
        showCursor()
        tap(cursorX, cursorY)
    }

    /** Två fingrar på pekplattan rullar sidan (dx/dy som andel av plattans bredd). */
    fun remoteDrag(fracDx: Float, fracDy: Float) {
        val host = carHost ?: return
        showCursor()
        dragBy(fracDx * host.width * 1.5f, fracDy * host.width * 1.5f)
    }

    private fun ensureCursor(w: Float, h: Float) {
        if (cursorX < 0f) {
            cursorX = w / 2
            cursorY = h / 2
        }
    }

    private fun showCursor() {
        val c = cursor ?: return
        c.translationX = cursorX - c.width / 2f
        c.translationY = cursorY - c.height / 2f
        c.visibility = View.VISIBLE
        c.bringToFront()
        main.removeCallbacks(hideCursor)
        main.postDelayed(hideCursor, 3000)
    }

    private fun makeCursor(host: FrameLayout): View {
        val size = (28 * host.resources.displayMetrics.density).toInt()
        return View(host.context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x66FFFFFF)
                setStroke((3 * host.resources.displayMetrics.density).toInt(), 0xFF1E88E5.toInt())
            }
            visibility = View.INVISIBLE
            isClickable = false
            host.addView(this, FrameLayout.LayoutParams(size, size))
        }
    }

    // ---------------------------------------------------------------- videostatus & ljudfokus

    private fun onVideoState(playing: Boolean, title: String, pos: Double, dur: Double) {
        val wasPlaying = state.playing
        update {
            copy(
                playing = playing,
                title = title.ifBlank { this.title },
                positionMs = (pos * 1000).toLong(),
                durationMs = (dur * 1000).toLong(),
            )
        }
        if (playing && !wasPlaying) requestFocus()
    }

    private var focusRequest: AudioFocusRequest? = null
    private var resumeOnGain = false

    private fun requestFocus() {
        val am = app.getSystemService(AudioManager::class.java) ?: return
        val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            .setOnAudioFocusChangeListener({ onFocusChange(it) }, main)
            .build()
            .also { focusRequest = it }
        am.requestAudioFocus(req)
        session.isActive = true
    }

    private fun onFocusChange(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                // Annan app (t.ex. Spotify) tog över ljudet.
                resumeOnGain = false
                pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // Samtal eller röstassistent: pausa och fortsätt sedan.
                if (state.playing) {
                    resumeOnGain = true
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (resumeOnGain) {
                    resumeOnGain = false
                    play()
                }
            }
            // AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK (navigationsröst): systemet sänker volymen själv.
        }
    }

    // ---------------------------------------------------------------- MediaSession (rattknappar)

    private fun publishSession() {
        if (!::session.isInitialized) return
        val s = state
        val actions = PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_STOP or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
            PlaybackStateCompat.ACTION_FAST_FORWARD or PlaybackStateCompat.ACTION_REWIND or
            PlaybackStateCompat.ACTION_SEEK_TO or PlaybackStateCompat.ACTION_PLAY_FROM_MEDIA_ID or
            PlaybackStateCompat.ACTION_PLAY_FROM_SEARCH
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(
                    if (s.playing) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                    s.positionMs,
                    if (s.playing) 1f else 0f,
                )
                .build()
        )
        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, s.title.ifBlank { "Passagerar-TV" })
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, s.site?.label ?: "Webb")
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, s.durationMs)
                .build()
        )
    }

    private object SessionCallback : MediaSessionCompat.Callback() {
        override fun onPlay() = play()
        override fun onPause() = pause()
        override fun onStop() = pause()
        override fun onSkipToNext() = steeringNext()
        override fun onSkipToPrevious() = steeringPrevious()
        override fun onFastForward() = seek(30)
        override fun onRewind() = seek(-10)
        override fun onSeekTo(pos: Long) = js("seekTo(${pos / 1000.0})")

        override fun onPlayFromMediaId(mediaId: String?, extras: Bundle?) {
            Site.entries.firstOrNull { it.name == mediaId }?.let { open(it) }
        }

        override fun onPlayFromSearch(query: String?, extras: Bundle?) {
            if (!query.isNullOrBlank()) search(state.site ?: Site.YOUTUBE, query)
        }
    }
}
