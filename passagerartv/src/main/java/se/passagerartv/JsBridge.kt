package se.passagerartv

import android.webkit.JavascriptInterface

/** Anropas från sidans JavaScript när videon startar, pausas osv. (Publik klass krävs av WebView.) */
class JsBridge(private val onState: (Boolean, String, Double, Double) -> Unit) {
    @JavascriptInterface
    fun onState(playing: Boolean, title: String?, position: Double, duration: Double) {
        onState(playing, title ?: "", position, duration)
    }
}
