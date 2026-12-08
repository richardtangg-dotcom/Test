package se.passagerartv

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Switch
import android.widget.TextView

/**
 * Mobilappen: fjärrkontroll för bilskärmen. Passageraren söker, väljer program
 * och styr med pekplattan. Utan bil visas webbsidan direkt här (bra för test).
 */
class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var nowPlaying: TextView
    private lateinit var playButton: Button
    private lateinit var searchField: EditText
    private lateinit var stage: FrameLayout
    private lateinit var touchpad: TouchpadView

    private val listener: (PlayerHub.State) -> Unit = { render(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlayerHub.init(this)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.status)
        nowPlaying = findViewById(R.id.nowPlaying)
        playButton = findViewById(R.id.btnPlay)
        searchField = findViewById(R.id.searchField)
        stage = findViewById(R.id.stage)
        touchpad = findViewById(R.id.touchpad)

        click(R.id.btnSvt) { PlayerHub.open(Site.SVT) }
        click(R.id.btnYoutube) { PlayerHub.open(Site.YOUTUBE) }
        click(R.id.btnBarn) { PlayerHub.open(Site.BARN) }
        click(R.id.btnSearchYt) { doSearch(Site.YOUTUBE) }
        click(R.id.btnSearchSvt) { doSearch(Site.SVT) }
        click(R.id.btnRewind) { PlayerHub.seek(-10) }
        click(R.id.btnPlay) { PlayerHub.playPause() }
        click(R.id.btnForward) { PlayerHub.seek(30) }
        click(R.id.btnNext) { PlayerHub.nextVideo() }
        click(R.id.btnBack) { PlayerHub.goBack() }
        click(R.id.btnReload) { PlayerHub.reload() }
        click(R.id.btnFull) { PlayerHub.toggleFullscreen() }
        click(R.id.btnZoomOut) { PlayerHub.changeCarScale(-0.25f) }
        click(R.id.btnZoomIn) { PlayerHub.changeCarScale(0.25f) }

        searchField.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                doSearch(PlayerHub.state.site ?: Site.YOUTUBE)
                true
            } else false
        }

        findViewById<Switch>(R.id.switchNext).apply {
            isChecked = Prefs.nextChangesVideo(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> Prefs.setNextChangesVideo(this@MainActivity, checked) }
        }
    }

    override fun onStart() {
        super.onStart()
        PlayerHub.addListener(listener)
        PlayerHub.attachPhone(stage)
        render(PlayerHub.state)
    }

    override fun onStop() {
        PlayerHub.detachPhone(stage)
        PlayerHub.removeListener(listener)
        super.onStop()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!PlayerHub.state.carConnected && PlayerHub.state.url.isNotEmpty()) {
            PlayerHub.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    private fun click(id: Int, action: () -> Unit) {
        findViewById<View>(id).setOnClickListener { action() }
    }

    private fun doSearch(site: Site) {
        val q = searchField.text.toString()
        if (q.isBlank()) return
        PlayerHub.search(site, q)
        searchField.clearFocus()
        getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(searchField.windowToken, 0)
    }

    private fun render(s: PlayerHub.State) {
        status.text = if (s.carConnected) {
            "🚗 Visas på bilskärmen – styr med pekplattan nedan"
        } else {
            "Bilskärmen är inte ansluten – videon visas här. Öppna Passagerar-TV i Android Auto."
        }
        nowPlaying.text = buildString {
            append(if (s.playing) "▶ " else "⏸ ")
            append(s.title.ifBlank { s.site?.label ?: "Inget valt" })
        }
        playButton.text = if (s.playing) "⏸" else "▶"
        stage.visibility = if (s.carConnected) View.GONE else View.VISIBLE
        touchpad.visibility = if (s.carConnected) View.VISIBLE else View.GONE
    }
}
