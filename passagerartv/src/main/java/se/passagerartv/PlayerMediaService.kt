package se.passagerartv

import android.os.Bundle
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import androidx.media.MediaBrowserServiceCompat

/**
 * Gör appen till en mediakälla i Android Auto. Då skickar bilen rattens
 * spela/paus/nästa/föregående till vår MediaSession, som styr videon i webbsidan.
 */
class PlayerMediaService : MediaBrowserServiceCompat() {

    override fun onCreate() {
        super.onCreate()
        PlayerHub.init(this)
        sessionToken = PlayerHub.session.sessionToken
    }

    override fun onGetRoot(clientPackageName: String, clientUid: Int, rootHints: Bundle?): BrowserRoot =
        BrowserRoot(ROOT, null)

    override fun onLoadChildren(parentId: String, result: Result<MutableList<MediaBrowserCompat.MediaItem>>) {
        if (parentId != ROOT) {
            result.sendResult(mutableListOf())
            return
        }
        val items = Site.entries.map { site ->
            MediaBrowserCompat.MediaItem(
                MediaDescriptionCompat.Builder()
                    .setMediaId(site.name)
                    .setTitle(site.label)
                    .setSubtitle("Visas i Passagerar-TV på bilskärmen")
                    .build(),
                MediaBrowserCompat.MediaItem.FLAG_PLAYABLE,
            )
        }
        result.sendResult(items.toMutableList())
    }

    private companion object {
        const val ROOT = "root"
    }
}
