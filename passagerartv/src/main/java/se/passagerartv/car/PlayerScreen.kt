package se.passagerartv.car

import androidx.annotation.DrawableRes
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import se.passagerartv.PlayerHub
import se.passagerartv.R
import se.passagerartv.Site

/**
 * Huvudskärmen i bilen: webbsidan fyller hela ytan, knappar i hörnen.
 *  Övre raden:  SVT Play · YouTube · Sök · Meny
 *  Nedre raden: Panorera (rulla) · Spela/Paus · Tillbaka · Helskärm
 */
class PlayerScreen(carContext: CarContext) : Screen(carContext) {
    private var playing = PlayerHub.state.playing
    private val listener: (PlayerHub.State) -> Unit = { s ->
        if (s.playing != playing) {
            playing = s.playing
            invalidate()
        }
    }

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onCreate(owner: LifecycleOwner) = PlayerHub.addListener(listener)
            override fun onDestroy(owner: LifecycleOwner) = PlayerHub.removeListener(listener)
        })
    }

    override fun onGetTemplate(): Template {
        val top = ActionStrip.Builder()
            .addAction(iconAction(R.drawable.ic_svt) { PlayerHub.open(Site.SVT) })
            .addAction(iconAction(R.drawable.ic_youtube) { PlayerHub.open(Site.YOUTUBE) })
            .addAction(iconAction(R.drawable.ic_search) { screenManager.push(SearchScreen(carContext)) })
            .addAction(iconAction(R.drawable.ic_more) { screenManager.push(MenuScreen(carContext)) })
            .build()
        val map = ActionStrip.Builder()
            .addAction(Action.PAN)
            .addAction(iconAction(if (playing) R.drawable.ic_pause else R.drawable.ic_play) { PlayerHub.playPause() })
            .addAction(iconAction(R.drawable.ic_back) { PlayerHub.goBack() })
            .addAction(iconAction(R.drawable.ic_fullscreen) { PlayerHub.toggleFullscreen() })
            .build()
        return NavigationTemplate.Builder()
            .setActionStrip(top)
            .setMapActionStrip(map)
            .setPanModeListener { }
            .build()
    }

    private fun iconAction(@DrawableRes icon: Int, onClick: () -> Unit): Action =
        Action.Builder()
            .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, icon)).build())
            .setOnClickListener { onClick() }
            .build()
}
