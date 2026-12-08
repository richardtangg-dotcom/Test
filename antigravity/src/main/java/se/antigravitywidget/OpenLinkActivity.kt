package se.antigravitywidget

import android.app.Activity
import android.os.Bundle

/** Osynlig aktivitet som widgetens knappar startar: öppnar rätt adress i Edge och stänger sig. */
class OpenLinkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val target = intent.getStringExtra(EXTRA_TARGET)
            ?.let { name -> LinkTarget.entries.firstOrNull { it.name == name } }
            ?: LinkTarget.MAIN
        Links.open(this, Links.url(this, target))
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_TARGET = "target"
    }
}
