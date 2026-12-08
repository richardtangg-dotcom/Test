package se.passagerartv.car

import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import se.passagerartv.Prefs
import se.passagerartv.PlayerHub

/**
 * Tar emot ritytan som Android Auto ger navigationsappar och lägger en virtuell
 * skärm på den. På den virtuella skärmen visas en Presentation med webbsidan,
 * så att videon hamnar på bilens skärm.
 */
class CarSurface(private val carContext: CarContext) : SurfaceCallback {
    private var container: SurfaceContainer? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: CarPresentation? = null

    fun register() {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(this)
        PlayerHub.onCarScaleChanged = { container?.let { build(it) } }
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        container = surfaceContainer
        build(surfaceContainer)
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        container = null
        releaseDisplay()
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {}
    override fun onStableAreaChanged(stableArea: Rect) {}

    override fun onClick(x: Float, y: Float) = PlayerHub.tapCar(x, y)

    override fun onScroll(distanceX: Float, distanceY: Float) = PlayerHub.carScroll(distanceX, distanceY)

    override fun onFling(velocityX: Float, velocityY: Float) {}

    override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) = PlayerHub.zoom(scaleFactor)

    private fun build(c: SurfaceContainer) {
        releaseDisplay()
        val surface = c.surface ?: return
        if (c.width <= 0 || c.height <= 0) return
        try {
            val dpi = (c.dpi * Prefs.carScale(carContext)).toInt().coerceAtLeast(60)
            val dm = carContext.getSystemService(DisplayManager::class.java)
            val vd = dm.createVirtualDisplay(
                "PassagerarTV", c.width, c.height, dpi, surface,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY,
            )
            virtualDisplay = vd
            val p = CarPresentation(carContext, vd.display)
            p.show()
            presentation = p
            PlayerHub.attachCar(p.root)
        } catch (e: Exception) {
            Log.e("PassagerarTV", "Kunde inte visa på bilskärmen", e)
            CarToast.makeText(carContext, "Kunde inte visa video: ${e.message}", CarToast.LENGTH_LONG).show()
            releaseDisplay()
        }
    }

    private fun releaseDisplay() {
        presentation?.let {
            PlayerHub.detachCar(it.root)
            try { it.dismiss() } catch (_: Exception) {}
        }
        presentation = null
        virtualDisplay?.release()
        virtualDisplay = null
    }

    fun release() {
        if (PlayerHub.onCarScaleChanged != null) PlayerHub.onCarScaleChanged = null
        container = null
        releaseDisplay()
    }
}

/** Fönstret på den virtuella bilskärmen. */
class CarPresentation(context: Context, display: Display) :
    Presentation(context, display, android.R.style.Theme_Black_NoTitleBar_Fullscreen) {

    lateinit var root: FrameLayout
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.setFlags(
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        )
        root = FrameLayout(context).apply { setBackgroundColor(Color.BLACK) }
        setContentView(root)
    }
}
