package se.bilbio.car

import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import se.bilbio.CarBridge
import se.bilbio.SpeedGuard

/**
 * Tar emot bilskärmens yta från Android Auto, lägger en virtuell skärm på den och visar
 * [CarPresentation] (en WebView med YouTube) där. Pekningar på bilskärmen skickas vidare till WebView.
 *
 * Den virtuella skärmen behålls när ytan försvinner (t.ex. när du byter till kartan) så att
 * videon och ljudet fortsätter, och kopplas till den nya ytan när du kommer tillbaka.
 */
class CarRenderer(
    private val carContext: CarContext,
    lifecycle: Lifecycle,
) : DefaultLifecycleObserver {

    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: CarPresentation? = null
    private var lastState = SpeedGuard.State.NO_PERMISSION
    private var visibleArea: Rect? = null

    private val guard = SpeedGuard(carContext) { state ->
        lastState = state
        presentation?.setDrivingState(state)
    }

    private val bridgeListener: (String) -> Unit = { url -> presentation?.load(url) }

    private val surfaceCallback = object : SurfaceCallback {
        override fun onSurfaceAvailable(container: SurfaceContainer) {
            val surface = container.surface ?: return
            val w = container.width
            val h = container.height
            if (w <= 0 || h <= 0) return
            val vd = virtualDisplay
            if (vd == null) {
                val dm = carContext.getSystemService(DisplayManager::class.java)
                val created = dm.createVirtualDisplay("Bilbio", w, h, container.dpi, surface, 0)
                virtualDisplay = created
                val p = CarPresentation(carContext, created.display)
                presentation = p
                p.show()
                p.setDrivingState(lastState)
                visibleArea?.let { p.setVisibleArea(it) }
                CarBridge.attach(bridgeListener)
            } else {
                vd.resize(w, h, container.dpi)
                vd.surface = surface
            }
        }

        override fun onSurfaceDestroyed(container: SurfaceContainer) {
            virtualDisplay?.surface = null
        }

        override fun onVisibleAreaChanged(visibleArea: Rect) {
            this@CarRenderer.visibleArea = Rect(visibleArea)
            presentation?.setVisibleArea(visibleArea)
        }

        override fun onStableAreaChanged(stableArea: Rect) {}

        override fun onClick(x: Float, y: Float) {
            presentation?.tap(x, y)
        }

        override fun onScroll(distanceX: Float, distanceY: Float) {
            presentation?.scroll(distanceX, distanceY)
        }

        override fun onFling(velocityX: Float, velocityY: Float) {}

        override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {}
    }

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(surfaceCallback)
        guard.start()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        guard.stop()
        CarBridge.detach(bridgeListener)
        presentation?.release()
        presentation = null
        virtualDisplay?.release()
        virtualDisplay = null
    }

    fun goBack() = presentation?.goBack()
    fun goHome() = presentation?.goHome()
    fun togglePlay() = presentation?.togglePlay()
    fun cycleZoom() = presentation?.cycleZoom()
}
