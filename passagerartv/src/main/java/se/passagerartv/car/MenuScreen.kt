package se.passagerartv.car

import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import se.passagerartv.PlayerHub
import se.passagerartv.Prefs
import se.passagerartv.Site

/** Fler kommandon (max sex rader syns under körning). */
class MenuScreen(carContext: CarContext) : Screen(carContext) {

    @Suppress("DEPRECATION")
    override fun onGetTemplate(): Template {
        val nextText = if (Prefs.nextChangesVideo(carContext)) "byter video" else "hoppar ±30/10 s"
        val list = ItemList.Builder()
            .addItem(row("Nästa video") { PlayerHub.nextVideo() })
            .addItem(row("Hoppa 30 s framåt") { PlayerHub.seek(30) })
            .addItem(row("Hoppa 10 s bakåt") { PlayerHub.seek(-10) })
            .addItem(row(Site.BARN.label) { PlayerHub.open(Site.BARN) })
            .addItem(row("Ladda om sidan") { PlayerHub.reload() })
            .addItem(
                Row.Builder()
                    .setTitle("Rattens ⏭/⏮: $nextText")
                    .addText("Tryck för att växla")
                    .setOnClickListener {
                        Prefs.setNextChangesVideo(carContext, !Prefs.nextChangesVideo(carContext))
                        invalidate()
                    }
                    .build()
            )
            .build()
        return ListTemplate.Builder()
            .setTitle("Passagerar-TV")
            .setHeaderAction(Action.BACK)
            .setSingleList(list)
            .build()
    }

    private fun row(title: String, action: () -> Unit): Row =
        Row.Builder()
            .setTitle(title)
            .setOnClickListener {
                action()
                CarToast.makeText(carContext, title, CarToast.LENGTH_SHORT).show()
                screenManager.pop()
            }
            .build()
}
