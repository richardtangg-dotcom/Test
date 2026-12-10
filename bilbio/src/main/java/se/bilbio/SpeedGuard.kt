package se.bilbio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.car.app.CarContext
import androidx.car.app.hardware.CarHardwareManager
import androidx.car.app.hardware.common.CarValue
import androidx.car.app.hardware.common.OnCarDataAvailableListener
import androidx.car.app.hardware.info.Speed
import androidx.core.content.ContextCompat
import kotlin.math.abs

/**
 * Håller koll på om bilen rör sig, så att bilden kan döljas under körning.
 * Källor: bilens egen hastighet via Android Auto (om den finns) och mobilens GPS.
 */
class SpeedGuard(
    private val carContext: CarContext,
    private val onChange: (State) -> Unit,
) {
    enum class State { PARKED, MOVING, NO_PERMISSION }

    companion object {
        /** Över ~5 km/h räknas bilen som i rörelse. */
        const val MOVING_MPS = 1.5f
        /** Under ~2 km/h räknas bilen som stillastående. */
        const val STILL_MPS = 0.6f
        /** Så länge bilen måste ha stått still innan bilden visas igen. */
        const val STILL_DELAY_MS = 10_000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var moving = false
    private var stillSince = 0L
    private var gotSpeed = false
    private var state: State? = null

    private val locationManager = carContext.getSystemService(LocationManager::class.java)

    // Alla metoder skrivs ut: före Android 11 saknar de andra metoderna standardimplementation.
    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (location.hasSpeed()) report(location.speed)
        }

        @Deprecated("Krävs före Android 11")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    private val carSpeedListener = OnCarDataAvailableListener<Speed> { speed ->
        val v = speed.rawSpeedMetersPerSecond
        if (v.status == CarValue.STATUS_SUCCESS) v.value?.let { report(abs(it)) }
    }
    private var carSpeedActive = false

    private val tick = object : Runnable {
        override fun run() {
            evaluate()
            handler.postDelayed(this, 1000)
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(carContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(carContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start() {
        try {
            val info = carContext.getCarService(CarHardwareManager::class.java).carInfo
            info.addSpeedListener(ContextCompat.getMainExecutor(carContext), carSpeedListener)
            carSpeedActive = true
        } catch (_: Throwable) {
            // Bilen/Android Auto delar inte hastighet – GPS får räcka.
        }
        if (hasLocationPermission()) {
            try {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 1000L, 0f, locationListener, Looper.getMainLooper()
                    )
                }
            } catch (_: Throwable) {
            }
        }
        handler.post(tick)
    }

    fun stop() {
        handler.removeCallbacks(tick)
        try {
            locationManager.removeUpdates(locationListener)
        } catch (_: Throwable) {
        }
        if (carSpeedActive) {
            try {
                carContext.getCarService(CarHardwareManager::class.java).carInfo
                    .removeSpeedListener(carSpeedListener)
            } catch (_: Throwable) {
            }
        }
    }

    private fun report(mps: Float) {
        gotSpeed = true
        val now = SystemClock.elapsedRealtime()
        if (mps > MOVING_MPS) {
            moving = true
            stillSince = 0L
        } else if (mps < STILL_MPS) {
            if (stillSince == 0L) stillSince = now
        } else {
            stillSince = 0L
        }
        evaluate()
    }

    private fun evaluate() {
        val now = SystemClock.elapsedRealtime()
        if (moving && stillSince != 0L && now - stillSince >= STILL_DELAY_MS) moving = false
        val newState = when {
            moving -> State.MOVING
            // Utan platsbehörighet och utan hastighet från bilen vet vi inget: visa ingen bild.
            !gotSpeed && !hasLocationPermission() -> State.NO_PERMISSION
            else -> State.PARKED
        }
        if (newState != state) {
            state = newState
            onChange(newState)
        }
    }
}
