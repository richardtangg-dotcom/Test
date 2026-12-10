package se.bilbio.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.core.graphics.drawable.IconCompat
import se.bilbio.R

/**
 * Navigationsmallen ger appen hela bilskärmen att rita på (som en karta).
 * Där ritar [CarRenderer] upp YouTube. Knapparna i hörnet är Android Autos egna.
 */
class BilbioScreen(carContext: CarContext) : Screen(carContext) {

    private val renderer = CarRenderer(carContext, lifecycle)

    override fun onGetTemplate(): Template {
        // Android Auto tillåter bara en knapp med text här, så knapparna har ikoner.
        fun button(icon: Int, onClick: () -> Unit) =
            Action.Builder()
                .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, icon)).build())
                .setOnClickListener { onClick() }
                .build()

        val strip = ActionStrip.Builder()
            .addAction(button(R.drawable.ic_back) { renderer.goBack() })
            .addAction(button(R.drawable.ic_home) { renderer.goHome() })
            .addAction(button(R.drawable.ic_play_pause) { renderer.togglePlay() })
            .addAction(button(R.drawable.ic_zoom) { renderer.cycleZoom() })
            .build()

        return NavigationTemplate.Builder()
            .setActionStrip(strip)
            // PAN gör att bilar utan pekskärm (vridreglage) också kan scrolla.
            .setMapActionStrip(ActionStrip.Builder().addAction(Action.PAN).build())
            .setPanModeListener { }
            .build()
    }
}
