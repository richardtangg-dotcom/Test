package se.passagerartv

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.hypot

/**
 * Pekplatta som en bärbar dators: dra med ett finger för att flytta markören
 * på bilskärmen, tryck för att klicka, dra med två fingrar för att rulla.
 */
class TouchpadView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val density = resources.displayMetrics.density
    private val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * density
        color = 0xFF546E7A.toInt()
    }
    private val fill = Paint().apply { color = 0xFF1C2329.toInt() }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF90A4AE.toInt()
        textSize = 15 * density
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    private var lastX = 0f
    private var lastY = 0f
    private var startX = 0f
    private var startY = 0f
    private var downAt = 0L
    private var moved = false
    private var twoFingers = false

    override fun onDraw(canvas: Canvas) {
        val r = 16 * density
        rect.set(4 * density, 4 * density, width - 4 * density, height - 4 * density)
        canvas.drawRoundRect(rect, r, r, fill)
        canvas.drawRoundRect(rect, r, r, frame)
        val cx = width / 2f
        val cy = height / 2f
        canvas.drawText("Pekplatta för bilskärmen", cx, cy - text.textSize * 1.2f, text)
        canvas.drawText("Dra = flytta markör · Tryck = klicka", cx, cy + text.textSize * 0.4f, text)
        canvas.drawText("Två fingrar = rulla", cx, cy + text.textSize * 1.8f, text)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val w = width.toFloat().coerceAtLeast(1f)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = e.x; lastY = e.y; startX = e.x; startY = e.y
                downAt = e.eventTime
                moved = false
                twoFingers = false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                twoFingers = true
                moved = true
                lastX = avgX(e); lastY = avgY(e)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                // Undvik hopp när ett av fingrarna lyfts.
                lastX = avgX(e, skip = e.actionIndex); lastY = avgY(e, skip = e.actionIndex)
            }
            MotionEvent.ACTION_MOVE -> {
                if (twoFingers && e.pointerCount >= 2) {
                    val x = avgX(e); val y = avgY(e)
                    PlayerHub.remoteDrag((x - lastX) / w, (y - lastY) / w)
                    lastX = x; lastY = y
                } else if (!twoFingers) {
                    if (!moved && hypot(e.x - startX, e.y - startY) > slop) moved = true
                    if (moved) PlayerHub.moveCursor((e.x - lastX) / w, (e.y - lastY) / w)
                    lastX = e.x; lastY = e.y
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!moved && !twoFingers && e.eventTime - downAt < 350) {
                    performClick()
                    PlayerHub.clickAtCursor()
                }
            }
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    private fun avgX(e: MotionEvent, skip: Int = -1): Float {
        var sum = 0f; var n = 0
        for (i in 0 until e.pointerCount) if (i != skip) { sum += e.getX(i); n++ }
        return if (n == 0) e.x else sum / n
    }

    private fun avgY(e: MotionEvent, skip: Int = -1): Float {
        var sum = 0f; var n = 0
        for (i in 0 until e.pointerCount) if (i != skip) { sum += e.getY(i); n++ }
        return if (n == 0) e.y else sum / n
    }
}
