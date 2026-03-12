package com.procedure.mobile.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.PointF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.FrameLayout
import kotlin.math.max
import kotlin.math.min

class ZoomableFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val matrix = Matrix()
    private val inverseMatrix = Matrix()

    private val scaleDetector: ScaleGestureDetector
    private val gestureDetector: GestureDetector

    private var scaleFactor = 1f
    private val minScale = 1f
    private val maxScale = 3f

    private var lastTouch = PointF()
    private var isDragging = false
    private var isZoomEnabled = true

    init {
        scaleDetector = ScaleGestureDetector(context, ScaleListener())
        gestureDetector = GestureDetector(context, GestureListener())
        setWillNotDraw(false)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (isZoomEnabled) {
            scaleDetector.onTouchEvent(ev)
            gestureDetector.onTouchEvent(ev)

            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouch.set(ev.x, ev.y)
                    isDragging = true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (!scaleDetector.isInProgress && isDragging) {
                        val dx = ev.x - lastTouch.x
                        val dy = ev.y - lastTouch.y
                        matrix.postTranslate(dx, dy)
                        fixTranslation()
                        invalidate()
                        lastTouch.set(ev.x, ev.y)
                    }
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                }
            }
        }
        // 이벤트를 하위뷰(DrawingView 등)에 좌표 변환하여 전달
        val mappedEvent = MotionEvent.obtain(ev)
        inverseMatrix.reset()
        matrix.invert(inverseMatrix)
        val pts = floatArrayOf(ev.x, ev.y)
        inverseMatrix.mapPoints(pts)
        mappedEvent.setLocation(pts[0], pts[1])

        super.dispatchTouchEvent(mappedEvent)
        return true
    }

    override fun dispatchDraw(canvas: Canvas) {
        canvas.save()
        canvas.concat(matrix)
        super.dispatchDraw(canvas)
        canvas.restore()
    }

    /** 더블탭, 스크롤, 플링 등 제스처 처리 */
    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (!isZoomEnabled) return false

            val nextScale = when {
                scaleFactor < 1.5f -> 2f
                scaleFactor < 2.5f -> 3f
                else -> 1f
            }

            val scaleChange = nextScale / scaleFactor
            scaleFactor = nextScale
            matrix.postScale(scaleChange, scaleChange, e.x, e.y)
            fixTranslation()
            invalidate()
            return true
        }
    }

    /** 핀치 줌 처리 */
    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            if (!isZoomEnabled) return false

            val scale = detector.scaleFactor
            val prevScale = scaleFactor
            scaleFactor *= scale
            scaleFactor = min(maxScale, max(minScale, scaleFactor))

            val scaleChange = scaleFactor / prevScale
            matrix.postScale(scaleChange, scaleChange, detector.focusX, detector.focusY)
            fixTranslation()
            invalidate()
            return true
        }
    }

    /** 확대/이동 제한 (문서가 화면 밖으로 안 나가게) */
    private fun fixTranslation() {
        val values = FloatArray(9)
        matrix.getValues(values)

        val transX = values[Matrix.MTRANS_X]
        val transY = values[Matrix.MTRANS_Y]
        val scale = values[Matrix.MSCALE_X]

        val scaledWidth = width * scale
        val scaledHeight = height * scale

        var fixX = transX
        var fixY = transY

        if (scaledWidth <= width) {
            fixX = (width - scaledWidth) / 2f
        } else {
            fixX = min(0f, max(fixX, width - scaledWidth))
        }

        if (scaledHeight <= height) {
            fixY = (height - scaledHeight) / 2f
        } else {
            fixY = min(0f, max(fixY, height - scaledHeight))
        }

        matrix.setValues(
            floatArrayOf(
                scale, values[Matrix.MSKEW_X], fixX,
                values[Matrix.MSKEW_Y], scale, fixY,
                values[Matrix.MPERSP_0], values[Matrix.MPERSP_1], values[Matrix.MPERSP_2]
            )
        )
    }

    /** 확대기능 on/off */
    fun setZoomEnabled(enabled: Boolean) {
        isZoomEnabled = enabled
    }

    /** 줌 리셋 */
    fun resetZoom() {
        matrix.reset()
        scaleFactor = 1f
        invalidate()
    }

    fun getScale(): Float = scaleFactor
}
