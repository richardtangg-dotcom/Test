package se.bilbio.car

import android.annotation.SuppressLint
import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.view.Gravity
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import se.bilbio.SpeedGuard

/** Det som syns på bilskärmen: YouTube i en WebView, plus ett svart skydd när bilen rör sig. */
class CarPresentation(context: Context, display: Display) :
    Presentation(context, display, android.R.style.Theme_Black_NoTitleBar_Fullscreen) {

    companion object {
        const val HOME = "https://m.youtube.com/"
        private val ZOOM_STEPS = intArrayOf(100, 125, 150, 85)
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var root: FrameLayout
    private lateinit var content: FrameLayout
    private lateinit var web: WebView
    private lateinit var cover: TextView
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var zoomIndex = 0
    private var created = false
    private var pendingUrl: String? = null
    private var pendingState: SpeedGuard.State? = null
    private var pendingArea: Rect? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.apply {
            setLayout(MATCH_PARENT, MATCH_PARENT)
            setBackgroundDrawable(ColorDrawable(Color.BLACK))
        }

        root = FrameLayout(context).apply { setBackgroundColor(Color.BLACK) }
        content = FrameLayout(context)

        CookieManager.getInstance().setAcceptCookie(true)
        web = WebView(context).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    // Blockera "öppna i appen"-länkar (intent://, vnd.youtube:// …) – allt stannar i bilen.
                    val scheme = request.url.scheme
                    return scheme != "http" && scheme != "https"
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    exitFullscreen()
                    fullscreenView = view
                    fullscreenCallback = callback
                    view.setBackgroundColor(Color.BLACK)
                    content.addView(view, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
                }

                override fun onHideCustomView() {
                    removeFullscreenView()
                }
            }
        }
        content.addView(web, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(content, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        cover = TextView(context).apply {
            setBackgroundColor(Color.BLACK)
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
            val p = (24 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
            // Fångar alla pekningar medan skyddet visas.
            isClickable = true
            visibility = View.GONE
        }
        root.addView(cover, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        setContentView(root)
        created = true

        web.loadUrl(pendingUrl ?: HOME)
        pendingUrl = null
        pendingState?.let { setDrivingState(it) }
        pendingArea?.let { setVisibleArea(it) }
    }

    fun load(url: String) {
        if (!created) {
            pendingUrl = url; return
        }
        exitFullscreen()
        web.loadUrl(url)
    }

    fun goHome() = load(HOME)

    fun goBack() {
        if (!created) return
        when {
            fullscreenView != null -> exitFullscreen()
            web.canGoBack() -> web.goBack()
        }
    }

    fun togglePlay() {
        if (!created) return
        web.evaluateJavascript(
            "(function(){var v=document.querySelector('video');if(!v)return;" +
                "if(v.paused){v.play();}else{v.pause();}})()",
            null
        )
    }

    fun cycleZoom() {
        if (!created) return
        zoomIndex = (zoomIndex + 1) % ZOOM_STEPS.size
        web.settings.textZoom = ZOOM_STEPS[zoomIndex]
    }

    /** Lägger innehållet inom den del av skärmen som inte täcks av Android Autos knappar. */
    fun setVisibleArea(area: Rect) {
        if (!created) {
            pendingArea = Rect(area); return
        }
        val w = root.width
        val h = root.height
        if (w <= 0 || h <= 0) {
            // Inte utlagd än – försök igen när layouten är klar.
            val copy = Rect(area)
            root.post { setVisibleArea(copy) }
            return
        }
        val lp = content.layoutParams as ViewGroup.MarginLayoutParams
        lp.setMargins(
            area.left.coerceAtLeast(0),
            area.top.coerceAtLeast(0),
            (w - area.right).coerceAtLeast(0),
            (h - area.bottom).coerceAtLeast(0)
        )
        content.layoutParams = lp
    }

    fun setDrivingState(state: SpeedGuard.State) {
        if (!created) {
            pendingState = state; return
        }
        when (state) {
            SpeedGuard.State.PARKED -> cover.visibility = View.GONE
            SpeedGuard.State.MOVING -> {
                cover.text = "Bilen rör sig\n\nBilden visas igen när bilen har stått still en stund.\n" +
                    "Ljudet fortsätter – tryck ⏯ för att pausa."
                cover.visibility = View.VISIBLE
                endDrag()
            }
            SpeedGuard.State.NO_PERMISSION -> {
                cover.text = "Öppna Bilbio på mobilen och tryck \"Tillåt plats\".\n\n" +
                    "Platsen behövs för att dölja bilden när bilen rör sig."
                cover.visibility = View.VISIBLE
            }
        }
    }

    // ---- Pekskärm: Android Auto skickar tryck och scroll, vi gör om dem till vanliga touch-händelser ----

    fun tap(x: Float, y: Float) {
        if (!created) return
        endDrag()
        val down = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, down, x, y)
        handler.postDelayed({ send(MotionEvent.ACTION_UP, down, x, y) }, 60)
    }

    private var dragDown = 0L
    private var dragX = 0f
    private var dragY = 0f
    private val endDragRunnable = Runnable { endDrag() }

    fun scroll(distanceX: Float, distanceY: Float) {
        if (!created) return
        val area = contentArea()
        if (dragDown == 0L) startDrag(area)
        var nx = dragX - distanceX
        var ny = dragY - distanceY
        val margin = 8f
        if (nx < area.left + margin || nx > area.right - margin ||
            ny < area.top + margin || ny > area.bottom - margin
        ) {
            // "Fingret" når kanten: släpp och börja om i mitten så att långa scrollningar fungerar.
            endDrag()
            startDrag(area)
            nx = dragX - distanceX
            ny = dragY - distanceY
        }
        dragX = nx
        dragY = ny
        send(MotionEvent.ACTION_MOVE, dragDown, dragX, dragY)
        handler.removeCallbacks(endDragRunnable)
        handler.postDelayed(endDragRunnable, 150)
    }

    private fun startDrag(area: Rect) {
        dragX = area.exactCenterX()
        dragY = area.exactCenterY()
        dragDown = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, dragDown, dragX, dragY)
    }

    private fun endDrag() {
        handler.removeCallbacks(endDragRunnable)
        if (dragDown != 0L) {
            send(MotionEvent.ACTION_UP, dragDown, dragX, dragY)
            dragDown = 0L
        }
    }

    private fun contentArea(): Rect {
        val r = Rect()
        content.getGlobalVisibleRect(r)
        if (r.isEmpty) r.set(0, 0, root.width, root.height)
        return r
    }

    private fun send(action: Int, downTime: Long, x: Float, y: Float) {
        val decor = window?.decorView ?: return
        val ev = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
        ev.source = InputDevice.SOURCE_TOUCHSCREEN
        decor.dispatchTouchEvent(ev)
        ev.recycle()
    }

    // ---- Helskärmsvideo ----

    private fun exitFullscreen() {
        val cb = fullscreenCallback
        removeFullscreenView()
        cb?.onCustomViewHidden()
    }

    private fun removeFullscreenView() {
        fullscreenView?.let { content.removeView(it) }
        fullscreenView = null
        fullscreenCallback = null
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        if (created) {
            removeFullscreenView()
            web.stopLoading()
            web.loadUrl("about:blank")
            web.destroy()
        }
        try {
            dismiss()
        } catch (_: Throwable) {
        }
    }
}
