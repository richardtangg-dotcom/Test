package se.bilbio.car

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

/** Startpunkten som Android Auto ansluter till. */
class BilbioCarAppService : CarAppService() {
    // Appen sideloadas och används bara privat, så alla Android Auto-värdar godkänns.
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = BilbioScreen(carContext)
    }
}
